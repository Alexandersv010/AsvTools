package com.alexandersv010.asvtools.feature.health.mind

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Patrones de respiración y sus fases. */
class BreathingMathTest {

    @Test
    fun `cada patron dura la suma de sus fases`() {
        assertEquals(19, BreathingMath.fourSevenEight.cycleSeconds)
        assertEquals(16, BreathingMath.box.cycleSeconds)
        assertEquals(10, BreathingMath.fourSix.cycleSeconds)
    }

    @Test
    fun `el 4-7-8 pasa por inhalar mantener y exhalar`() {
        val pattern = BreathingMath.fourSevenEight

        val inhale = BreathingMath.positionAt(pattern, 0)!!
        assertEquals(BreathPhase.INHALE, inhale.fase)
        assertEquals(4, inhale.stepRemaining)

        val hold = BreathingMath.positionAt(pattern, 4)!!
        assertEquals(BreathPhase.HOLD, hold.fase)
        assertEquals(7, hold.stepRemaining)

        val exhale = BreathingMath.positionAt(pattern, 11)!!
        assertEquals(BreathPhase.EXHALE, exhale.fase)
        assertEquals(8, exhale.stepRemaining)
    }

    @Test
    fun `el patron se repite y cuenta ciclos`() {
        val pattern = BreathingMath.fourSevenEight
        val next = BreathingMath.positionAt(pattern, 19)!!

        assertEquals(BreathPhase.INHALE, next.fase)
        assertEquals(1, next.cycle)
        assertEquals(2, next.breath)
    }

    @Test
    fun `las respiraciones son los ciclos completos`() {
        assertEquals(3, BreathingMath.breathsIn(BreathingMath.fourSevenEight, 1))
        assertEquals(3, BreathingMath.breathsIn(BreathingMath.box, 1))
        assertEquals(6, BreathingMath.breathsIn(BreathingMath.fourSix, 1))
        assertEquals(0, BreathingMath.breathsIn(BreathingMath.box, 0))
    }

    @Test
    fun `el patron propio limita los segundos`() {
        val pattern = BreathingMath.custom(0, 0, 40)

        assertEquals(2, pattern.steps.first().seconds)
        assertEquals(2, pattern.steps.size)
        assertEquals(22, pattern.cycleSeconds)
    }

    @Test
    fun `sin patron no hay posicion`() {
        val empty = BreathPattern("x", "x", emptyList())

        assertNull(BreathingMath.positionAt(empty, 5))
        assertEquals(0.6f, BreathingMath.circleScale(empty, null), 0.001f)
    }
}
