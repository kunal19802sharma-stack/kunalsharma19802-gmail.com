package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.CafeProfileScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.IncomeScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LivePaymentsScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.QrCodeScreen
import com.example.ui.screens.RecordsHubScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreenOverlay
import com.example.ui.theme.BlushContainer
import com.example.ui.theme.CafeBlissTheme
import com.example.ui.viewmodel.CafeViewModel

object Routes {
    const val HOME = "home"
    const val RECORDS = "records"
    const val REPORTS = "reports"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"

    const val INCOME = "income"
    const val EXPENSES = "expenses"
    const val ORDERS = "orders"
    const val CUSTOMERS = "customers"
    const val CALCULATOR = "calculator"
    const val LIVE_PAYMENTS = "live_payments"
    const val QR_CODE = "qr_code"
    const val MENU = "menu"
    const val INVENTORY = "inventory"
    const val NOTIFICATIONS = "notifications"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val PrimaryTabs = listOf(
    NavTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavTab(Routes.RECORDS, "Records", Icons.Filled.FolderOpen, Icons.Outlined.FolderOpen),
    NavTab(Routes.REPORTS, "Reports", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    NavTab(Routes.PROFILE, "Profile", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    NavTab(Routes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: CafeViewModel = viewModel()
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            val profile by vm.profile.collectAsStateWithLifecycle()

            var showSplash by remember { mutableStateOf(true) }
            var unlocked by remember { mutableStateOf(false) }

            CafeBlissTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!showSplash && prefs.pinEnabled && !unlocked) {
                            PinLockScreen(profile.cafeName, { vm.verifyPin(it) }) { unlocked = true }
                        } else {
                            CafeBlissShell(vm)
                        }

                        AnimatedVisibility(visible = showSplash, exit = fadeOut()) {
                            SplashScreenOverlay { showSplash = false }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CafeBlissShell(vm: CafeViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME

    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val income by vm.income.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val rawCustomers by vm.rawCustomers.collectAsStateWithLifecycle()
    val customerSummaries by vm.customerSummaries.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val settlements by vm.settlements.collectAsStateWithLifecycle()
    val menuItems by vm.menuItems.collectAsStateWithLifecycle()
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    val inventoryLogs by vm.inventoryLogs.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val metrics by vm.dashboard.collectAsStateWithLifecycle()
    val paymentStats by vm.livePaymentStats.collectAsStateWithLifecycle()
    val reportBundle by vm.reportBundle.collectAsStateWithLifecycle()
    val calcExpr by vm.calcExpression.collectAsStateWithLifecycle()
    val calcDisp by vm.calcDisplay.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()

    var prefillIncomeAmt by remember { mutableStateOf<Double?>(null) }
    var prefillExpenseAmt by remember { mutableStateOf<Double?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.toast.collect { snackbarHostState.showSnackbar(it) } }

    val showPrimaryBar = currentRoute in PrimaryTabs.map { it.route }

    fun openTab(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showPrimaryBar && !useRail) {
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 2.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { openTab(tab.route) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, tab.label) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = BlushContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (showPrimaryBar && useRail) {
                    NavigationRail(
                        containerColor = Color.White,
                        modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { openTab(tab.route) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    composable(Routes.HOME) {
                        HomeDashboardScreen(
                            profile = profile,
                            metrics = metrics,
                            paymentStats = paymentStats,
                            recentTransactions = transactions,
                            unreadAlerts = notifications.count { !it.isRead },
                            onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                            onOpenProfile = { openTab(Routes.PROFILE) },
                            onOpenIncome = { navController.navigate(Routes.INCOME) },
                            onOpenExpenses = { navController.navigate(Routes.EXPENSES) },
                            onOpenOrders = { navController.navigate(Routes.ORDERS) },
                            onOpenCustomers = { navController.navigate(Routes.CUSTOMERS) },
                            onOpenCalculator = { navController.navigate(Routes.CALCULATOR) },
                            onOpenLivePayments = { navController.navigate(Routes.LIVE_PAYMENTS) },
                            onOpenQr = { navController.navigate(Routes.QR_CODE) },
                            onOpenReports = { openTab(Routes.REPORTS) },
                            onOpenInventory = { navController.navigate(Routes.INVENTORY) }
                        )
                    }
                    composable(Routes.RECORDS) {
                        RecordsHubScreen(
                            incomeCount = income.size,
                            expenseCount = expenses.size,
                            orderCount = orders.size,
                            customerCount = rawCustomers.size,
                            txCount = transactions.size,
                            menuCount = menuItems.size,
                            lowStockCount = metrics.lowStockCount,
                            onOpenIncome = { navController.navigate(Routes.INCOME) },
                            onOpenExpenses = { navController.navigate(Routes.EXPENSES) },
                            onOpenOrders = { navController.navigate(Routes.ORDERS) },
                            onOpenCustomers = { navController.navigate(Routes.CUSTOMERS) },
                            onOpenLivePayments = { navController.navigate(Routes.LIVE_PAYMENTS) },
                            onOpenQr = { navController.navigate(Routes.QR_CODE) },
                            onOpenMenu = { navController.navigate(Routes.MENU) },
                            onOpenInventory = { navController.navigate(Routes.INVENTORY) },
                            onOpenCalculator = { navController.navigate(Routes.CALCULATOR) }
                        )
                    }
                    composable(Routes.REPORTS) {
                        ReportsScreen(profile, reportBundle, rawCustomers, inventory, vm::setReportRange, vm::showMessage)
                    }
                    composable(Routes.PROFILE) {
                        CafeProfileScreen(profile, vm::saveProfile, vm::saveProfileImage)
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            profile = profile,
                            prefs = prefs,
                            onChangeCurrency = { cur -> vm.saveProfile(profile.copy(currencyCode = cur.code, currencySymbol = cur.symbol)) },
                            onOpenProfile = { openTab(Routes.PROFILE) },
                            onOpenQr = { navController.navigate(Routes.QR_CODE) },
                            onOpenGateway = { navController.navigate(Routes.LIVE_PAYMENTS) },
                            onSetPin = vm::savePin,
                            onDisablePin = vm::disablePin,
                            onToggleNotifyPayments = vm::setNotifyPayments,
                            onToggleNotifyLowStock = vm::setNotifyLowStock,
                            onToggleNotifySummary = vm::setNotifyDailySummary,
                            onToggleNotifyBackup = vm::setNotifyBackup,
                            onBuildBackupJson = { vm.buildBackupJson() },
                            onRestoreJson = vm::restoreJson,
                            onShowMessage = vm::showMessage
                        )
                    }
                    composable(Routes.INCOME) {
                        IncomeScreen(
                            profile = profile,
                            metrics = metrics,
                            items = income,
                            prefillAmount = prefillIncomeAmt,
                            onPrefillConsumed = { prefillIncomeAmt = null },
                            onSave = vm::saveIncome,
                            onDelete = vm::deleteIncome,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.EXPENSES) {
                        ExpensesScreen(
                            profile = profile,
                            metrics = metrics,
                            expenses = expenses,
                            prefillAmount = prefillExpenseAmt,
                            onPrefillConsumed = { prefillExpenseAmt = null },
                            onSave = vm::saveExpense,
                            onDelete = vm::deleteExpense,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.ORDERS) {
                        OrdersScreen(profile, orders, vm::saveOrder, vm::deleteOrder) { navController.popBackStack() }
                    }
                    composable(Routes.CUSTOMERS) {
                        CustomersScreen(profile, customerSummaries, orders, vm::saveCustomer, vm::deleteCustomer) { navController.popBackStack() }
                    }
                    composable(Routes.CALCULATOR) {
                        CalculatorScreen(
                            currencySymbol = profile.currencySymbol,
                            expression = calcExpr,
                            display = calcDisp,
                            metrics = metrics,
                            onKey = vm::onCalcKey,
                            onSaveAsIncome = { amt ->
                                prefillIncomeAmt = amt
                                navController.navigate(Routes.INCOME)
                            },
                            onSaveAsExpense = { amt ->
                                prefillExpenseAmt = amt
                                navController.navigate(Routes.EXPENSES)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.LIVE_PAYMENTS) {
                        LivePaymentsScreen(
                            profile = profile,
                            prefs = prefs,
                            stats = paymentStats,
                            transactions = transactions,
                            settlements = settlements,
                            syncing = syncing,
                            onSyncGateway = vm::syncGatewayPayments,
                            onSaveGatewayConfig = vm::saveGatewayConfig,
                            onSaveTransaction = vm::saveTransaction,
                            onDeleteTransaction = vm::deleteTransaction,
                            onSaveSettlement = vm::saveSettlement,
                            onDeleteSettlement = vm::deleteSettlement,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.QR_CODE) {
                        QrCodeScreen(profile, vm::showMessage) { navController.popBackStack() }
                    }
                    composable(Routes.MENU) {
                        MenuScreen(profile, menuItems, vm::saveMenuItem, vm::deleteMenuItem, vm::addStarterMenu) { navController.popBackStack() }
                    }
                    composable(Routes.INVENTORY) {
                        InventoryScreen(inventory, inventoryLogs, vm::saveInventoryItem, vm::deleteInventoryItem, vm::adjustInventory, vm::addStarterInventory) { navController.popBackStack() }
                    }
                    composable(Routes.NOTIFICATIONS) {
                        NotificationsScreen(notifications, vm::markAllNotificationsRead, vm::clearNotifications) { navController.popBackStack() }
                    }
                }
            }
        }
    }
}
