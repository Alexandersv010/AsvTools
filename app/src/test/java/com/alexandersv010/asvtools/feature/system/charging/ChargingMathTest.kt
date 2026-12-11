package com.alexandersv010.asvtools.feature.system.charging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Corriente, potencia, signo, ritmo y tiempo hasta el 100 %. */
class ChargingMathTest {

    private fun sample(
        timestamp: Long,
        level: Int,
        currentMa: Double = 1_500.0,
        voltageV: Double = 4.0,
    ) = ChargeSample(
        timestamp = timestamp,
        level = level,
        currentMa = currentMa,
        voltageV = voltageV,
        temperatureC = 30.0,
    )

    @Test
    fun `los microamperios pasan a miliamperios`() {
        assertEquals(1_500.0, microAmpsToMilliAmps(1_500_000), 0.001)
        assertEquals(-250.0, microAmpsToMilliAmps(-250_000), 0.001)
        assertEquals(0.0, microAmpsToMilliAmps(0), 0.001)
    }

    @Test
    fun `la potencia usa el valor absoluto de la corriente`() {
        assertEquals(6.0, powerWatts(1_500.0, 4.0), 0.001)
        assertEquals(6.0, powerWatts(-1_500.0, 4.0), 0.001)
        assertEquals(0.0, powerWatts(1_500.0, 0.0), 0.001)
        assertEquals(0.0, powerWatts(Double.NaN, 4.0), 0.001)
    }

    @Test
    fun `la tendencia sale de dos niveles`() {
        assertEquals(CurrentTrend.UNKNOWN, trendBetween(null, 50))
        assertEquals(CurrentTrend.RISING, trendBetween(40, 41))
        assertEquals(CurrentTrend.FALLING, trendBetween(41, 40))
        assertEquals(CurrentTrend.UNKNOWN, trendBetween(40, 40))
    }

    @Test
    fun `el signo se corrige con el nivel`() {
        assertEquals(1_200.0, signedCurrentMa(-1_200.0, CurrentTrend.RISING), 0.001)
        assertEquals(-800.0, signedCurrentMa(800.0, CurrentTrend.FALLING), 0.001)
        assertEquals(500.0, signedCurrentMa(500.0, CurrentTrend.UNKNOWN), 0.001)
        assertEquals(0.0, signedCurrentMa(Double.NaN, CurrentTrend.RISING), 0.001)
    }

    @Test
    fun `se avisa solo cuando el signo cambia de verdad`() {
        assertTrue(isSignCorrected(-1_200.0, 1_200.0))
        assertTrue(isSignCorrected(800.0, -800.0))
        assertFalse(isSignCorrected(500.0, 500.0))
        assertFalse(isSignCorrected(0.0, 0.0))
    }

    @Test
    fun `el ritmo en porcentaje por hora sale de muestras reales`() {
        val samples = listOf(
            sample(timestamp = 0L, level = 40),
            sample(timestamp = 10 * 60_000L, level = 50),
        )
        assertEquals(60.0, levelRatePercentPerHour(samples) ?: 0.0, 0.001)
    }

    @Test
    fun `el ritmo necesita al menos un minuto`() {
        val shortWindow = listOf(
            sample(timestamp = 0L, level = 40),
            sample(timestamp = 30_000L, level = 41),
        )
        assertNull(levelRatePercentPerHour(shortWindow))
        assertNull(levelRatePercentPerHour(emptyList()))
        assertNull(levelRatePercentPerHour(listOf(sample(0L, 40))))
    }

    @Test
    fun `el tiempo hasta el 100 se calcula con el ritmo`() {
        assertEquals(50, minutesToFull(50, 60.0))
        assertEquals(120, minutesToFull(0, 50.0))
        assertNull(minutesToFull(100, 60.0))
        assertNull(minutesToFull(50, 0.0))
        assertNull(minutesToFull(50, -10.0))
        assertNull(minutesToFull(50, null))
    }

    @Test
    fun `la media de potencia y corriente ignora la lista vacía`() {
        val samples = listOf(
            sample(0L, 40, currentMa = 1_000.0, voltageV = 4.0),
            sample(1L, 40, currentMa = 2_000.0, voltageV = 4.0),
        )
        assertEquals(6.0, averagePowerWatts(samples) ?: 0.0, 0.001)
        assertEquals(1_500.0, averageCurrentMa(samples) ?: 0.0, 0.001)
        assertNull(averagePowerWatts(emptyList()))
        assertNull(averageCurrentMa(emptyList()))
    }

    @Test
    fun `la diferencia de potencia compara los dos tramos`() {
        val before = listOf(sample(0L, 40, currentMa = 1_000.0))
        val after = listOf(sample(1L, 40, currentMa = 2_000.0))
        assertEquals(4.0, powerDifferenceWatts(before, after) ?: 0.0, 0.001)
        assertNull(powerDifferenceWatts(emptyList(), after))
        assertNull(powerDifferenceWatts(before, emptyList()))
    }
}
