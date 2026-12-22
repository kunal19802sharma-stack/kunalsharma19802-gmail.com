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
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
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
import com.example.data.db.IncomeEntity
import com.example.data.model.IncomeCategory
import com.example.data.model.PaymentMethod
import com.example.ui.components.BlissTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SageProfit
import com.example.ui.viewmodel.DashboardMetrics
import com.example.util.FormatUtils

@Composable
fun IncomeScreen(
    profile: CafeProfileEntity,
    metrics: DashboardMetrics,
    items: List<IncomeEntity>,
    prefillAmount: Double? = null,
    onPrefillConsumed: () -> Unit = {},
    onSave: (IncomeEntity) -> Unit,
    onDelete: (IncomeEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val sym = profile.currencySymbol
    var search by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All") }
    var periodFilter by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<IncomeEntity?>(null) }
    var showEditor by remember { mutableStateOf(prefillAmount != null) }
    var deleteTarget by remember { mutableStateOf<IncomeEntity?>(null) }

    val filtered = remember(items, search, categoryFilter, periodFilter) {
        val now = System.currentTimeMillis()
        val cutoff = when (periodFilter) {
            "Today" -> FormatUtils.startOfToday(now)
            "Week" -> FormatUtils.startOfWeek(now)
            "Month" -> FormatUtils.startOfMonth(now)
            "Year" -> FormatUtils.startOfYear(now)
            else -> 0L
        }
        items.filter { inc ->
            inc.timestamp >= cutoff &&
                (categoryFilter == "All" || inc.category == categoryFilter) &&
                (search.isBlank() || inc.title.contains(search, true) || inc.transactionRef.contains(search, true))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Default.Add, "Add Income") }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            BlissTopBar("Income", "${items.size} recorded entries", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            MiniTotal("Daily", FormatUtils.formatCurrency(metrics.todayIncome, sym))
                            MiniTotal("Weekly", FormatUtils.formatCurrency(metrics.weeklyIncome, sym))
                            MiniTotal("Monthly", FormatUtils.formatCurrency(metrics.monthlyIncome, sym))
                            MiniTotal("Yearly", FormatUtils.formatCurrency(metrics.yearlyIncome, sym))
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Default.Search, "Search") },
                        placeholder = { Text("Search title or reference...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("All", "Today", "Week", "Month", "Year")) { p ->
                            FilterChip(selected = periodFilter == p, onClick = { periodFilter = p }, label = { Text(p) })
                        }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("All") + IncomeCategory.entries.map { it.label }) { c ->
                            FilterChip(selected = categoryFilter == c, onClick = { categoryFilter = c }, label = { Text(c) })
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.AttachMoney,
                            title = "No income entries yet",
                            subtitle = "Manually log Coffee Sales, Cake Sales, Bakery Sales, Food Sales, or Online Orders.",
                            actionLabel = "Add Income",
                            onAction = { editing = null; showEditor = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { inc ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inc.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${FormatUtils.formatDateTime(inc.timestamp)} • ${inc.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    StatusPill(inc.category, SageProfit)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "+${FormatUtils.formatCurrency(inc.amount, sym)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                        color = SageProfit
                                    )
                                    Row {
                                        IconButton(onClick = { editing = inc; showEditor = true }) {
                                            Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deleteTarget = inc }) {
                                            Icon(Icons.Default.DeleteOutline, "Delete", tint = RoseExpense, modifier = Modifier.size(18.dp))
                                        }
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
        IncomeEditorDialog(
            existing = editing,
            prefillAmount = if (editing == null) prefillAmount else null,
            currencySymbol = sym,
            onDismiss = { showEditor = false; onPrefillConsumed() },
            onSave = { onSave(it); showEditor = false; onPrefillConsumed() }
        )
    }
    deleteTarget?.let { t ->
        ConfirmDeleteDialog("Delete Income?", "Remove '${t.title}' (${FormatUtils.formatCurrency(t.amount, sym)})?", { onDelete(t); deleteTarget = null }, { deleteTarget = null })
    }
}

@Composable
private fun MiniTotal(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun IncomeEditorDialog(
    existing: IncomeEntity?,
    prefillAmount: Double?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (IncomeEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var amount by remember { mutableStateOf(existing?.amount?.let { FormatUtils.formatNumber(it) } ?: prefillAmount?.let { FormatUtils.formatNumber(it) }.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: IncomeCategory.COFFEE_SALES.label) }
    var method by remember { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.CASH.label) }
    var ref by remember { mutableStateOf(existing?.transactionRef.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Income" else "Edit Income", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Income Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount ($currencySymbol)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IncomeCategory.entries) { c -> FilterChip(selected = category == c.label, onClick = { category = c.label }, label = { Text(c.label) }) }
                }
                Text("Payment Method", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentMethod.entries) { m -> FilterChip(selected = method == m.label, onClick = { method = m.label }, label = { Text(m.label) }) }
                }
                OutlinedTextField(ref, { ref = it }, label = { Text("Transaction Ref (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = RoseExpense, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull()
                if (title.isBlank() || amt == null || amt <= 0.0) err = "Enter a valid title and positive amount."
                else onSave(IncomeEntity(existing?.id ?: 0L, title.trim(), amt, category, method, ref.trim(), desc.trim(), notes.trim(), existing?.timestamp ?: System.currentTimeMillis()))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
