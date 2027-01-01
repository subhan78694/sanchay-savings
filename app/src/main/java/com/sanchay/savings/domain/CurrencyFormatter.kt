package com.sanchay.savings.domain

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Deterministic Indian Rupee (`en-IN`) currency formatting.
 * Uses Indian numbering system (lakhs/crores: ₹1,33,590, ₹10,00,000) regardless
 * of the host JVM's default locale.
 */
object CurrencyFormatter {

    private val enInLocale = Locale.forLanguageTag("en-IN")

    fun formatInr(amount: Long, showSymbol: Boolean = true): String {
        val sign = if (amount < 0) "-" else ""
        val absValue = abs(amount)
        val digits = formatIndianGrouping(absValue)
        return if (showSymbol) "${sign}₹$digits" else "$sign$digits"
    }

    /**
     * Compact format for dense 365-day grid tiles (e.g., ₹14, ₹1.8k, ₹12k, ₹1.2L).
     */
    fun formatCompactInr(amount: Long): String {
        val sign = if (amount < 0) "-" else ""
        val absValue = abs(amount)
        return when {
            absValue < 1_000L -> "${sign}₹$absValue"
            absValue < 1_00_000L -> {
                val thousands = absValue / 1_000.0
                val formatted = if (thousands >= 10.0 || absValue % 1_000L == 0L) {
                    String.format(Locale.US, "%.0fk", thousands)
                } else {
                    val oneDec = String.format(Locale.US, "%.1fk", thousands)
                    oneDec.replace(".0k", "k")
                }
                "${sign}₹$formatted"
            }
            absValue < 1_00_00_000L -> {
                val lakhs = absValue / 1_00_000.0
                val oneDec = String.format(Locale.US, "%.1fL", lakhs)
                "${sign}₹${oneDec.replace(".0L", "L")}"
            }
            else -> {
                val crores = absValue / 1_00_00_000.0
                val oneDec = String.format(Locale.US, "%.1fCr", crores)
                "${sign}₹${oneDec.replace(".0Cr", "Cr")}"
            }
        }
    }

    /**
     * Groups digits as 3 from the right, then pairs of 2: 133590 -> 1,33,590.
     */
    private fun formatIndianGrouping(value: Long): String {
        val raw = value.toString()
        if (raw.length <= 3) return raw
        val lastThree = raw.takeLast(3)
        val rest = raw.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            sb.append(rest[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return sb.reverse().toString() + "," + lastThree
    }

    /**
     * Optional platform-locale check helper.
     */
    @Suppress("unused")
    fun formatSystemInr(amount: Long): String {
        val nf = NumberFormat.getCurrencyInstance(enInLocale)
        nf.maximumFractionDigits = 0
        return nf.format(amount)
    }
}
