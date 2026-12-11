package com.dailyledger.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PrimaryGreen = Color(0xFF0F766E)
val SecondaryTeal = Color(0xFF14B8A6)
val SoftSurface = Color(0xFFF6F8F9)
val ExpenseRed = Color(0xFFE53935)
val IncomeGreen = Color(0xFF2E7D32)
val WarningAmber = Color(0xFFF59E0B)

private val LightColors = lightColorScheme(
    primary = PrimaryGreen,
    secondary = SecondaryTeal,
    background = SoftSurface,
    surface = Color.White
)

private val DarkColors = darkColorScheme(
    primary = SecondaryTeal,
    secondary = PrimaryGreen
)

@Composable
fun DailyLedgerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
