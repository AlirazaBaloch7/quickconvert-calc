package com.quickconvert.calc.domain.converter

/**
 * A unit expressed relative to its category's base unit:
 * base = (value + offset) * factor
 */
class UnitDef(
    val id: String,
    val name: String,
    val symbol: String,
    private val factor: Double = 1.0,
    private val offset: Double = 0.0,
) {
    fun toBase(value: Double): Double = (value + offset) * factor
    fun fromBase(base: Double): Double = base / factor - offset

    override fun equals(other: Any?): Boolean = other is UnitDef && other.id == id
    override fun hashCode(): Int = id.hashCode()
    override fun toString(): String = "$name ($symbol)"
}

class UnitCategory(
    val id: String,
    val name: String,
    val units: List<UnitDef>,
    val allowsNegative: Boolean = false,
    val defaultFrom: Int = 0,
    val defaultTo: Int = 1,
) {
    fun unit(id: String): UnitDef? = units.firstOrNull { it.id == id }
    override fun equals(other: Any?): Boolean = other is UnitCategory && other.id == id
    override fun hashCode(): Int = id.hashCode()
}

object UnitCatalog {

    val length = UnitCategory(
        id = "length", name = "Length", defaultFrom = 2, defaultTo = 5,
        units = listOf(
            UnitDef("mm", "Millimeter", "mm", 0.001),
            UnitDef("cm", "Centimeter", "cm", 0.01),
            UnitDef("m", "Meter", "m", 1.0),
            UnitDef("km", "Kilometer", "km", 1000.0),
            UnitDef("in", "Inch", "in", 0.0254),
            UnitDef("ft", "Foot", "ft", 0.3048),
            UnitDef("yd", "Yard", "yd", 0.9144),
            UnitDef("mi", "Mile", "mi", 1609.344),
            UnitDef("nmi", "Nautical mile", "nmi", 1852.0),
        )
    )

    val weight = UnitCategory(
        id = "weight", name = "Weight", defaultFrom = 2, defaultTo = 5,
        units = listOf(
            UnitDef("mg", "Milligram", "mg", 1e-6),
            UnitDef("g", "Gram", "g", 0.001),
            UnitDef("kg", "Kilogram", "kg", 1.0),
            UnitDef("t", "Metric ton", "t", 1000.0),
            UnitDef("oz", "Ounce", "oz", 0.028349523125),
            UnitDef("lb", "Pound", "lb", 0.45359237),
            UnitDef("st", "Stone", "st", 6.35029318),
        )
    )

    /** Base unit: Kelvin. */
    val temperature = UnitCategory(
        id = "temperature", name = "Temperature", allowsNegative = true, defaultFrom = 0, defaultTo = 1,
        units = listOf(
            UnitDef("c", "Celsius", "°C", factor = 1.0, offset = 273.15),
            UnitDef("f", "Fahrenheit", "°F", factor = 5.0 / 9.0, offset = 459.67),
            UnitDef("k", "Kelvin", "K", factor = 1.0, offset = 0.0),
        )
    )

    val area = UnitCategory(
        id = "area", name = "Area", defaultFrom = 2, defaultTo = 6,
        units = listOf(
            UnitDef("mm2", "Square millimeter", "mm²", 1e-6),
            UnitDef("cm2", "Square centimeter", "cm²", 1e-4),
            UnitDef("m2", "Square meter", "m²", 1.0),
            UnitDef("ha", "Hectare", "ha", 1e4),
            UnitDef("km2", "Square kilometer", "km²", 1e6),
            UnitDef("in2", "Square inch", "in²", 0.00064516),
            UnitDef("ft2", "Square foot", "ft²", 0.09290304),
            UnitDef("yd2", "Square yard", "yd²", 0.83612736),
            UnitDef("ac", "Acre", "ac", 4046.8564224),
            UnitDef("mi2", "Square mile", "mi²", 2589988.110336),
        )
    )

    /** Base unit: meters per second. */
    val speed = UnitCategory(
        id = "speed", name = "Speed", defaultFrom = 1, defaultTo = 2,
        units = listOf(
            UnitDef("mps", "Meter per second", "m/s", 1.0),
            UnitDef("kph", "Kilometer per hour", "km/h", 1.0 / 3.6),
            UnitDef("mph", "Mile per hour", "mph", 0.44704),
            UnitDef("kn", "Knot", "kn", 1852.0 / 3600.0),
            UnitDef("fps", "Foot per second", "ft/s", 0.3048),
        )
    )

    /** Base unit: liter. */
    val volume = UnitCategory(
        id = "volume", name = "Volume", defaultFrom = 1, defaultTo = 9,
        units = listOf(
            UnitDef("ml", "Milliliter", "mL", 0.001),
            UnitDef("l", "Liter", "L", 1.0),
            UnitDef("m3", "Cubic meter", "m³", 1000.0),
            UnitDef("tsp", "Teaspoon (US)", "tsp", 0.00492892159375),
            UnitDef("tbsp", "Tablespoon (US)", "tbsp", 0.01478676478125),
            UnitDef("floz", "Fluid ounce (US)", "fl oz", 0.0295735295625),
            UnitDef("cup", "Cup (US)", "cup", 0.2365882365),
            UnitDef("pt", "Pint (US)", "pt", 0.473176473),
            UnitDef("qt", "Quart (US)", "qt", 0.946352946),
            UnitDef("gal", "Gallon (US)", "gal", 3.785411784),
            UnitDef("galuk", "Gallon (UK)", "gal UK", 4.54609),
        )
    )

    /** Base unit: byte. */
    val data = UnitCategory(
        id = "data", name = "Data Storage", defaultFrom = 4, defaultTo = 3,
        units = listOf(
            UnitDef("bit", "Bit", "bit", 0.125),
            UnitDef("b", "Byte", "B", 1.0),
            UnitDef("kb", "Kilobyte", "KB", 1e3),
            UnitDef("mb", "Megabyte", "MB", 1e6),
            UnitDef("gb", "Gigabyte", "GB", 1e9),
            UnitDef("tb", "Terabyte", "TB", 1e12),
            UnitDef("kib", "Kibibyte", "KiB", 1024.0),
            UnitDef("mib", "Mebibyte", "MiB", 1048576.0),
            UnitDef("gib", "Gibibyte", "GiB", 1073741824.0),
            UnitDef("tib", "Tebibyte", "TiB", 1099511627776.0),
        )
    )

    val categories: List<UnitCategory> = listOf(length, weight, temperature, area, speed, volume, data)

    fun category(id: String): UnitCategory? = categories.firstOrNull { it.id == id }
}

object ConverterEngine {
    fun convert(value: Double, from: UnitDef, to: UnitDef): Double =
        if (from == to) value else to.fromBase(from.toBase(value))
}
