package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.CafeProfileEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.InventoryItemEntity
import com.example.data.model.ReportRange
import com.example.ui.components.BlissTopBar
import com.example.ui.components.PinkBarChart
import com.example.ui.components.RoseNoticeBanner
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SageProfit
import com.example.ui.viewmodel.ChartPoint
import com.example.ui.viewmodel.ReportBundle
import com.example.util.FormatUtils
import com.example.util.ReportExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReportsScreen(
    profile: CafeProfileEntity,
    bundle: ReportBundle,
    customers: List<CustomerEntity>,
    inventory: List<InventoryItemEntity>,
    onSelectRange: (ReportRange) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sym = profile.currencySymbol
    val reportTypes = listOf("Business Summary", "Income", "Expense", "Profit", "Orders", "Customers", "Payments", "Settlements", "Inventory")
    var selectedType by remember { mutableStateOf("Business Summary") }

    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val file = ReportExportManager.createBusinessPdfReport(
                            context, profile, selectedType, bundle.range.label,
                            bundle.totalIncome, bundle.totalExpenses, bundle.estimatedProfit,
                            bundle.income, bundle.expenses, bundle.orders, bundle.transactions,
                            bundle.settlements, customers, inventory
                        )
                        context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                    }.isSuccess
                }
                onShowMessage(if (ok) "Cafe Bliss PDF saved" else "Failed to save PDF")
            }
        }
    }

    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val csv = ReportExportManager.buildBusinessCsv(profile, bundle.income, bundle.expenses, bundle.orders, bundle.transactions, bundle.settlements)
                        context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
                    }.isSuccess
                }
                onShowMessage(if (ok) "Excel CSV saved" else "Failed to save CSV")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        BlissTopBar("Reports & Analytics", "Branded PDF & Excel-ready exports")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReportRange.entries.filter { it != ReportRange.CUSTOM }) { r ->
                        FilterChip(selected = bundle.range == r, onClick = { onSelectRange(r) }, label = { Text(r.label) })
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(reportTypes) { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${bundle.range.label} • $selectedType", style = MaterialTheme.typography.titleLarge)
                        PinkBarChart(
                            listOf(
                                ChartPoint("Income", bundle.totalIncome),
                                ChartPoint("Expenses", bundle.totalExpenses),
                                ChartPoint("Profit", bundle.estimatedProfit.coerceAtLeast(0.0))
                            ),
                            sym
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BlissReportRow("Total Income", FormatUtils.formatCurrency(bundle.totalIncome, sym), SageProfit)
                        BlissReportRow("Total Expenses", FormatUtils.formatCurrency(bundle.totalExpenses, sym), RoseExpense)
                        BlissReportRow("Estimated Profit", FormatUtils.formatCurrency(bundle.estimatedProfit, sym), if (bundle.estimatedProfit >= 0) SageProfit else RoseExpense)
                        Text(
                            "Orders: ${bundle.orders.size}  •  Customers: ${customers.size}  •  Txns: ${bundle.transactions.size}  •  Settlements: ${bundle.settlements.size}  •  Stock: ${inventory.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                RoseNoticeBanner("Estimated Profit = Total Income − Total Expenses. Always verify tax filings & audited profits with your accountant.")
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Export & Share", style = MaterialTheme.typography.titleLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { savePdf.launch("CafeBliss_${selectedType.replace(" ", "_")}.pdf") }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(6.dp)); Text("Save PDF")
                            }
                            OutlinedButton(onClick = { saveCsv.launch("CafeBliss_${bundle.range.label}.csv") }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.TableChart, null, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(6.dp)); Text("Save CSV")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val f = withContext(Dispatchers.IO) {
                                        ReportExportManager.createBusinessPdfReport(
                                            context, profile, selectedType, bundle.range.label,
                                            bundle.totalIncome, bundle.totalExpenses, bundle.estimatedProfit,
                                            bundle.income, bundle.expenses, bundle.orders, bundle.transactions,
                                            bundle.settlements, customers, inventory
                                        )
                                    }
                                    ReportExportManager.shareFile(context, f, "application/pdf", "Share Cafe Bliss Report")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(6.dp)); Text("Share Branded PDF Report") }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(22.dp)) }
        }
    }
}

@Composable
private fun BlissReportRow(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold), color = color)
    }
}
