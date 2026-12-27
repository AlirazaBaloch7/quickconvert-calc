package com.quickconvert.calc.util

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/** Allocation-light number helpers (no regex). */
object NumberFormatter {
    private val mathContext = MathContext(10, RoundingMode.HALF_UP)
    private val symbols = DecimalFormatSymbols(Locale.US)
    private val money = ThreadLocal.withInitial { DecimalFormat("#,##0.00", symbols) }
    private val scientific = ThreadLocal.withInitial { DecimalFormat("0.######E0", symbols) }

    fun format(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        if (value == 0.0) return "0"
        val magnitude = abs(value)
        if (magnitude >= 1e15 || magnitude < 1e-7) return scientific.get()!!.format(value)
        return BigDecimal.valueOf(value).round(mathContext).stripTrailingZeros().toPlainString()
    }

    fun money(value: Double): String =
        if (value.isNaN() || value.isInfinite()) "—" else money.get()!!.format(value)

    fun percent(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        return format(BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).toDouble()) + "%"
    }

    /** Keeps digits, a single decimal point and (optionally) a leading minus. Comma is treated as a decimal point. */
    fun sanitizeDecimal(raw: String, allowNegative: Boolean = false, maxLength: Int = 16): String {
        val out = StringBuilder(raw.length)
        var hasDot = false
        for (c in raw) {
            when {
                c in '0'..'9' -> out.append(c)
                (c == '.' || c == ',') && !hasDot -> {
                    hasDot = true
                    out.append('.')
                }
                c == '-' && allowNegative && out.isEmpty() -> out.append(c)
            }
            if (out.length >= maxLength) break
        }
        return out.toString()
    }

    fun sanitizeInteger(raw: String, maxLength: Int = 4): String {
        val out = StringBuilder()
        for (c in raw) {
            if (c in '0'..'9') out.append(c)
            if (out.length >= maxLength) break
        }
        return out.toString()
    }

    fun parse(text: String): Double? = text.toDoubleOrNull()
}
