package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BlissTopBar
import com.example.ui.theme.BlushContainer
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlumInkText
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SageProfit
import com.example.ui.theme.SoftRosePrimary
import com.example.ui.viewmodel.DashboardMetrics
import com.example.util.FormatUtils

@Composable
fun CalculatorScreen(
    currencySymbol: String,
    expression: String,
    display: String,
    metrics: DashboardMetrics,
    onKey: (String) -> Unit,
    onSaveAsIncome: (Double) -> Unit,
    onSaveAsExpense: (Double) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BlissTopBar(
            title = "Smart Calculator",
            subtitle = "Quick business math & manual record entry",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live business summary strip
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CalcSummaryChip("Today Income", FormatUtils.formatCurrency(metrics.todayIncome, currencySymbol), SageProfit)
                        CalcSummaryChip("Expenses", FormatUtils.formatCurrency(metrics.todayExpenses, currencySymbol), RoseExpense)
                        CalcSummaryChip("Est. Profit", FormatUtils.formatCurrency(metrics.todayEstimatedProfit, currencySymbol), SoftRosePrimary)
                    }
                }
            }

            // Calculator Screen & Keypad
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = expression.ifBlank { "e.g. 5000−1500 or 250×4" },
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = display,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 42.sp
                            ),
                            color = PlumInkText,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth().testTag("smart_calc_display"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        val rows = listOf(
                            listOf("C", "÷", "×", "⌫"),
                            listOf("7", "8", "9", "−"),
                            listOf("4", "5", "6", "+"),
                            listOf("1", "2", "3", "="),
                            listOf("00", "0", ".", "000")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { row ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    row.forEach { key ->
                                        val isOp = key in listOf("÷", "×", "−", "+")
                                        val isEq = key == "="
                                        val isClear = key == "C"
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(58.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .testTag("calc_btn_$key")
                                                .clickable { onKey(key) },
                                            shape = RoundedCornerShape(16.dp),
                                            color = when {
                                                isEq -> SoftRosePrimary
                                                isOp -> BlushContainer
                                                isClear -> RoseExpense.copy(alpha = 0.14f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (key == "⌫") {
                                                    Icon(Icons.AutoMirrored.Filled.Backspace, "Backspace", tint = PlumInkText)
                                                } else {
                                                    Text(
                                                        key,
                                                        style = MaterialTheme.typography.titleLarge.copy(
                                                            fontFamily = JetBrainsMono,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = when {
                                                            isEq -> Color.White
                                                            isClear -> RoseExpense
                                                            isOp -> SoftRosePrimary
                                                            else -> PlumInkText
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        val numericValue = display.replace(",", "").toDoubleOrNull() ?: 0.0
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { if (numericValue > 0) onSaveAsIncome(numericValue) },
                                enabled = numericValue > 0.0,
                                modifier = Modifier.weight(1f)
                            ) { Text("Log as Income") }
                            OutlinedButton(
                                onClick = { if (numericValue > 0) onSaveAsExpense(numericValue) },
                                enabled = numericValue > 0.0,
                                modifier = Modifier.weight(1f)
                            ) { Text("Log as Expense") }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun CalcSummaryChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color)
    }
}
