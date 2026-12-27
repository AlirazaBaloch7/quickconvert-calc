package com.quickconvert.calc

import com.quickconvert.calc.domain.calculators.Calculators
import com.quickconvert.calc.util.NumberFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorsTest {
    @Test fun discountWithTax() {
        val r = Calculators.discount(100.0, 20.0, 10.0)
        assertEquals(20.0, r.savings, 1e-9)
        assertEquals(8.0, r.taxAmount, 1e-9)
        assertEquals(88.0, r.finalPrice, 1e-9)
    }

    @Test fun tipSplit() {
        val r = Calculators.tip(120.0, 15.0, 4)
        assertEquals(18.0, r.tipAmount, 1e-9)
        assertEquals(138.0, r.total, 1e-9)
        assertEquals(34.5, r.perPerson, 1e-9)
    }

    @Test fun percentages() {
        assertEquals(15.0, Calculators.percentOf(15.0, 100.0), 1e-9)
        assertEquals(25.0, Calculators.percentChange(80.0, 100.0)!!, 1e-9)
        assertNull(Calculators.percentChange(0.0, 5.0))
    }

    @Test fun sanitize() {
        assertEquals("12.5", NumberFormatter.sanitizeDecimal("1a2,5.3x".take(5)))
        assertEquals("-3.2", NumberFormatter.sanitizeDecimal("-3.2", allowNegative = true))
        assertEquals("32", NumberFormatter.sanitizeDecimal("-32"))
    }

    @Test fun formatting() {
        assertEquals("0.3048", NumberFormatter.format(0.3048))
        assertEquals("1,234.50", NumberFormatter.money(1234.5))
    }
}
