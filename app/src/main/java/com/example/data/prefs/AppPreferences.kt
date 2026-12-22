package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.GatewayProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.dataStore by preferencesDataStore(name = "cafe_bliss_prefs")

data class AppPrefsState(
    val pinEnabled: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val notifyPayments: Boolean = true,
    val notifyLowStock: Boolean = true,
    val notifyDailySummary: Boolean = true,
    val notifyBackupReminder: Boolean = true,
    val gatewayProvider: String = GatewayProvider.RAZORPAY.label,
    val backendBaseUrl: String = "",
    val merchantDisplayId: String = "",
    val lastSyncTimestamp: Long = 0L,
    val lastBackupTimestamp: Long = 0L,
    val orderSequence: Int = 100
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val NOTIFY_PAYMENTS = booleanPreferencesKey("notify_payments")
        val NOTIFY_LOW_STOCK = booleanPreferencesKey("notify_low_stock")
        val NOTIFY_DAILY_SUMMARY = booleanPreferencesKey("notify_daily_summary")
        val NOTIFY_BACKUP = booleanPreferencesKey("notify_backup")
        val GATEWAY_PROVIDER = stringPreferencesKey("gateway_provider")
        val BACKEND_BASE_URL = stringPreferencesKey("backend_base_url")
        val MERCHANT_DISPLAY_ID = stringPreferencesKey("merchant_display_id")
        val LAST_SYNC = longPreferencesKey("last_sync_timestamp")
        val LAST_BACKUP = longPreferencesKey("last_backup_timestamp")
        val ORDER_SEQ = intPreferencesKey("order_sequence")
    }

    val state: Flow<AppPrefsState> = context.dataStore.data.map { prefs ->
        val hash = prefs[Keys.PIN_HASH].orEmpty()
        AppPrefsState(
            pinEnabled = (prefs[Keys.PIN_ENABLED] ?: false) && hash.isNotEmpty(),
            hasPinConfigured = hash.isNotEmpty(),
            notifyPayments = prefs[Keys.NOTIFY_PAYMENTS] ?: true,
            notifyLowStock = prefs[Keys.NOTIFY_LOW_STOCK] ?: true,
            notifyDailySummary = prefs[Keys.NOTIFY_DAILY_SUMMARY] ?: true,
            notifyBackupReminder = prefs[Keys.NOTIFY_BACKUP] ?: true,
            gatewayProvider = prefs[Keys.GATEWAY_PROVIDER] ?: GatewayProvider.RAZORPAY.label,
            backendBaseUrl = prefs[Keys.BACKEND_BASE_URL].orEmpty(),
            merchantDisplayId = prefs[Keys.MERCHANT_DISPLAY_ID].orEmpty(),
            lastSyncTimestamp = prefs[Keys.LAST_SYNC] ?: 0L,
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP] ?: 0L,
            orderSequence = prefs[Keys.ORDER_SEQ] ?: 100
        )
    }

    suspend fun setNotifyPayments(v: Boolean) = context.dataStore.edit { it[Keys.NOTIFY_PAYMENTS] = v }
    suspend fun setNotifyLowStock(v: Boolean) = context.dataStore.edit { it[Keys.NOTIFY_LOW_STOCK] = v }
    suspend fun setNotifyDailySummary(v: Boolean) = context.dataStore.edit { it[Keys.NOTIFY_DAILY_SUMMARY] = v }
    suspend fun setNotifyBackup(v: Boolean) = context.dataStore.edit { it[Keys.NOTIFY_BACKUP] = v }

    suspend fun saveGatewayConfig(provider: String, baseUrl: String, merchantId: String) {
        context.dataStore.edit {
            it[Keys.GATEWAY_PROVIDER] = provider
            it[Keys.BACKEND_BASE_URL] = baseUrl.trim().trimEnd('/')
            it[Keys.MERCHANT_DISPLAY_ID] = merchantId.trim()
        }
    }

    suspend fun recordSyncTimestamp(ts: Long = System.currentTimeMillis()) =
        context.dataStore.edit { it[Keys.LAST_SYNC] = ts }

    suspend fun recordBackupTimestamp(ts: Long = System.currentTimeMillis()) =
        context.dataStore.edit { it[Keys.LAST_BACKUP] = ts }

    suspend fun nextOrderSequence(): Int {
        var next = 101
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.ORDER_SEQ] ?: 100
            next = current + 1
            prefs[Keys.ORDER_SEQ] = next
        }
        return next
    }

    suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashPin(pin, salt)
        context.dataStore.edit {
            it[Keys.PIN_SALT] = salt.toHex()
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_ENABLED] = true
        }
    }

    suspend fun disablePin() = context.dataStore.edit {
        it[Keys.PIN_ENABLED] = false
        it.remove(Keys.PIN_HASH)
        it.remove(Keys.PIN_SALT)
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val storedHash = prefs[Keys.PIN_HASH] ?: return false
        val storedSalt = prefs[Keys.PIN_SALT]?.fromHex() ?: return false
        val computed = hashPin(pin, storedSalt)
        return MessageDigest.isEqual(storedHash.toByteArray(), computed.toByteArray())
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 12000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded.toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.fromHex(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
