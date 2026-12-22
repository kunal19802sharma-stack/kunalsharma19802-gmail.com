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
import androidx.compose.material.icons.filled.TrendingDown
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
import com.example.data.db.ExpenseEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentMethod
import com.example.ui.components.BlissTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoseNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SageProfit
import com.example.ui.viewmodel.DashboardMetrics
import com.example.util.FormatUtils

@Composable
fun ExpensesScreen(
    profile: CafeProfileEntity,
    metrics: DashboardMetrics,
    expenses: List<ExpenseEntity>,
    prefillAmount: Double? = null,
    onPrefillConsumed: () -> Unit = {},
    onSave: (ExpenseEntity) -> Unit,
    onDelete: (ExpenseEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val sym = profile.currencySymbol
    var categoryFilter by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showEditor by remember { mutableStateOf(prefillAmount != null) }
    var deleteTarget by remember { mutableStateOf<ExpenseEntity?>(null) }

    val filtered = remember(expenses, categoryFilter) {
        expenses.filter { categoryFilter == "All" || it.category == categoryFilter }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Default.Add, "Add Expense") }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            BlissTopBar("Expenses", "Daily, weekly, monthly & yearly costs", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Estimated Profit (All-Time)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                FormatUtils.formatCurrency(metrics.totalEstimatedProfit, sym),
                                style = MaterialTheme.typography.displayMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                color = if (metrics.totalEstimatedProfit >= 0) SageProfit else RoseExpense
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                ExpPeriod("Daily", FormatUtils.formatCurrency(metrics.todayExpenses, sym))
                                ExpPeriod("Weekly", FormatUtils.formatCurrency(metrics.weeklyExpenses, sym))
                                ExpPeriod("Monthly", FormatUtils.formatCurrency(metrics.monthlyExpenses, sym))
                                ExpPeriod("Yearly", FormatUtils.formatCurrency(metrics.yearlyExpenses, sym))
                            }
                        }
                    }
                }
                item {
                    RoseNoticeBanner("Estimated Profit = Total Income − Total Expenses. Distinct from audited accounting profit.")
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("All") + ExpenseCategory.entries.map { it.label }) { c ->
                            FilterChip(selected = categoryFilter == c, onClick = { categoryFilter = c }, label = { Text(c) })
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.TrendingDown,
                            title = "No expenses logged",
                            subtitle = "Track Milk, Coffee Beans, Cakes, Rent, Salaries, Electricity, Packaging & more.",
                            actionLabel = "Add Expense",
                            onAction = { editing = null; showEditor = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { e ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(e.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${FormatUtils.formatDateTime(e.timestamp)} • ${e.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    StatusPill(e.category, RoseExpense)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("-${FormatUtils.formatCurrency(e.amount, sym)}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold), color = RoseExpense)
                                    Row {
                                        IconButton(onClick = { editing = e; showEditor = true }) { Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                        IconButton(onClick = { deleteTarget = e }) { Icon(Icons.Default.DeleteOutline, "Delete", tint = RoseExpense, modifier = Modifier.size(18.dp)) }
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
        ExpenseEditorDialog(
            existing = editing,
            prefillAmount = if (editing == null) prefillAmount else null,
            currencySymbol = sym,
            onDismiss = { showEditor = false; onPrefillConsumed() },
            onSave = { onSave(it); showEditor = false; onPrefillConsumed() }
        )
    }
    deleteTarget?.let { t ->
        ConfirmDeleteDialog("Delete Expense?", "Delete '${t.title}' (${FormatUtils.formatCurrency(t.amount, sym)})?", { onDelete(t); deleteTarget = null }, { deleteTarget = null })
    }
}

@Composable
private fun ExpPeriod(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ExpenseEditorDialog(
    existing: ExpenseEntity?,
    prefillAmount: Double?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var amount by remember { mutableStateOf(existing?.amount?.let { FormatUtils.formatNumber(it) } ?: prefillAmount?.let { FormatUtils.formatNumber(it) }.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: ExpenseCategory.RAW_MATERIALS.label) }
    var method by remember { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.CASH.label) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Expense" else "Edit Expense", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Expense Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount ($currencySymbol)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ExpenseCategory.entries) { c -> FilterChip(selected = category == c.label, onClick = { category = c.label }, label = { Text(c.label) }) }
                }
                Text("Payment Method", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentMethod.entries) { m -> FilterChip(selected = method == m.label, onClick = { method = m.label }, label = { Text(m.label) }) }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Description / Notes") }, modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = RoseExpense, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull()
                if (title.isBlank() || amt == null || amt <= 0.0) err = "Enter a valid expense name and amount."
                else onSave(ExpenseEntity(existing?.id ?: 0L, title.trim(), amt, category, method, "", notes.trim(), existing?.timestamp ?: System.currentTimeMillis()))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
