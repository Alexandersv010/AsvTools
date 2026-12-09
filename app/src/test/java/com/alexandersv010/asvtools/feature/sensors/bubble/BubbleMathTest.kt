package com.alexandersv010.asvtools.feature.sensors.bubble

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BubbleMathTest {

    @Test
    fun `movil plano devuelve cero en los dos ejes`() {
        val reading = BubbleMath.tiltFromAcceleration(0f, 0f, BubbleMath.GRAVITY)

        assertEquals(0f, reading.pitchDegrees, 0.01f)
        assertEquals(0f, reading.rollDegrees, 0.01f)
    }

    @Test
    fun `lado derecho abajo da 90 grados en el eje X`() {
        val reading = BubbleMath.tiltFromAcceleration(BubbleMath.GRAVITY, 0f, 0f)

        assertEquals(90f, reading.rollDegrees, 0.01f)
        assertEquals(0f, reading.pitchDegrees, 0.01f)
    }

    @Test
    fun `borde superior abajo da 90 grados en el eje Y`() {
        val reading = BubbleMath.tiltFromAcceleration(0f, BubbleMath.GRAVITY, 0f)

        assertEquals(90f, reading.pitchDegrees, 0.01f)
        assertEquals(0f, reading.rollDegrees, 0.01f)
    }

    @Test
    fun `una inclinacion de 45 grados se reparte igual entre los dos ejes`() {
        val half = BubbleMath.GRAVITY * 0.70710678f
        val reading = BubbleMath.tiltFromAcceleration(half, half, 0f)

        assertEquals(45f, reading.rollDegrees, 0.01f)
        assertEquals(45f, reading.pitchDegrees, 0.01f)
    }

    @Test
    fun `un vector nulo no rompe la lectura`() {
        val reading = BubbleMath.tiltFromAcceleration(0f, 0f, 0f)

        assertEquals(0f, reading.pitchDegrees, 0f)
        assertEquals(0f, reading.rollDegrees, 0f)
    }

    @Test
    fun `la inclinacion total es cero plano y 90 de canto`() {
        assertEquals(0f, BubbleMath.totalTiltDegrees(0f, 0f, BubbleMath.GRAVITY), 0.01f)
        assertEquals(90f, BubbleMath.totalTiltDegrees(0f, BubbleMath.GRAVITY, 0f), 0.01f)
    }

    @Test
    fun `el cero guardado se resta de la lectura`() {
        val reading = TiltReading(pitchDegrees = 4f, rollDegrees = -3f)
        val zero = TiltReading(pitchDegrees = 1f, rollDegrees = -1f)

        val adjusted = BubbleMath.applyZero(reading, zero)

        assertEquals(3f, adjusted.pitchDegrees, 0.001f)
        assertEquals(-2f, adjusted.rollDegrees, 0.001f)
    }

    @Test
    fun `esta centrada dentro de la tolerancia`() {
        val reading = TiltReading(pitchDegrees = 0.5f, rollDegrees = -0.4f)

        assertTrue(BubbleMath.isCentered(reading, toleranceDegrees = 0.8f))
    }

    @Test
    fun `no esta centrada fuera de la tolerancia`() {
        val reading = TiltReading(pitchDegrees = 0.5f, rollDegrees = 1.3f)

        assertFalse(BubbleMath.isCentered(reading, toleranceDegrees = 0.8f))
    }

    @Test
    fun `la burbuja esta en el centro con lectura cero`() {
        val point = BubbleMath.bubblePoint(TiltReading(0f, 0f))

        assertEquals(0f, point.x, 0.001f)
        assertEquals(0f, point.y, 0.001f)
    }

    @Test
    fun `la burbuja se mueve al lado contrario de la inclinacion`() {
        val point = BubbleMath.bubblePoint(
            TiltReading(pitchDegrees = 3f, rollDegrees = 4f),
            maxAngleDegrees = 10f,
        )

        assertEquals(-0.4f, point.x, 0.001f)
        assertEquals(-0.3f, point.y, 0.001f)
    }

    @Test
    fun `la burbuja se queda en el borde con mucha inclinacion`() {
        val point = BubbleMath.bubblePoint(
            TiltReading(pitchDegrees = 40f, rollDegrees = -60f),
            maxAngleDegrees = 10f,
        )

        assertEquals(1f, point.x, 0.001f)
        assertEquals(-1f, point.y, 0.001f)
    }

    @Test
    fun `mas sensibilidad da una tolerancia mayor`() {
        val tolerances = (BubbleMath.MIN_SENSITIVITY..BubbleMath.MAX_SENSITIVITY)
            .map(BubbleMath::sensitivityTolerance)

        assertTrue(tolerances.zipWithNext().all { (first, second) -> second > first })
        assertEquals(0.3f, BubbleMath.sensitivityTolerance(1), 0.001f)
        assertEquals(2.0f, BubbleMath.sensitivityTolerance(5), 0.001f)
    }

    @Test
    fun `la sensibilidad fuera de rango usa el limite`() {
        assertEquals(
            BubbleMath.sensitivityTolerance(BubbleMath.MIN_SENSITIVITY),
            BubbleMath.sensitivityTolerance(-10),
        )
        assertEquals(
            BubbleMath.sensitivityTolerance(BubbleMath.MAX_SENSITIVITY),
            BubbleMath.sensitivityTolerance(99),
        )
    }

    @Test
    fun `mas sensibilidad amortigua menos`() {
        val alphas = (BubbleMath.MIN_SENSITIVITY..BubbleMath.MAX_SENSITIVITY)
            .map(BubbleMath::sensitivityAlpha)

        assertTrue(alphas.zipWithNext().all { (first, second) -> second > first })
    }

    @Test
    fun `la etiqueta usa coma decimal y un decimal`() {
        assertEquals("12,3°", BubbleMath.formatDegrees(12.34f))
        assertEquals("0,0°", BubbleMath.formatDegrees(0f))
        assertEquals("-4,0°", BubbleMath.formatDegrees(-4.04f))
    }

    @Test
    fun `la etiqueta ignora valores no finitos`() {
        assertEquals("0,0°", BubbleMath.formatDegrees(Float.NaN))
        assertEquals("0,0°", BubbleMath.formatDegrees(Float.POSITIVE_INFINITY))
    }

    @Test
    fun `un angulo fuera de rango se recorta`() {
        assertEquals(90f, BubbleMath.normalizeTilt(120f), 0f)
        assertEquals(-90f, BubbleMath.normalizeTilt(-120f), 0f)
        assertEquals(0f, BubbleMath.normalizeTilt(Float.NaN), 0f)
    }
}
