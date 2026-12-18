package com.alexandersv010.asvtools.feature.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lógica pura de la calculadora: propina, porcentajes, regla de tres y unidades. */
class CalculatorMathTest {

    // --- Entrada y formato --------------------------------------------------

    @Test
    fun `parsea coma, punto y espacios`() {
        assertEquals(12.5, parseNumber("12,5")!!, 0.000001)
        assertEquals(12.5, parseNumber(" 12.5 ")!!, 0.000001)
        assertEquals(1000.5, parseNumber("1 000,5")!!, 0.000001)
        assertEquals(-3.0, parseNumber("-3")!!, 0.000001)
    }

    @Test
    fun `rechaza vacío, letras e infinitos`() {
        assertNull(parseNumber(""))
        assertNull(parseNumber("   "))
        assertNull(parseNumber("abc"))
        assertNull(parseNumber("Infinity"))
        assertNull(parseNumber("NaN"))
    }

    @Test
    fun `el filtro deja un solo separador y el menos delante`() {
        assertEquals("12,34", sanitizeDecimalInput("12,3.4"))
        assertEquals("-5", sanitizeDecimalInput("-5"))
        assertEquals("-5", sanitizeDecimalInput("a-5"))
        assertEquals("123", sanitizeDecimalInput("12-3"))
        assertEquals("0,5", sanitizeDecimalInput("0,5€"))
    }

    @Test
    fun `formatea con coma y sin ceros de más`() {
        assertEquals("12,5", formatNumber(12.5))
        assertEquals("100", formatNumber(100.0))
        assertEquals("0,3333", formatNumber(1.0 / 3.0))
        assertEquals("12,50", formatMoney(12.5))
        assertEquals("10,5 %", formatPercent(10.5))
        assertEquals("+20 %", formatSignedPercent(20.0))
        assertEquals("-5 %", formatSignedPercent(-5.0))
    }

    // --- Propina ------------------------------------------------------------

    @Test
    fun `propina sin redondeo reparte el total exacto`() {
        val result = tipBreakdown(amount = 100.0, percent = 10.0, people = 4, roundUp = false)
        assertEquals(10.0, result.tip, 0.000001)
        assertEquals(110.0, result.total, 0.000001)
        assertEquals(27.5, result.perPerson, 0.000001)
        assertTrue(!result.roundedUp)
    }

    @Test
    fun `propina con redondeo sube cada parte y cuadra el total`() {
        val result = tipBreakdown(amount = 100.0, percent = 10.0, people = 3, roundUp = true)
        assertEquals(37.0, result.perPerson, 0.000001)
        assertEquals(111.0, result.total, 0.000001)
        assertEquals(11.0, result.tip, 0.000001)
        assertTrue(result.roundedUp)
        assertEquals(result.total, result.perPerson * result.people, 0.000001)
    }

    @Test
    fun `propina con porcentaje cero deja el importe igual`() {
        val result = tipBreakdown(amount = 20.0, percent = 0.0, people = 2, roundUp = false)
        assertEquals(20.0, result.total, 0.000001)
        assertEquals(10.0, result.perPerson, 0.000001)
    }

    @Test
    fun `propina rechaza importe negativo y cero personas`() {
        assertThrows(IllegalArgumentException::class.java) {
            tipBreakdown(amount = -1.0, percent = 10.0, people = 2, roundUp = false)
        }
        assertThrows(IllegalArgumentException::class.java) {
            tipBreakdown(amount = 10.0, percent = 10.0, people = 0, roundUp = false)
        }
        assertThrows(IllegalArgumentException::class.java) {
            tipBreakdown(amount = 10.0, percent = -5.0, people = 2, roundUp = false)
        }
    }

    // --- Porcentajes --------------------------------------------------------

    @Test
    fun `calcula el porcentaje de un valor`() {
        assertEquals(10.5, percentOf(21.0, 50.0), 0.000001)
        assertEquals(-20.0, percentOf(-10.0, 200.0), 0.000001)
        assertEquals(0.0, percentOf(15.0, 0.0), 0.000001)
    }

    @Test
    fun `calcula qué porcentaje es una parte`() {
        assertEquals(12.5, whatPercent(25.0, 200.0)!!, 0.000001)
        assertNull(whatPercent(5.0, 0.0))
        assertNull(whatPercent(-5.0, 0.0))
    }

    @Test
    fun `la variación usa el valor absoluto como base`() {
        assertEquals(20.0, percentChange(100.0, 120.0)!!, 0.000001)
        assertEquals(-16.666666, percentChange(120.0, 100.0)!!, 0.00001)
        assertEquals(50.0, percentChange(-100.0, -50.0)!!, 0.000001)
        assertNull(percentChange(0.0, 10.0))
    }

