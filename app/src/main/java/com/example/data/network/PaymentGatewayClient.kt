package com.example.data.network

import com.example.data.db.PaymentTransactionEntity
import com.example.data.db.SettlementEntity
import com.example.data.model.RecordSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GatewaySyncPayload(
    val transactions: List<PaymentTransactionEntity>,
    val settlements: List<SettlementEntity>
)

/**
 * Connects ONLY to the cafe owner's own HTTPS webhook-receiver backend.
 * Payment gateway API secrets (Razorpay/Cashfree/PhonePe) MUST NEVER live in the Android APK.
 *
 * Expected backend endpoints:
 *   GET {baseUrl}/api/payments/verified?since=<epochMillis>
 *     -> { "transactions": [{ "transactionId": "...", "amount": 500, "paymentMethod": "UPI",
 *           "paymentApp": "Google Pay" | null, "customerName": "...",
 *           "gatewayReferenceId": "...", "status": "Successful"|"Pending"|"Failed"|"Refunded",
 *           "timestamp": 1735000000000 }],
 *          "settlements": [{ "settlementRef": "...", "grossAmount": 5000, "gatewayFees": 98,
 *           "refundAmount": 0, "netAmount": 4902, "settlementDate": 1735000000000,
 *           "status": "Settled"|"Processing"|"On Hold" }] }
 */
object PaymentGatewayClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchVerifiedUpdates(
        baseUrl: String,
        sinceMillis: Long = 0L
    ): Result<GatewaySyncPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = baseUrl.trim().trimEnd('/')
            require(clean.startsWith("https://")) {
                "Backend URL must use HTTPS for secure webhook synchronization."
            }
            val url = "$clean/api/payments/verified?since=$sinceMillis"
            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Backend returned HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val txArr = root.optJSONArray("transactions") ?: JSONArray()
                val stArr = root.optJSONArray("settlements") ?: JSONArray()

                val txs = List(txArr.length()) { i ->
                    val o = txArr.getJSONObject(i)
                    PaymentTransactionEntity(
                        transactionId = o.getString("transactionId"),
                        amount = o.optDouble("amount", 0.0),
                        paymentMethod = o.optString("paymentMethod", "UPI"),
                        paymentApp = o.optString("paymentApp").takeIf { it.isNotBlank() && it != "null" } ?: "Not Reported",
                        customerName = o.optString("customerName", "Customer"),
                        gatewayReferenceId = o.optString("gatewayReferenceId", ""),
                        source = RecordSource.GATEWAY_WEBHOOK.label,
                        status = o.optString("status", "Pending"),
                        notes = "Verified by server webhook",
                        timestamp = o.optLong("timestamp", System.currentTimeMillis())
                    )
                }

                val settlements = List(stArr.length()) { i ->
                    val o = stArr.getJSONObject(i)
                    SettlementEntity(
                        settlementRef = o.getString("settlementRef"),
                        grossAmount = o.optDouble("grossAmount", 0.0),
                        gatewayFees = o.optDouble("gatewayFees", 0.0),
                        refundAmount = o.optDouble("refundAmount", 0.0),
                        netAmount = o.optDouble("netAmount", 0.0),
                        settlementDate = o.optLong("settlementDate", System.currentTimeMillis()),
                        status = o.optString("status", "Processing"),
                        notes = o.optString("notes", "")
                    )
                }
                GatewaySyncPayload(txs, settlements)
            }
        }
    }
}
