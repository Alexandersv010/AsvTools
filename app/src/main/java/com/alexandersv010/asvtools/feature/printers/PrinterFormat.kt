package com.alexandersv010.asvtools.feature.printers

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

/** Formato de las cifras del monitor, sin Android para poder probarlo. */
object PrinterFormat {

    fun temperature(value: Double?): String {
        if (value == null) return "—"
        val rounded = round(value)
        return if (abs(value - rounded) < 0.05) {
            String.format(Locale.US, "%.0f", value)
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    fun remaining(seconds: Long?): String {
        if (seconds == null) return "—"
        val safe = seconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val secs = safe % 60
        return when {
            hours > 0 -> String.format(Locale.US, "%d h %02d min", hours, minutes)
            minutes > 0 -> String.format(Locale.US, "%d min %02d s", minutes, secs)
            else -> "$safe s"
        }
    }

    fun progress(value: Double?): String {
        if (value == null) return "—"
        return "${value.coerceIn(0.0, 100.0).toInt()} %"
    }

    fun clockTime(millis: Long, locale: Locale = Locale.getDefault()): String =
        SimpleDateFormat("HH:mm:ss", locale).format(Date(millis))

    fun bytes(bytes: Long?): String {
        if (bytes == null || bytes < 0L) return "—"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
