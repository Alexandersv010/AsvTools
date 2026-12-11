package com.alexandersv010.asvtools.feature.system.screentest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Colores planos, contraste y conteo de dedos. */
class ScreenTestMathTest {

    @Test
    fun `hay seis colores planos con rojo al principio y gris al final`() {
        assertEquals(6, SCREEN_TEST_COLORS.size)
        assertEquals(0xFFFF0000, SCREEN_TEST_COLORS.first())
        assertEquals(0xFF808080, SCREEN_TEST_COLORS.last())
        assertTrue(SCREEN_TEST_COLORS.contains(0xFFFFFFFF))
        assertTrue(SCREEN_TEST_COLORS.contains(0xFF000000))
    }

    @Test
    fun `el texto se elige por el brillo del fondo`() {
        assertTrue(isLightColor(0xFFFFFFFF))
        assertFalse(isLightColor(0xFF000000))
        assertFalse(isLightColor(0xFFFF0000))
        assertTrue(isLightColor(0xFF00FF00))
    }

    @Test
    fun `el índice avanza y termina en nulo`() {
        assertEquals(1, nextColorIndex(0))
        assertEquals(5, nextColorIndex(4))
        assertNull(nextColorIndex(5))
    }

    @Test
    fun `el máximo de dedos nunca baja`() {
        var state = TouchState()
        state = state.withPointers(setOf(1L, 2L, 3L))
        assertEquals(3, state.maxPointers)
        state = state.withPointers(setOf(2L))
        assertEquals(1, state.activePointers.size)
        assertEquals(3, state.maxPointers)
    }
}
