package com.quickconvert.calc.domain.calculators

import kotlin.math.abs

object Calculators {

    data class DiscountResult(
        val discountedPrice: Double,
        val savings: Double,
        val taxAmount: Double,
        val finalPrice: Double,
    )

    /** Discount is applied first, then tax on the discounted price. */
    fun discount(price: Double, percentOff: Double, taxPercent: Double): DiscountResult {
        val off = percentOff.coerceIn(0.0, 100.0)
        val savings = price * off / 100.0
        val discounted = price - savings
        val tax = discounted * taxPercent.coerceAtLeast(0.0) / 100.0
        return DiscountResult(discounted, savings, tax, discounted + tax)
    }

    data class TipResult(
        val tipAmount: Double,
        val total: Double,
        val perPerson: Double,
        val tipPerPerson: Double,
    )

    fun tip(bill: Double, tipPercent: Double, people: Int): TipResult {
        val count = people.coerceAtLeast(1)
        val tip = bill * tipPercent.coerceAtLeast(0.0) / 100.0
        val total = bill + tip
        return TipResult(tip, total, total / count, tip / count)
    }

    /** X% of Y. */
    fun percentOf(percent: Double, of: Double): Double = percent / 100.0 * of

    /** Percentage change from [old] to [new]; null when old is zero. */
    fun percentChange(old: Double, new: Double): Double? =
        if (old == 0.0) null else (new - old) / abs(old) * 100.0
}
