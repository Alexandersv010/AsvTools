package com.alexandersv010.asvtools.feature.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de los perfiles y la secuencia de fases. */
class IntervalMathTest {

    @Test
    fun `el Tabata tiene ocho series de veinte y diez`() {
        val steps = IntervalMath.steps(IntervalMath.TABATA)

        assertEquals(8, steps.count { step -> step.phase == IntervalPhase.WORK })
        assertEquals(7, steps.count { step -> step.phase == IntervalPhase.REST })
        assertEquals(IntervalPhase.DONE, steps.last().phase)
        assertEquals(230, IntervalMath.totalSeconds(IntervalMath.TABATA))
    }

    @Test
    fun `el 4x4 no descansa en la ultima serie`() {
        val steps = IntervalMath.steps(IntervalMath.FOUR_BY_FOUR)
        val works = steps.filter { step -> step.phase == IntervalPhase.WORK }

        assertEquals(4, works.size)
        assertEquals(3, steps.count { step -> step.phase == IntervalPhase.REST })
        assertTrue(works.last().isLast)
        assertEquals(1500, IntervalMath.totalSeconds(IntervalMath.FOUR_BY_FOUR))
    }

    @Test
    fun `cada serie empieza con trabajo y alterna descanso`() {
        val steps = IntervalMath.steps(IntervalMath.HIIT).dropLast(1)

        assertEquals(IntervalPhase.WORK, steps.first().phase)
        assertEquals(1, steps.first().round)
        assertEquals(IntervalPhase.REST, steps[1].phase)
        assertEquals(IntervalPhase.WORK, steps[2].phase)
        assertEquals(2, steps[2].round)
    }

    @Test
    fun `las series extra se suman a las pedidas`() {
        val custom = IntervalProfile(
            id = IntervalMath.CUSTOM_ID,
            label = "Personalizado",
            workSeconds = 60,
            restSeconds = 30,
            rounds = 4,
            extraRounds = 2,
        )

        assertEquals(6, IntervalMath.totalRounds(custom))
        assertEquals(6, IntervalMath.steps(custom).count { it.phase == IntervalPhase.WORK })
    }

    @Test
    fun `el perfil se sanea y no admite valores imposibles`() {
        val clean = IntervalMath.sanitize(
            IntervalProfile(
                id = "x",
                label = "  ",
                workSeconds = 0,
                restSeconds = -5,
                rounds = 0,
                extraRounds = 99,
            ),
        )

        assertEquals(IntervalMath.MIN_WORK_SECONDS, clean.workSeconds)
        assertEquals(0, clean.restSeconds)
        assertEquals(1, clean.rounds)
        assertEquals(IntervalMath.MAX_ROUNDS, clean.extraRounds)
        assertEquals("Personalizado", clean.label)
    }

    @Test
    fun `el reloj se pinta en minutos o con horas`() {
        assertEquals("00:00", IntervalMath.formatClock(0))
        assertEquals("01:05", IntervalMath.formatClock(65))
        assertEquals("1:01:40", IntervalMath.formatClock(3700))
        assertEquals("00:00", IntervalMath.formatClock(-10))
    }

    @Test
    fun `la voz dice ultima serie solo en el ultimo trabajo`() {
        val steps = IntervalMath.steps(IntervalMath.TABATA)
        val works = steps.filter { step -> step.phase == IntervalPhase.WORK }

        assertEquals("trabajo", IntervalMath.voiceText(works.first()))
        assertEquals("última serie", IntervalMath.voiceText(works.last()))
        assertFalse(works.first().isLast)
    }
}
