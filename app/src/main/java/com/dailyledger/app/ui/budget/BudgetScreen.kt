package com.dailyledger.app.ui.budget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dailyledger.app.ui.home.formatCents
import com.dailyledger.app.ui.theme.ExpenseRed
import com.dailyledger.app.ui.theme.PrimaryGreen
import com.dailyledger.app.ui.theme.WarningAmber
import com.dailyledger.app.ui.viewmodel.LedgerUiState

@Composable
fun BudgetScreen(
    uiState: LedgerUiState,
    onSaveBudgets: (dailyYuan: String, monthlyYuan: String) -> Unit
) {
    var dailyInput by remember(uiState.dailyBudgetCents) {
        mutableStateOf(formatCents(uiState.dailyBudgetCents))
    }
    var monthlyInput by remember(uiState.monthlyBudgetCents) {
        mutableStateOf(formatCents(uiState.monthlyBudgetCents))
    }
    var savedTip by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "预算与超支预警",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        BudgetProgressCard(
            title = "今日预算执行情况",
            spentCents = uiState.todayExpenseCents,
            limitCents = uiState.dailyBudgetCents
        )

        BudgetProgressCard(
            title = "本月预算执行情况",
            spentCents = uiState.monthExpenseCents,
            limitCents = uiState.monthlyBudgetCents
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("调整预算上限（达到 80% 与 100% 自动预警）", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = dailyInput,
                    onValueChange = { dailyInput = it; savedTip = false },
                    label = { Text("每日预算（元）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = monthlyInput,
                    onValueChange = { monthlyInput = it; savedTip = false },
                    label = { Text("每月总预算（元）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSaveBudgets(dailyInput, monthlyInput)
                        savedTip = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("保存预算设置")
                }
                if (savedTip) {
                    Text("预算已更新并保存在本地", color = PrimaryGreen, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun BudgetProgressCard(title: String, spentCents: Long, limitCents: Long) {
    val ratio = if (limitCents > 0L) spentCents.toFloat() / limitCents.toFloat() else 0f
    val color = when {
        ratio >= 1f -> ExpenseRed
        ratio >= 0.8f -> WarningAmber
        else -> PrimaryGreen
    }
    val remaining = (limitCents - spentCents).coerceAtLeast(0L)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text("${(ratio * 100).toInt()}%", color = color, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = color,
                trackColor = Color(0xFFE5E7EB)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("已用 ¥${formatCents(spentCents)}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Text("剩余 ¥${formatCents(remaining)}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
        }
    }
}