    @Test
    fun `descuento con IVA porcentual`() {
        val result = discount(price = 100.0, percent = 20.0, vat = Vat.Rate(21.0))
        assertEquals(96.8, result.finalPrice, 0.000001)
        assertEquals(20.0, result.adjustment, 0.000001)
        assertEquals(16.8, result.tax!!, 0.000001)
    }

    @Test
    fun `descuento con IVA escrito como importe y sin IVA`() {
        val withAmount = discount(price = 100.0, percent = 20.0, vat = Vat.Amount(5.0))
        assertEquals(85.0, withAmount.finalPrice, 0.000001)
        assertEquals(5.0, withAmount.tax!!, 0.000001)

        val without = discount(price = 100.0, percent = 20.0, vat = Vat.None)
        assertEquals(80.0, without.finalPrice, 0.000001)
        assertNull(without.tax)
    }

    @Test
    fun `aumento con IVA`() {
        val result = increase(price = 100.0, percent = 10.0, vat = Vat.Rate(21.0))
        assertEquals(133.1, result.finalPrice, 0.000001)
        assertEquals(10.0, result.adjustment, 0.000001)
        assertEquals(23.1, result.tax!!, 0.000001)
    }

    @Test
    fun `descuento y aumento rechazan valores imposibles`() {
        assertThrows(IllegalArgumentException::class.java) {
            discount(price = 0.0, percent = 10.0, vat = Vat.None)
        }
        assertThrows(IllegalArgumentException::class.java) {
            discount(price = 100.0, percent = 120.0, vat = Vat.None)
        }
        assertThrows(IllegalArgumentException::class.java) {
            increase(price = 100.0, percent = -1.0, vat = Vat.None)
        }
    }

    // --- Regla de tres ------------------------------------------------------

    @Test
    fun `regla de tres directa e inversa`() {
        assertEquals(12.0, ruleOfThree(2.0, 4.0, 6.0)!!, 0.000001)
        assertEquals(3.0, inverseRuleOfThree(2.0, 4.0, 6.0)!!, 0.000001)
        assertEquals(0.0, ruleOfThree(2.0, 0.0, 6.0)!!, 0.000001)
    }

    @Test
    fun `regla de tres rechaza divisor cero`() {
        assertNull(ruleOfThree(0.0, 4.0, 6.0))
        assertNull(inverseRuleOfThree(2.0, 0.0, 6.0))
        assertEquals(0.0, inverseRuleOfThree(0.0, 4.0, 6.0)!!, 0.000001)
    }

    // --- Unidades -----------------------------------------------------------

    @Test
    fun `longitud`() {
        assertEquals(1000.0, convert(UnitCategory.LENGTH, 1.0, LengthUnit.KM, LengthUnit.M)!!, 0.000001)
        assertEquals(39.3700787, convert(UnitCategory.LENGTH, 100.0, LengthUnit.CM, LengthUnit.IN)!!, 0.00001)
        assertEquals(1.0, convert(UnitCategory.LENGTH, 3.0, LengthUnit.FT, LengthUnit.YD)!!, 0.00001)
        assertEquals(1.609344, convert(UnitCategory.LENGTH, 1.0, LengthUnit.MI, LengthUnit.KM)!!, 0.000001)
        assertEquals(-100.0, convert(UnitCategory.LENGTH, -1.0, LengthUnit.M, LengthUnit.CM)!!, 0.000001)
        assertEquals(0.0, convert(UnitCategory.LENGTH, 0.0, LengthUnit.M, LengthUnit.KM)!!, 0.000001)
    }

    @Test
    fun `masa`() {
        assertEquals(453.59237, convert(UnitCategory.MASS, 1.0, MassUnit.LB, MassUnit.G)!!, 0.00001)
        assertEquals(1000.0, convert(UnitCategory.MASS, 1.0, MassUnit.T, MassUnit.KG)!!, 0.000001)
        assertEquals(28.349523125, convert(UnitCategory.MASS, 1.0, MassUnit.OZ, MassUnit.G)!!, 0.0000001)
    }

