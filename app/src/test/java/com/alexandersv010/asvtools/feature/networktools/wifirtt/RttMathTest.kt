package com.alexandersv010.asvtools.feature.networktools.wifirtt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validaciones y formato de las medidas Wi-Fi RTT. */
class RttMathTest {

    @Test
    fun `formatea distancia y error con coma decimal`() {
        assertEquals("1,25 m", RttMath.formatDistance(1.25))
        assertEquals("—", RttMath.formatDistance(Double.NaN))
        assertEquals("—", RttMath.formatDistance(-1.0))
        assertEquals("—", RttMath.formatDistance(501.0))
        assertEquals("± 0,35 m", RttMath.formatStdDev(0.35))
        assertEquals("—", RttMath.formatStdDev(-0.1))
    }

    @Test
    fun `valida distancias, errores y medidas`() {
        assertTrue(RttMath.isValidDistance(0.0))
        assertTrue(RttMath.isValidDistance(12.5))
        assertFalse(RttMath.isValidDistance(Double.POSITIVE_INFINITY))
        assertTrue(RttMath.isValidStdDev(0.0))
        assertFalse(RttMath.isValidStdDev(Double.NaN))
        assertTrue(RttMath.isValidSample(RttSample(2.0, 0.2, 5, 5)))
        assertFalse(RttMath.isValidSample(RttSample(2.0, 0.2, 6, 5)))
        assertFalse(RttMath.isValidSample(RttSample(-2.0, 0.2, 1, 1)))
    }

    @Test
    fun `la media ignora las muestras invalidas`() {
        val samples = listOf(
            RttSample(1.0, 0.1, 3, 3),
            RttSample(3.0, 0.1, 3, 3),
            RttSample(Double.NaN, 0.1, 3, 3),
        )
        assertEquals(2.0, RttMath.meanDistance(samples)!!, 0.0001)
        assertNull(RttMath.meanDistance(emptyList()))
        assertNull(RttMath.meanDistance(listOf(RttSample(-1.0, 0.1, 1, 1))))
        assertEquals(kotlin.math.sqrt(1.01), RttMath.combinedStdDev(samples)!!, 0.0001)
    }

    @Test
    fun `el numero de medidas se muestra acotado y los AP tienen limite`() {
        assertEquals("5 de 5", RttMath.formatMeasurements(5, 5))
        assertEquals("3 de 3", RttMath.formatMeasurements(9, 3))
        assertEquals("2 de 4", RttMath.formatMeasurements(2, 4))
        assertEquals(10, RttMath.limitAccessPoints(25))
        assertEquals(0, RttMath.limitAccessPoints(-2))
        assertEquals(4, RttMath.limitAccessPoints(4))
    }
}
