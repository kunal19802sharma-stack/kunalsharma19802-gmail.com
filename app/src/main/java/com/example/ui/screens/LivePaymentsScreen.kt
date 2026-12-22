package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.CafeProfileEntity
import com.example.data.db.PaymentTransactionEntity
import com.example.data.db.SettlementEntity
import com.example.data.model.GatewayProvider
import com.example.data.model.PaymentApp
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.RecordSource
import com.example.data.model.SettlementStatus
import com.example.data.prefs.AppPrefsState
import com.example.ui.components.BlissTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentAppBreakdownCard
import com.example.ui.components.RoseNoticeBanner
import com.example.ui.components.StatCard
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColor
import com.example.ui.theme.HoneyPending
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LavenderInfo
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SageProfit
import com.example.ui.viewmodel.LivePaymentStats
import com.example.util.FormatUtils

@Composable
fun LivePaymentsScreen(
    profile: CafeProfileEntity,
    prefs: AppPrefsState,
    stats: LivePaymentStats,
    transactions: List<PaymentTransactionEntity>,
    settlements: List<SettlementEntity>,
    syncing: Boolean,
    onSyncGateway: () -> Unit,
    onSaveGatewayConfig: (String, String, String) -> Unit,
    onSaveTransaction: (PaymentTransactionEntity, Boolean) -> Unit,
    onDeleteTransaction: (PaymentTransactionEntity) -> Unit,
    onSaveSettlement: (SettlementEntity) -> Unit,
    onDeleteSettlement: (SettlementEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val sym = profile.currencySymbol
    var tab by remember { mutableIntStateOf(0) } // 0=Live Overview, 1=Transactions, 2=Settlements, 3=Gateway Setup
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }

    var editingTx by remember { mutableStateOf<PaymentTransactionEntity?>(null) }
    var showTxDialog by remember { mutableStateOf(false) }
    var deleteTxTarget by remember { mutableStateOf<PaymentTransactionEntity?>(null) }

    var showSettlementDialog by remember { mutableStateOf(false) }
    var deleteSettlementTarget by remember { mutableStateOf<SettlementEntity?>(null) }

    val filteredTx = remember(transactions, search, statusFilter) {
        transactions.filter { tx ->
            (statusFilter == "All" || tx.status == statusFilter) &&
                (search.isBlank() || tx.transactionId.contains(search, true) || tx.customerName.contains(search, true) || tx.gatewayReferenceId.contains(search, true))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (tab == 1) {
                FloatingActionButton(
                    onClick = { editingTx = null; showTxDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Default.Add, "Log Transaction") }
            } else if (tab == 2) {
                FloatingActionButton(
                    onClick = { showSettlementDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Default.Add, "Add Settlement") }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            BlissTopBar(
                title = "Live Payments",
                subtitle = if (prefs.backendBaseUrl.isBlank()) "Gateway webhook not connected" else "Connected: ${prefs.gatewayProvider}",
                onBack = onBack,
                trailing = {
                    IconButton(onClick = onSyncGateway, enabled = !syncing) {
                        if (syncing) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Sync, "Sync verified payments", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )

            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Overview", "History", "Settlements", "Gateway Setup").withIndex().toList()) { (idx, label) ->
                    FilterChip(selected = tab == idx, onClick = { tab = idx }, label = { Text(label) })
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tab) {
                    0 -> {
                        item {
                            RoseNoticeBanner(
                                if (prefs.backendBaseUrl.isBlank())
                                    "Automatic payment detection requires connecting a verified Razorpay, Cashfree, or PhonePe merchant backend URL under Gateway Setup. No secret keys are stored in this app, and personal UPI apps are never claimed as auto-verified."
                                else
                                    "Connected to ${prefs.gatewayProvider} webhook endpoint. Last synced: ${FormatUtils.formatDateTime(prefs.lastSyncTimestamp)}. Tap refresh to pull verified transactions."
                            )
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StatCard("Success Today", stats.successfulTodayCount.toString(), Icons.Default.CheckCircle, SageProfit, Modifier.weight(1f))
                                    StatCard("Online Received", FormatUtils.formatCurrency(stats.onlineAmountReceived, sym), Icons.Default.AccountBalance, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StatCard("Monthly Online", FormatUtils.formatCurrency(stats.monthlyOnlineRevenue, sym), Icons.Default.AccountBalance, LavenderInfo, Modifier.weight(1f))
                                    StatCard("Total Txns", stats.totalTransactions.toString(), Icons.Default.CheckCircle, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StatCard("Pending", stats.pendingCount.toString(), Icons.Default.CheckCircle, HoneyPending, Modifier.weight(1f))
                                    StatCard("Failed / Refund", "${stats.failedCount} / ${stats.refundedCount}", Icons.Default.CheckCircle, RoseExpense, Modifier.weight(1f))
                                }
                            }
                        }
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Payment App Breakdown", style = MaterialTheme.typography.titleLarge)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Apps are shown only when reported by the payment gateway.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    PaymentAppBreakdownCard(stats.appBreakdown, sym)
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                leadingIcon = { Icon(Icons.Default.Search, "Search") },
                                placeholder = { Text("Search TXN ID, customer, or gateway ref...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("All") + PaymentStatus.entries.map { it.label }) { st ->
                                    FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
                                }
                            }
                        }
                        if (filteredTx.isEmpty()) {
                            item {
                                EmptyStateCard(title = "No transactions yet", subtitle = "Webhook-verified transactions appear automatically on sync, or tap + to add a manual record.", actionLabel = "Add Manual Record", onAction = { editingTx = null; showTxDialog = true })
                            }
                        } else {
                            items(filteredTx, key = { it.id }) { tx ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tx.transactionId, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono), color = MaterialTheme.colorScheme.primary)
                                            Text("${tx.customerName} • ${FormatUtils.formatDateTime(tx.timestamp)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                item { StatusPill(tx.status, statusColor(tx.status)) }
                                                item { StatusPill(tx.source, statusColor(tx.source)) }
                                                if (tx.paymentApp != "Not Reported") {
                                                    item { StatusPill(tx.paymentApp, LavenderInfo) }
                                                }
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(FormatUtils.formatCurrency(tx.amount, sym), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                                            if (tx.source == RecordSource.MANUAL.label) {
                                                Row {
                                                    IconButton(onClick = { editingTx = tx; showTxDialog = true }) { Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                                    IconButton(onClick = { deleteTxTarget = tx }) { Icon(Icons.Default.DeleteOutline, "Delete", tint = RoseExpense, modifier = Modifier.size(18.dp)) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            RoseNoticeBanner("Customer Payments vs Bank Settlements: Customer payments may take T+1 to T+3 business days to settle into your bank account after gateway fees & refunds.")
                        }
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column { Text("Settled Net", style = MaterialTheme.typography.labelMedium); Text(FormatUtils.formatCurrency(stats.settledNetTotal, sym), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold), color = SageProfit) }
                                    Column { Text("Gateway Fees", style = MaterialTheme.typography.labelMedium); Text(FormatUtils.formatCurrency(stats.gatewayFeesTotal, sym), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono), color = RoseExpense) }
                                    Column { Text("Refunds", style = MaterialTheme.typography.labelMedium); Text(FormatUtils.formatCurrency(stats.refundsTotal, sym), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono), color = HoneyPending) }
                                }
                            }
                        }
                        if (settlements.isEmpty()) {
                            item {
                                EmptyStateCard(title = "No settlement batches yet", subtitle = "Settlements sync automatically from your gateway backend, or tap + to log a bank settlement manually.", actionLabel = "Add Settlement", onAction = { showSettlementDialog = true })
                            }
                        } else {
                            items(settlements, key = { it.id }) { s ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.settlementRef, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono), color = MaterialTheme.colorScheme.primary)
                                            Text("Gross: ${FormatUtils.formatCurrency(s.grossAmount, sym)} • Fees: ${FormatUtils.formatCurrency(s.gatewayFees, sym)} • Refunds: ${FormatUtils.formatCurrency(s.refundAmount, sym)}", style = MaterialTheme.typography.bodySmall)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            StatusPill(s.status, statusColor(s.status))
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(FormatUtils.formatCurrency(s.netAmount, sym), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold), color = SageProfit)
                                            IconButton(onClick = { deleteSettlementTarget = s }) { Icon(Icons.Default.DeleteOutline, "Delete", tint = RoseExpense, modifier = Modifier.size(18.dp)) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            GatewaySetupCard(prefs, onSaveGatewayConfig, onSyncGateway, syncing)
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showTxDialog) {
        ManualTxDialog(editingTx, sym, { showTxDialog = false }) { tx ->
            onSaveTransaction(tx, editingTx != null)
            showTxDialog = false
        }
    }
    deleteTxTarget?.let { t ->
        ConfirmDeleteDialog("Delete Transaction?", "Remove ${t.transactionId}?", { onDeleteTransaction(t); deleteTxTarget = null }, { deleteTxTarget = null })
    }
    if (showSettlementDialog) {
        SettlementDialog(sym, { showSettlementDialog = false }) { s ->
            onSaveSettlement(s); showSettlementDialog = false
        }
    }
    deleteSettlementTarget?.let { s ->
        ConfirmDeleteDialog("Delete Settlement?", "Remove ${s.settlementRef}?", { onDeleteSettlement(s); deleteSettlementTarget = null }, { deleteSettlementTarget = null })
    }
}

@Composable
private fun GatewaySetupCard(
    prefs: AppPrefsState,
    onSave: (String, String, String) -> Unit,
    onSync: () -> Unit,
    syncing: Boolean
) {
    var provider by remember(prefs.gatewayProvider) { mutableStateOf(prefs.gatewayProvider) }
    var backendUrl by remember(prefs.backendBaseUrl) { mutableStateOf(prefs.backendBaseUrl) }
    var merchantId by remember(prefs.merchantDisplayId) { mutableStateOf(prefs.merchantDisplayId) }
    val providerInfo = GatewayProvider.entries.find { it.label == provider } ?: GatewayProvider.RAZORPAY

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Payment Gateway & Webhook Setup", style = MaterialTheme.typography.titleLarge)
            Text("Select Provider", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GatewayProvider.entries) { g ->
                    FilterChip(selected = provider == g.label, onClick = { provider = g.label }, label = { Text(g.label) })
                }
            }
            RoseNoticeBanner("Security Rule: Never embed gateway API secrets inside the APK. ${providerInfo.docsHint}. Your backend serves verified records at GET /api/payments/verified?since=<epochMillis>.")
            OutlinedTextField(backendUrl, { backendUrl = it }, label = { Text("HTTPS Backend URL (e.g. https://api.yourcafe.com)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(merchantId, { merchantId = it }, label = { Text("Merchant ID / Label (public, optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onSave(provider, backendUrl, merchantId) }, modifier = Modifier.weight(1f)) { Text("Save Config") }
                Button(onClick = onSync, enabled = !syncing && backendUrl.startsWith("https://"), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Sync, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Now")
                }
            }
        }
    }
}

@Composable
private fun ManualTxDialog(
    existing: PaymentTransactionEntity?,
    sym: String,
    onDismiss: () -> Unit,
    onSave: (PaymentTransactionEntity) -> Unit
) {
    var txId by remember { mutableStateOf(existing?.transactionId ?: "MAN-${System.currentTimeMillis() % 1000000}") }
    var amount by remember { mutableStateOf(existing?.amount?.let { FormatUtils.formatNumber(it) }.orEmpty()) }
    var customer by remember { mutableStateOf(existing?.customerName.orEmpty()) }
    var method by remember { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.UPI.label) }
    var app by remember { mutableStateOf(existing?.paymentApp ?: PaymentApp.UNSPECIFIED.label) }
    var status by remember { mutableStateOf(existing?.status ?: PaymentStatus.SUCCESS.label) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Log Manual Transaction" else "Edit Transaction", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(txId, { txId = it }, label = { Text("Unique Transaction ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount ($sym)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(customer, { customer = it }, label = { Text("Customer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Method", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentMethod.entries) { FilterChip(selected = method == it.label, onClick = { method = it.label }, label = { Text(it.label) }) }
                }
                Text("Payment App (optional)", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentApp.entries) { FilterChip(selected = app == it.label, onClick = { app = it.label }, label = { Text(it.label) }) }
                }
                Text("Status", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentStatus.entries) { FilterChip(selected = status == it.label, onClick = { status = it.label }, label = { Text(it.label) }) }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = RoseExpense, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull()
                if (txId.isBlank() || amt == null || amt <= 0.0) err = "Enter a valid ID and positive amount."
                else onSave(PaymentTransactionEntity(existing?.id ?: 0L, txId.trim(), amt, method, app, customer.ifBlank { "Guest" }.trim(), existing?.gatewayReferenceId.orEmpty(), existing?.source ?: RecordSource.MANUAL.label, status, notes.trim(), existing?.timestamp ?: System.currentTimeMillis()))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SettlementDialog(sym: String, onDismiss: () -> Unit, onSave: (SettlementEntity) -> Unit) {
    var ref by remember { mutableStateOf("SET-${System.currentTimeMillis() % 100000}") }
    var gross by remember { mutableStateOf("") }
    var fees by remember { mutableStateOf("0") }
    var refunds by remember { mutableStateOf("0") }
    var status by remember { mutableStateOf(SettlementStatus.SETTLED.label) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Settlement Batch", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(ref, { ref = it }, label = { Text("Settlement Ref") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(gross, { gross = it }, label = { Text("Gross Amount ($sym)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(fees, { fees = it }, label = { Text("Fees ($sym)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(refunds, { refunds = it }, label = { Text("Refunds ($sym)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SettlementStatus.entries) { FilterChip(selected = status == it.label, onClick = { status = it.label }, label = { Text(it.label) }) }
                }
                err?.let { Text(it, color = RoseExpense, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val g = gross.toDoubleOrNull()
                if (ref.isBlank() || g == null || g <= 0.0) err = "Enter a valid reference and gross amount."
                else {
                    val f = fees.toDoubleOrNull() ?: 0.0
                    val r = refunds.toDoubleOrNull() ?: 0.0
                    onSave(SettlementEntity(settlementRef = ref.trim(), grossAmount = g, gatewayFees = f, refundAmount = r, netAmount = (g - f - r).coerceAtLeast(0.0), status = status))
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
