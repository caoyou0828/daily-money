package com.dailyledger.app.service

import com.dailyledger.app.data.repository.LedgerRepository
import com.dailyledger.app.domain.model.TransactionType
import com.dailyledger.app.domain.parser.BillParserEngine

class AutoCaptureProcessor(
    private val parserEngine: BillParserEngine,
    private val repository: LedgerRepository,
    private val notifier: BudgetAlertNotifier
) {
    suspend fun handleNotification(
        packageName: String,
        title: String,
        content: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        val parsed = parserEngine.parseNotification(packageName, title, content, timestamp) ?: return
        processParsed(parsed)
    }

    suspend fun handleSms(
        sender: String,
        body: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        val parsed = parserEngine.parseSms(sender, body, timestamp) ?: return
        processParsed(parsed)
    }

    private suspend fun processParsed(parsed: com.dailyledger.app.domain.model.ParsedTransaction) {
        val saved = repository.recordParsedTransaction(parsed)
        notifier.notifyCaptured(saved)

        if (parsed.type == TransactionType.EXPENSE) {
            checkBudgetAndAlert()
        }
    }

    private suspend fun checkBudgetAndAlert() {
        val dailyBudget = repository.getTotalBudget("DAILY")
        if (dailyBudget != null && dailyBudget.limitCents > 0L) {
            val todaySpent = repository.getTodayExpenseCents()
            if (todaySpent * 100 >= dailyBudget.limitCents * dailyBudget.alertThresholdPercent) {
                notifier.notifyBudgetWarning("今日", todaySpent, dailyBudget.limitCents)
            }
        }

        val monthlyBudget = repository.getTotalBudget("MONTHLY")
        if (monthlyBudget != null && monthlyBudget.limitCents > 0L) {
            val monthSpent = repository.getCurrentMonthExpenseCents()
            if (monthSpent * 100 >= monthlyBudget.limitCents * monthlyBudget.alertThresholdPercent) {
                notifier.notifyBudgetWarning("本月", monthSpent, monthlyBudget.limitCents)
            }
        }
    }
}
