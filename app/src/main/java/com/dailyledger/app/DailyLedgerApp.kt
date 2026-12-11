package com.dailyledger.app

import android.app.Application
import com.dailyledger.app.data.local.DailyLedgerDatabase
import com.dailyledger.app.data.repository.LedgerRepository
import com.dailyledger.app.domain.parser.BillParserEngine
import com.dailyledger.app.service.AutoCaptureProcessor
import com.dailyledger.app.service.BudgetAlertNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DailyLedgerApp : Application() {

    val database: DailyLedgerDatabase by lazy { DailyLedgerDatabase.getInstance(this) }
    val parserEngine: BillParserEngine by lazy { BillParserEngine() }
    val repository: LedgerRepository by lazy { LedgerRepository(database) }
    val notifier: BudgetAlertNotifier by lazy { BudgetAlertNotifier(this) }
    val autoCaptureProcessor: AutoCaptureProcessor by lazy {
        AutoCaptureProcessor(
            parserEngine = parserEngine,
            repository = repository,
            notifier = notifier
        )
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            repository.ensureSeedData()
        }
    }
}
