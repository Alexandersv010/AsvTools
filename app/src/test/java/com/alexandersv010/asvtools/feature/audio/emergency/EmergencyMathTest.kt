package com.alexandersv010.asvtools.feature.audio.emergency

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Frecuencia de la sirena: subida, bajada, ciclos y límites. */
class EmergencyMathTest {

    @Test
    fun `la sirena empieza en el tono bajo`() {
        assertEquals(600.0, sirenFrequencyAt(0.0), 0.001)
        assertEquals(600.0, sirenFrequencyAt(-3.0), 0.001)
    }

    @Test
    fun `la sirena sube hasta el tono alto en medio ciclo`() {
        assertEquals(1_050.0, sirenFrequencyAt(1.0), 0.001)
        assertEquals(1_500.0, sirenFrequencyAt(2.0), 0.001)
    }

    @Test
    fun `la sirena baja en la segunda mitad del ciclo`() {
        assertEquals(1_050.0, sirenFrequencyAt(3.0), 0.001)
        assertEquals(600.0, sirenFrequencyAt(4.0), 0.001)
        assertEquals(600.0, sirenFrequencyAt(8.0), 0.001)
    }

    @Test
    fun `un ciclo cero o negativo no divide por cero`() {
        assertEquals(600.0, sirenFrequencyAt(1.0, cycleSeconds = 0.0), 0.001)
        assertEquals(600.0, sirenFrequencyAt(1.0, cycleSeconds = -2.0), 0.001)
    }

    @Test
    fun `un tiempo no finito se trata como el inicio`() {
        assertEquals(600.0, sirenFrequencyAt(Double.NaN), 0.001)
        assertEquals(600.0, sirenFrequencyAt(Double.POSITIVE_INFINITY), 0.001)
    }

    @Test
    fun `las frecuencias se recortan al rango audible`() {
        assertEquals(20.0, sirenFrequencyAt(0.0, lowHz = 0.0, highHz = 10.0), 0.001)
        val high = sirenFrequencyAt(2.0, lowHz = 1_000.0, highHz = 50_000.0)
        assertEquals(20_000.0, high, 0.001)
    }

    @Test
    fun `el silbato es un tono agudo por encima de la sirena`() {
        assertTrue(WHISTLE_HZ > SIREN_HIGH_HZ)
        assertTrue(WHISTLE_HZ < 20_000.0)
    }
}
