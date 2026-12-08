package com.alexandersv010.asvtools.feature.compass.route

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Fecha y hora del historial de rutas. */
internal fun formatRouteTimestamp(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))

/** Nombre inicial de una ruta nueva, basado en la fecha local. */
internal fun defaultRouteName(timestamp: Long): String =
    "Ruta " + SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(timestamp))

/** Distancia legible: metros por debajo de 1 km y kilómetros con dos decimales. */
internal fun formatRouteDistance(meters: Double): String {
    val safeMeters = meters.coerceAtLeast(0.0)
    return if (safeMeters < 1_000.0) {
        String.format(Locale.getDefault(), "%.0f m", safeMeters)
    } else {
        String.format(Locale.getDefault(), "%.2f km", safeMeters / 1_000.0)
    }
}

/** Duración en formato mm:ss, o h:mm:ss cuando pasa de una hora. */
internal fun formatRouteDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1_000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}

/** Ritmo medio en minutos:segundos por kilómetro. */
internal fun formatRoutePace(averageSpeedMps: Double): String {
    if (averageSpeedMps <= 0.05) return "—"
    val secondsPerKm = (1_000.0 / averageSpeedMps).toLong().coerceIn(0L, 99L * 60L * 60L)
    val minutes = secondsPerKm / 60L
    val seconds = secondsPerKm % 60L
    return String.format(Locale.getDefault(), "%d:%02d /km", minutes, seconds)
}

/** Velocidad en km/h con un decimal. */
internal fun formatRouteSpeed(speedMps: Double?): String {
    if (speedMps == null || !speedMps.isFinite() || speedMps < 0.0) return "—"
    return String.format(Locale.getDefault(), "%.1f km/h", speedMps * 3.6)
}

/** Altitud en metros, o «—» si el proveedor no la dio. */
internal fun formatRouteAltitude(altitudeMeters: Double?): String {
    if (altitudeMeters == null || !altitudeMeters.isFinite()) return "—"
    return String.format(Locale.getDefault(), "%.0f m", altitudeMeters)
}

/** Precisión horizontal en metros, o «—» si todavía no hay fix. */
internal fun formatRouteAccuracy(accuracyMeters: Double?): String {
    if (accuracyMeters == null || !accuracyMeters.isFinite() || accuracyMeters <= 0.0) {
        return "—"
    }
    return String.format(Locale.getDefault(), "±%.0f m", accuracyMeters)
}

/** Desnivel acumulado, sin signo. */
internal fun formatRouteElevation(elevationMeters: Double): String =
    String.format(Locale.getDefault(), "%.0f m", elevationMeters.coerceAtLeast(0.0))

/** Porcentaje 0–1 con un decimal, para el tiempo sin señal. */
internal fun formatRoutePercent(fraction: Double): String {
    if (!fraction.isFinite() || fraction <= 0.0) return "0 %"
    return String.format(Locale.getDefault(), "%.1f %%", fraction * 100.0)
}

/** Km/h de un valor opcional, sin decimales cuando es una media. */
internal fun formatRouteSpeedShort(speedMps: Double?): String {
    if (speedMps == null || !speedMps.isFinite() || speedMps < 0.0) return "—"
    return String.format(Locale.getDefault(), "%.1f km/h", speedMps * 3.6)
}
