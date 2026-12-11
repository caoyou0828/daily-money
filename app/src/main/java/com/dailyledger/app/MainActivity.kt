package com.dailyledger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dailyledger.app.ui.navigation.MainNavHost
import com.dailyledger.app.ui.theme.DailyLedgerTheme
import com.dailyledger.app.ui.viewmodel.LedgerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as DailyLedgerApp

        setContent {
            DailyLedgerTheme {
                val vm: LedgerViewModel = viewModel(
                    factory = LedgerViewModel.Factory(
                        repository = app.repository,
                        parserEngine = app.parserEngine
                    )
                )
                MainNavHost(viewModel = vm)
            }
        }
    }
}
