package com.alexandersv010.asvtools.feature.networktools.datausage

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Periodo que se puede consultar en el consumo de datos. */
enum class UsagePeriod { TODAY, YESTERDAY, WEEK, MONTH, CUSTOM }

/** Intervalo de tiempo consultado; el final es exclusivo en el sistema. */
data class UsageRange(val startMillis: Long, val endMillis: Long) {

    val isValid: Boolean get() = endMillis > startMillis
}

/** Consumo de una app, separado por tipo de red. */
data class AppUsage(
    val packageName: String,
    val label: String,
    val mobileBytes: Long,
    val wifiBytes: Long,
) {
    val totalBytes: Long get() = mobileBytes + wifiBytes
}

/** Totales de la consulta. */
data class DataTotals(
    val mobileBytes: Long,
    val wifiBytes: Long,
) {
    val totalBytes: Long get() = mobileBytes + wifiBytes
}

/**
 * Lógica pura del consumo de datos.
 *
 * Formatea bytes, calcula porcentajes y barras, suma y ordena, y traduce un
 * periodo a un intervalo de tiempo. Sin Android, para poder probarlo en la JVM.
 */
object DataUsageMath {

    private const val KB = 1024.0
    private const val MB = KB * 1024.0
    private const val GB = MB * 1024.0
    private const val TB = GB * 1024.0

    /** Bytes en formato corto: «0 B», «512 B», «1,5 kB», «2,3 GB». */
    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> "${decimal(safe / KB)} kB"
            safe < 1024L * 1024L * 1024L -> "${decimal(safe / MB)} MB"
            safe < 1024L * 1024L * 1024L * 1024L -> "${decimal(safe / GB)} GB"
            else -> "${decimal(safe / TB)} TB"
        }
    }

    /** Porcentaje de un valor sobre el total, entre 0 y 100. */
    fun percentOf(value: Long, total: Long): Float {
        if (total <= 0L) return 0f
        return (value.toDouble() / total.toDouble() * 100.0)
            .toFloat()
            .coerceIn(0f, 100f)
    }

    /** Fracción de 0 a 1 para la barra, referida a la app que más consume. */
    fun barFraction(value: Long, max: Long): Float {
        if (max <= 0L) return 0f
        return (value.toDouble() / max.toDouble())
            .toFloat()
            .coerceIn(0f, 1f)
    }

    /** Suma móvil y WiFi de toda la lista. */
    fun totals(apps: List<AppUsage>): DataTotals = DataTotals(
        mobileBytes = apps.sumOf { app -> app.mobileBytes },
        wifiBytes = apps.sumOf { app -> app.wifiBytes },
    )

    /** Ordena por consumo total, de mayor a menor. */
    fun sortByUsage(apps: List<AppUsage>): List<AppUsage> =
        apps.sortedWith(
            compareByDescending<AppUsage> { app -> app.totalBytes }
                .thenBy { app -> app.label.lowercase() },
        )

    /**
     * Convierte un periodo en su intervalo de tiempo.
     *
     * La semana empieza el lunes y el mes el día 1. El rango propio devuelve
     * null si las fechas no son válidas o si el fin es anterior al inicio.
     */
    fun rangeFor(
        period: UsagePeriod,
        now: Long,
        zone: ZoneId,
        customStart: LocalDate? = null,
        customEnd: LocalDate? = null,
    ): UsageRange? {
        val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

        return when (period) {
            UsagePeriod.TODAY -> UsageRange(
                startMillis = startOfDay(today, zone),
                endMillis = now,
            )

            UsagePeriod.YESTERDAY -> UsageRange(
                startMillis = startOfDay(today.minusDays(1), zone),
                endMillis = startOfDay(today, zone),
            )

            UsagePeriod.WEEK -> UsageRange(
                startMillis = startOfDay(
                    today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                    zone,
                ),
                endMillis = now,
            )

            UsagePeriod.MONTH -> UsageRange(
                startMillis = startOfDay(today.withDayOfMonth(1), zone),
                endMillis = now,
            )

            UsagePeriod.CUSTOM -> {
                if (customStart == null || customEnd == null || customEnd.isBefore(customStart)) {
                    null
                } else {
                    UsageRange(
                        startMillis = startOfDay(customStart, zone),
                        endMillis = startOfDay(customEnd.plusDays(1), zone),
                    )
                }
            }
        }
    }

    private fun startOfDay(date: LocalDate, zone: ZoneId): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun decimal(value: Double): String {
        val text = String.format(Locale.US, "%.1f", value)
        return text.replace('.', ',')
    }
}
