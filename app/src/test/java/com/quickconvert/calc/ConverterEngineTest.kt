package com.quickconvert.calc

import com.quickconvert.calc.domain.converter.ConverterEngine
import com.quickconvert.calc.domain.converter.UnitCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class ConverterEngineTest {
    private fun unit(cat: String, id: String) = UnitCatalog.category(cat)!!.unit(id)!!

    @Test fun metersToFeet() =
        assertEquals(3.28084, ConverterEngine.convert(1.0, unit("length", "m"), unit("length", "ft")), 1e-5)

    @Test fun kgToLb() =
        assertEquals(2.20462, ConverterEngine.convert(1.0, unit("weight", "kg"), unit("weight", "lb")), 1e-5)

    @Test fun celsiusToFahrenheit() {
        assertEquals(212.0, ConverterEngine.convert(100.0, unit("temperature", "c"), unit("temperature", "f")), 1e-9)
        assertEquals(-40.0, ConverterEngine.convert(-40.0, unit("temperature", "c"), unit("temperature", "f")), 1e-9)
        assertEquals(273.15, ConverterEngine.convert(0.0, unit("temperature", "c"), unit("temperature", "k")), 1e-9)
    }

    @Test fun kphToMph() =
        assertEquals(62.1371, ConverterEngine.convert(100.0, unit("speed", "kph"), unit("speed", "mph")), 1e-4)

    @Test fun gibToMb() =
        assertEquals(1073.741824, ConverterEngine.convert(1.0, unit("data", "gib"), unit("data", "mb")), 1e-9)

    @Test fun acreToSqM() =
        assertEquals(4046.8564224, ConverterEngine.convert(1.0, unit("area", "ac"), unit("area", "m2")), 1e-9)

    @Test fun gallonToLiter() =
        assertEquals(3.785411784, ConverterEngine.convert(1.0, unit("volume", "gal"), unit("volume", "l")), 1e-9)
}
