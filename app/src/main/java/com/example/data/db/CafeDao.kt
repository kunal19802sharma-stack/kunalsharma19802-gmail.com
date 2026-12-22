package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CafeDao {
    // Profile
    @Query("SELECT * FROM cafe_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<CafeProfileEntity?>

    @Query("SELECT * FROM cafe_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): CafeProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: CafeProfileEntity)

    // Income
    @Query("SELECT * FROM income_records ORDER BY timestamp DESC")
    fun observeIncome(): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM income_records ORDER BY timestamp DESC")
    suspend fun getAllIncomeOnce(): List<IncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIncome(item: IncomeEntity): Long

    @Delete
    suspend fun deleteIncome(item: IncomeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllIncome(items: List<IncomeEntity>)

    @Query("DELETE FROM income_records")
    suspend fun clearIncome()

    // Expenses
    @Query("SELECT * FROM expense_records ORDER BY timestamp DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expense_records ORDER BY timestamp DESC")
    suspend fun getAllExpensesOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(item: ExpenseEntity): Long

    @Delete
    suspend fun deleteExpense(item: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllExpenses(items: List<ExpenseEntity>)

    @Query("DELETE FROM expense_records")
    suspend fun clearExpenses()

    // Order Records
    @Query("SELECT * FROM order_records ORDER BY timestamp DESC")
    fun observeOrderRecords(): Flow<List<OrderRecordEntity>>

    @Query("SELECT * FROM order_records ORDER BY timestamp DESC")
    suspend fun getAllOrderRecordsOnce(): List<OrderRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrderRecord(item: OrderRecordEntity): Long

    @Delete
    suspend fun deleteOrderRecord(item: OrderRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllOrderRecords(items: List<OrderRecordEntity>)

    @Query("DELETE FROM order_records")
    suspend fun clearOrderRecords()

    // Customers
    @Query("SELECT * FROM customers ORDER BY name ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY name ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity): Long

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCustomers(items: List<CustomerEntity>)

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    // Payments (IGNORE duplicates on transactionId!)
    @Query("SELECT * FROM payment_transactions ORDER BY timestamp DESC")
    fun observeTransactions(): Flow<List<PaymentTransactionEntity>>

    @Query("SELECT * FROM payment_transactions ORDER BY timestamp DESC")
    suspend fun getAllTransactionsOnce(): List<PaymentTransactionEntity>

    @Query("SELECT COUNT(*) FROM payment_transactions WHERE transactionId = :txId")
    suspend fun countByTransactionId(txId: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransactionIgnoreDuplicate(tx: PaymentTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: PaymentTransactionEntity): Long

    @Delete
    suspend fun deleteTransaction(tx: PaymentTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllTransactions(items: List<PaymentTransactionEntity>)

    @Query("DELETE FROM payment_transactions")
    suspend fun clearTransactions()

    // Settlements
    @Query("SELECT * FROM settlements ORDER BY settlementDate DESC")
    fun observeSettlements(): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements ORDER BY settlementDate DESC")
    suspend fun getAllSettlementsOnce(): List<SettlementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettlement(s: SettlementEntity): Long

    @Delete
    suspend fun deleteSettlement(s: SettlementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSettlements(items: List<SettlementEntity>)

    @Query("DELETE FROM settlements")
    suspend fun clearSettlements()

    // Menu Catalog
    @Query("SELECT * FROM menu_items ORDER BY category ASC, name ASC")
    fun observeMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT * FROM menu_items ORDER BY category ASC, name ASC")
    suspend fun getAllMenuItemsOnce(): List<MenuItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMenuItem(item: MenuItemEntity): Long

    @Delete
    suspend fun deleteMenuItem(item: MenuItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMenuItems(items: List<MenuItemEntity>)

    @Query("DELETE FROM menu_items")
    suspend fun clearMenuItems()

    // Inventory
    @Query("SELECT * FROM inventory_items ORDER BY category ASC, name ASC")
    fun observeInventory(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_items ORDER BY category ASC, name ASC")
    suspend fun getAllInventoryOnce(): List<InventoryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItem(item: InventoryItemEntity): Long

    @Delete
    suspend fun deleteInventoryItem(item: InventoryItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllInventory(items: List<InventoryItemEntity>)

    @Query("DELETE FROM inventory_items")
    suspend fun clearInventory()

    @Query("SELECT * FROM inventory_logs ORDER BY timestamp DESC LIMIT 150")
    fun observeInventoryLogs(): Flow<List<InventoryLogEntity>>

    @Query("SELECT * FROM inventory_logs ORDER BY timestamp DESC")
    suspend fun getAllInventoryLogsOnce(): List<InventoryLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryLog(log: InventoryLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllInventoryLogs(logs: List<InventoryLogEntity>)

    @Query("DELETE FROM inventory_logs")
    suspend fun clearInventoryLogs()

    // Notifications
    @Query("SELECT * FROM app_notifications ORDER BY timestamp DESC LIMIT 100")
    fun observeNotifications(): Flow<List<AppNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(n: AppNotificationEntity)

    @Query("UPDATE app_notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("DELETE FROM app_notifications")
    suspend fun clearNotifications()

    @Transaction
    suspend fun restoreFullSnapshot(
        profile: CafeProfileEntity?,
        income: List<IncomeEntity>,
        expenses: List<ExpenseEntity>,
        orders: List<OrderRecordEntity>,
        customers: List<CustomerEntity>,
        transactions: List<PaymentTransactionEntity>,
        settlements: List<SettlementEntity>,
        menu: List<MenuItemEntity>,
        inventory: List<InventoryItemEntity>,
        inventoryLogs: List<InventoryLogEntity>
    ) {
        clearInventoryLogs()
        clearInventory()
        clearMenuItems()
        clearSettlements()
        clearTransactions()
        clearCustomers()
        clearOrderRecords()
        clearExpenses()
        clearIncome()
        profile?.let { upsertProfile(it) }
        if (income.isNotEmpty()) insertAllIncome(income)
        if (expenses.isNotEmpty()) insertAllExpenses(expenses)
        if (orders.isNotEmpty()) insertAllOrderRecords(orders)
        if (customers.isNotEmpty()) insertAllCustomers(customers)
        if (transactions.isNotEmpty()) insertAllTransactions(transactions)
        if (settlements.isNotEmpty()) insertAllSettlements(settlements)
        if (menu.isNotEmpty()) insertAllMenuItems(menu)
        if (inventory.isNotEmpty()) insertAllInventory(inventory)
        if (inventoryLogs.isNotEmpty()) insertAllInventoryLogs(inventoryLogs)
    }
}
