package com.alexandersv010.asvtools.feature.calc.light

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tramos de lux, escala de la gráfica, formato y ventana de 30 segundos. */
class LightMathTest {

    @Test
    fun `los tramos de lux siguen las referencias de iluminación`() {
        assertEquals(LuxBand.NIGHT, luxBand(0.0))
        assertEquals(LuxBand.NIGHT, luxBand(9.9))
        assertEquals(LuxBand.INDOOR, luxBand(10.0))
        assertEquals(LuxBand.INDOOR, luxBand(499.0))
        assertEquals(LuxBand.OFFICE, luxBand(500.0))
        assertEquals(LuxBand.OFFICE, luxBand(999.0))
        assertEquals(LuxBand.OVERCAST, luxBand(1_000.0))
        assertEquals(LuxBand.OVERCAST, luxBand(9_999.0))
        assertEquals(LuxBand.DIRECT_SUN, luxBand(10_000.0))
        assertEquals(LuxBand.DIRECT_SUN, luxBand(100_000.0))
    }

    @Test
    fun `la gráfica usa escala logarítmica hasta 100000 lux`() {
        assertEquals(0f, luxChartFraction(1.0), 0.0001f)
        assertEquals(0.2f, luxChartFraction(10.0), 0.0001f)
        assertEquals(0.4f, luxChartFraction(100.0), 0.0001f)
        assertEquals(1f, luxChartFraction(100_000.0), 0.0001f)
        assertEquals(1f, luxChartFraction(500_000.0), 0.0001f)
        assertEquals(0f, luxChartFraction(0.0), 0.0001f)
        assertEquals(0f, luxChartFraction(-5.0), 0.0001f)
    }

    @Test
    fun `formatea lux con coma y decimales solo en valores pequeños`() {
        assertEquals("5,3", formatLux(5.25))
        assertEquals("9,9", formatLux(9.9))
        assertEquals("10", formatLux(10.0))
        assertEquals("500", formatLux(500.4))
        assertEquals("1234", formatLux(1234.4))
        assertEquals("—", formatLux(Double.NaN))
    }

    @Test
    fun `la ventana conserva solo los últimos 30 segundos`() {
        val samples = listOf(
            LightSample(lux = 1.0, elapsedMs = 0L),
            LightSample(lux = 2.0, elapsedMs = 9_999L),
            LightSample(lux = 3.0, elapsedMs = 10_000L),
            LightSample(lux = 4.0, elapsedMs = 25_000L),
            LightSample(lux = 5.0, elapsedMs = 40_000L),
        )
        val trimmed = trimLightSamples(samples, nowMs = 40_000L)
        assertEquals(listOf(3.0, 4.0, 5.0), trimmed.map { sample -> sample.lux })
    }

    @Test
    fun `la ventana vacía no falla`() {
        assertTrue(trimLightSamples(emptyList(), nowMs = 1_000L).isEmpty())
    }

    @Test
    fun `sin sensor el estado lo indica y no tiene lectura`() {
        val state = LightMeterUiState(hasSensor = false)
        assertFalse(state.hasSensor)
        assertNull(state.lux)
        assertTrue(state.stats.isEmpty)
        assertTrue(state.samples.isEmpty())
    }

    @Test
    fun `con sensor el estado empieza listo`() {
        val state = LightMeterUiState()
        assertTrue(state.hasSensor)
        assertNull(state.lux)
        assertFalse(state.isMeasuring)
    }
}
