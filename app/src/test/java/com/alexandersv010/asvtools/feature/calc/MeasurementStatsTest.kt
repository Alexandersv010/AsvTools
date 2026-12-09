package com.alexandersv010.asvtools.feature.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Estadísticas compartidas por el sonómetro y el medidor de luz. */
class MeasurementStatsTest {

    @Test
    fun `sin muestras el resumen está vacío`() {
        val snapshot = MeasurementStats().snapshot()
        assertTrue(snapshot.isEmpty)
        assertEquals(0, snapshot.count)
        assertNull(snapshot.minimum)
        assertNull(snapshot.mean)
        assertNull(snapshot.maximum)
        assertNull(snapshot.peak)
    }

    @Test
    fun `calcula mínimo, media, máximo y pico`() {
        val stats = MeasurementStats()
        stats.add(10.0)
        stats.add(20.0)
        stats.add(30.0)

        val snapshot = stats.snapshot()
        assertEquals(10.0, snapshot.minimum!!, 0.000001)
        assertEquals(20.0, snapshot.mean!!, 0.000001)
        assertEquals(30.0, snapshot.maximum!!, 0.000001)
        assertEquals(30.0, snapshot.peak!!, 0.000001)
        assertEquals(3, snapshot.count)
    }

    @Test
    fun `el pico puede superar al máximo de los bloques`() {
        val stats = MeasurementStats()
        stats.add(40.0, peakValue = 70.0)
        stats.add(50.0, peakValue = 62.0)

        val snapshot = stats.snapshot()
        assertEquals(50.0, snapshot.maximum!!, 0.000001)
        assertEquals(70.0, snapshot.peak!!, 0.000001)
        assertEquals(45.0, snapshot.mean!!, 0.000001)
    }

    @Test
    fun `reiniciar deja el resumen vacío`() {
        val stats = MeasurementStats()
        stats.add(10.0)
        stats.add(20.0)
        stats.reset()

        val snapshot = stats.snapshot()
        assertTrue(snapshot.isEmpty)
        assertEquals(0, snapshot.count)
    }

    @Test
    fun `ignora valores no finitos`() {
        val stats = MeasurementStats()
        stats.add(Double.NaN)
        stats.add(Double.POSITIVE_INFINITY)
        assertTrue(stats.snapshot().isEmpty)

        stats.add(5.0)
        assertEquals(1, stats.snapshot().count)
        assertEquals(5.0, stats.snapshot().mean!!, 0.000001)
    }
}
