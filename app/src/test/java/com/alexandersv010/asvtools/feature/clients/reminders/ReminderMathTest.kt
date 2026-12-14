package com.alexandersv010.asvtools.feature.clients.reminders

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de la hora y la etiqueta de los recordatorios, sin emulador. */
class ReminderMathTest {

    private val madrid = ZoneId.of("Europe/Madrid")
    private val day = LocalDate.of(2026, 12, 14)
    private val dayMillis = ReminderMath.pickerMillisForDay(day)

    @Test
    fun `el aviso cae a las nueve locales`() {
        val expected = Instant.parse("2026-12-14T08:00:00Z").toEpochMilli()

        assertEquals(expected, ReminderMath.atNine(dayMillis, madrid))
    }

    @Test
    fun `una hora futura se respeta`() {
        val now = Instant.parse("2026-12-14T07:30:00Z").toEpochMilli()

        assertEquals(
            ReminderMath.atNine(dayMillis, madrid),
            ReminderMath.scheduleAt(dayMillis, now, madrid),
        )
    }

    @Test
    fun `una hora ya pasada avisa al minuto`() {
        val now = Instant.parse("2026-12-14T08:30:00Z").toEpochMilli()

        assertEquals(
            now + ReminderMath.SOON_DELAY_MS,
            ReminderMath.scheduleAt(dayMillis, now, madrid),
        )
    }

    @Test
    fun `el selector vuelve al dia del aviso`() {
        val dueAt = ReminderMath.atNine(dayMillis, madrid)

        assertEquals(dayMillis, ReminderMath.pickerMillisFor(dueAt, madrid))
    }

    @Test
    fun `la etiqueta muestra el dia y la hora`() {
        val dueAt = ReminderMath.atNine(dayMillis, madrid)

        assertEquals("14 dic 2026, 09:00", ReminderMath.dueLabel(dueAt, madrid))
    }

    @Test
    fun `un aviso pasado se marca como pasado`() {
        val dueAt = ReminderMath.atNine(dayMillis, madrid)

        assertFalse(ReminderMath.isPast(dueAt, dueAt - 1_000L))
        assertTrue(ReminderMath.isPast(dueAt, dueAt))
        assertTrue(ReminderMath.isPast(dueAt, dueAt + 1_000L))
    }
}
