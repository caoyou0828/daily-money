package com.dailyledger.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.dailyledger.app.data.local.entity.TransactionEntity
import java.util.Locale

class BudgetAlertNotifier(private val context: Context) {

    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        ensureChannels()
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val captureChannel = NotificationChannel(
                CHANNEL_CAPTURE,
                "自动记账提醒",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "自动捕获微信、支付宝、银行卡消费后的轻量提示"
            }

            val budgetChannel = NotificationChannel(
                CHANNEL_BUDGET,
                "预算超支预警",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "每日或每月花销达到预算阈值时的提醒"
            }

            manager.createNotificationChannel(captureChannel)
            manager.createNotificationChannel(budgetChannel)
        }
    }

    fun notifyCaptured(tx: TransactionEntity) {
        val yuan = String.format(Locale.CHINA, "%.2f", tx.amountCents / 100.0)
        val sign = if (tx.type == "INCOME") "+" else "-"
        val notification = NotificationCompat.Builder(context, CHANNEL_CAPTURE)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle("已自动记账 $sign¥$yuan")
            .setContentText("${tx.merchant} · ${tx.accountName}")
            .setAutoCancel(true)
            .build()

        manager.notify((tx.id % 10_000).toInt() + 1000, notification)
    }

    fun notifyBudgetWarning(periodLabel: String, spentCents: Long, limitCents: Long) {
        if (limitCents <= 0L) return
        val percent = ((spentCents * 100) / limitCents).toInt()
        val spentYuan = String.format(Locale.CHINA, "%.2f", spentCents / 100.0)
        val limitYuan = String.format(Locale.CHINA, "%.2f", limitCents / 100.0)

        val title = if (percent >= 100) {
            "${periodLabel}预算已超支（${percent}%）"
        } else {
            "${periodLabel}预算已使用 ${percent}%"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_BUDGET)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText("已支出 ¥$spentYuan / 预算 ¥$limitYuan，请注意合理控制花销")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val id = if (periodLabel == "今日") 9001 else 9002
        manager.notify(id, notification)
    }

    companion object {
        private const val CHANNEL_CAPTURE = "daily_ledger_capture"
        private const val CHANNEL_BUDGET = "daily_ledger_budget"
    }
}
