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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.CafeProfileEntity
import com.example.data.db.OrderRecordEntity
import com.example.data.model.OrderType
import com.example.data.model.PaymentStatus
import com.example.ui.components.BlissTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColor
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseExpense
import com.example.util.FormatUtils

@Composable
fun OrdersScreen(
    profile: CafeProfileEntity,
    orders: List<OrderRecordEntity>,
    onSave: (OrderRecordEntity) -> Unit,
    onDelete: (OrderRecordEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val sym = profile.currencySymbol
    var search by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<OrderRecordEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<OrderRecordEntity?>(null) }

    val filtered = remember(orders, search, typeFilter) {
        orders.filter { o ->
            (typeFilter == "All" || o.orderType == typeFilter) &&
                (search.isBlank() || o.orderNumber.contains(search, true) || o.customerName.contains(search, true) || o.customerPhone.contains(search, true))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Default.Add, "Add Order Record") }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            BlissTopBar("Order Records", "Manual record keeping (not a POS checkout)", onBack = onBack)
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, "Search") },
                placeholder = { Text("Search order #, customer, or phone...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", OrderType.OFFLINE.label, OrderType.ONLINE.label)) { t ->
                    FilterChip(selected = typeFilter == t, onClick = { typeFilter = t }, label = { Text(t) })
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.ReceiptLong,
                            title = "No order records yet",
                            subtitle = "Manually record daily online & offline orders with customer details, item counts, and payment status.",
                            actionLabel = "Add Order Record",
                            onAction = { editing = null; showEditor = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { o ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(o.orderNumber, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono), color = MaterialTheme.colorScheme.primary)
                                    Text("${o.customerName}${if (o.customerPhone.isNotBlank()) " • ${o.customerPhone}" else ""}", style = MaterialTheme.typography.bodySmall)
                                    Text("${o.itemCount} items • ${FormatUtils.formatDateTime(o.timestamp)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(o.orderType, statusColor(o.orderType))
                                        StatusPill(o.paymentStatus, statusColor(o.paymentStatus))
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(FormatUtils.formatCurrency(o.orderAmount, sym), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                                    Row {
                                        IconButton(onClick = { editing = o; showEditor = true }) { Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                        IconButton(onClick = { deleteTarget = o }) { Icon(Icons.Default.DeleteOutline, "Delete", tint = RoseExpense, modifier = Modifier.size(18.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showEditor) {
        OrderRecordDialog(editing, sym, { showEditor = false }) { onSave(it); showEditor = false }
    }
    deleteTarget?.let { t ->
        ConfirmDeleteDialog("Delete Order Record?", "Delete ${t.orderNumber}?", { onDelete(t); deleteTarget = null }, { deleteTarget = null })
    }
}

@Composable
private fun OrderRecordDialog(
    existing: OrderRecordEntity?,
    sym: String,
    onDismiss: () -> Unit,
    onSave: (OrderRecordEntity) -> Unit
) {
    var orderNo by remember { mutableStateOf(existing?.orderNumber.orEmpty()) }
    var custName by remember { mutableStateOf(existing?.customerName ?: "") }
    var custPhone by remember { mutableStateOf(existing?.customerPhone.orEmpty()) }
    var amount by remember { mutableStateOf(existing?.orderAmount?.let { FormatUtils.formatNumber(it) }.orEmpty()) }
    var itemCount by remember { mutableStateOf(existing?.itemCount?.toString() ?: "1") }
    var type by remember { mutableStateOf(existing?.orderType ?: OrderType.OFFLINE.label) }
    var status by remember { mutableStateOf(existing?.paymentStatus ?: PaymentStatus.SUCCESS.label) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Order Record" else "Edit Order Record", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(orderNo, { orderNo = it }, label = { Text("Order Number (blank = auto)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(custName, { custName = it }, label = { Text("Customer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(custPhone, { custPhone = it }, label = { Text("Customer Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(amount, { amount = it }, label = { Text("Amount ($sym)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(itemCount, { itemCount = it }, label = { Text("Items") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.7f))
                }
                Text("Order Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrderType.entries.forEach { FilterChip(selected = type == it.label, onClick = { type = it.label }, label = { Text(it.label) }) }
                }
                Text("Payment Status", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentStatus.entries) { FilterChip(selected = status == it.label, onClick = { status = it.label }, label = { Text(it.label) }) }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Order Notes") }, modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = RoseExpense, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull()
                if (amt == null || amt <= 0.0) err = "Enter a valid order amount."
                else onSave(OrderRecordEntity(existing?.id ?: 0L, orderNo.trim(), custName.ifBlank { "Walk-in Guest" }.trim(), custPhone.trim(), amt, (itemCount.toIntOrNull() ?: 1).coerceAtLeast(1), type, status, notes.trim(), existing?.timestamp ?: System.currentTimeMillis()))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
