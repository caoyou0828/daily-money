package com.dailyledger.app.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.dailyledger.app.DailyLedgerApp
import com.dailyledger.app.domain.parser.DefaultParseRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BillNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val watchedPackages = setOf(
        DefaultParseRules.PKG_WECHAT,
        DefaultParseRules.PKG_ALIPAY,
        DefaultParseRules.PKG_UNIONPAY
    )

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        val pkg = notification.packageName ?: return

        // 忽略本应用自己发出的通知，避免死循环
        if (pkg == applicationContext.packageName) return
        if (pkg !in watchedPackages && !pkg.contains("bank", ignoreCase = true)) return

        val extras = notification.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = bigText ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        val app = applicationContext as? DailyLedgerApp ?: return
        scope.launch {
            app.autoCaptureProcessor.handleNotification(
                packageName = pkg,
                title = title,
                content = text,
                timestamp = notification.postTime
            )
        }
    }
}
