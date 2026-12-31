package com.alexandersv010.asvtools.feature.system.charging

import com.alexandersv010.asvtools.data.local.entity.ChargingSessionEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Tipo de enchufe que informa Android en `EXTRA_PLUGGED`. */
enum class PlugType {
    AC,
    USB,
    WIRELESS,
    OTHER,
    NONE,
}

/** Punto de una sesión de carga: nivel y temperatura con marca de tiempo. */
data class ChargingPoint(
    val timestamp: Long,
    val level: Int,
    val temperatureC: Double,
)

/** Periodo del filtro del historial. */
enum class ChargingRange {
    WEEK,
    MONTH,
    ALL,
}

/**
 * Reglas puras del historial de sesiones de carga.
 *
 * Codifica y decodifica las muestras de una sesión, resume sus datos, filtra
 * por periodo y prepara las filas del CSV. Sin Android para poder probarlo en
 * JVM.
 */
object ChargingHistoryMath {

    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    /** Texto compacto `ts,nivel,temp;ts,nivel,temp…` con punto decimal. */
    fun encodeSamples(points: List<ChargingPoint>): String =
        points.joinToString(separator = ";") { point ->
            val temp = String.format(Locale.US, "%.1f", point.temperatureC)
            "${point.timestamp},${point.level},$temp"
        }

    fun decodeSamples(text: String): List<ChargingPoint> =
        text.split(';').mapNotNull { chunk ->
            val parts = chunk.split(',')
            if (parts.size != 3) return@mapNotNull null
            val timestamp = parts[0].trim().toLongOrNull() ?: return@mapNotNull null
            val level = parts[1].trim().toIntOrNull() ?: return@mapNotNull null
            val temperature = parts[2].trim().toDoubleOrNull() ?: return@mapNotNull null
            if (level !in 0..100 || !temperature.isFinite()) return@mapNotNull null
            ChargingPoint(timestamp = timestamp, level = level, temperatureC = temperature)
        }

    /** Crea la sesión a partir de las muestras; null si no hay ninguna. */
    fun sessionFromSamples(
        plugType: PlugType,
        samples: List<ChargingPoint>,
    ): ChargingSessionEntity? {
        if (samples.isEmpty()) return null
        val first = samples.first()
        val last = samples.last()
        return ChargingSessionEntity(
            startedAt = first.timestamp,
            endedAt = last.timestamp,
            startLevel = first.level,
            endLevel = last.level,
            maxTempC = samples.maxOf { point -> point.temperatureC },
            plugType = plugType.name,
            samplesText = encodeSamples(samples),
        )
    }

    fun plugTypeOf(raw: String?): PlugType =
        runCatching { PlugType.valueOf(raw.orEmpty()) }.getOrDefault(PlugType.NONE)

    fun plugTypeLabel(type: PlugType): String = when (type) {
        PlugType.AC -> "AC"
        PlugType.USB -> "USB"
        PlugType.WIRELESS -> "Inalámbrico"
        PlugType.OTHER -> "Otro"
        PlugType.NONE -> "Sin enchufe"
    }

    fun filterByRange(
        sessions: List<ChargingSessionEntity>,
        range: ChargingRange,
        now: Long,
    ): List<ChargingSessionEntity> {
        val since = when (range) {
            ChargingRange.WEEK -> now - 7L * DAY_MS
            ChargingRange.MONTH -> now - 30L * DAY_MS
            ChargingRange.ALL -> Long.MIN_VALUE
        }
        return sessions.filter { session -> session.startedAt >= since }
    }

    /** Duración en texto corto: «45 s», «12 min», «1 h 35 min». */
    fun formatDuration(durationMs: Long): String {
        val safe = durationMs.coerceAtLeast(0L)
        val totalMinutes = safe / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            safe < 60_000L -> "${safe / 1_000L} s"
            hours <= 0L -> "$minutes min"
            minutes == 0L -> "$hours h"
            else -> "$hours h $minutes min"
        }
    }

    /** Fecha local corta para la lista y el CSV. */
    fun formatDate(timestamp: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        dateFormatter.format(Instant.ofEpochMilli(timestamp).atZone(zone))

    fun formatTemperature(value: Double): String =
        String.format(Locale.US, "%.1f", value).replace('.', ',') + " °C"

    fun formatLevelDelta(startLevel: Int, endLevel: Int): String {
        val delta = endLevel - startLevel
        val sign = if (delta > 0) "+" else ""
        return "$startLevel % → $endLevel % ($sign$delta %)"
    }

    fun averageTemperature(samples: List<ChargingPoint>): Double? {
        if (samples.isEmpty()) return null
        val average = samples.sumOf { point -> point.temperatureC } / samples.size
        return (average * 10.0).roundToInt() / 10.0
    }

    val csvHeader: List<String> = listOf(
        "inicio",
        "fin",
        "duracion_min",
        "nivel_inicio",
        "nivel_fin",
        "enchufe",
        "temp_max_c",
    )

    fun csvRows(sessions: List<ChargingSessionEntity>): List<List<String>> =
        sessions.map { session ->
            val minutes = ((session.endedAt - session.startedAt).coerceAtLeast(0L)) / 60_000L
            listOf(
                formatDate(session.startedAt),
                formatDate(session.endedAt),
                minutes.toString(),
                session.startLevel.toString(),
                session.endLevel.toString(),
                plugTypeLabel(plugTypeOf(session.plugType)),
                String.format(Locale.US, "%.1f", session.maxTempC),
            )
        }
}
