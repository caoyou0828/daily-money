package com.dailyledger.app.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.dailyledger.app.ui.home.formatCents
import com.dailyledger.app.ui.theme.PrimaryGreen
import com.dailyledger.app.ui.viewmodel.LedgerUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    uiState: LedgerUiState,
    onTestRule: (String) -> Unit,
    onSimulateCapture: (String) -> Unit,
    onExportCsv: suspend () -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sampleText by remember {
        mutableStateOf("微信支付：你已支付28.50元，收款方：瑞幸咖啡")
    }
    var exportStatus by remember { mutableStateOf("") }

    var smsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        smsGranted = granted
    }

    val notifListenerEnabled = isNotificationListenerEnabled(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "自动记账与隐私设置",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("权限状态与一键开启", fontWeight = FontWeight.SemiBold)
                Text(
                    text = "通知栏监听（微信/支付宝）：${if (notifListenerEnabled) "已开启" else "未开启"}",
                    color = if (notifListenerEnabled) PrimaryGreen else Color(0xFFD97706)
                )
                OutlinedButton(
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("去开启通知使用权")
                }

                Text(
                    text = "银行动账短信解析：${if (smsGranted) "已授权" else "未授权"}",
                    color = if (smsGranted) PrimaryGreen else Color(0xFFD97706)
                )
                OutlinedButton(
                    onClick = { smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("授予短信接收权限")
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("规则实验室（粘贴短信/通知测试解析）", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = sampleText,
                    onValueChange = { sampleText = it },
                    label = { Text("测试文本") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onTestRule(sampleText) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("测试解析")
                    }
                    Button(
                        onClick = { onSimulateCapture(sampleText) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("模拟入账")
                    }
                }
                if (uiState.ruleTestAttempted) {
                    val result = uiState.ruleTestResult
                    if (result != null) {
                        Text(
                            text = "解析成功：${result.type.label} ¥${formatCents(result.amountCents)} | 商户：${result.merchant} | 账户：${result.accountName}",
                            color = PrimaryGreen,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            text = "未能匹配到已知支付规则，请检查文本格式",
                            color = Color.Red,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("100% 本地离线隐私承诺", fontWeight = FontWeight.SemiBold)
                Text(
                    text = "本应用未申请任何联网权限（无 INTERNET 权限），所有消费流水仅保存在你的手机本地数据库中。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val csv = onExportCsv()
                            val file = java.io.File(context.getExternalFilesDir(null), "daily_ledger_export.csv")
                            file.writeText(csv)
                            exportStatus = "已导出至：${file.absolutePath}"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("导出全部账单为本地 CSV")
                }
                if (exportStatus.isNotBlank()) {
                    Text(exportStatus, style = MaterialTheme.typography.bodySmall, color = PrimaryGreen)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val enabledListeners = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    ) ?: return false
    return enabledListeners.contains(context.packageName)
}
