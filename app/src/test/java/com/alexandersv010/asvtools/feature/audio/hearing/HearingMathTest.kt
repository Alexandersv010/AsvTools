package com.alexandersv010.asvtools.feature.audio.hearing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HearingMathTest {

    @Test
    fun `estado inicial con rango completo y tono de mil hercios`() {
        val state = HearingMath.initial()
        assertEquals(20.0, state.lowHz, 0.0)
        assertEquals(20_000.0, state.highHz, 0.0)
        assertEquals(1_000.0, state.currentHz, 0.0)
        assertFalse(state.done)
    }

    @Test
    fun `si lo oye sube el limite inferior y el siguiente tono`() {
        val next = HearingMath.answer(HearingMath.initial(), heard = true)
        assertEquals(1_000.0, next.lowHz, 0.0)
        assertEquals(20_000.0, next.highHz, 0.0)
        assertEquals(10_500.0, next.currentHz, 0.0)
    }

    @Test
    fun `si no lo oye baja el limite superior`() {
        val next = HearingMath.answer(HearingMath.initial(), heard = false)
        assertEquals(20.0, next.lowHz, 0.0)
        assertEquals(1_000.0, next.highHz, 0.0)
        assertEquals(510.0, next.currentHz, 0.0)
    }

    @Test
    fun `la busqueda termina cuando el margen baja de cincuenta hercios`() {
        var state = HearingMath.initial()
        repeat(20) { state = HearingMath.answer(state, heard = true) }
        assertTrue(state.done)
        assertEquals(state.lowHz, state.resultHz, 0.0)
        val frozen = HearingMath.answer(state, heard = false)
        assertEquals(state, frozen)
    }

    @Test
    fun `el volumen nunca pasa del cuarenta por ciento`() {
        assertEquals(0.4f, HearingMath.safeVolume(1.0f), 0.0f)
        assertEquals(0.25f, HearingMath.safeVolume(0.25f), 0.0f)
        assertEquals(0f, HearingMath.safeVolume(-0.2f), 0.0f)
    }

    @Test
    fun `escala logaritmica ida y vuelta`() {
        assertEquals(0f, HearingMath.logProgress(20.0), 0.0001f)
        assertEquals(1f, HearingMath.logProgress(20_000.0), 0.0001f)
        val hz = HearingMath.frequencyForProgress(0.5f)
        assertEquals(0.5f, HearingMath.logProgress(hz), 0.0001f)
        assertTrue(hz in 600.0..650.0)
    }
}
