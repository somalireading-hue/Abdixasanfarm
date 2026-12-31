package com.farmledger.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Money handling for FarmLedger.
 *
 * All amounts are stored as Long "minor units" (hundredths of the main unit)
 * so every calculation is exact integer/decimal arithmetic — never binary
 * floating point. Currency is a setting (code + symbol) and is never baked
 * into the numbers themselves.
 */
object Money {

    /** Currencies that are normally shown without fractional minor units. */
    private val NO_MINOR_CODES = setOf("SLSH", "SOS", "JPY", "UGX", "TZS", "KES", "XOF", "VND", "KRW")

    /**
     * Parse a user entered amount ("1,250.50", "1250", "$50") into minor units.
     * Returns null when the text is not a valid non-negative amount.
     */
    fun parseToMinor(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "").replace(" ", "")
            .replace("$", "").replace("£", "").replace("€", "")
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            if (bd.signum() < 0) return null
            bd.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
        } catch (e: Exception) {
            null
        }
    }

    /** Parse a signed amount (used for opening balances which may be edited). */
    fun parseSignedToMinor(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "").replace(" ", "")
            .replace("$", "").replace("£", "").replace("€", "")
        if (cleaned.isEmpty() || cleaned == "-" || cleaned == "+") return null
        return try {
            val bd = BigDecimal(cleaned)
            bd.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
        } catch (e: Exception) {
            null
        }
    }

    /** minor units -> plain decimal string, e.g. 123450 -> "1234.50" */
    fun minorToPlain(minor: Long): String {
        val bd = BigDecimal.valueOf(minor).movePointLeft(2)
        return bd.setScale(2, RoundingMode.HALF_UP).toPlainString()
    }

    /**
     * Human readable formatted amount: symbol + grouped number.
     * Symbol comes from settings, never hardcoded in calculations.
     */
    fun format(minor: Long, symbol: String, code: String = ""): String {
        val upper = code.uppercase(Locale.US)
        val decimals = if (NO_MINOR_CODES.contains(upper)) 0 else 2
        val nf = NumberFormat.getInstance(Locale.US)
        nf.minimumFractionDigits = decimals
        nf.maximumFractionDigits = decimals
        val value = BigDecimal.valueOf(minor).movePointLeft(2).toDouble()
        val number = nf.format(value)
        val sym = symbol.trim()
        return if (sym.isEmpty()) number else "$sym $number"
    }

    /**
     * Compact display format matching the redesigned UI: "$6,150" (no decimals
     * for whole amounts), "$1,234.50" otherwise. Word symbols get a space
     * ("SlSh 1,200"). Used for display only — storage/calculations unchanged.
     */
    fun formatCompact(minor: Long, symbol: String, code: String = ""): String {
        val upper = code.uppercase(Locale.US)
        val noMinor = NO_MINOR_CODES.contains(upper)
        val decimals = when {
            noMinor -> 0
            minor % 100L == 0L -> 0
            else -> 2
        }
        val nf = NumberFormat.getInstance(Locale.US)
        nf.minimumFractionDigits = decimals
        nf.maximumFractionDigits = decimals
        val negative = minor < 0
        val value = kotlin.math.abs(BigDecimal.valueOf(minor).movePointLeft(2).toDouble())
        val number = nf.format(value)
        val sym = symbol.trim()
        val prefix = when {
            sym.isEmpty() -> ""
            sym.length <= 1 -> sym
            else -> "$sym "
        }
        return (if (negative) "-" else "") + prefix + number
    }

    /** USD default formatting used in pure tests / CSV plain numbers. */
    fun formatPlain(minor: Long): String = minorToPlain(minor)

    fun sum(values: Collection<Long>): Long = values.fold(0L) { acc, v -> acc + v }
}
