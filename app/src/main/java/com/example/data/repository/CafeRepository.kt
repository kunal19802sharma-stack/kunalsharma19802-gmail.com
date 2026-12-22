package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.db.AppNotificationEntity
import com.example.data.db.CafeDao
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
import com.example.data.model.InventoryCategory
import com.example.data.model.MenuCategory
import com.example.data.model.PaymentStatus
import com.example.data.network.PaymentGatewayClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class CafeRepository(
    private val dao: CafeDao,
    private val context: Context
) {
    val profileFlow: Flow<CafeProfileEntity> = dao.observeProfile().map { it ?: CafeProfileEntity() }
    val incomeFlow: Flow<List<IncomeEntity>> = dao.observeIncome()
    val expensesFlow: Flow<List<ExpenseEntity>> = dao.observeExpenses()
    val ordersFlow: Flow<List<OrderRecordEntity>> = dao.observeOrderRecords()
    val customersFlow: Flow<List<CustomerEntity>> = dao.observeCustomers()
    val transactionsFlow: Flow<List<PaymentTransactionEntity>> = dao.observeTransactions()
    val settlementsFlow: Flow<List<SettlementEntity>> = dao.observeSettlements()
    val menuItemsFlow: Flow<List<MenuItemEntity>> = dao.observeMenuItems()
    val inventoryFlow: Flow<List<InventoryItemEntity>> = dao.observeInventory()
    val inventoryLogsFlow: Flow<List<InventoryLogEntity>> = dao.observeInventoryLogs()
    val notificationsFlow: Flow<List<AppNotificationEntity>> = dao.observeNotifications()

    suspend fun ensureDefaultProfile() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(CafeProfileEntity())
        }
    }

    suspend fun saveProfile(profile: CafeProfileEntity) =
        dao.upsertProfile(profile.copy(id = 1, updatedAt = System.currentTimeMillis()))

    // Income
    suspend fun saveIncome(item: IncomeEntity) = dao.upsertIncome(item)
    suspend fun deleteIncome(item: IncomeEntity) = dao.deleteIncome(item)

    // Expenses
    suspend fun saveExpense(item: ExpenseEntity) = dao.upsertExpense(item)
    suspend fun deleteExpense(item: ExpenseEntity) = dao.deleteExpense(item)

    // Order Records
    suspend fun saveOrderRecord(item: OrderRecordEntity) = dao.upsertOrderRecord(item)
    suspend fun deleteOrderRecord(item: OrderRecordEntity) = dao.deleteOrderRecord(item)

    // Customers
    suspend fun saveCustomer(customer: CustomerEntity) = dao.upsertCustomer(customer)
    suspend fun deleteCustomer(customer: CustomerEntity) = dao.deleteCustomer(customer)

    // Payments (duplicate-safe!)
    suspend fun saveTransaction(tx: PaymentTransactionEntity, isEdit: Boolean): Boolean {
        return if (isEdit) {
            dao.upsertTransaction(tx)
            true
        } else {
            val rowId = dao.insertTransactionIgnoreDuplicate(tx)
            rowId != -1L
        }
    }
    suspend fun deleteTransaction(tx: PaymentTransactionEntity) = dao.deleteTransaction(tx)

    // Settlements
    suspend fun saveSettlement(s: SettlementEntity) = dao.upsertSettlement(s)
    suspend fun deleteSettlement(s: SettlementEntity) = dao.deleteSettlement(s)

    // Menu Catalog
    suspend fun saveMenuItem(item: MenuItemEntity) = dao.upsertMenuItem(item)
    suspend fun deleteMenuItem(item: MenuItemEntity) = dao.deleteMenuItem(item)

    // Inventory
    suspend fun saveInventoryItem(item: InventoryItemEntity) = dao.upsertInventoryItem(item)
    suspend fun deleteInventoryItem(item: InventoryItemEntity) = dao.deleteInventoryItem(item)

    suspend fun adjustInventoryStock(
        item: InventoryItemEntity,
        delta: Double,
        reason: String,
        notifyLowStock: Boolean
    ) {
        val updatedQty = (item.quantity + delta).coerceAtLeast(0.0)
        val actualDelta = updatedQty - item.quantity
        dao.upsertInventoryItem(item.copy(quantity = updatedQty, lastUpdatedAt = System.currentTimeMillis()))
        dao.insertInventoryLog(
            InventoryLogEntity(
                inventoryItemId = item.id,
                itemName = item.name,
                delta = actualDelta,
                reason = reason.ifBlank { if (delta >= 0) "Restock" else "Kitchen usage" }
            )
        )
        if (notifyLowStock && updatedQty <= item.minThreshold) {
            dao.insertNotification(
                AppNotificationEntity(
                    type = "LOW_STOCK",
                    title = "Low Stock: ${item.name}",
                    body = "Current quantity (${updatedQty} ${item.unit}) is at or below minimum (${item.minThreshold} ${item.unit})."
                )
            )
        }
    }

    // Notifications
    suspend fun addNotification(type: String, title: String, body: String) {
        dao.insertNotification(AppNotificationEntity(type = type, title = title, body = body))
    }
    suspend fun markAllNotificationsRead() = dao.markAllNotificationsRead()
    suspend fun clearNotifications() = dao.clearNotifications()

    // Gateway Webhook Backend Sync
    suspend fun syncFromGatewayBackend(baseUrl: String, sinceMillis: Long, notifyPayments: Boolean): Result<Int> {
        val result = PaymentGatewayClient.fetchVerifiedUpdates(baseUrl, sinceMillis)
        return result.map { payload ->
            var addedCount = 0
            payload.transactions.forEach { tx ->
                val inserted = dao.insertTransactionIgnoreDuplicate(tx)
                if (inserted != -1L) {
                    addedCount++
                    if (notifyPayments) {
                        val tType = when (tx.status) {
                            PaymentStatus.SUCCESS.label -> "PAYMENT_SUCCESS"
                            PaymentStatus.FAILED.label -> "PAYMENT_FAILED"
                            PaymentStatus.REFUNDED.label -> "REFUND"
                            else -> "PAYMENT_PENDING"
                        }
                        dao.insertNotification(
                            AppNotificationEntity(
                                type = tType,
                                title = "Gateway Payment ${tx.status}",
                                body = "${tx.transactionId} • ₹${tx.amount.toLong()} via ${tx.paymentMethod}"
                            )
                        )
                    }
                }
            }
            payload.settlements.forEach { dao.upsertSettlement(it) }
            addedCount
        }
    }

    // Private Media Copy for Photo Picker
    suspend fun copyMediaToPrivateStorage(uri: Uri, prefix: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
                val dest = File(mediaDir, "${prefix}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                } ?: return@runCatching null
                Uri.fromFile(dest).toString()
            }.getOrNull()
        }

    // Explicit user-initiated starter catalog templates (never fake financial records)
    suspend fun addStarterMenuTemplate() {
        val items = listOf(
            MenuItemEntity(name = "Rose Velvet Celebration Cake", category = MenuCategory.CAKES.label, price = 850.0, description = "Signature blush sponge with berry compote"),
            MenuItemEntity(name = "Strawberry Cream Pastry", category = MenuCategory.PASTRIES.label, price = 140.0, description = "Light whipped chantilly pastry"),
            MenuItemEntity(name = "Bliss Rose Latte", category = MenuCategory.COFFEE.label, price = 180.0, description = "Espresso with organic rose infusion"),
            MenuItemEntity(name = "Classic Cappuccino", category = MenuCategory.COFFEE.label, price = 150.0, description = "Velvety microfoam house roast"),
            MenuItemEntity(name = "Masala Chai", category = MenuCategory.TEA.label, price = 80.0, description = "Fresh spiced Assam brew"),
            MenuItemEntity(name = "Hazelnut Cold Coffee", category = MenuCategory.COLD_COFFEE.label, price = 190.0, description = "Chilled blended espresso cream"),
            MenuItemEntity(name = "Belgian Chocolate Shake", category = MenuCategory.MILKSHAKES.label, price = 210.0, description = "Rich cocoa thick shake"),
            MenuItemEntity(name = "Margherita Artisan Pizza", category = MenuCategory.PIZZA.label, price = 320.0, description = "Fresh basil and mozzarella"),
            MenuItemEntity(name = "Crispy Paneer Burger", category = MenuCategory.BURGERS.label, price = 195.0, description = "Toasted brioche with house sauce"),
            MenuItemEntity(name = "Grilled Club Sandwich", category = MenuCategory.SANDWICHES.label, price = 170.0, description = "Triple-layer herb sourdough"),
            MenuItemEntity(name = "Raspberry Macaron Box", category = MenuCategory.DESSERTS.label, price = 360.0, description = "Assorted Parisian macarons (6 pcs)")
        )
        dao.insertAllMenuItems(items)
    }

    suspend fun addStarterInventoryTemplate() {
        val items = listOf(
            InventoryItemEntity(name = "Arabica Coffee Beans", category = InventoryCategory.COFFEE_BEANS.label, unit = "kg", quantity = 5.0, minThreshold = 1.5),
            InventoryItemEntity(name = "Fresh Full-Cream Milk", category = InventoryCategory.MILK.label, unit = "L", quantity = 15.0, minThreshold = 5.0),
            InventoryItemEntity(name = "Fine Caster Sugar", category = InventoryCategory.SUGAR.label, unit = "kg", quantity = 6.0, minThreshold = 2.0),
            InventoryItemEntity(name = "Refined Pastry Flour", category = InventoryCategory.FLOUR.label, unit = "kg", quantity = 10.0, minThreshold = 3.0),
            InventoryItemEntity(name = "Couverture Chocolate", category = InventoryCategory.CHOCOLATE.label, unit = "kg", quantity = 4.0, minThreshold = 1.0),
            InventoryItemEntity(name = "Whipping Cream", category = InventoryCategory.CREAM.label, unit = "L", quantity = 6.0, minThreshold = 2.0),
            InventoryItemEntity(name = "Unsalted Butter", category = InventoryCategory.BUTTER.label, unit = "kg", quantity = 3.5, minThreshold = 1.0),
            InventoryItemEntity(name = "Cake Boxes & Ribbons", category = InventoryCategory.PACKAGING.label, unit = "pcs", quantity = 80.0, minThreshold = 25.0)
        )
        dao.insertAllInventory(items)
    }

    // Complete JSON Backup & Restore
    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val p = dao.getProfileOnce() ?: CafeProfileEntity()
        JSONObject().apply {
            put("app", "Cafe Bliss")
            put("schemaVersion", 2)
            put("exportedAt", System.currentTimeMillis())
            put("profile", JSONObject().apply {
                put("cafeName", p.cafeName)
                put("ownerName", p.ownerName)
                put("contactNumber", p.contactNumber)
                put("email", p.email)
                put("address", p.address)
                put("openingHours", p.openingHours)
                put("closingHours", p.closingHours)
                put("description", p.description)
                put("upiId", p.upiId)
                put("gstNumber", p.gstNumber)
                put("socialLinks", p.socialLinks)
                put("website", p.website)
                put("businessInfo", p.businessInfo)
                put("currencyCode", p.currencyCode)
                put("currencySymbol", p.currencySymbol)
                put("logoUri", p.logoUri ?: JSONObject.NULL)
                put("coverUri", p.coverUri ?: JSONObject.NULL)
            })
            put("income", JSONArray().apply {
                dao.getAllIncomeOnce().forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("title", it.title); put("amount", it.amount)
                        put("category", it.category); put("paymentMethod", it.paymentMethod)
                        put("transactionRef", it.transactionRef); put("description", it.description)
                        put("notes", it.notes); put("timestamp", it.timestamp)
                    })
                }
            })
            put("expenses", JSONArray().apply {
                dao.getAllExpensesOnce().forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("title", it.title); put("amount", it.amount)
                        put("category", it.category); put("paymentMethod", it.paymentMethod)
                        put("description", it.description); put("notes", it.notes); put("timestamp", it.timestamp)
                    })
                }
            })
            put("orders", JSONArray().apply {
                dao.getAllOrderRecordsOnce().forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("orderNumber", it.orderNumber)
                        put("customerName", it.customerName); put("customerPhone", it.customerPhone)
                        put("orderAmount", it.orderAmount); put("itemCount", it.itemCount)
                        put("orderType", it.orderType); put("paymentStatus", it.paymentStatus)
                        put("notes", it.notes); put("timestamp", it.timestamp)
                    })
                }
            })
            put("customers", JSONArray().apply {
                dao.getAllCustomersOnce().forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("name", it.name); put("phone", it.phone)
                        put("notes", it.notes); put("createdAt", it.createdAt)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                dao.getAllTransactionsOnce().forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("transactionId", it.transactionId); put("amount", it.amount)
                        put("paymentMethod", it.paymentMethod); put("paymentApp", it.paymentApp)
                        put("customerName", it.customerName); put("gatewayReferenceId", it.gatewayReferenceId)
                        put("source", it.source); put("status", it.status)
                        put("notes", it.notes); put("timestamp", it.timestamp)
                    })
                }
            })
            put("settlements", JSONArray().apply {
                dao.getAllSettlementsOnce().forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("settlementRef", it.settlementRef)
                        put("grossAmount", it.grossAmount); put("gatewayFees", it.gatewayFees)
                        put("refundAmount", it.refundAmount); put("netAmount", it.netAmount)
                        put("settlementDate", it.settlementDate); put("status", it.status)
                        put("notes", it.notes)
                    })
                }
            })
            put("menu", JSONArray().apply {
                dao.getAllMenuItemsOnce().forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("name", it.name); put("category", it.category)
                        put("price", it.price); put("description", it.description)
                        put("isAvailable", it.isAvailable); put("barcode", it.barcode)
                        put("imageUri", it.imageUri ?: JSONObject.NULL); put("createdAt", it.createdAt)
                    })
                }
            })
            put("inventory", JSONArray().apply {
                dao.getAllInventoryOnce().forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("name", it.name); put("category", it.category)
                        put("unit", it.unit); put("quantity", it.quantity)
                        put("minThreshold", it.minThreshold); put("barcode", it.barcode)
                        put("notes", it.notes); put("lastUpdatedAt", it.lastUpdatedAt)
                    })
                }
            })
            put("inventoryLogs", JSONArray().apply {
                dao.getAllInventoryLogsOnce().forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("inventoryItemId", it.inventoryItemId)
                        put("itemName", it.itemName); put("delta", it.delta)
                        put("reason", it.reason); put("timestamp", it.timestamp)
                    })
                }
            })
        }.toString(2)
    }

    suspend fun restoreBackupJson(json: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(json)
            if (!root.has("profile")) error("Invalid Cafe Bliss backup file.")
            val p = root.optJSONObject("profile")?.let {
                CafeProfileEntity(
                    id = 1,
                    cafeName = it.optString("cafeName", "Cafe Bliss"),
                    ownerName = it.optString("ownerName", ""),
                    contactNumber = it.optString("contactNumber", ""),
                    email = it.optString("email", ""),
                    address = it.optString("address", ""),
                    openingHours = it.optString("openingHours", "09:00 AM"),
                    closingHours = it.optString("closingHours", "10:00 PM"),
                    description = it.optString("description", ""),
                    upiId = it.optString("upiId", ""),
                    gstNumber = it.optString("gstNumber", ""),
                    socialLinks = it.optString("socialLinks", ""),
                    website = it.optString("website", ""),
                    businessInfo = it.optString("businessInfo", ""),
                    currencyCode = it.optString("currencyCode", "INR"),
                    currencySymbol = it.optString("currencySymbol", "₹"),
                    logoUri = if (it.isNull("logoUri")) null else it.optString("logoUri"),
                    coverUri = if (it.isNull("coverUri")) null else it.optString("coverUri")
                )
            }
            val income = root.optJSONArray("income")?.toList {
                IncomeEntity(it.optLong("id"), it.optString("title"), it.optDouble("amount"), it.optString("category"), it.optString("paymentMethod"), it.optString("transactionRef"), it.optString("description"), it.optString("notes"), it.optLong("timestamp"))
            } ?: emptyList()
            val expenses = root.optJSONArray("expenses")?.toList {
                ExpenseEntity(it.optLong("id"), it.optString("title"), it.optDouble("amount"), it.optString("category"), it.optString("paymentMethod"), it.optString("description"), it.optString("notes"), it.optLong("timestamp"))
            } ?: emptyList()
            val orders = root.optJSONArray("orders")?.toList {
                OrderRecordEntity(it.optLong("id"), it.optString("orderNumber"), it.optString("customerName"), it.optString("customerPhone"), it.optDouble("orderAmount"), it.optInt("itemCount", 1), it.optString("orderType", "Offline"), it.optString("paymentStatus", "Successful"), it.optString("notes"), it.optLong("timestamp"))
            } ?: emptyList()
            val customers = root.optJSONArray("customers")?.toList {
                CustomerEntity(it.optLong("id"), it.optString("name"), it.optString("phone"), it.optString("notes"), it.optLong("createdAt"))
            } ?: emptyList()
            val transactions = root.optJSONArray("transactions")?.toList {
                PaymentTransactionEntity(it.optLong("id"), it.optString("transactionId"), it.optDouble("amount"), it.optString("paymentMethod"), it.optString("paymentApp", "Not Reported"), it.optString("customerName"), it.optString("gatewayReferenceId"), it.optString("source", "Manual Entry"), it.optString("status", "Successful"), it.optString("notes"), it.optLong("timestamp"))
            } ?: emptyList()
            val settlements = root.optJSONArray("settlements")?.toList {
                SettlementEntity(it.optLong("id"), it.optString("settlementRef"), it.optDouble("grossAmount"), it.optDouble("gatewayFees"), it.optDouble("refundAmount"), it.optDouble("netAmount"), it.optLong("settlementDate"), it.optString("status", "Processing"), it.optString("notes"))
            } ?: emptyList()
            val menu = root.optJSONArray("menu")?.toList {
                MenuItemEntity(it.optLong("id"), it.optString("name"), it.optString("category"), it.optDouble("price"), it.optString("description"), it.optBoolean("isAvailable", true), it.optString("barcode"), if (it.isNull("imageUri")) null else it.optString("imageUri"), it.optLong("createdAt"))
            } ?: emptyList()
            val inv = root.optJSONArray("inventory")?.toList {
                InventoryItemEntity(it.optLong("id"), it.optString("name"), it.optString("category"), it.optString("unit", "kg"), it.optDouble("quantity"), it.optDouble("minThreshold"), it.optString("barcode"), it.optString("notes"), it.optLong("lastUpdatedAt"))
            } ?: emptyList()
            val logs = root.optJSONArray("inventoryLogs")?.toList {
                InventoryLogEntity(it.optLong("id"), it.optLong("inventoryItemId"), it.optString("itemName"), it.optDouble("delta"), it.optString("reason"), it.optLong("timestamp"))
            } ?: emptyList()
            dao.restoreFullSnapshot(p, income, expenses, orders, customers, transactions, settlements, menu, inv, logs)
            income.size + expenses.size + orders.size + customers.size + transactions.size + settlements.size + menu.size + inv.size
        }
    }

    private fun <T> JSONArray.toList(transform: (JSONObject) -> T): List<T> =
        List(length()) { i -> transform(getJSONObject(i)) }
}
