package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode

data class BillSummary(
    val subtotal: Double,
    val discountAmount: Double,
    val discountPercent: Double,
    val taxAmount: Double,
    val taxPercent: Double,
    val grandTotal: Double
)

object CalculatorEngine {

    fun roundMoney(value: Double): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun calculateBill(
        subtotal: Double,
        discountPercent: Double = 0.0,
        discountFlat: Double = 0.0,
        taxPercent: Double = 0.0
    ): BillSummary {
        val safeSubtotal = subtotal.coerceAtLeast(0.0)
        val pctDiscount = if (discountPercent > 0.0) safeSubtotal * (discountPercent.coerceIn(0.0, 100.0) / 100.0) else 0.0
        val totalDiscount = (pctDiscount + discountFlat.coerceAtLeast(0.0)).coerceAtMost(safeSubtotal)
        val taxableAmount = (safeSubtotal - totalDiscount).coerceAtLeast(0.0)
        val taxAmt = taxableAmount * (taxPercent.coerceAtLeast(0.0) / 100.0)
        val effectivePct = if (safeSubtotal > 0.0) (totalDiscount / safeSubtotal) * 100.0 else 0.0
        return BillSummary(
            subtotal = roundMoney(safeSubtotal),
            discountAmount = roundMoney(totalDiscount),
            discountPercent = roundMoney(effectivePct),
            taxAmount = roundMoney(taxAmt),
            taxPercent = roundMoney(taxPercent.coerceAtLeast(0.0)),
            grandTotal = roundMoney(taxableAmount + taxAmt)
        )
    }

    /**
     * Evaluates simple POS arithmetic expressions supporting +, -, *, /, x, ÷, and decimals.
     * Respects standard operator precedence (* and / before + and -).
     */
    fun evaluateExpression(raw: String): Double {
        val expr = raw
            .replace("×", "*")
            .replace("x", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(" ", "")
            .trim()
        if (expr.isEmpty()) return 0.0

        val tokens = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val ch = expr[i]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var seenDot = false
                    while (i < expr.length && (expr[i].isDigit() || (expr[i] == '.' && !seenDot))) {
                        if (expr[i] == '.') seenDot = true
                        i++
                    }
                    tokens.add(expr.substring(start, i))
                }
                ch in charArrayOf('+', '-', '*', '/') -> {
                    if (ch == '-' && (tokens.isEmpty() || tokens.last() in listOf("+", "-", "*", "/"))) {
                        val start = i
                        i++
                        var seenDot = false
                        while (i < expr.length && (expr[i].isDigit() || (expr[i] == '.' && !seenDot))) {
                            if (expr[i] == '.') seenDot = true
                            i++
                        }
                        if (i > start + 1) tokens.add(expr.substring(start, i))
                    } else {
                        tokens.add(ch.toString())
                        i++
                    }
                }
                else -> i++
            }
        }
        if (tokens.isEmpty()) return 0.0
        while (tokens.isNotEmpty() && tokens.last() in listOf("+", "-", "*", "/")) {
            tokens.removeAt(tokens.lastIndex)
        }
        if (tokens.isEmpty()) return 0.0

        // Pass 1: * and /
        val pass1 = mutableListOf<String>()
        var j = 0
        while (j < tokens.size) {
            val t = tokens[j]
            if ((t == "*" || t == "/") && pass1.isNotEmpty() && j + 1 < tokens.size) {
                val left = pass1.removeAt(pass1.lastIndex).toDoubleOrNull() ?: 0.0
                val right = tokens[j + 1].toDoubleOrNull() ?: 0.0
                val res = if (t == "*") left * right else if (right != 0.0) left / right else 0.0
                pass1.add(res.toString())
                j += 2
            } else {
                pass1.add(t)
                j++
            }
        }

        // Pass 2: + and -
        var result = pass1.firstOrNull()?.toDoubleOrNull() ?: 0.0
        var k = 1
        while (k + 1 < pass1.size) {
            val op = pass1[k]
            val rhs = pass1[k + 1].toDoubleOrNull() ?: 0.0
            result = if (op == "+") result + rhs else result - rhs
            k += 2
        }
        return roundMoney(result)
    }
}