    @Test
    fun `temperatura usa la fórmula, no un factor`() {
        assertEquals(212.0, convert(UnitCategory.TEMPERATURE, 100.0, TemperatureUnit.CELSIUS, TemperatureUnit.FAHRENHEIT)!!, 0.000001)
        assertEquals(0.0, convert(UnitCategory.TEMPERATURE, 32.0, TemperatureUnit.FAHRENHEIT, TemperatureUnit.CELSIUS)!!, 0.000001)
        assertEquals(273.15, convert(UnitCategory.TEMPERATURE, 0.0, TemperatureUnit.CELSIUS, TemperatureUnit.KELVIN)!!, 0.000001)
        assertEquals(-40.0, convert(UnitCategory.TEMPERATURE, -40.0, TemperatureUnit.CELSIUS, TemperatureUnit.FAHRENHEIT)!!, 0.000001)
        assertEquals(0.0, convert(UnitCategory.TEMPERATURE, 273.15, TemperatureUnit.KELVIN, TemperatureUnit.CELSIUS)!!, 0.00001)
    }

    @Test
    fun `temperatura por debajo del cero absoluto no se calcula`() {
        assertNull(convert(UnitCategory.TEMPERATURE, -300.0, TemperatureUnit.CELSIUS, TemperatureUnit.KELVIN))
        assertNull(convert(UnitCategory.TEMPERATURE, -500.0, TemperatureUnit.KELVIN, TemperatureUnit.CELSIUS))
    }

    @Test
    fun `datos en base 1024 y base 1000`() {
        assertEquals(1024.0, convert(UnitCategory.DATA_1024, 1.0, Data1024Unit.MB, Data1024Unit.KB)!!, 0.000001)
        assertEquals(1024.0, convert(UnitCategory.DATA_1024, 1.0, Data1024Unit.GB, Data1024Unit.MB)!!, 0.000001)
        assertEquals(1000.0, convert(UnitCategory.DATA_1000, 1.0, Data1000Unit.MB, Data1000Unit.KB)!!, 0.000001)
        assertEquals(1000.0, convert(UnitCategory.DATA_1000, 1.0, Data1000Unit.GB, Data1000Unit.MB)!!, 0.000001)
        assertEquals(1024, UnitCategory.DATA_1024.dataBase)
        assertEquals(1000, UnitCategory.DATA_1000.dataBase)
        assertNull(UnitCategory.LENGTH.dataBase)
    }

    @Test
    fun `área, volumen, velocidad y tiempo`() {
        assertEquals(10_000.0, convert(UnitCategory.AREA, 1.0, AreaUnit.HA, AreaUnit.M2)!!, 0.000001)
        assertEquals(4046.8564224, convert(UnitCategory.AREA, 1.0, AreaUnit.ACRE, AreaUnit.M2)!!, 0.000001)
        assertEquals(1000.0, convert(UnitCategory.VOLUME, 1.0, VolumeUnit.M3, VolumeUnit.L)!!, 0.000001)
        assertEquals(3.785411784, convert(UnitCategory.VOLUME, 1.0, VolumeUnit.GAL_US, VolumeUnit.L)!!, 0.000001)
        assertEquals(4.54609, convert(UnitCategory.VOLUME, 1.0, VolumeUnit.GAL_UK, VolumeUnit.L)!!, 0.000001)
        assertEquals(10.0, convert(UnitCategory.SPEED, 36.0, SpeedUnit.KMH, SpeedUnit.MS)!!, 0.000001)
        assertEquals(1.852, convert(UnitCategory.SPEED, 1.0, SpeedUnit.KNOT, SpeedUnit.KMH)!!, 0.000001)
        assertEquals(24.0, convert(UnitCategory.TIME, 1.0, TimeUnit.DAY, TimeUnit.H)!!, 0.000001)
        assertEquals(1.5, convert(UnitCategory.TIME, 90.0, TimeUnit.MIN, TimeUnit.H)!!, 0.000001)
    }

    @Test
    fun `conversión del mismo valor no cambia el número`() {
        assertEquals(42.0, convert(UnitCategory.LENGTH, 42.0, LengthUnit.M, LengthUnit.M)!!, 0.000001)
        assertEquals(-5.0, convert(UnitCategory.TIME, -5.0, TimeUnit.H, TimeUnit.H)!!, 0.000001)
    }

    // --- Tallas -------------------------------------------------------------

    @Test
    fun `ropa de hombre y mujer`() {
        val men = SizeCharts.find(SizeKind.CLOTHING, SizeAudience.MEN, SizeUnit.EU, "48")!!
        assertEquals("38", men.us)
        assertEquals("38", men.uk)
        assertEquals(96.0, men.cm, 0.000001)

        val women = SizeCharts.find(SizeKind.CLOTHING, SizeAudience.WOMEN, SizeUnit.US, "6")!!
        assertEquals("38", women.eu)
        assertEquals("10", women.uk)
    }

