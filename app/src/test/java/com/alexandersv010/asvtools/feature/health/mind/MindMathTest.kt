package com.alexandersv010.asvtools.feature.health.mind

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Medias del ánimo, racha, calendario y ciclos de sueño. */
class MindMathTest {

    private val today = LocalDate.of(2026, 12, 12)

    @Test
    fun `la media del animo usa solo la ventana`() {
        val entries = listOf(
            mood(0, 2),
            mood(1, 4),
            mood(9, 5),
        )

        assertEquals(3.0, MindMath.moodAverage(entries, 7, today), 0.001)
        assertEquals(3.666, MindMath.moodAverage(entries, 30, today), 0.01)
    }

    @Test
    fun `sin datos la media es cero`() {
        assertEquals(0.0, MindMath.moodAverage(emptyList(), 7, today), 0.0)
    }

    @Test
    fun `la semana tiene siete dias y el ultimo es hoy`() {
        val week = MindMath.weekMood(listOf(mood(0, 5)), today)

        assertEquals(7, week.size)
        assertEquals(5, week.last())
        assertEquals(null, week.first())
    }

    @Test
    fun `los dias de meditacion se cuentan en la zona del movil`() {
        val start = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val sessions = listOf(
            MeditationSession(1, start, 10, true),
            MeditationSession(2, start, 5, false),
        )

        val days = MindMath.meditationDays(sessions)

        assertEquals(1, days.size)
        assertTrue(days.contains(today.toEpochDay()))
    }

    @Test
    fun `la racha cuenta hoy y ayer`() {
        val yesterday = today.minusDays(1).atStartOfDay(ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        val before = today.minusDays(2).atStartOfDay(ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        val start = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val sessions = listOf(
            MeditationSession(1, start, 10, true),
            MeditationSession(2, yesterday, 10, true),
            MeditationSession(3, before, 10, false),
        )

        assertEquals(2, MindMath.meditationStreak(sessions, today))
    }

    @Test
    fun `sin sesion hoy la racha mira ayer`() {
        val yesterday = today.minusDays(1).atStartOfDay(ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        val sessions = listOf(MeditationSession(1, yesterday, 10, true))

        assertEquals(1, MindMath.meditationStreak(sessions, today))
    }

    @Test
    fun `si te levantas a las siete las horas buenas son seis cinco y cuatro ciclos`() {
        val bedtimes = MindMath.bedtimes(7 * 60)

        assertEquals(listOf(21 * 60 + 45, 23 * 60 + 15, 45), bedtimes)
    }

    @Test
    fun `si te acuestas a las once las horas buenas suman cuatro cinco y seis ciclos`() {
        val wake = MindMath.wakeTimes(23 * 60)

        assertEquals(listOf(5 * 60 + 15, 6 * 60 + 45, 8 * 60 + 15), wake)
    }

    @Test
    fun `las horas se escriben con dos digitos`() {
        assertEquals("21:45", MindMath.formatMinute(21 * 60 + 45))
        assertEquals("23:45", MindMath.formatMinute(-15))
        assertEquals("00:00", MindMath.formatMinute(1_440))
    }

    @Test
    fun `los habitos se marcan por bits`() {
        var mask = 0
        mask = MindMath.toggleHabit(mask, 0)
        mask = MindMath.toggleHabit(mask, 2)

        assertTrue(MindMath.habitDone(mask, 0))
        assertTrue(MindMath.habitDone(mask, 2))
        assertEquals(false, MindMath.habitDone(mask, 1))
        assertEquals(2, MindMath.habitsDone(mask))

        mask = MindMath.toggleHabit(mask, 0)
        assertEquals(1, MindMath.habitsDone(mask))
    }

    private fun mood(daysAgo: Long, animo: Int) = MoodEntry(
        fecha = today.minusDays(daysAgo).toEpochDay(),
        animo = animo,
        etiqueta = MoodTag.SLEEP,
        nota = "",
    )
}
