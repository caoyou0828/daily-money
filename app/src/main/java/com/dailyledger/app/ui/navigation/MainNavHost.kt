package com.dailyledger.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dailyledger.app.ui.budget.BudgetScreen
import com.dailyledger.app.ui.home.HomeScreen
import com.dailyledger.app.ui.settings.SettingsScreen
import com.dailyledger.app.ui.stats.StatsScreen
import com.dailyledger.app.ui.viewmodel.LedgerViewModel

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val tabs = listOf(
    NavTab("home", "今日", Icons.Default.ReceiptLong),
    NavTab("stats", "统计", Icons.Default.BarChart),
    NavTab("budget", "预算", Icons.Default.AccountBalanceWallet),
    NavTab("settings", "设置", Icons.Default.Settings)
)

@Composable
fun MainNavHost(viewModel: LedgerViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "home"

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            if (currentRoute != tab.route) {
                                navController.navigate(tab.route) {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    uiState = uiState,
                    onAddManual = viewModel::addManualExpense,
                    onDelete = viewModel::deleteTransaction
                )
            }
            composable("stats") {
                StatsScreen(uiState = uiState)
            }
            composable("budget") {
                BudgetScreen(
                    uiState = uiState,
                    onSaveBudgets = viewModel::saveBudgets
                )
            }
            composable("settings") {
                SettingsScreen(
                    uiState = uiState,
                    onTestRule = viewModel::testRuleText,
                    onSimulateCapture = viewModel::simulateCapture,
                    onExportCsv = viewModel::exportCsv
                )
            }
        }
    }
}
