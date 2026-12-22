package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.CafeProfileEntity
import com.example.data.db.PaymentTransactionEntity
import com.example.ui.components.CafeLogoBadge
import com.example.ui.components.PaymentAppBreakdownCard
import com.example.ui.components.PinkAreaChart
import com.example.ui.components.PinkBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatCard
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColor
import com.example.ui.theme.BlushContainer
import com.example.ui.theme.HoneyPending
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LavenderInfo
import com.example.ui.theme.PlumInkText
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SageProfit
import com.example.ui.viewmodel.DashboardMetrics
import com.example.ui.viewmodel.LivePaymentStats
import com.example.util.FormatUtils

@Composable
fun HomeDashboardScreen(
    profile: CafeProfileEntity,
    metrics: DashboardMetrics,
    paymentStats: LivePaymentStats,
    recentTransactions: List<PaymentTransactionEntity>,
    unreadAlerts: Int,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenIncome: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenLivePayments: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenInventory: () -> Unit
) {
    val sym = profile.currencySymbol
    var chartTab by remember { mutableIntStateOf(0) } // 0=Weekly, 1=Monthly

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CafeLogoBadge(logoUri = profile.logoUri, size = 50.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.cafeName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = PlumInkText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Welcome back • ${FormatUtils.formatDate(System.currentTimeMillis())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadAlerts > 0) {
                                Badge { Text(unreadAlerts.coerceAtMost(9).toString()) }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Notifications, "Notifications", tint = PlumInkText)
                    }
                }
                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier.testTag("home_profile_button")
                ) {
                    CafeLogoBadge(logoUri = profile.logoUri, size = 32.dp)
                }
            }
        }

        // Soft Parisian Pink Hero Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (!profile.coverUri.isNullOrBlank()) {
                        AsyncImage(
                            model = Uri.parse(profile.coverUri),
                            contentDescription = "Cafe cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_bliss_hero),
                            contentDescription = "Cafe Bliss interior",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xF5FDF0F2),
                                        Color(0xD8FDF0F2),
                                        Color(0x38FDF0F2)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "TODAY'S ESTIMATED PROFIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = FormatUtils.formatCurrency(metrics.todayEstimatedProfit, sym),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = PlumInkText
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill("Income ${FormatUtils.formatCurrency(metrics.todayIncome, sym)}", SageProfit)
                            StatusPill("Exp ${FormatUtils.formatCurrency(metrics.todayExpenses, sym)}", RoseExpense)
                        }
                    }
                }
            }
        }

        // Low stock notice
        if (metrics.lowStockCount > 0) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenInventory),
                    shape = RoundedCornerShape(16.dp),
                    color = HoneyPending.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, HoneyPending.copy(alpha = 0.4f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WarningAmber, "Low Stock", tint = HoneyPending)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "${metrics.lowStockCount} ingredient(s) running low. Tap to restock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PlumInkText
                        )
                    }
                }
            }
        }

        // 8 Quick Access Shortcuts (clean 4x2 grid)
        item { SectionHeader(title = "Quick Access") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShortcutTile("Income", Icons.Default.AttachMoney, SageProfit, Modifier.weight(1f), "sc_income", onOpenIncome)
                    ShortcutTile("Expense", Icons.Default.TrendingDown, RoseExpense, Modifier.weight(1f), "sc_expense", onOpenExpenses)
                    ShortcutTile("Orders", Icons.Default.ReceiptLong, MaterialTheme.colorScheme.primary, Modifier.weight(1f), "sc_orders", onOpenOrders)
                    ShortcutTile("Customer", Icons.Default.PersonAdd, LavenderInfo, Modifier.weight(1f), "sc_customer", onOpenCustomers)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShortcutTile("Calculator", Icons.Default.Calculate, MaterialTheme.colorScheme.primary, Modifier.weight(1f), "sc_calc", onOpenCalculator)
                    ShortcutTile("Payments", Icons.Default.Payments, SageProfit, Modifier.weight(1f), "sc_payments", onOpenLivePayments)
                    ShortcutTile("QR Code", Icons.Default.QrCode2, MaterialTheme.colorScheme.secondary, Modifier.weight(1f), "sc_qr", onOpenQr)
                    ShortcutTile("Reports", Icons.Default.Analytics, LavenderInfo, Modifier.weight(1f), "sc_reports", onOpenReports)
                }
            }
        }

        // 6 Main Dashboard Statistic Cards
        item { SectionHeader(title = "Today's Overview") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Today's Income", FormatUtils.formatCurrency(metrics.todayIncome, sym), Icons.Default.AttachMoney, SageProfit, Modifier.weight(1f), onOpenIncome)
                    StatCard("Today's Orders", metrics.todayOrders.toString(), Icons.Default.ReceiptLong, MaterialTheme.colorScheme.primary, Modifier.weight(1f), onOpenOrders)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Today's Customers", metrics.todayCustomers.toString(), Icons.Default.Groups, LavenderInfo, Modifier.weight(1f), onOpenCustomers)
                    StatCard("Today's Expenses", FormatUtils.formatCurrency(metrics.todayExpenses, sym), Icons.Default.TrendingDown, RoseExpense, Modifier.weight(1f), onOpenExpenses)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Estimated Profit", FormatUtils.formatCurrency(metrics.todayEstimatedProfit, sym), Icons.Default.Savings, if (metrics.todayEstimatedProfit >= 0) SageProfit else RoseExpense, Modifier.weight(1f), onOpenReports)
                    StatCard("Online Payments", FormatUtils.formatCurrency(metrics.todayOnlinePayments, sym), Icons.Default.AccountBalanceWallet, MaterialTheme.colorScheme.secondary, Modifier.weight(1f), onOpenLivePayments)
                }
            }
        }

        // Revenue Graphs (Weekly & Monthly)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Business Performance", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = chartTab == 0, onClick = { chartTab = 0 }, label = { Text("Weekly Revenue") })
                        FilterChip(selected = chartTab == 1, onClick = { chartTab = 1 }, label = { Text("Monthly Revenue") })
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (chartTab == 0) PinkBarChart(metrics.weeklyChart, sym)
                    else PinkAreaChart(metrics.monthlyChart)
                }
            }
        }

        // Payment Statistics
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader("Payment Statistics", "Live View", onOpenLivePayments)
                    Spacer(modifier = Modifier.height(8.dp))
                    PaymentAppBreakdownCard(paymentStats.appBreakdown, sym)
                }
            }
        }

        // Recent Transactions
        item { SectionHeader("Recent Transactions", "See All", onOpenLivePayments) }
        if (recentTransactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenLivePayments),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        "No transactions yet. Connect your payment gateway webhook or log manual entries in Payments.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(recentTransactions.take(5), key = { it.id }) { tx ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.customerName.ifBlank { tx.transactionId }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${tx.paymentMethod} • ${FormatUtils.formatDateTime(tx.timestamp)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                FormatUtils.formatCurrency(tx.amount, sym),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                color = PlumInkText
                            )
                            StatusPill(tx.status, statusColor(tx.status))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(22.dp)) }
    }
}

@Composable
private fun ShortcutTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(82.dp)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(BlushContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, label, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = PlumInkText,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
