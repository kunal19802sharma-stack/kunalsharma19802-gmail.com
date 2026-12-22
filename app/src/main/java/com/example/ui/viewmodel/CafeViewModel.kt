package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppNotificationEntity
import com.example.data.db.CafeDatabase
import com.example.data.db.CafeProfileEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.ExpenseEntity
import com.example.data.db.IncomeEntity
import com.example.data.db.InventoryItemEntity
import com.example.data.db.InventoryLogEntity
import com.example.data.db.MenuItemEntity
import com.example.data.db.OrderRecordEntity
import com.example.data.db.PaymentTransactionEntity
import com.example.data.db.SettlementEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.RecordSource
import com.example.data.model.ReportRange
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.AppPrefsState
import com.example.data.repository.CafeRepository
import com.example.util.CalculatorEngine
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class ChartPoint(val label: String, val value: Double)

data class CustomerSummary(
    val customer: CustomerEntity,
    val totalOrders: Int,
    val totalSpending: Double,
    val lastVisit: Long?
)

data class DashboardMetrics(
    val todayIncome: Double = 0.0,
    val todayOrders: Int = 0,
    val todayCustomers: Int = 0,
    val todayExpenses: Double = 0.0,
    val todayEstimatedProfit: Double = 0.0,
    val todayOnlinePayments: Double = 0.0,
    val weeklyIncome: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val yearlyIncome: Double = 0.0,
    val weeklyExpenses: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val yearlyExpenses: Double = 0.0,
    val totalIncome: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val totalEstimatedProfit: Double = 0.0,
    val weeklyChart: List<ChartPoint> = emptyList(),
    val monthlyChart: List<ChartPoint> = emptyList(),
    val lowStockCount: Int = 0
)

data class LivePaymentStats(
    val successfulTodayCount: Int = 0,
    val onlineAmountReceived: Double = 0.0,
    val totalTransactions: Int = 0,
    val pendingCount: Int = 0,
    val failedCount: Int = 0,
    val refundedCount: Int = 0,
    val monthlyOnlineRevenue: Double = 0.0,
    val appBreakdown: Map<String, Double> = emptyMap(),
    val settledNetTotal: Double = 0.0,
    val gatewayFeesTotal: Double = 0.0,
    val refundsTotal: Double = 0.0
)

data class ReportBundle(
    val range: ReportRange = ReportRange.MONTHLY,
    val totalIncome: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val estimatedProfit: Double = 0.0,
    val income: List<IncomeEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val orders: List<OrderRecordEntity> = emptyList(),
    val transactions: List<PaymentTransactionEntity> = emptyList(),
    val settlements: List<SettlementEntity> = emptyList()
)

class CafeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = CafeDatabase.getInstance(application)
    private val repository = CafeRepository(db.cafeDao(), application)
    private val preferences = AppPreferences(application)

    val prefs: StateFlow<AppPrefsState> = preferences.state.stateIn(viewModelScope, SharingStarted.Eagerly, AppPrefsState())
    val profile: StateFlow<CafeProfileEntity> = repository.profileFlow.stateIn(viewModelScope, SharingStarted.Eagerly, CafeProfileEntity())
    val income: StateFlow<List<IncomeEntity>> = repository.incomeFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val expenses: StateFlow<List<ExpenseEntity>> = repository.expensesFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val orders: StateFlow<List<OrderRecordEntity>> = repository.ordersFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val rawCustomers: StateFlow<List<CustomerEntity>> = repository.customersFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val transactions: StateFlow<List<PaymentTransactionEntity>> = repository.transactionsFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val settlements: StateFlow<List<SettlementEntity>> = repository.settlementsFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val menuItems: StateFlow<List<MenuItemEntity>> = repository.menuItemsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val inventory: StateFlow<List<InventoryItemEntity>> = repository.inventoryFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val inventoryLogs: StateFlow<List<InventoryLogEntity>> = repository.inventoryLogsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notifications: StateFlow<List<AppNotificationEntity>> = repository.notificationsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customerSummaries: StateFlow<List<CustomerSummary>> = combine(rawCustomers, orders) { list, allOrders ->
        list.map { c ->
            val matched = allOrders.filter {
                (it.customerPhone.isNotBlank() && it.customerPhone == c.phone) ||
                    it.customerName.equals(c.name, ignoreCase = true)
            }
            CustomerSummary(
                customer = c,
                totalOrders = matched.size,
                totalSpending = matched.sumOf { it.orderAmount },
                lastVisit = matched.maxOfOrNull { it.timestamp }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboard: StateFlow<DashboardMetrics> = combine(
        income, expenses, orders, transactions, inventory
    ) { incList, expList, ordList, txList, invList ->
        val now = System.currentTimeMillis()
        val todayStart = FormatUtils.startOfToday(now)
        val weekStart = FormatUtils.startOfWeek(now)
        val monthStart = FormatUtils.startOfMonth(now)
        val yearStart = FormatUtils.startOfYear(now)

        val todayInc = incList.filter { it.timestamp >= todayStart }.sumOf { it.amount }
        val weekInc = incList.filter { it.timestamp >= weekStart }.sumOf { it.amount }
        val monthInc = incList.filter { it.timestamp >= monthStart }.sumOf { it.amount }
        val yearInc = incList.filter { it.timestamp >= yearStart }.sumOf { it.amount }
        val totalInc = incList.sumOf { it.amount }

        val todayExp = expList.filter { it.timestamp >= todayStart }.sumOf { it.amount }
        val weekExp = expList.filter { it.timestamp >= weekStart }.sumOf { it.amount }
        val monthExp = expList.filter { it.timestamp >= monthStart }.sumOf { it.amount }
        val yearExp = expList.filter { it.timestamp >= yearStart }.sumOf { it.amount }
        val totalExp = expList.sumOf { it.amount }

        val todayOrd = ordList.filter { it.timestamp >= todayStart }
        val todayUniqueCustomers = todayOrd
            .map { it.customerName.lowercase().trim() }
            .filter { it.isNotBlank() }
            .toSet().size

        val todayOnline = txList.filter {
            it.timestamp >= todayStart &&
                it.status == PaymentStatus.SUCCESS.label &&
                !it.paymentMethod.equals(PaymentMethod.CASH.label, ignoreCase = true)
        }.sumOf { it.amount }

        val weeklyChart = (6 downTo 0).map { daysAgo ->
            val dStart = Calendar.getInstance().apply {
                timeInMillis = todayStart
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }.timeInMillis
            val dEnd = dStart + 86_400_000L
            ChartPoint(
                FormatUtils.formatShortDay(dStart),
                incList.filter { it.timestamp in dStart until dEnd }.sumOf { it.amount }
            )
        }

        val monthlyChart = (5 downTo 0).map { monthsAgo ->
            val mCal = Calendar.getInstance().apply {
                timeInMillis = monthStart
                add(Calendar.MONTH, -monthsAgo)
            }
            val mStart = mCal.timeInMillis
            mCal.add(Calendar.MONTH, 1)
            val mEnd = mCal.timeInMillis
            ChartPoint(
                FormatUtils.formatShortMonth(mStart),
                incList.filter { it.timestamp in mStart until mEnd }.sumOf { it.amount }
            )
        }

        DashboardMetrics(
            todayIncome = CalculatorEngine.roundMoney(todayInc),
            todayOrders = todayOrd.size,
            todayCustomers = todayUniqueCustomers,
            todayExpenses = CalculatorEngine.roundMoney(todayExp),
            todayEstimatedProfit = CalculatorEngine.roundMoney(todayInc - todayExp),
            todayOnlinePayments = CalculatorEngine.roundMoney(todayOnline),
            weeklyIncome = CalculatorEngine.roundMoney(weekInc),
            monthlyIncome = CalculatorEngine.roundMoney(monthInc),
            yearlyIncome = CalculatorEngine.roundMoney(yearInc),
            weeklyExpenses = CalculatorEngine.roundMoney(weekExp),
            monthlyExpenses = CalculatorEngine.roundMoney(monthExp),
            yearlyExpenses = CalculatorEngine.roundMoney(yearExp),
            totalIncome = CalculatorEngine.roundMoney(totalInc),
            totalExpenses = CalculatorEngine.roundMoney(totalExp),
            totalEstimatedProfit = CalculatorEngine.roundMoney(totalInc - totalExp),
            weeklyChart = weeklyChart,
            monthlyChart = monthlyChart,
            lowStockCount = invList.count { it.quantity <= it.minThreshold }
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DashboardMetrics())

    val livePaymentStats: StateFlow<LivePaymentStats> = combine(transactions, settlements) { txs, stls ->
        val todayStart = FormatUtils.startOfToday()
        val monthStart = FormatUtils.startOfMonth()
        val successful = txs.filter { it.status == PaymentStatus.SUCCESS.label }
        val onlineSuccess = successful.filter { !it.paymentMethod.equals(PaymentMethod.CASH.label, ignoreCase = true) }

        val breakdown = onlineSuccess
            .groupBy { if (it.paymentApp.isNotBlank() && it.paymentApp != "Not Reported") it.paymentApp else "${it.paymentMethod} (App not reported)" }
            .mapValues { (_, list) -> CalculatorEngine.roundMoney(list.sumOf { it.amount }) }

        LivePaymentStats(
            successfulTodayCount = successful.count { it.timestamp >= todayStart },
            onlineAmountReceived = CalculatorEngine.roundMoney(onlineSuccess.sumOf { it.amount }),
            totalTransactions = txs.size,
            pendingCount = txs.count { it.status == PaymentStatus.PENDING.label },
            failedCount = txs.count { it.status == PaymentStatus.FAILED.label },
            refundedCount = txs.count { it.status == PaymentStatus.REFUNDED.label },
            monthlyOnlineRevenue = CalculatorEngine.roundMoney(onlineSuccess.filter { it.timestamp >= monthStart }.sumOf { it.amount }),
            appBreakdown = breakdown,
            settledNetTotal = CalculatorEngine.roundMoney(stls.filter { it.status == "Settled" }.sumOf { it.netAmount }),
            gatewayFeesTotal = CalculatorEngine.roundMoney(stls.sumOf { it.gatewayFees }),
            refundsTotal = CalculatorEngine.roundMoney(stls.sumOf { it.refundAmount })
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LivePaymentStats())

    private val _reportRange = MutableStateFlow(ReportRange.MONTHLY)
    val reportRange: StateFlow<ReportRange> = _reportRange.asStateFlow()
    private val _customStart = MutableStateFlow(FormatUtils.startOfMonth())
    private val _customEnd = MutableStateFlow(System.currentTimeMillis() + 86_400_000L)

    val reportBundle: StateFlow<ReportBundle> = combine(
        _reportRange, _customStart, _customEnd, income, expenses
    ) { range, cStart, cEnd, incList, expList ->
        val now = System.currentTimeMillis()
        val (from, to) = when (range) {
            ReportRange.DAILY -> FormatUtils.startOfToday(now) to now + 86_400_000L
            ReportRange.WEEKLY -> FormatUtils.startOfWeek(now) to now + 86_400_000L
            ReportRange.MONTHLY -> FormatUtils.startOfMonth(now) to now + 86_400_000L
            ReportRange.YEARLY -> FormatUtils.startOfYear(now) to now + 86_400_000L
            ReportRange.CUSTOM -> cStart to cEnd
            ReportRange.ALL -> 0L to Long.MAX_VALUE
        }
        val fInc = incList.filter { it.timestamp in from..to }
        val fExp = expList.filter { it.timestamp in from..to }
        val fOrd = orders.value.filter { it.timestamp in from..to }
        val fTx = transactions.value.filter { it.timestamp in from..to }
        val fSt = settlements.value.filter { it.settlementDate in from..to }
        val ti = fInc.sumOf { it.amount }
        val te = fExp.sumOf { it.amount }
        ReportBundle(range, ti, te, ti - te, fInc, fExp, fOrd, fTx, fSt)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportBundle())

    private val _calcExpression = MutableStateFlow("")
    val calcExpression: StateFlow<String> = _calcExpression.asStateFlow()
    private val _calcDisplay = MutableStateFlow("0")
    val calcDisplay: StateFlow<String> = _calcDisplay.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    init {
        viewModelScope.launch { repository.ensureDefaultProfile() }
    }

    fun showMessage(msg: String) { _toast.tryEmit(msg) }
    fun setReportRange(range: ReportRange) { _reportRange.value = range }
    fun setCustomDateRange(start: Long, end: Long) { _customStart.value = start; _customEnd.value = end }

    // Calculator
    fun onCalcKey(key: String) {
        when (key) {
            "C" -> { _calcExpression.value = ""; _calcDisplay.value = "0" }
            "⌫" -> {
                val t = _calcExpression.value.dropLast(1)
                _calcExpression.value = t
                _calcDisplay.value = if (t.isBlank()) "0" else FormatUtils.formatNumber(CalculatorEngine.evaluateExpression(t))
            }
            "=" -> {
                val v = FormatUtils.formatNumber(CalculatorEngine.evaluateExpression(_calcExpression.value))
                _calcExpression.value = v; _calcDisplay.value = v
            }
            else -> {
                val n = _calcExpression.value + key
                _calcExpression.value = n
                _calcDisplay.value = FormatUtils.formatNumber(CalculatorEngine.evaluateExpression(n))
            }
        }
    }

    // Profile
    fun saveProfile(updated: CafeProfileEntity) = viewModelScope.launch {
        repository.saveProfile(updated)
        showMessage("Cafe Bliss profile saved")
    }
    fun saveProfileImage(uri: Uri, isLogo: Boolean) = viewModelScope.launch {
        val path = repository.copyMediaToPrivateStorage(uri, if (isLogo) "bliss_logo" else "bliss_cover")
        if (path != null) {
            val cur = profile.value
            repository.saveProfile(if (isLogo) cur.copy(logoUri = path) else cur.copy(coverUri = path))
            showMessage(if (isLogo) "Cafe logo updated" else "Cover photo updated")
        }
    }

    // Income
    fun saveIncome(item: IncomeEntity) = viewModelScope.launch {
        repository.saveIncome(item)
        showMessage("Income saved")
    }
    fun deleteIncome(item: IncomeEntity) = viewModelScope.launch {
        repository.deleteIncome(item)
        showMessage("Income deleted")
    }

    // Expenses
    fun saveExpense(item: ExpenseEntity) = viewModelScope.launch {
        repository.saveExpense(item)
        showMessage("Expense saved")
    }
    fun deleteExpense(item: ExpenseEntity) = viewModelScope.launch {
        repository.deleteExpense(item)
        showMessage("Expense deleted")
    }

    // Orders
    fun saveOrder(item: OrderRecordEntity) = viewModelScope.launch {
        val finalOrder = if (item.orderNumber.isBlank()) {
            item.copy(orderNumber = FormatUtils.generateOrderNumber(preferences.nextOrderSequence(), item.timestamp))
        } else item
        repository.saveOrderRecord(finalOrder)
        showMessage("Order record saved")
    }
    fun deleteOrder(item: OrderRecordEntity) = viewModelScope.launch {
        repository.deleteOrderRecord(item)
        showMessage("Order record deleted")
    }

    // Customers
    fun saveCustomer(c: CustomerEntity) = viewModelScope.launch {
        repository.saveCustomer(c)
        showMessage("Customer saved")
    }
    fun deleteCustomer(c: CustomerEntity) = viewModelScope.launch {
        repository.deleteCustomer(c)
        showMessage("Customer deleted")
    }

    // Transactions (manual only; duplicate IDs prevented!)
    fun saveTransaction(tx: PaymentTransactionEntity, isEdit: Boolean) = viewModelScope.launch {
        val ok = repository.saveTransaction(
            tx.copy(source = if (isEdit) tx.source else RecordSource.MANUAL.label),
            isEdit
        )
        showMessage(if (ok) "Transaction saved" else "Duplicate Transaction ID ignored")
    }
    fun deleteTransaction(tx: PaymentTransactionEntity) = viewModelScope.launch {
        repository.deleteTransaction(tx)
        showMessage("Transaction deleted")
    }

    // Settlements
    fun saveSettlement(s: SettlementEntity) = viewModelScope.launch {
        repository.saveSettlement(s)
        showMessage("Settlement record saved")
    }
    fun deleteSettlement(s: SettlementEntity) = viewModelScope.launch {
        repository.deleteSettlement(s)
        showMessage("Settlement deleted")
    }

    // Gateway Sync
    fun saveGatewayConfig(provider: String, baseUrl: String, merchantId: String) = viewModelScope.launch {
        preferences.saveGatewayConfig(provider, baseUrl, merchantId)
        showMessage("Gateway settings saved")
    }
    fun syncGatewayPayments() = viewModelScope.launch {
        val url = prefs.value.backendBaseUrl
        if (url.isBlank()) {
            showMessage("Configure your HTTPS webhook backend URL first")
            return@launch
        }
        _syncing.value = true
        val res = repository.syncFromGatewayBackend(url, prefs.value.lastSyncTimestamp, prefs.value.notifyPayments)
        _syncing.value = false
        res.onSuccess { count ->
            preferences.recordSyncTimestamp()
            showMessage(if (count > 0) "Synced $count new verified payment(s)" else "Up to date • no new verified payments")
        }.onFailure { err ->
            showMessage("Sync failed: ${err.message ?: "Check backend URL"}")
        }
    }

    // Menu Catalog
    fun saveMenuItem(item: MenuItemEntity, imageUri: Uri?) = viewModelScope.launch {
        val finalUri = if (imageUri != null) repository.copyMediaToPrivateStorage(imageUri, "menu") ?: item.imageUri else item.imageUri
        repository.saveMenuItem(item.copy(imageUri = finalUri))
        showMessage("Product saved")
    }
    fun deleteMenuItem(item: MenuItemEntity) = viewModelScope.launch {
        repository.deleteMenuItem(item)
        showMessage("Product removed")
    }
    fun addStarterMenu() = viewModelScope.launch {
        repository.addStarterMenuTemplate()
        showMessage("Starter menu catalog added")
    }

    // Inventory
    fun saveInventoryItem(item: InventoryItemEntity) = viewModelScope.launch {
        repository.saveInventoryItem(item)
        showMessage("Stock item saved")
    }
    fun deleteInventoryItem(item: InventoryItemEntity) = viewModelScope.launch {
        repository.deleteInventoryItem(item)
        showMessage("Stock item removed")
    }
    fun adjustInventory(item: InventoryItemEntity, delta: Double, reason: String) = viewModelScope.launch {
        repository.adjustInventoryStock(item, delta, reason, prefs.value.notifyLowStock)
        showMessage("Stock updated")
    }
    fun addStarterInventory() = viewModelScope.launch {
        repository.addStarterInventoryTemplate()
        showMessage("Starter pantry template added")
    }

    // Notifications & Prefs
    fun markAllNotificationsRead() = viewModelScope.launch { repository.markAllNotificationsRead() }
    fun clearNotifications() = viewModelScope.launch { repository.clearNotifications() }
    fun setNotifyPayments(v: Boolean) = viewModelScope.launch { preferences.setNotifyPayments(v) }
    fun setNotifyLowStock(v: Boolean) = viewModelScope.launch { preferences.setNotifyLowStock(v) }
    fun setNotifyDailySummary(v: Boolean) = viewModelScope.launch { preferences.setNotifyDailySummary(v) }
    fun setNotifyBackup(v: Boolean) = viewModelScope.launch { preferences.setNotifyBackup(v) }
    fun savePin(pin: String) = viewModelScope.launch { preferences.setPin(pin); showMessage("PIN lock enabled") }
    fun disablePin() = viewModelScope.launch { preferences.disablePin(); showMessage("PIN lock disabled") }
    suspend fun verifyPin(pin: String): Boolean = preferences.verifyPin(pin)

    // Backup & Restore
    suspend fun buildBackupJson(): String {
        val j = repository.exportBackupJson()
        preferences.recordBackupTimestamp()
        return j
    }
    fun restoreJson(json: String) = viewModelScope.launch {
        repository.restoreBackupJson(json).onSuccess { count ->
            showMessage("Restored $count records")
        }.onFailure {
            showMessage("Restore failed: ${it.message}")
        }
    }
}
