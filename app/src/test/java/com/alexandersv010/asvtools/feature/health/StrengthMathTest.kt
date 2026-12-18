package com.alexandersv010.asvtools.feature.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del 1RM, la tabla de porcentajes y los discos. */
class StrengthMathTest {

    @Test
    fun `Epley y Brzycki dan valores conocidos`() {
        assertEquals(116.666, StrengthMath.epley(100.0, 5), 0.01)
        assertEquals(112.5, StrengthMath.brzycki(100.0, 5), 0.01)
        assertEquals(114.5, StrengthMath.averageEstimate(100.0, 5), 0.0)
    }

    @Test
    fun `con una repeticion las dos formulas se acercan al peso`() {
        assertEquals(82.666, StrengthMath.epley(80.0, 1), 0.01)
        assertEquals(80.0, StrengthMath.brzycki(80.0, 1), 0.01)
    }

    @Test
    fun `sin peso el resultado es cero`() {
        assertEquals(0.0, StrengthMath.epley(0.0, 5), 0.0)
        assertEquals(0.0, StrengthMath.brzycki(-10.0, 5), 0.0)
    }

    @Test
    fun `la tabla va del 50 al 100 por ciento en once filas`() {
        val table = StrengthMath.percentTable(100.0)

        assertEquals(11, table.size)
        assertEquals(50, table.first().percent)
        assertEquals(50.0, table.first().weightKg, 0.0)
        assertEquals(100, table.last().percent)
        assertEquals(100.0, table.last().weightKg, 0.0)
        assertTrue(table.all { row -> row.percent % 5 == 0 })
    }

    @Test
    fun `los discos por lado llegan al objetivo`() {
        assertEquals(listOf(25.0, 15.0), StrengthMath.platesPerSide(100.0, 20.0))
        assertEquals(listOf(25.0, 25.0), StrengthMath.platesPerSide(120.0, 20.0))
        assertEquals(listOf(1.25), StrengthMath.platesPerSide(22.5, 20.0))
    }

    @Test
    fun `solo la barra no lleva discos`() {
        assertTrue(StrengthMath.platesPerSide(20.0, 20.0).orEmpty().isEmpty())
        assertTrue(StrengthMath.platesPerSide(15.0, 20.0).orEmpty().isEmpty())
    }

    @Test
    fun `un objetivo imposible devuelve null`() {
        assertNull(StrengthMath.platesPerSide(20.5, 20.0))
    }

    @Test
    fun `el peso para unas reps baja la carga`() {
        assertEquals(85.71, StrengthMath.weightForReps(100.0, 5), 0.01)
        assertEquals(100.0, StrengthMath.weightForReps(100.0, 0), 100.0)
        assertEquals(0.0, StrengthMath.weightForReps(0.0, 5), 0.0)
    }

    @Test
    fun `la barra escrita a mano sugiere la estandar mas cercana`() {
        assertEquals(20.0, StrengthMath.nearestBar(18.0), 0.0)
        assertEquals(15.0, StrengthMath.nearestBar(13.0), 0.0)
        assertEquals(5.0, StrengthMath.nearestBar(4.0), 0.0)
        assertEquals(20.0, StrengthMath.nearestBar(20.0), 0.0)
    }

    @Test
    fun `pesos montables mas cercanos cuando el objetivo no es exacto`() {
        val bounds = StrengthMath.nearestLoads(100.3, 20.0)!!
        assertEquals(100.0, bounds.first, 0.000001)
        assertEquals(102.5, bounds.second, 0.000001)
        assertTrue(StrengthMath.platesPerSide(bounds.first, 20.0) != null)
        assertTrue(StrengthMath.platesPerSide(bounds.second, 20.0) != null)

        val exact = StrengthMath.nearestLoads(100.0, 20.0)!!
        assertEquals(100.0, exact.first, 0.000001)
        assertEquals(100.0, exact.second, 0.000001)

        assertNull(StrengthMath.nearestLoads(20.0, 20.0))
        assertNull(StrengthMath.nearestLoads(15.0, 20.0))
    }

    @Test
    fun `los discos se escriben con coma`() {
        assertEquals("25 + 15 + 2,5", StrengthMath.formatPlates(listOf(25.0, 15.0, 2.5)))
    }
}
