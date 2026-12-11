package com.alexandersv010.asvtools.feature.device.benchmark

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Nota, referencia y comparación del benchmark. */
class BenchmarkMathTest {

    @Test
    fun `las operaciones por segundo usan milisegundos`() {
        assertEquals(10_000.0, opsPerSecond(1_000, 100), 0.001)
        assertEquals(0.0, opsPerSecond(0, 100), 0.001)
        assertEquals(0.0, opsPerSecond(1_000, 0), 0.001)
    }

    @Test
    fun `llegar a la referencia da 250 puntos`() {
        assertEquals(250, componentScore(REFERENCE_MATH_OPS, REFERENCE_MATH_OPS))
        assertEquals(125, componentScore(REFERENCE_MATH_OPS / 2, REFERENCE_MATH_OPS))
    }

    @Test
    fun `una prueba enorme no pasa de 250 puntos`() {
        assertEquals(250, componentScore(REFERENCE_MATH_OPS * 10, REFERENCE_MATH_OPS))
        assertEquals(0, componentScore(-1.0, REFERENCE_MATH_OPS))
    }

    @Test
    fun `la nota maxima es mil`() {
        val score = benchmarkScore(
            REFERENCE_MATH_OPS,
            REFERENCE_SORT_OPS,
            REFERENCE_HASH_MBPS,
            REFERENCE_RAM_MBPS,
        )

        assertEquals(1_000, score)
    }

    @Test
    fun `las etiquetas cubren todos los tramos`() {
        assertEquals("Muy rápido", scoreLabel(900))
        assertEquals("Rápido", scoreLabel(650))
        assertEquals("Normal", scoreLabel(450))
        assertEquals("Lento", scoreLabel(250))
        assertEquals("Muy lento", scoreLabel(50))
    }

    @Test
    fun `la comparacion porcentual usa la nota anterior`() {
        assertEquals(10, scoreChangePercent(110, 100))
        assertEquals(-10, scoreChangePercent(90, 100))
        assertEquals(0, scoreChangePercent(100, 100))
        assertNull(scoreChangePercent(100, null))
        assertNull(scoreChangePercent(100, 0))
    }

    @Test
    fun `la diferencia se muestra con signo`() {
        assertEquals("+8 %", formatScoreChange(8))
        assertEquals("-3 %", formatScoreChange(-3))
        assertEquals("Igual", formatScoreChange(0))
        assertEquals("Sin ejecución anterior", formatScoreChange(null))
    }

    @Test
    fun `la velocidad de memoria se redondea`() {
        assertEquals("2.000 MB/s", formatMemorySpeed(2_000.4))
    }
}
