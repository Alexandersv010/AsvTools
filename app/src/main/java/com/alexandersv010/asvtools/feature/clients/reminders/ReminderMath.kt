package com.alexandersv010.asvtools.feature.clients.reminders

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Lógica pura de los recordatorios.
 *
 * Un recordatorio suena a las 9:00 del día elegido. Si ese momento ya pasó
 * (por ejemplo, se crea por la tarde para hoy), avisa al minuto en vez de
 * quedarse callado. Sin Android: se prueba en JVM.
 */
object ReminderMath {

    /** Hora local del aviso. */
    const val HOUR = 9

    /** Margen para un aviso que se pide con la hora ya pasada. */
    const val SOON_DELAY_MS = 60_000L

    /** Día del selector (medianoche UTC) a su día real. */
    fun pickerToDay(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

    /** Medianoche UTC de [day], que es lo que espera el selector. */
    fun pickerMillisForDay(day: LocalDate): Long =
        day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    /** Medianoche UTC del día de hoy, para abrir el selector. */
    fun todayPickerMillis(
        zone: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zone),
    ): Long = pickerMillisForDay(today)

    /** Momento del aviso: las 9:00 locales del día elegido. */
    fun atNine(dayMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val day = pickerToDay(dayMillis)
        return day.atTime(HOUR, 0).atZone(zone).toInstant().toEpochMilli()
    }

    /** Las 9:00, o dentro de un minuto si esa hora ya pasó. */
    fun scheduleAt(
        dayMillis: Long,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val target = atNine(dayMillis, zone)
        return if (target > now) target else now + SOON_DELAY_MS
    }

    /** Medianoche UTC del día del aviso, para editar con el selector. */
    fun pickerMillisFor(dueAt: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        pickerMillisForDay(Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDate())

    /** Fecha y hora del aviso: «14 dic 2026, 09:00». */
    fun dueLabel(
        dueAt: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale("es", "ES"),
    ): String = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale)
        .format(Instant.ofEpochMilli(dueAt).atZone(zone))

    /** Un aviso cuya hora ya pasó; se queda en la lista hasta borrarlo. */
    fun isPast(dueAt: Long, now: Long): Boolean = dueAt <= now
}
