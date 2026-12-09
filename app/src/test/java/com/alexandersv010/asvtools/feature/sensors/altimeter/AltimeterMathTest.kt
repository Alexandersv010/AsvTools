package com.alexandersv010.asvtools.feature.sensors.altimeter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AltimeterMathTest {

    private val now = 1_700_000_000_000L
    private val minute = 60_000L

    @Test
    fun `la presion estandar da altitud cero`() {
        assertEquals(
            0.0,
            AltimeterMath.altitudeFromPressure(AltimeterMath.STANDARD_SEA_LEVEL_HPA),
            0.01,
        )
    }

    @Test
    fun `a 500 hPa la altitud ronda los 5575 metros`() {
        val altitude = AltimeterMath.altitudeFromPressure(500.0)

        assertEquals(5575.0, altitude, 75.0)
    }

    @Test
    fun `a 1000 hPa la altitud ronda los 111 metros`() {
        val altitude = AltimeterMath.altitudeFromPressure(1000.0)

        assertEquals(111.0, altitude, 6.0)
    }

    @Test
    fun `una presion no valida devuelve cero`() {
        assertEquals(0.0, AltimeterMath.altitudeFromPressure(0.0), 0.0)
        assertEquals(0.0, AltimeterMath.altitudeFromPressure(Double.NaN), 0.0)
        assertEquals(
            0.0,
            AltimeterMath.altitudeFromPressure(1013.25, seaLevelHpa = 5000.0),
            0.0,
        )
    }

    @Test
    fun `la validacion de presion usa el rango fisico`() {
        assertTrue(AltimeterMath.isValidPressure(300.0))
        assertTrue(AltimeterMath.isValidPressure(1013.25))
        assertFalse(AltimeterMath.isValidPressure(299.9))
        assertFalse(AltimeterMath.isValidPressure(1100.1))
        assertFalse(AltimeterMath.isValidPressure(Double.NaN))
    }

    @Test
    fun `1013 coma 25 hPa son 760 mmHg`() {
        assertEquals(760.0, AltimeterMath.toMmHg(1013.25), 0.1)
    }

    @Test
    fun `la presion a nivel del mar da cero metros`() {
        assertEquals(1013.25, AltimeterMath.pressureAtAltitude(0.0), 0.01)
    }

    @Test
    fun `a 1200 metros la presion baja de 880 hPa`() {
        val pressure = AltimeterMath.pressureAtAltitude(1200.0)

        assertEquals(877.0, pressure, 8.0)
    }

    @Test
    fun `la referencia calculada con el GPS recupera la presion de partida`() {
        val targetAltitude = 1200.0
        val currentPressure = AltimeterMath.pressureAtAltitude(targetAltitude)

        val reference = AltimeterMath.referencePressureForAltitude(
            currentPressureHpa = currentPressure,
            targetAltitudeM = targetAltitude,
        )

        assertEquals(1013.25, reference, 0.5)
    }

    @Test
    fun `una caida de 1 hPa en 10 minutos es tormenta`() {
        val samples = listOf(
            PressureSample(now - 10 * minute, 1013.25),
            PressureSample(now, 1012.25),
        )

        assertEquals(PressureTrend.STORM, AltimeterMath.trendFromSamples(samples, now))
    }

    @Test
    fun `una caida lenta es bajada`() {
        val samples = listOf(
            PressureSample(now - 10 * minute, 1013.25),
            PressureSample(now, 1012.85),
        )

        assertEquals(PressureTrend.FALLING, AltimeterMath.trendFromSamples(samples, now))
    }

    @Test
    fun `una subida clara es subida`() {
        val samples = listOf(
            PressureSample(now - 10 * minute, 1013.00),
            PressureSample(now, 1013.50),
        )

        assertEquals(PressureTrend.RISING, AltimeterMath.trendFromSamples(samples, now))
    }

    @Test
    fun `un cambio minimo es estable`() {
        val samples = listOf(
            PressureSample(now - 10 * minute, 1013.20),
            PressureSample(now, 1013.25),
        )

        assertEquals(PressureTrend.STEADY, AltimeterMath.trendFromSamples(samples, now))
    }

    @Test
    fun `las muestras viejas no cuentan para la tendencia`() {
        val samples = listOf(
            PressureSample(now - 20 * minute, 1000.0),
            PressureSample(now - 5 * minute, 1013.20),
            PressureSample(now, 1013.25),
        )

        assertEquals(PressureTrend.STEADY, AltimeterMath.trendFromSamples(samples, now))
    }

    @Test
    fun `sin datos suficientes no hay tendencia ni tasa`() {
        val samples = listOf(PressureSample(now, 1013.25))

        assertEquals(PressureTrend.STEADY, AltimeterMath.trendFromSamples(samples, now))
        assertNull(AltimeterMath.trendRatePerHour(samples, now))
    }

    @Test
    fun `la tasa se calcula por hora`() {
        val samples = listOf(
            PressureSample(now - 10 * minute, 1013.25),
            PressureSample(now, 1012.25),
        )

        assertEquals(-6.0, AltimeterMath.trendRatePerHour(samples, now) ?: 0.0, 0.01)
    }

    @Test
    fun `el texto de presion usa coma y una decimal con unidad`() {
        assertEquals("1013,3 hPa", AltimeterMath.formatHpa(1013.26))
        assertEquals("760,0 mmHg", AltimeterMath.formatMmHg(1013.25))
        assertEquals("1234 m", AltimeterMath.formatAltitude(1234.4))
    }

    @Test
    fun `el valor editable usa dos decimales y coma`() {
        assertEquals("1013,25", AltimeterMath.formatHpaValue(1013.25))
    }

    @Test
    fun `la lectura del campo acepta coma o punto`() {
        assertEquals(1013.25, AltimeterMath.parsePressure("1013,25") ?: 0.0, 0.001)
        assertEquals(1013.25, AltimeterMath.parsePressure(" 1013.25 ") ?: 0.0, 0.001)
        assertNull(AltimeterMath.parsePressure("no es un número"))
    }

    @Test
    fun `la tasa de tendencia se muestra sin signo`() {
        assertEquals("6,0 hPa/h", AltimeterMath.formatTrendRate(-6.0))
        assertNull(AltimeterMath.formatTrendRate(null))
        assertNull(AltimeterMath.formatTrendRate(Double.NaN))
    }
}
