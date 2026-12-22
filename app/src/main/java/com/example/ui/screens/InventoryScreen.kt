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
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.db.InventoryItemEntity
import com.example.data.db.InventoryLogEntity
import com.example.data.model.InventoryCategory
import com.example.ui.components.BlissTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.HoneyPending
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SageProfit
import com.example.util.FormatUtils

@Composable
fun InventoryScreen(
    items: List<InventoryItemEntity>,
    logs: List<InventoryLogEntity>,
    onSave: (InventoryItemEntity) -> Unit,
    onDelete: (InventoryItemEntity) -> Unit,
    onAdjustStock: (InventoryItemEntity, Double, String) -> Unit,
    onAddStarterTemplate: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var editing by remember { mutableStateOf<InventoryItemEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var adjustTarget by remember { mutableStateOf<Pair<InventoryItemEntity, Boolean>?>(null) }
    var deleteTarget by remember { mutableStateOf<InventoryItemEntity?>(null) }

    val lowCount = items.count { it.quantity <= it.minThreshold }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Default.Add, "Add Stock") }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            BlissTopBar("Inventory", "${items.size} ingredients • $lowCount low stock", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (items.isEmpty()) {
                    item {
                        EmptyStateCard(
                            Icons.Default.Inventory2,
                            "Track bakery & cafe stock",
                            "Monitor Coffee Beans, Milk, Sugar, Flour, Chocolate, Cream, Butter, Cheese & Packaging.",
                            "Add Ingredient",
                            { editing = null; showEditor = true },
                            "Insert Bakery Pantry Template",
                            onAddStarterTemplate
                        )
                    }
                } else {
                    items(items, key = { it.id }) { inv ->
                        val isLow = inv.quantity <= inv.minThreshold
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (isLow) HoneyPending else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inv.name, style = MaterialTheme.typography.titleMedium)
                                        Text("${inv.category} • Min ${FormatUtils.formatNumber(inv.minThreshold)} ${inv.unit}" + if (inv.barcode.isNotBlank()) " • #${inv.barcode}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${FormatUtils.formatNumber(inv.quantity)} ${inv.unit}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold), color = if (isLow) HoneyPending else SageProfit)
                                        if (isLow) StatusPill("Low Stock", HoneyPending)
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(onClick = { adjustTarget = inv to false }) { Icon(Icons.Default.Remove, null, modifier = Modifier.size(16.dp)); Text(" Use") }
                                    OutlinedButton(onClick = { adjustTarget = inv to true }) { Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp)); Text(" Add") }
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(onClick = { editing = inv; showEditor = true }) { Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = { deleteTarget = inv }) { Icon(Icons.Default.DeleteOutline, "Delete", tint = RoseExpense, modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }
                }
                if (logs.isNotEmpty()) {
                    item { Text("Stock History", style = MaterialTheme.typography.titleLarge) }
                    items(logs.take(12), key = { it.id }) { l ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${l.itemName} • ${l.reason}", style = MaterialTheme.typography.bodySmall)
                                Text(FormatUtils.formatDateTime(l.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            val sign = if (l.delta >= 0) "+" else ""
                            Text("$sign${FormatUtils.formatNumber(l.delta)}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (l.delta >= 0) SageProfit else RoseExpense)
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showEditor) {
        var name by remember { mutableStateOf(editing?.name.orEmpty()) }
        var category by remember { mutableStateOf(editing?.category ?: InventoryCategory.COFFEE_BEANS.label) }
        var unit by remember { mutableStateOf(editing?.unit ?: "kg") }
        var qty by remember { mutableStateOf(editing?.quantity?.let { FormatUtils.formatNumber(it) } ?: "0") }
        var min by remember { mutableStateOf(editing?.minThreshold?.let { FormatUtils.formatNumber(it) } ?: "2") }
        var barcode by remember { mutableStateOf(editing?.barcode.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editing == null) "Add Ingredient" else "Edit Ingredient", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Item Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(InventoryCategory.entries) { c -> FilterChip(selected = category == c.label, onClick = { category = c.label }, label = { Text(c.label) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(0.8f))
                        OutlinedTextField(qty, { qty = it }, label = { Text("Qty") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(min, { min = it }, label = { Text("Min") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(barcode, { barcode = it }, label = { Text("Barcode ID (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSave(InventoryItemEntity(editing?.id ?: 0L, name.trim(), category, unit.ifBlank { "pcs" }.trim(), (qty.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0), (min.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0), barcode.trim()))
                        showEditor = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } }
        )
    }

    adjustTarget?.let { (inv, isAdd) ->
        var amount by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf(if (isAdd) "Restock" else "Kitchen usage") }
        AlertDialog(
            onDismissRequest = { adjustTarget = null },
            title = { Text("${if (isAdd) "Add" else "Use"} ${inv.name}", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(amount, { amount = it }, label = { Text("Quantity (${inv.unit})") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val q = amount.toDoubleOrNull() ?: 0.0
                    if (q > 0) { onAdjustStock(inv, if (isAdd) q else -q, reason.trim()); adjustTarget = null }
                }) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { adjustTarget = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { t ->
        ConfirmDeleteDialog("Delete Ingredient?", "Remove ${t.name}?", { onDelete(t); deleteTarget = null }, { deleteTarget = null })
    }
}