    @Test
    fun `ropa de niño acepta tallas con letra`() {
        val child = SizeCharts.find(SizeKind.CLOTHING, SizeAudience.CHILD, SizeUnit.US, "2T")!!
        assertEquals("92", child.eu)
        assertEquals("2-3", child.uk)
    }

    @Test
    fun `calzado de hombre, mujer y niño`() {
        val men = SizeCharts.find(SizeKind.SHOES, SizeAudience.MEN, SizeUnit.US, "10.5")!!
        assertEquals("44", men.eu)
        assertEquals("9.5", men.uk)

        val women = SizeCharts.find(SizeKind.SHOES, SizeAudience.WOMEN, SizeUnit.UK, "5")!!
        assertEquals("38", women.eu)

        val child = SizeCharts.find(SizeKind.SHOES, SizeAudience.CHILD, SizeUnit.EU, "26")!!
        assertEquals("9.5", child.us)
        assertEquals("8.5", child.uk)
        assertEquals("16,5", child.value(SizeUnit.CM))
    }

    @Test
    fun `los centímetros encuentran su fila`() {
        val row = SizeCharts.find(SizeKind.SHOES, SizeAudience.MEN, SizeUnit.CM, "26,5")!!
        assertEquals("42", row.eu)
        assertNull(SizeCharts.find(SizeKind.SHOES, SizeAudience.MEN, SizeUnit.CM, "99,5"))
        assertNull(SizeCharts.find(SizeKind.SHOES, SizeAudience.MEN, SizeUnit.CM, ""))
    }

    @Test
    fun `una combinación que no existe devuelve null`() {
        assertNull(SizeCharts.find(SizeKind.CLOTHING, SizeAudience.MEN, SizeUnit.EU, "58"))
        assertNull(SizeCharts.find(SizeKind.SHOES, SizeAudience.CHILD, SizeUnit.US, "14"))
        assertNull(SizeCharts.find(SizeKind.CLOTHING, SizeAudience.WOMEN, SizeUnit.UK, "99"))
    }

    @Test
    fun `lista los valores disponibles de cada unidad`() {
        val eu = SizeCharts.values(SizeKind.CLOTHING, SizeAudience.MEN, SizeUnit.EU)
        assertTrue(eu.contains("48"))
        assertEquals("44", eu.first())

        val cents = SizeCharts.values(SizeKind.SHOES, SizeAudience.MEN, SizeUnit.CM)
        assertTrue(cents.contains("26,5"))

        val childUk = SizeCharts.values(SizeKind.SHOES, SizeAudience.CHILD, SizeUnit.UK)
        assertTrue(childUk.contains("8.5"))
    }

    @Test
    fun `busqueda exacta escrita a mano`() {
        val exact = SizeCharts.compare(
            SizeKind.CLOTHING,
            SizeAudience.MEN,
            SizeUnit.EU,
            "48",
        ) as SizeComparison.Exact
        assertEquals("48", exact.row.eu)
        assertEquals(96.0, exact.row.cm, 0.000001)

        val decimal = SizeCharts.compare(
            SizeKind.SHOES,
            SizeAudience.MEN,
            SizeUnit.US,
            "10.5",
        ) as SizeComparison.Exact
        assertEquals("44", decimal.row.eu)
    }

    @Test
    fun `talla entre dos filas muestra inferior y superior con su diferencia`() {
        val between = SizeCharts.compare(
            SizeKind.CLOTHING,
            SizeAudience.MEN,
            SizeUnit.EU,
            "47",
        ) as SizeComparison.Between
        assertEquals("46", between.lower.eu)
        assertEquals("48", between.upper.eu)
        assertEquals(1.0, between.lowerDiff, 0.000001)
        assertEquals(1.0, between.upperDiff, 0.000001)
        assertEquals(SizeUnit.EU, between.unit)
    }

    @Test
    fun `coma y punto decimal dan la misma comparacion en centimetros`() {
        val comma = SizeCharts.compare(
            SizeKind.SHOES,
            SizeAudience.MEN,
            SizeUnit.CM,
            "26,2",
        ) as SizeComparison.Between
        val point = SizeCharts.compare(
            SizeKind.SHOES,
            SizeAudience.MEN,
            SizeUnit.CM,
            "26.2",
        ) as SizeComparison.Between
        assertEquals("41", comma.lower.eu)
        assertEquals("42", comma.upper.eu)
        assertEquals(0.7, comma.lowerDiff, 0.000001)
        assertEquals(0.3, comma.upperDiff, 0.000001)
        assertEquals(comma.lower, point.lower)
        assertEquals(comma.upper, point.upper)
        assertEquals(comma.lowerDiff, point.lowerDiff, 0.000001)

        val exact = SizeCharts.compare(
            SizeKind.SHOES,
            SizeAudience.MEN,
            SizeUnit.CM,
            "26,5",
        ) as SizeComparison.Exact
        assertEquals("42", exact.row.eu)
    }

