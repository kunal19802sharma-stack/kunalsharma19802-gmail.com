package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    private val dateTimeFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    private val dateOnlyFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val timeOnlyFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val shortDayFmt = SimpleDateFormat("EEE", Locale.getDefault())
    private val shortMonthFmt = SimpleDateFormat("MMM", Locale.getDefault())
    private val compactDateFmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())

    /**
     * Authentic Indian number grouping (e.g., 1,00,000, 25,000, 1,250, 500).
     * Hides decimals for whole numbers; shows up to 2 decimals only when non-zero.
     */
    fun formatIndianNumber(value: Double): String {
        val absVal = abs(value)
        val rounded = CalculatorEngine.roundMoney(absVal)
        val isWhole = rounded % 1.0 == 0.0
        val wholePart = rounded.toLong()
        val wholeStr = groupIndianDigits(wholePart.toString())
        return if (isWhole) {
            wholeStr
        } else {
            val decStr = "%.2f".format(Locale.US, rounded).substringAfter(".").trimEnd('0')
            "$wholeStr.$decStr"
        }
    }

    private fun groupIndianDigits(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree"
    }

    fun formatCurrency(amount: Double, symbol: String = "₹", useIndian: Boolean = (symbol.trim() == "₹")): String {
        val rounded = CalculatorEngine.roundMoney(amount)
        val sign = if (rounded < 0) "-" else ""
        val absVal = abs(rounded)
        val formatted = if (useIndian) {
            formatIndianNumber(absVal)
        } else {
            if (absVal % 1.0 == 0.0) DecimalFormat("#,##0").format(absVal)
            else DecimalFormat("#,##0.##").format(absVal)
        }
        return "$sign$symbol$formatted"
    }

    fun formatCurrencyCompact(amount: Double, symbol: String = "₹"): String {
        val sign = if (amount < 0) "-" else ""
        val a = abs(amount)
        return when {
            symbol.trim() == "₹" && a >= 10_000_000 -> "$sign$symbol${formatNumber(a / 10_000_000)}Cr"
            symbol.trim() == "₹" && a >= 100_000 -> "$sign$symbol${formatNumber(a / 100_000)}L"
            a >= 10_000 -> "$sign$symbol${formatNumber(a / 1_000)}K"
            else -> formatCurrency(amount, symbol)
        }
    }

    fun formatNumber(value: Double): String {
        val r = CalculatorEngine.roundMoney(value)
        return if (r % 1.0 == 0.0) r.toLong().toString()
        else "%.2f".format(Locale.US, r).trimEnd('0').trimEnd('.')
    }

    fun formatDateTime(ts: Long): String = if (ts <= 0L) "Never" else dateTimeFmt.format(Date(ts))
    fun formatDate(ts: Long): String = if (ts <= 0L) "—" else dateOnlyFmt.format(Date(ts))
    fun formatTime(ts: Long): String = if (ts <= 0L) "—" else timeOnlyFmt.format(Date(ts))
    fun formatShortDay(ts: Long): String = shortDayFmt.format(Date(ts))
    fun formatShortMonth(ts: Long): String = shortMonthFmt.format(Date(ts))

    fun generateOrderNumber(sequence: Int, timestamp: Long = System.currentTimeMillis()): String {
        return "CB-${compactDateFmt.format(Date(timestamp))}-${sequence.toString().padStart(3, '0')}"
    }

    fun startOfToday(now: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun startOfWeek(now: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
        timeInMillis = startOfToday(now)
        add(Calendar.DAY_OF_YEAR, -6)
    }.timeInMillis

    fun startOfMonth(now: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun startOfYear(now: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun csvEscape(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}
