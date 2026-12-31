package com.alexandersv010.asvtools.feature.sensors.metaldetector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Magnitud, referencia, niveles, umbral, aviso con hiséresis y curva de 60 s. */
class MetalDetectorMathTest {

    @Test
    fun `la magnitud total usa las tres componentes`() {
        assertEquals(5.0, MetalDetectorMath.magnitude(3f, 4f, 0f), 0.001)
        assertEquals(0.0, MetalDetectorMath.magnitude(0f, 0f, 0f), 0.001)
        assertEquals(0.0, MetalDetectorMath.magnitude(Float.NaN, 1f, 1f), 0.001)
    }

    @Test
    fun `la referencia resta el campo tomado como cero sin dar negativos`() {
        assertEquals(60.0, MetalDetectorMath.delta(60.0, null), 0.001)
        assertEquals(15.0, MetalDetectorMath.delta(60.0, 45.0), 0.001)
        assertEquals(0.0, MetalDetectorMath.delta(40.0, 45.0), 0.001)
        assertEquals(0.0, MetalDetectorMath.delta(45.0, 45.0), 0.001)
    }

    @Test
    fun `los niveles nada cerca y muy cerca dependen del umbral`() {
        assertEquals(MetalProximity.NONE, MetalDetectorMath.proximity(59.9, 60.0))
        assertEquals(MetalProximity.NEAR, MetalDetectorMath.proximity(60.0, 60.0))
        assertEquals(MetalProximity.NEAR, MetalDetectorMath.proximity(119.9, 60.0))
        assertEquals(MetalProximity.VERY_NEAR, MetalDetectorMath.proximity(120.0, 60.0))
        assertEquals(MetalProximity.NONE, MetalDetectorMath.proximity(100.0, 0.0))
        assertEquals(0.5f, MetalDetectorMath.levelFraction(60.0, 60.0), 0.001f)
        assertEquals(1f, MetalDetectorMath.levelFraction(500.0, 60.0), 0.001f)
        assertEquals(0f, MetalDetectorMath.levelFraction(10.0, 0.0), 0.001f)
    }

    @Test
    fun `el umbral se ajusta en pasos de cinco entre cinco y doscientos`() {
        assertEquals(5.0, MetalDetectorMath.thresholdFromFraction(0f), 0.001)
        assertEquals(200.0, MetalDetectorMath.thresholdFromFraction(1f), 0.001)
        assertEquals(105.0, MetalDetectorMath.thresholdFromFraction(0.5f), 0.001)
        assertEquals(100.0, MetalDetectorMath.thresholdFromFraction(0.48f), 0.001)
        assertEquals(0.0, MetalDetectorMath.thresholdFraction(5.0), 0.001)
        assertEquals(1.0, MetalDetectorMath.thresholdFraction(500.0), 0.001)
        assertEquals(MetalDetectorMath.DEFAULT_THRESHOLD_UT, MetalDetectorMath.thresholdFromFraction(Float.NaN), 0.001)
    }

    @Test
    fun `el aviso salta al cruzar el umbral y se rearma con histeresis`() {
        val first = MetalDetectorMath.evaluateAlert(deltaUt = 10.0, thresholdUt = 60.0, armed = true)
        assertFalse(first.trigger)
        assertTrue(first.nextArmed)

        val trigger = MetalDetectorMath.evaluateAlert(deltaUt = 60.0, thresholdUt = 60.0, armed = true)
        assertTrue(trigger.trigger)
        assertFalse(trigger.nextArmed)

        val stillHigh = MetalDetectorMath.evaluateAlert(deltaUt = 55.0, thresholdUt = 60.0, armed = false)
        assertFalse(stillHigh.trigger)
        assertFalse(stillHigh.nextArmed)

        val rearm = MetalDetectorMath.evaluateAlert(deltaUt = 40.0, thresholdUt = 60.0, armed = false)
        assertFalse(rearm.trigger)
        assertTrue(rearm.nextArmed)

        val noRepeat = MetalDetectorMath.evaluateAlert(deltaUt = 75.0, thresholdUt = 60.0, armed = false)
        assertFalse(noRepeat.trigger)
        assertFalse(noRepeat.nextArmed)
    }

    @Test
    fun `la curva conserva solo los ultimos sesenta segundos`() {
        val samples = listOf(
            MetalSample(0L, 5f),
            MetalSample(10_000L, 8f),
            MetalSample(40_000L, 12f),
            MetalSample(61_000L, 20f),
        )
        val trimmed = MetalDetectorMath.trimSamples(samples, nowMs = 65_000L)
        assertEquals(listOf(10_000L, 40_000L, 61_000L), trimmed.map { it.timestamp })
        assertTrue(MetalDetectorMath.trimSamples(emptyList(), 65_000L).isEmpty())
    }

    @Test
    fun `los valores se escriben con coma decimal y microteslas`() {
        assertEquals("45,3 µT", MetalDetectorMath.formatMicroteslas(45.34))
        assertEquals("12,0 µT", MetalDetectorMath.formatDelta(12.0))
        assertEquals("— µT", MetalDetectorMath.formatMicroteslas(Double.NaN))
    }
}
