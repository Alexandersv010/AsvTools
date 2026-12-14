package com.alexandersv010.asvtools.feature.clients

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Una visita guardada, tal como la pinta la ficha y la lista global. */
data class ClientVisit(
    val id: Long,
    val clientId: Long,
    val clientName: String,
    val visitAt: Long,
    val work: String,
    val device: String,
)

/**
 * Lógica pura de las visitas: fechas y texto en una línea.
 *
 * El selector de fecha de Material 3 devuelve medianoche UTC; aquí se pasa a
 * mediodía local del mismo día para que el día no baile según la zona. Sin
 * Android: se prueba en JVM.
 */
object ClientVisitMath {

    /** Día del selector (medianoche UTC) a su día real. */
    fun pickerToDay(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

    /** Mediodía local de [day]; así la fecha se ve igual en cualquier zona. */
    fun dayToMillis(day: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    /** Día de hoy a mediodía local. */
    fun todayMillis(zone: ZoneId = ZoneId.systemDefault()): Long =
        dayToMillis(LocalDate.now(zone), zone)

    /** Medianoche UTC de [day], que es lo que espera el selector de fecha. */
    fun pickerMillisForDay(day: LocalDate): Long =
        day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    /** Mediodía local de una visita al valor del selector, para editarla. */
    fun dayToPicker(
        millis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long = pickerMillisForDay(Instant.ofEpochMilli(millis).atZone(zone).toLocalDate())

    /** Fecha corta y en español: «14 dic 2026». */
    fun dayLabel(
        millis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale("es", "ES"),
    ): String = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
        .format(Instant.ofEpochMilli(millis).atZone(zone).toLocalDate())

    /** Trabajo y aparato en una línea, sin repetir separadores vacíos. */
    fun visitDetail(work: String, device: String): String {
        val cleanWork = work.trim()
        val cleanDevice = device.trim()
        return when {
            cleanWork.isEmpty() -> cleanDevice
            cleanDevice.isEmpty() -> cleanWork
            else -> "$cleanWork · $cleanDevice"
        }
    }

    /** Una visita sin trabajo escrito no se guarda. */
    fun isValidWork(work: String): Boolean = work.trim().isNotEmpty()

    /**
     * Texto que se guarda como trabajo cuando se apunta una entrega de
     * Chromecast desde el modo entrega.
     */
    fun deliveryWork(completedSteps: Int, totalSteps: Int): String =
        "Entrega de Chromecast ($completedSteps de $totalSteps pasos)"
}
