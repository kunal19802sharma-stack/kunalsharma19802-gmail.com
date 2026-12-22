package com.example.data.model

enum class IncomeCategory(val label: String) {
    COFFEE_SALES("Coffee Sales"),
    CAKE_SALES("Cake Sales"),
    BAKERY_SALES("Bakery Sales"),
    FOOD_SALES("Food Sales"),
    ONLINE_ORDERS("Online Orders"),
    OTHER("Other Income")
}

enum class ExpenseCategory(val label: String) {
    RAW_MATERIALS("Raw Materials"),
    MILK("Milk"),
    COFFEE_BEANS("Coffee Beans"),
    CAKES("Cakes"),
    ELECTRICITY("Electricity"),
    RENT("Rent"),
    SALARIES("Employee Salaries"),
    PACKAGING("Packaging"),
    MAINTENANCE("Maintenance"),
    OTHER("Other Expenses")
}

enum class OrderType(val label: String) {
    OFFLINE("Offline"),
    ONLINE("Online")
}

enum class PaymentStatus(val label: String) {
    SUCCESS("Successful"),
    PENDING("Pending"),
    FAILED("Failed"),
    REFUNDED("Refunded")
}

enum class PaymentMethod(val label: String, val isOnline: Boolean) {
    CASH("Cash", false),
    UPI("UPI", true),
    CARD("Card", true),
    BANK_TRANSFER("Bank Transfer", true),
    OTHER("Other", true)
}

enum class PaymentApp(val label: String) {
    GOOGLE_PAY("Google Pay"),
    PHONE_PE("PhonePe"),
    PAYTM("Paytm"),
    BHIM("BHIM"),
    OTHER_UPI("Other UPI"),
    CARD("Card"),
    UNSPECIFIED("Not Reported")
}

enum class GatewayProvider(val label: String, val docsHint: String) {
    RAZORPAY("Razorpay", "Verify X-Razorpay-Signature via HMAC-SHA256 on your server"),
    CASHFREE("Cashfree Payments", "Verify x-webhook-signature using Cashfree client secret on server"),
    PHONEPE("PhonePe Payment Gateway", "Verify X-VERIFY SHA-256 checksum header on server")
}

enum class SettlementStatus(val label: String) {
    SETTLED("Settled"),
    PROCESSING("Processing"),
    ON_HOLD("On Hold")
}

enum class MenuCategory(val label: String) {
    CAKES("Cakes"),
    PASTRIES("Pastries"),
    COFFEE("Coffee"),
    TEA("Tea"),
    COLD_COFFEE("Cold Coffee"),
    MILKSHAKES("Milkshakes"),
    PIZZA("Pizza"),
    BURGERS("Burgers"),
    SANDWICHES("Sandwiches"),
    DESSERTS("Desserts"),
    SNACKS("Snacks")
}

enum class InventoryCategory(val label: String) {
    COFFEE_BEANS("Coffee Beans"),
    MILK("Milk"),
    SUGAR("Sugar"),
    FLOUR("Flour"),
    CHOCOLATE("Chocolate"),
    CREAM("Cream"),
    BUTTER("Butter"),
    CHEESE("Cheese"),
    PACKAGING("Packaging Materials"),
    OTHER("Other Ingredients")
}

enum class ReportRange(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM("Custom"),
    ALL("All Time")
}

enum class RecordSource(val label: String) {
    MANUAL("Manual Entry"),
    GATEWAY_WEBHOOK("Gateway Verified")
}

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val label: String,
    val useIndianGrouping: Boolean = false
) {
    companion object {
        val ALL = listOf(
            CurrencyOption("INR", "₹", "Indian Rupee (₹)", useIndianGrouping = true),
            CurrencyOption("USD", "$", "US Dollar ($)"),
            CurrencyOption("EUR", "€", "Euro (€)"),
            CurrencyOption("GBP", "£", "British Pound (£)"),
            CurrencyOption("AED", "AED ", "UAE Dirham (AED)"),
            CurrencyOption("SGD", "S$", "Singapore Dollar (S$)")
        )
    }
}
