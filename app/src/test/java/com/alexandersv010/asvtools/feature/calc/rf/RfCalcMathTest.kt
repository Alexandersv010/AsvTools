package com.alexandersv010.asvtools.feature.calc.rf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fórmulas de RF y electrónica: valores conocidos, límites y pasos. */
class RfCalcMathTest {

    private fun assertNear(expected: Double, actual: Double, delta: Double = 1e-6) {
        assertEquals(expected, actual, delta)
    }

    @Test
    fun `parsea numeros libres con coma o punto y rechaza textos`() {
        assertNear(2400.0, RfCalcMath.parseNumber("2400")!!)
        assertNear(2.4, RfCalcMath.parseNumber("2,4")!!)
        assertNear(-10.0, RfCalcMath.parseNumber(" -10 ")!!)
        assertNull(RfCalcMath.parseNumber(""))
        assertNull(RfCalcMath.parseNumber("abc"))
        assertNull(RfCalcMath.parseNumber("1,2,3"))
        assertNull(RfCalcMath.parseNumber("NaN"))
        assertNull(RfCalcMath.parseNumber("Infinity"))
    }

    @Test
    fun `longitud de onda y fracciones a 100 mhz`() {
        val result = RfCalcMath.wavelength(100.0)!!
        assertNear(2.99792458, result.wavelengthM)
        assertNear(1.49896229, result.halfM)
        assertNear(0.749481145, result.quarterM)
    }

    @Test
    fun `longitud de onda a 2400 mhz y valores no validos`() {
        val result = RfCalcMath.wavelength(2400.0)!!
        assertNear(0.124913524, result.wavelengthM, 1e-9)
        assertNull(RfCalcMath.wavelength(0.0))
        assertNull(RfCalcMath.wavelength(-2400.0))
        assertNull(RfCalcMath.wavelength(Double.NaN))
    }

    @Test
    fun `pierde 100 db en espacio libre a 2400 mhz y 1 km`() {
        val result = RfCalcMath.fspl(2400.0, 1.0)!!
        assertNear(0.0, result.distanceTermDb)
        assertNear(67.604225, result.frequencyTermDb, 1e-4)
        assertNear(
            result.distanceTermDb + result.frequencyTermDb + RfCalcMath.FSPL_CONSTANT_DB,
            result.fsplDb,
        )
        assertNear(100.052025, result.fsplDb, 1e-3)
        assertNull(RfCalcMath.fspl(0.0, 1.0))
        assertNull(RfCalcMath.fspl(2400.0, 0.0))
        assertNull(RfCalcMath.fspl(-1.0, 1.0))
    }

    @Test
    fun `la perdida sube 20 db al multiplicar la distancia por 10`() {
        val base = RfCalcMath.fspl(2400.0, 1.0)!!.fsplDb
        val longer = RfCalcMath.fspl(2400.0, 10.0)!!.fsplDb
        val higher = RfCalcMath.fspl(5800.0, 1.0)!!.fsplDb
        assertNear(base + 20.0, longer, 1e-6)
        assertTrue(higher > base)
        assertTrue(longer > base)
    }

    @Test
    fun `convierte dbm y mw en los dos sentidos`() {
        assertNear(0.0, RfCalcMath.mwToDbm(1.0)!!)
        assertNear(20.0, RfCalcMath.mwToDbm(100.0)!!)
        assertNear(-10.0, RfCalcMath.mwToDbm(0.1)!!)
        assertNear(1.0, RfCalcMath.dbmToMw(0.0)!!)
        assertNear(1000.0, RfCalcMath.dbmToMw(30.0)!!)
        assertNear(0.1, RfCalcMath.dbmToMw(-10.0)!!)
        assertNull(RfCalcMath.mwToDbm(0.0))
        assertNull(RfCalcMath.mwToDbm(-5.0))
        assertNull(RfCalcMath.dbmToMw(Double.NaN))
    }

    @Test
    fun `divisor de tension con dos resistencias`() {
        val result = RfCalcMath.voltageDivider(12.0, 10_000.0, 4_700.0)!!
        assertNear(14_700.0, result.totalResistance)
        assertNear(12.0 / 14_700.0, result.currentA, 1e-9)
        assertNear(12.0 * 4_700.0 / 14_700.0, result.voltageOut, 1e-9)
        assertNull(RfCalcMath.voltageDivider(-1.0, 1000.0, 1000.0))
        assertNull(RfCalcMath.voltageDivider(5.0, 0.0, 1000.0))
        assertNull(RfCalcMath.voltageDivider(5.0, 1000.0, -1.0))
        val zero = RfCalcMath.voltageDivider(5.0, 1000.0, 0.0)!!
        assertNear(0.0, zero.voltageOut)
    }

    @Test
    fun `resistencia de led y potencia disipada`() {
        val result = RfCalcMath.ledResistor(5.0, 2.0, 0.02)!!
        assertNear(3.0, result.dropV)
        assertNear(150.0, result.resistanceOhm)
        assertNear(0.06, result.resistorPowerW)
        assertNull(RfCalcMath.ledResistor(2.0, 2.0, 0.02))
        assertNull(RfCalcMath.ledResistor(1.0, 2.0, 0.02))
        assertNull(RfCalcMath.ledResistor(5.0, 2.0, 0.0))
        assertNull(RfCalcMath.ledResistor(5.0, -1.0, 0.02))
        assertNull(RfCalcMath.ledResistor(0.0, 0.0, 0.02))
    }

    @Test
    fun `resultados con formula y pasos en espanol`() {
        val wave = RfCalcMath.wavelengthResult(2400.0)!!
        assertTrue(wave.formula.contains("λ = c / f"))
        assertEquals("12,49 cm", wave.rows[0].value)
        assertEquals("6,25 cm", wave.rows[1].value)
        assertEquals("3,12 cm", wave.rows[2].value)
        assertEquals(3, wave.steps.size)

        val fspl = RfCalcMath.fsplResult(2400.0, 1.0)!!
        assertEquals("100,05 dB", fspl.rows[0].value)
        assertTrue(fspl.steps.last().contains("32,4478"))

        val mw = RfCalcMath.dbmMwResultFromMw(100.0)!!
        assertEquals("100 mW", mw.rows[0].value)
        assertEquals("20 dBm", mw.rows[1].value)

        val dbm = RfCalcMath.dbmMwResultFromDbm(-10.0)!!
        assertEquals("0,1 mW", dbm.rows[0].value)
        assertEquals("-10 dBm", dbm.rows[1].value)

        val divider = RfCalcMath.dividerResult(12.0, 10_000.0, 4_700.0)!!
        assertEquals("14,7 kΩ", divider.rows[0].value)
        assertEquals("0,816 mA", divider.rows[1].value)
        assertEquals("3,837 V", divider.rows[2].value)

        val led = RfCalcMath.ledResult(5.0, 2.0, 0.02)!!
        assertEquals("3 V", led.rows[0].value)
        assertEquals("150 Ω", led.rows[1].value)
        assertEquals("60 mW", led.rows[2].value)

        assertNull(RfCalcMath.wavelengthResult(0.0))
        assertNull(RfCalcMath.fsplResult(2400.0, 0.0))
        assertNull(RfCalcMath.dbmMwResultFromMw(0.0))
        assertNull(RfCalcMath.dbmMwResultFromDbm(Double.NaN))
        assertNull(RfCalcMath.dividerResult(12.0, 0.0, 1000.0))
        assertNull(RfCalcMath.ledResult(2.0, 2.0, 0.02))
    }
}
