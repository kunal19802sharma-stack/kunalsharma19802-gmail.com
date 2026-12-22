package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.BlissTopBar
import com.example.ui.theme.BlushContainer
import com.example.ui.theme.HoneyPending
import com.example.ui.theme.LavenderInfo
import com.example.ui.theme.PlumInkText
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SageProfit

private data class RecordTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun RecordsHubScreen(
    incomeCount: Int,
    expenseCount: Int,
    orderCount: Int,
    customerCount: Int,
    txCount: Int,
    menuCount: Int,
    lowStockCount: Int,
    onOpenIncome: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenLivePayments: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenCalculator: () -> Unit
) {
    val rose = MaterialTheme.colorScheme.primary
    val tiles = listOf(
        RecordTile("Income", "$incomeCount entries", Icons.Default.AttachMoney, SageProfit, "rec_income", onOpenIncome),
        RecordTile("Expenses", "$expenseCount entries", Icons.Default.TrendingDown, RoseExpense, "rec_expenses", onOpenExpenses),
        RecordTile("Order Records", "$orderCount orders", Icons.Default.ReceiptLong, rose, "rec_orders", onOpenOrders),
        RecordTile("Customers", "$customerCount profiles", Icons.Default.Groups, LavenderInfo, "rec_customers", onOpenCustomers),
        RecordTile("Live Payments", "$txCount transactions", Icons.Default.Payments, SageProfit, "rec_payments", onOpenLivePayments),
        RecordTile("UPI QR Code", "Dynamic & standee", Icons.Default.QrCode2, MaterialTheme.colorScheme.secondary, "rec_qr", onOpenQr),
        RecordTile("Menu Catalog", "$menuCount products", Icons.Default.Cake, rose, "rec_menu", onOpenMenu),
        RecordTile("Inventory", if (lowStockCount > 0) "$lowStockCount low stock" else "Ingredients & stock", Icons.Default.Inventory2, if (lowStockCount > 0) HoneyPending else SageProfit, "rec_inventory", onOpenInventory),
        RecordTile("Calculator", "Quick business math", Icons.Default.Calculate, LavenderInfo, "rec_calc", onOpenCalculator)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BlissTopBar(title = "Business Records", subtitle = "Manage every aspect of Cafe Bliss")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            tiles.chunked(2).forEach { pair ->
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { t ->
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(124.dp)
                                    .testTag(t.tag)
                                    .clickable(onClick = t.onClick),
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(BlushContainer.copy(alpha = 0.7f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(t.icon, t.title, tint = t.accent, modifier = Modifier.size(22.dp))
                                    }
                                    Column {
                                        Text(t.title, style = MaterialTheme.typography.titleMedium, color = PlumInkText)
                                        Text(t.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(22.dp)) }
        }
    }
}