    @Test
    fun `fuera de rango indica la talla mas cercana`() {
        val below = SizeCharts.compare(
            SizeKind.CLOTHING,
            SizeAudience.MEN,
            SizeUnit.EU,
            "40",
        ) as SizeComparison.OutOfRange
        assertEquals("44", below.nearest.eu)
        assertEquals(4.0, below.diff, 0.000001)
        assertEquals(false, below.above)

        val above = SizeCharts.compare(
            SizeKind.CLOTHING,
            SizeAudience.MEN,
            SizeUnit.EU,
            "60",
        ) as SizeComparison.OutOfRange
        assertEquals("56", above.nearest.eu)
        assertEquals(4.0, above.diff, 0.000001)
        assertEquals(true, above.above)

        val cmBelow = SizeCharts.compare(
            SizeKind.SHOES,
            SizeAudience.MEN,
            SizeUnit.CM,
            "10",
        ) as SizeComparison.OutOfRange
        assertEquals("39", cmBelow.nearest.eu)
        assertEquals(14.5, cmBelow.diff, 0.000001)

        val cmAbove = SizeCharts.compare(
            SizeKind.SHOES,
            SizeAudience.MEN,
            SizeUnit.CM,
            "40",
        ) as SizeComparison.OutOfRange
        assertEquals("46", cmAbove.nearest.eu)
        assertEquals(11.0, cmAbove.diff, 0.000001)
    }

    @Test
    fun `valida vacio y texto no numerico`() {
        val empty = SizeCharts.compare(
            SizeKind.CLOTHING,
            SizeAudience.MEN,
            SizeUnit.EU,
            "  ",
        ) as SizeComparison.Invalid
        assertEquals(SizeInvalid.EMPTY, empty.reason)

        val letters = SizeCharts.compare(
            SizeKind.CLOTHING,
            SizeAudience.MEN,
            SizeUnit.EU,
            "abc",
        ) as SizeComparison.Invalid
        assertEquals(SizeInvalid.NOT_NUMBER, letters.reason)

        val badUs = SizeCharts.compare(
            SizeKind.CLOTHING,
            SizeAudience.CHILD,
            SizeUnit.US,
            "2X",
        ) as SizeComparison.Invalid
        assertEquals(SizeInvalid.NOT_NUMBER, badUs.reason)
    }

    @Test
    fun `tallas de US y UK con letra o decimal se escriben tal cual`() {
        val childUs = SizeCharts.compare(
            SizeKind.CLOTHING,
            SizeAudience.CHILD,
            SizeUnit.US,
            "2t",
        ) as SizeComparison.Exact
        assertEquals("92", childUs.row.eu)

        val childUk = SizeCharts.compare(
            SizeKind.CLOTHING,
            SizeAudience.CHILD,
            SizeUnit.UK,
            "3-4",
        ) as SizeComparison.Exact
        assertEquals("98", childUk.row.eu)

        val shoesComma = SizeCharts.compare(
            SizeKind.SHOES,
            SizeAudience.MEN,
            SizeUnit.US,
            "6,5",
        ) as SizeComparison.Exact
        assertEquals("39", shoesComma.row.eu)

        val shoesBetween = SizeCharts.compare(
            SizeKind.SHOES,
            SizeAudience.MEN,
            SizeUnit.US,
            "9",
        ) as SizeComparison.Between
        assertEquals("42", shoesBetween.lower.eu)
        assertEquals("43", shoesBetween.upper.eu)
        assertEquals(0.5, shoesBetween.lowerDiff, 0.000001)
        assertEquals(0.5, shoesBetween.upperDiff, 0.000001)
    }

    @Test
    fun `ninguna fila inventada se queda sin centímetros`() {
        SizeKind.entries.forEach { kind ->
            SizeAudience.entries.forEach { audience ->
                val rows = SizeCharts.rows(kind, audience)
                assertTrue("Sin filas para $kind/$audience", rows.isNotEmpty())
                rows.forEach { row ->
                    assertTrue("Fila sin cm: $row", row.cm > 0.0)
                    assertTrue("Fila sin EU: $row", row.eu.isNotBlank())
                    assertEquals("Filas repetidas en $kind/$audience", rows.size, rows.distinct().size)
                }
            }
        }
    }
}
