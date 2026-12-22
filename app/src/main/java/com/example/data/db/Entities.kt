package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "cafe_profile")
data class CafeProfileEntity(
    @PrimaryKey val id: Int = 1,
    val cafeName: String = "Cafe Bliss",
    val ownerName: String = "",
    val contactNumber: String = "",
    val email: String = "",
    val address: String = "",
    val openingHours: String = "09:00 AM",
    val closingHours: String = "10:00 PM",
    val description: String = "Artisan cakes, specialty coffee & warm hospitality",
    val upiId: String = "",
    val gstNumber: String = "",
    val socialLinks: String = "",
    val website: String = "",
    val businessInfo: String = "",
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val logoUri: String? = null,
    val coverUri: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "income_records")
data class IncomeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val category: String,
    val paymentMethod: String,
    val transactionRef: String = "",
    val description: String = "",
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "expense_records")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val category: String,
    val paymentMethod: String = "Cash",
    val description: String = "",
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "order_records")
data class OrderRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: String,
    val customerName: String = "Walk-in Guest",
    val customerPhone: String = "",
    val orderAmount: Double,
    val itemCount: Int = 1,
    val orderType: String = "Offline",
    val paymentStatus: String = "Successful",
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payment_transactions",
    indices = [Index(value = ["transactionId"], unique = true)]
)
data class PaymentTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: String,
    val amount: Double,
    val paymentMethod: String,
    val paymentApp: String = "Not Reported",
    val customerName: String = "Guest",
    val gatewayReferenceId: String = "",
    val source: String = "Manual Entry",
    val status: String = "Successful",
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "settlements",
    indices = [Index(value = ["settlementRef"], unique = true)]
)
data class SettlementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val settlementRef: String,
    val grossAmount: Double,
    val gatewayFees: Double = 0.0,
    val refundAmount: Double = 0.0,
    val netAmount: Double,
    val settlementDate: Long = System.currentTimeMillis(),
    val status: String = "Processing",
    val notes: String = ""
)

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val price: Double,
    val description: String = "",
    val isAvailable: Boolean = true,
    val barcode: String = "",
    val imageUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val unit: String = "kg",
    val quantity: Double = 0.0,
    val minThreshold: Double = 2.0,
    val barcode: String = "",
    val notes: String = "",
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "inventory_logs",
    foreignKeys = [
        ForeignKey(
            entity = InventoryItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["inventoryItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("inventoryItemId")]
)
data class InventoryLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inventoryItemId: Long,
    val itemName: String,
    val delta: Double,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val title: String,
    val body: String,
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
