package com.example

import com.example.util.CalculatorEngine
import com.example.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CafeLogicTest {

    @Test
    fun calculator_respects_operator_precedence() {
        // 120 + 150 * 2 = 420
        assertEquals(420.0, CalculatorEngine.evaluateExpression("120+150×2"), 0.001)
        assertEquals(150.0, CalculatorEngine.evaluateExpression("300÷2"), 0.001)
        assertEquals(75.5, CalculatorEngine.evaluateExpression("100.5−25"), 0.001)
        assertEquals(0.0, CalculatorEngine.evaluateExpression("50÷0"), 0.001)
    }

    @Test
    fun bill_summary_calculates_discount_and_tax_accurately() {
        // Subtotal 420, 10% discount = 42, taxable = 378, 5% tax = 18.90, total = 396.90
        val summary = CalculatorEngine.calculateBill(
            subtotal = 420.0,
            discountPercent = 10.0,
            discountFlat = 0.0,
            taxPercent = 5.0
        )
        assertEquals(420.0, summary.subtotal, 0.001)
        assertEquals(42.0, summary.discountAmount, 0.001)
        assertEquals(18.90, summary.taxAmount, 0.001)
        assertEquals(396.90, summary.grandTotal, 0.001)
    }

    @Test
    fun bill_summary_clamps_excessive_discount() {
        val summary = CalculatorEngine.calculateBill(
            subtotal = 100.0,
            discountPercent = 0.0,
            discountFlat = 250.0,
            taxPercent = 10.0
        )
        assertEquals(100.0, summary.discountAmount, 0.001)
        assertEquals(0.0, summary.taxAmount, 0.001)
        assertEquals(0.0, summary.grandTotal, 0.001)
    }

    @Test
    fun format_utils_produces_valid_order_number_and_csv_escape() {
        val orderNo = FormatUtils.generateOrderNumber(7, 1735689600000L)
        assertTrue(orderNo.startsWith("CB-"))
        assertTrue(orderNo.endsWith("-007"))
        assertEquals("\"Cafe \"\"Bliss\"\"\"", FormatUtils.csvEscape("Cafe \"Bliss\""))
    }

    @Test
    fun format_currency_uses_indian_grouping_and_smart_decimals() {
        assertEquals("₹500", FormatUtils.formatCurrency(500.0))
        assertEquals("₹1,250", FormatUtils.formatCurrency(1250.0))
        assertEquals("₹5,000", FormatUtils.formatCurrency(5000.0))
        assertEquals("₹25,000", FormatUtils.formatCurrency(25000.0))
        assertEquals("₹1,00,000", FormatUtils.formatCurrency(100000.0))
        assertEquals("₹500.5", FormatUtils.formatCurrency(500.50))
        assertEquals("₹1,250.75", FormatUtils.formatCurrency(1250.75))
        assertEquals("-₹1,250.5", FormatUtils.formatCurrency(-1250.5))
        assertEquals("₹1L", FormatUtils.formatCurrencyCompact(100000.0))
        assertEquals("₹1Cr", FormatUtils.formatCurrencyCompact(10000000.0))
    }
}
