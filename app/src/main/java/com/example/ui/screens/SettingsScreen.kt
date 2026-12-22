package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.db.CafeProfileEntity
import com.example.data.model.CurrencyOption
import com.example.data.prefs.AppPrefsState
import com.example.ui.components.BlissTopBar
import com.example.ui.theme.RoseExpense
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    profile: CafeProfileEntity,
    prefs: AppPrefsState,
    onChangeCurrency: (CurrencyOption) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenGateway: () -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onToggleNotifyPayments: (Boolean) -> Unit,
    onToggleNotifyLowStock: (Boolean) -> Unit,
    onToggleNotifySummary: (Boolean) -> Unit,
    onToggleNotifyBackup: (Boolean) -> Unit,
    onBuildBackupJson: suspend () -> String,
    onRestoreJson: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showPinDialog by remember { mutableStateOf(false) }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = onBuildBackupJson()
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    }.isSuccess
                }
                onShowMessage(if (ok) "Backup saved successfully" else "Backup failed")
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
                }
                if (!json.isNullOrBlank()) onRestoreJson(json) else onShowMessage("Could not read backup file")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        BlissTopBar("Settings", "Customize Cafe Bliss without code changes")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BlissSettingsGroup("Cafe Customization") {
                    BlissClickRow(Icons.Default.Storefront, "Cafe Profile & Logo", profile.cafeName, onOpenProfile)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BlissClickRow(Icons.Default.QrCode2, "UPI QR Code Settings", profile.upiId.ifBlank { "Tap to configure UPI ID" }, onOpenQr)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BlissClickRow(Icons.Default.Payments, "Payment Gateway Webhook", prefs.gatewayProvider + if (prefs.backendBaseUrl.isBlank()) " (Not connected)" else " (Connected)", onOpenGateway)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text("Currency (Indian Rupee formatting default)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CurrencyOption.ALL) { cur ->
                                FilterChip(selected = profile.currencyCode == cur.code, onClick = { onChangeCurrency(cur) }, label = { Text(cur.label) })
                            }
                        }
                    }
                }
            }
            item {
                BlissSettingsGroup("Security & PIN Lock") {
                    BlissClickRow(Icons.Default.Lock, "4-Digit App PIN", if (prefs.pinEnabled) "Enabled (salted PBKDF2 hash)" else "Disabled — tap to enable") { showPinDialog = true }
                    if (prefs.pinEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(onClick = onDisablePin, modifier = Modifier.fillMaxWidth()) { Text("Disable PIN Lock", color = RoseExpense) }
                    }
                }
            }
            item {
                BlissSettingsGroup("Backup & Restore") {
                    Text("Last backup: ${FormatUtils.formatDateTime(prefs.lastBackupTimestamp)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { backupLauncher.launch("CafeBliss_Backup.json") }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Backup, null, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(6.dp)); Text("Backup")
                        }
                        OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Restore, null, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(6.dp)); Text("Restore")
                        }
                    }
                }
            }
            item {
                BlissSettingsGroup("Notifications & Reminders") {
                    BlissSwitchRow("Online Payment Alerts", "Success, failed, pending & refunds", prefs.notifyPayments, onToggleNotifyPayments)
                    BlissSwitchRow("Low Inventory Alerts", "Warn when ingredients run low", prefs.notifyLowStock, onToggleNotifyLowStock)
                    BlissSwitchRow("Daily Summary Reminders", "End-of-day cafe business check-in", prefs.notifyDailySummary, onToggleNotifySummary)
                    BlissSwitchRow("Backup Reminders", "Keep local records safely backed up", prefs.notifyBackupReminder, onToggleNotifyBackup)
                }
            }
            item {
                BlissSettingsGroup("App Info & Privacy") {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Cafe Bliss v1.0 • All business records, logos, and photos remain permanently stored on your device via Room SQLite. No payment gateway secrets are embedded in this app. Live payment verification requires your own HTTPS webhook backend.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showPinDialog) {
        var p1 by remember { mutableStateOf("") }
        var p2 by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-Digit PIN", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(p1, { if (it.length <= 4 && it.all(Char::isDigit)) p1 = it }, label = { Text("Enter 4-digit PIN") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(p2, { if (it.length <= 4 && it.all(Char::isDigit)) p2 = it }, label = { Text("Confirm PIN") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true, modifier = Modifier.fillMaxWidth())
                    err?.let { Text(it, color = RoseExpense, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when {
                        p1.length != 4 -> err = "PIN must be 4 digits."
                        p1 != p2 -> err = "PINs do not match."
                        else -> { onSetPin(p1); showPinDialog = false }
                    }
                }) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun BlissSettingsGroup(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun BlissClickRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BlissSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Notifications, title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
