package com.dailyledger.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dailyledger.app.data.local.entity.BudgetEntity
import com.dailyledger.app.data.local.entity.CategoryEntity
import com.dailyledger.app.data.local.entity.TransactionEntity
import com.dailyledger.app.data.repository.LedgerRepository
import com.dailyledger.app.domain.model.ParsedTransaction
import com.dailyledger.app.domain.model.TransactionType
import com.dailyledger.app.domain.parser.BillParserEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DailyTotal(
    val date: LocalDate,
    val expenseCents: Long
)

data class CategoryStat(
    val category: CategoryEntity,
    val totalCents: Long,
    val ratio: Float
)

data class LedgerUiState(
    val allTransactions: List<TransactionEntity> = emptyList(),
    val todayTransactions: List<TransactionEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val todayExpenseCents: Long = 0L,
    val monthExpenseCents: Long = 0L,
    val monthIncomeCents: Long = 0L,
    val dailyBudgetCents: Long = 150_00L,
    val monthlyBudgetCents: Long = 4000_00L,
    val last7DaysExpenses: List<DailyTotal> = emptyList(),
    val monthCategoryStats: List<CategoryStat> = emptyList(),
    val channelBreakdown: Map<String, Long> = emptyMap(),
    val ruleTestResult: ParsedTransaction? = null,
    val ruleTestAttempted: Boolean = false
)

class LedgerViewModel(
    private val repository: LedgerRepository,
    private val parserEngine: BillParserEngine
) : ViewModel() {

    private val ruleTestResultFlow = MutableStateFlow<ParsedTransaction?>(null)
    private val ruleTestAttemptedFlow = MutableStateFlow(false)

    val uiState: StateFlow<LedgerUiState> = combine(
        repository.observeAllTransactions(),
        repository.observeCategories(),
        repository.observeBudgets(),
        ruleTestResultFlow,
        ruleTestAttemptedFlow
    ) { transactions, categories, budgets, testResult, testAttempted ->
        buildUiState(transactions, categories, budgets, testResult, testAttempted)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerUiState()
    )

    private fun buildUiState(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        budgets: List<BudgetEntity>,
        testResult: ParsedTransaction?,
        testAttempted: Boolean
    ): LedgerUiState {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val firstOfMonth = today.withDayOfMonth(1)

        val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val monthStart = firstOfMonth.atStartOfDay(zone).toInstant().toEpochMilli()

        val todayTx = transactions.filter { it.timestamp >= todayStart }
        val monthTx = transactions.filter { it.timestamp >= monthStart && !it.excludedFromStats }

        val todayExpense = todayTx
            .filter { it.type == "EXPENSE" && !it.excludedFromStats }
            .sumOf { it.amountCents }

        val monthExpense = monthTx
            .filter { it.type == "EXPENSE" }
            .sumOf { it.amountCents }

        val monthIncome = monthTx
            .filter { it.type == "INCOME" }
            .sumOf { it.amountCents }

        val dailyBudget = budgets.firstOrNull { it.periodType == "DAILY" && it.categoryId == null }?.limitCents ?: 150_00L
        val monthlyBudget = budgets.firstOrNull { it.periodType == "MONTHLY" && it.categoryId == null }?.limitCents ?: 4000_00L

        val last7Days = (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val sum = transactions
                .filter { it.type == "EXPENSE" && !it.excludedFromStats && it.timestamp in dayStart until dayEnd }
                .sumOf { it.amountCents }
            DailyTotal(day, sum)
        }

        val catMap = categories.associateBy { it.id }
        val expenseByCat = monthTx
            .filter { it.type == "EXPENSE" }
            .groupBy { it.categoryId }
            .mapNotNull { (catId, list) ->
                val cat = catMap[catId] ?: return@mapNotNull null
                val total = list.sumOf { it.amountCents }
                val ratio = if (monthExpense > 0L) total.toFloat() / monthExpense.toFloat() else 0f
                CategoryStat(cat, total, ratio)
            }
            .sortedByDescending { it.totalCents }

        val channelBreakdown = monthTx
            .filter { it.type == "EXPENSE" }
            .groupBy { it.sourceChannel }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }

        return LedgerUiState(
            allTransactions = transactions,
            todayTransactions = todayTx,
            categories = categories,
            todayExpenseCents = todayExpense,
            monthExpenseCents = monthExpense,
            monthIncomeCents = monthIncome,
            dailyBudgetCents = dailyBudget,
            monthlyBudgetCents = monthlyBudget,
            last7DaysExpenses = last7Days,
            monthCategoryStats = expenseByCat,
            channelBreakdown = channelBreakdown,
            ruleTestResult = testResult,
            ruleTestAttempted = testAttempted
        )
    }

    fun addManualExpense(
        amountYuanText: String,
        type: TransactionType,
        categoryId: Long,
        merchant: String,
        accountName: String,
        note: String
    ) {
        val cents = BillParserEngine.parseAmountToCents(amountYuanText) ?: return
        if (cents <= 0L) return
        viewModelScope.launch {
            repository.insertManualTransaction(
                amountCents = cents,
                type = type,
                categoryId = categoryId,
                merchant = merchant,
                accountName = accountName,
                note = note
            )
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun updateCategory(transaction: TransactionEntity, newCategoryId: Long) {
        viewModelScope.launch {
            repository.updateTransactionCategoryAndLearn(
                transactionId = transaction.id,
                merchant = transaction.merchant,
                newCategoryId = newCategoryId
            )
        }
    }

    fun saveBudgets(dailyYuan: String, monthlyYuan: String) {
        val dailyCents = BillParserEngine.parseAmountToCents(dailyYuan)
        val monthlyCents = BillParserEngine.parseAmountToCents(monthlyYuan)
        viewModelScope.launch {
            if (dailyCents != null && dailyCents > 0L) {
                repository.saveBudget("DAILY", dailyCents)
            }
            if (monthlyCents != null && monthlyCents > 0L) {
                repository.saveBudget("MONTHLY", monthlyCents)
            }
        }
    }

    fun testRuleText(sampleText: String) {
        ruleTestAttemptedFlow.value = true
        ruleTestResultFlow.value = parserEngine.parseAnyText(sampleText)
    }

    fun simulateCapture(sampleText: String) {
        val parsed = parserEngine.parseAnyText(sampleText) ?: return
        viewModelScope.launch {
            repository.recordParsedTransaction(parsed)
        }
    }

    suspend fun exportCsv(): String = repository.exportAllAsCsv()

    class Factory(
        private val repository: LedgerRepository,
        private val parserEngine: BillParserEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LedgerViewModel(repository, parserEngine) as T
        }
    }
}
