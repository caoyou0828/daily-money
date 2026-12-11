package com.dailyledger.app.data.repository

import com.dailyledger.app.data.local.DailyLedgerDatabase
import com.dailyledger.app.data.local.entity.BudgetEntity
import com.dailyledger.app.data.local.entity.CategoryEntity
import com.dailyledger.app.data.local.entity.MerchantRuleEntity
import com.dailyledger.app.data.local.entity.TransactionEntity
import com.dailyledger.app.domain.dedup.DeduplicationResult
import com.dailyledger.app.domain.dedup.ExistingTransactionSnapshot
import com.dailyledger.app.domain.dedup.TransactionDeduplicator
import com.dailyledger.app.domain.model.ParsedTransaction
import com.dailyledger.app.domain.model.TransactionType
import com.dailyledger.app.domain.parser.CategoryClassifier
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

class LedgerRepository(
    private val db: DailyLedgerDatabase,
    private val deduplicator: TransactionDeduplicator = TransactionDeduplicator()
) {
    private val txDao = db.transactionDao()
    private val categoryDao = db.categoryDao()
    private val budgetDao = db.budgetDao()
    private val ruleDao = db.ruleDao()

    fun observeAllTransactions(): Flow<List<TransactionEntity>> = txDao.observeAll()

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    fun observeBudgets(): Flow<List<BudgetEntity>> = budgetDao.observeAll()

    suspend fun ensureSeedData() {
        if (categoryDao.getAll().isEmpty()) {
            categoryDao.insertAll(DailyLedgerDatabase.defaultCategories)
        }
        if (budgetDao.getTotalBudget("DAILY") == null) {
            budgetDao.upsert(BudgetEntity(periodType = "DAILY", limitCents = 150_00L))
        }
        if (budgetDao.getTotalBudget("MONTHLY") == null) {
            budgetDao.upsert(BudgetEntity(periodType = "MONTHLY", limitCents = 4000_00L))
        }
    }

    suspend fun recordParsedTransaction(parsed: ParsedTransaction): TransactionEntity {
        ensureSeedData()
        val recent = txDao.getRecentSince(parsed.timestamp - 120_000L).map {
            ExistingTransactionSnapshot(
                id = it.id,
                amountCents = it.amountCents,
                type = it.type,
                merchant = it.merchant,
                sourceChannel = it.sourceChannel,
                accountName = it.accountName,
                timestamp = it.timestamp
            )
        }

        return when (val result = deduplicator.evaluate(parsed, recent)) {
            is DeduplicationResult.MergeWithExisting -> {
                txDao.mergeMetadata(
                    id = result.existingId,
                    merchant = result.mergedMerchant,
                    accountName = result.mergedAccountName
                )
                recent.first { it.id == result.existingId }.let {
                    TransactionEntity(
                        id = result.existingId,
                        amountCents = parsed.amountCents,
                        type = parsed.type.name,
                        categoryId = 8L,
                        merchant = result.mergedMerchant,
                        sourceChannel = it.sourceChannel,
                        accountName = result.mergedAccountName,
                        rawText = parsed.rawText,
                        timestamp = it.timestamp
                    )
                }
            }

            DeduplicationResult.InsertNew -> {
                val categories = categoryDao.getAll()
                val categoryMapById = categories.associateBy { it.id }
                val userRules = ruleDao.getAllMerchantRules().mapNotNull { rule ->
                    val catName = categoryMapById[rule.categoryId]?.name ?: return@mapNotNull null
                    rule.keyword to catName
                }.toMap()

                val categoryName = if (parsed.type == TransactionType.INCOME) {
                    "工资/入账"
                } else {
                    CategoryClassifier.inferCategoryName(
                        merchant = parsed.merchant,
                        rawText = parsed.rawText,
                        userLearnedRules = userRules
                    )
                }

                val categoryId = categories.firstOrNull { it.name == categoryName }?.id ?: 8L
                val entity = TransactionEntity(
                    amountCents = parsed.amountCents,
                    type = parsed.type.name,
                    categoryId = categoryId,
                    merchant = parsed.merchant,
                    sourceChannel = parsed.sourceChannel.name,
                    accountName = parsed.accountName,
                    rawText = parsed.rawText,
                    timestamp = parsed.timestamp
                )
                val newId = txDao.insert(entity)
                entity.copy(id = newId)
            }
        }
    }

    suspend fun insertManualTransaction(
        amountCents: Long,
        type: TransactionType,
        categoryId: Long,
        merchant: String,
        accountName: String,
        note: String
    ): Long {
        ensureSeedData()
        return txDao.insert(
            TransactionEntity(
                amountCents = amountCents,
                type = type.name,
                categoryId = categoryId,
                merchant = merchant.ifBlank { "手动记账" },
                sourceChannel = "MANUAL",
                accountName = accountName.ifBlank { "现金/其他" },
                note = note,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateTransactionCategoryAndLearn(
        transactionId: Long,
        merchant: String,
        newCategoryId: Long
    ) {
        txDao.updateCategory(transactionId, newCategoryId)
        if (merchant.isNotBlank() && merchant !in setOf("微信消费", "支付宝消费", "银行卡交易", "手动记账")) {
            ruleDao.insertMerchantRule(
                MerchantRuleEntity(
                    keyword = merchant,
                    categoryId = newCategoryId
                )
            )
        }
    }

    suspend fun deleteTransaction(id: Long) {
        txDao.deleteById(id)
    }

    suspend fun saveBudget(periodType: String, limitCents: Long, alertThresholdPercent: Int = 80) {
        val existing = budgetDao.getTotalBudget(periodType)
        budgetDao.upsert(
            BudgetEntity(
                id = existing?.id ?: 0L,
                periodType = periodType,
                categoryId = null,
                limitCents = limitCents,
                alertThresholdPercent = alertThresholdPercent
            )
        )
    }

    suspend fun getTodayExpenseCents(): Long {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return txDao.getExpenseSumInRange(start, end)
    }

    suspend fun getCurrentMonthExpenseCents(): Long {
        val zone = ZoneId.systemDefault()
        val firstDay = LocalDate.now(zone).withDayOfMonth(1)
        val start = firstDay.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = firstDay.plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return txDao.getExpenseSumInRange(start, end)
    }

    suspend fun getTotalBudget(periodType: String): BudgetEntity? = budgetDao.getTotalBudget(periodType)

    suspend fun exportAllAsCsv(): String {
        val categories = categoryDao.getAll().associateBy { it.id }
        val allTx = txDao.getRecentSince(0L)
        val header = "ID,时间,类型,分类,金额(元),商户,渠道,账户,备注"
        val rows = allTx.map { tx ->
            val catName = categories[tx.categoryId]?.name ?: "其他"
            val amountYuan = String.format("%.2f", tx.amountCents / 100.0)
            listOf(
                tx.id.toString(),
                tx.timestamp.toString(),
                tx.type,
                catName,
                amountYuan,
                tx.merchant.replace(",", " "),
                tx.sourceChannel,
                tx.accountName.replace(",", " "),
                tx.note.replace(",", " ")
            ).joinToString(",")
        }
        return (listOf(header) + rows).joinToString("\n")
    }
}
