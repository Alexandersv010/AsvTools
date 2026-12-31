package com.alexandersv010.asvtools.feature.system.charging

import java.util.Locale
import kotlin.math.abs

/** Una etiqueta de cargador con sus medias guardadas para comparar. */
data class ChargerRecord(
    val id: Long,
    val label: String,
    val averageCurrentMa: Double,
    val averagePowerW: Double,
    val peakPowerW: Double,
    val timestamp: Long,
)

/**
 * Lógica pura del comprobador de cargador: media de las últimas lecturas,
 * pico de la sesión, etiquetas guardadas y su texto compacto para DataStore.
 */
object ChargerMath {

    const val WINDOW = 10
    const val MAX_LABEL_LENGTH = 30

    /** Media de corriente de las últimas [window] muestras; null si no hay. */
    fun averageCurrentMa(samples: List<ChargeSample>, window: Int = WINDOW): Double? {
        val last = samples.takeLast(window.coerceAtLeast(1))
        if (last.isEmpty()) return null
        return last.sumOf { sample -> abs(sample.currentMa) } / last.size
    }

    /** Media de potencia de las últimas [window] muestras; null si no hay. */
    fun averagePowerW(samples: List<ChargeSample>, window: Int = WINDOW): Double? {
        val last = samples.takeLast(window.coerceAtLeast(1))
        if (last.isEmpty()) return null
        return last.sumOf { sample -> powerWatts(sample.currentMa, sample.voltageV) } / last.size
    }

    /** Pico de potencia de toda la sesión; null si no hay muestras. */
    fun sessionPeakPowerW(samples: List<ChargeSample>): Double? {
        if (samples.isEmpty()) return null
        return samples.maxOf { sample -> powerWatts(sample.currentMa, sample.voltageV) }
    }

    /** Pico de corriente de toda la sesión; null si no hay muestras. */
    fun sessionPeakCurrentMa(samples: List<ChargeSample>): Double? {
        if (samples.isEmpty()) return null
        return samples.maxOf { sample -> abs(sample.currentMa) }
    }

    /** Limpia la etiqueta escrita a mano; null si queda vacía. */
    fun normalizeLabel(raw: String): String? {
        val clean = raw.trim().replace(Regex("\\s+"), " ").take(MAX_LABEL_LENGTH)
        return clean.ifEmpty { null }
    }

    /**
     * Crea la ficha de un cargador con las medias de las últimas 10 lecturas.
     * Si ya existe una etiqueta igual (sin distinguir mayúsculas) se reemplaza.
     */
    fun buildRecord(
        label: String,
        samples: List<ChargeSample>,
        timestamp: Long,
        id: Long,
    ): ChargerRecord? {
        val clean = normalizeLabel(label) ?: return null
        val current = averageCurrentMa(samples) ?: return null
        val power = averagePowerW(samples) ?: return null
        val peak = sessionPeakPowerW(samples) ?: return null
        return ChargerRecord(
            id = id,
            label = clean,
            averageCurrentMa = current,
            averagePowerW = power,
            peakPowerW = peak,
            timestamp = timestamp,
        )
    }

    /** Añade o reemplaza una etiqueta por la misma etiqueta sin mayúsculas. */
    fun upsert(records: List<ChargerRecord>, record: ChargerRecord): List<ChargerRecord> {
        val existing = records.firstOrNull { item ->
            item.label.equals(record.label, ignoreCase = true)
        }
        val nextId = if (existing != null) {
            record.copy(id = existing.id)
        } else {
            record.copy(id = (records.maxOfOrNull { item -> item.id } ?: 0L) + 1L)
        }
        val rest = records.filterNot { item ->
            item.label.equals(record.label, ignoreCase = true)
        }
        return (listOf(nextId) + rest).sortedByDescending { item -> item.timestamp }
    }

    /** Diferencia de potencia media con un cargador guardado. */
    fun powerDifference(currentPowerW: Double?, record: ChargerRecord): Double? {
        if (currentPowerW == null || !currentPowerW.isFinite()) return null
        return currentPowerW - record.averagePowerW
    }

    fun encodeRecord(record: ChargerRecord): String {
        val label = record.label.replace('|', ' ').replace('\n', ' ')
        return listOf(
            record.id.toString(),
            label,
            String.format(Locale.US, "%.2f", record.averageCurrentMa),
            String.format(Locale.US, "%.3f", record.averagePowerW),
            String.format(Locale.US, "%.3f", record.peakPowerW),
            record.timestamp.toString(),
        ).joinToString("|")
    }

    fun decodeRecord(line: String): ChargerRecord? {
        val parts = line.split('|')
        if (parts.size != 6) return null
        val id = parts[0].toLongOrNull() ?: return null
        val label = parts[1].trim().ifEmpty { return null }
        val current = parts[2].toDoubleOrNull() ?: return null
        val power = parts[3].toDoubleOrNull() ?: return null
        val peak = parts[4].toDoubleOrNull() ?: return null
        val timestamp = parts[5].toLongOrNull() ?: return null
        return ChargerRecord(
            id = id,
            label = label,
            averageCurrentMa = current,
            averagePowerW = power,
            peakPowerW = peak,
            timestamp = timestamp,
        )
    }

    fun encodeRecords(records: List<ChargerRecord>): List<String> =
        records.map { record -> encodeRecord(record) }

    fun decodeRecords(lines: Set<String>): List<ChargerRecord> =
        lines.mapNotNull { line -> decodeRecord(line) }
            .sortedByDescending { record -> record.timestamp }

    fun formatSignedWatts(diff: Double): String {
        val rounded = (diff * 10.0).let { value -> if (value >= 0) value + 0.5 else value - 0.5 }.toLong() / 10.0
        val sign = if (rounded > 0) "+" else ""
        return "$sign${String.format(Locale.US, "%.1f", rounded).replace('.', ',')} W"
    }
}
