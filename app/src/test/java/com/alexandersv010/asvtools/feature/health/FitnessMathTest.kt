package com.alexandersv010.asvtools.feature.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pruebas de la marcha de 6 minutos y del escalón de Harvard. */
class FitnessMathTest {

    @Test
    fun `los pasos se convierten en metros`() {
        assertEquals(700.0, FitnessMath.walkDistanceMeters(1000, 0.0), 0.001)
        assertEquals(0.0, FitnessMath.walkDistanceMeters(0, 0.0), 0.001)
    }

    @Test
    fun `la distancia a mano manda sobre los pasos`() {
        assertEquals(850.0, FitnessMath.walkDistanceMeters(1000, 850.0), 0.001)
    }

    @Test
    fun `el VO2 de la marcha sigue la formula de Ross`() {
        assertEquals(21.048, FitnessMath.walkVo2Max(700.0), 0.001)
        assertEquals(0.0, FitnessMath.walkVo2Max(0.0), 0.001)
    }

    @Test
    fun `el indice de Harvard usa las dos tomas`() {
        assertEquals(68.18, FitnessMath.harvardIndex(300, listOf(120, 100))!!, 0.01)
    }

    @Test
    fun `sin dos pulsos no hay indice`() {
        assertNull(FitnessMath.harvardIndex(300, listOf(120)))
        assertNull(FitnessMath.harvardIndex(0, listOf(120, 100)))
        assertNull(FitnessMath.harvardIndex(300, listOf(0, 0)))
    }

    @Test
    fun `la valoracion del indice cambia por tramos`() {
        assertEquals(HarvardLevel.EXCELLENT, FitnessMath.harvardLevel(95.0))
        assertEquals(HarvardLevel.GOOD, FitnessMath.harvardLevel(85.0))
        assertEquals(HarvardLevel.AVERAGE, FitnessMath.harvardLevel(60.0))
        assertEquals(HarvardLevel.LOW, FitnessMath.harvardLevel(40.0))
        assertNull(FitnessMath.harvardLevel(null))
    }
}
