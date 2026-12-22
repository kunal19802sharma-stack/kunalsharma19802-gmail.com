package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.db.CustomerEntity
import com.example.data.db.OrderRecordEntity
import com.example.ui.components.BlissTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseExpense
import com.example.ui.viewmodel.CustomerSummary
import com.example.util.FormatUtils

@Composable
fun CustomersScreen(
    profile: CafeProfileEntity,
    customers: List<CustomerSummary>,
    allOrders: List<OrderRecordEntity>,
    onSave: (CustomerEntity) -> Unit,
    onDelete: (CustomerEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val sym = profile.currencySymbol
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<CustomerEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var historyTarget by remember { mutableStateOf<CustomerSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<CustomerEntity?>(null) }

    val filtered = remember(customers, search) {
        customers.filter { search.isBlank() || it.customer.name.contains(search, true) || it.customer.phone.contains(search, true) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Default.Add, "Add Customer") }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            BlissTopBar("Customers", "${customers.size} profiles • searchable history", onBack = onBack)
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, "Search") },
                placeholder = { Text("Search name or phone number...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(Icons.Default.Groups, "No customers yet", "Track regular guests, total orders, lifetime spending, and last visit.", "Add Customer", { editing = null; showEditor = true })
                    }
                } else {
                    items(filtered, key = { it.customer.id }) { s ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { historyTarget = s },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.customer.name, style = MaterialTheme.typography.titleMedium)
                                    Text(s.customer.phone.ifBlank { "No phone" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${s.totalOrders} orders • Last: ${s.lastVisit?.let { FormatUtils.formatDate(it) } ?: "—"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(FormatUtils.formatCurrency(s.totalSpending, sym), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    Row {
                                        IconButton(onClick = { editing = s.customer; showEditor = true }) { Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                        IconButton(onClick = { deleteTarget = s.customer }) { Icon(Icons.Default.DeleteOutline, "Delete", tint = RoseExpense, modifier = Modifier.size(18.dp)) }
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
        var name by remember { mutableStateOf(editing?.name.orEmpty()) }
        var phone by remember { mutableStateOf(editing?.phone.orEmpty()) }
        var notes by remember { mutableStateOf(editing?.notes.orEmpty()) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editing == null) "Add Customer" else "Edit Customer", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Customer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone Number") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes / Preferences") }, modifier = Modifier.fillMaxWidth())
                    err?.let { Text(it, color = RoseExpense, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) err = "Enter customer name."
                    else { onSave(CustomerEntity(editing?.id ?: 0L, name.trim(), phone.trim(), notes.trim(), editing?.createdAt ?: System.currentTimeMillis())); showEditor = false }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } }
        )
    }

    historyTarget?.let { s ->
        val matched = allOrders.filter { (it.customerPhone.isNotBlank() && it.customerPhone == s.customer.phone) || it.customerName.equals(s.customer.name, true) }
        AlertDialog(
            onDismissRequest = { historyTarget = null },
            title = { Text("${s.customer.name} History", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${s.totalOrders} orders • Total Spent: ${FormatUtils.formatCurrency(s.totalSpending, sym)}", color = MaterialTheme.colorScheme.primary)
                    HorizontalDivider()
                    if (matched.isEmpty()) Text("No linked order records yet.", style = MaterialTheme.typography.bodySmall)
                    else matched.take(10).forEach { o ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${o.orderNumber} • ${FormatUtils.formatDate(o.timestamp)}", style = MaterialTheme.typography.bodySmall)
                            Text(FormatUtils.formatCurrency(o.orderAmount, sym), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { historyTarget = null }) { Text("Close") } }
        )
    }

    deleteTarget?.let { t ->
        ConfirmDeleteDialog("Delete Customer?", "Remove ${t.name} from your directory?", { onDelete(t); deleteTarget = null }, { deleteTarget = null })
    }
}
