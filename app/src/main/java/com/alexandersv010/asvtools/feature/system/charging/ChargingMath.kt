package com.alexandersv010.asvtools.feature.system.charging

import kotlin.math.abs
import kotlin.math.ceil

/**
 * Cálculos del diagnóstico de carga.
 *
 * Todo es lógica pura: recibe lecturas reales de `BatteryManager` y devuelve
 * miliamperios, vatios, %/hora y minutos hasta el 100 %. La unidad de tiempo
 * es el milisegundo y no se usan fórmulas inventadas: el ritmo sale de dos
 * muestras de nivel separadas por tiempo real.
 */

/** Ventana mínima para calcular un ritmo fiable de nivel. */
const val MIN_RATE_WINDOW_MS = 60_000L

/** Una muestra de carga con marca de tiempo. */
data class ChargeSample(
    val timestamp: Long,
    val level: Int,
    val currentMa: Double,
    val voltageV: Double,
    val temperatureC: Double,
)

/** Estado del cargador, independiente de los textos de la UI. */
enum class BatteryStatus { CHARGING, FULL, DISCHARGING, NOT_CHARGING, UNKNOWN }

/** Tendencia del nivel entre dos muestras. */
enum class CurrentTrend { RISING, FALLING, UNKNOWN }

/** Convierte microamperios de `BATTERY_PROPERTY_CURRENT_NOW` a miliamperios. */
fun microAmpsToMilliAmps(rawMicroAmps: Int): Double = rawMicroAmps / 1_000.0

/** Potencia en vatios a partir de miliamperios y voltios. */
fun powerWatts(currentMa: Double, voltageV: Double): Double {
    if (!currentMa.isFinite() || !voltageV.isFinite() || voltageV <= 0.0) return 0.0
    return abs(currentMa) / 1_000.0 * voltageV
}

/** Tendencia del nivel entre la muestra anterior y la actual. */
fun trendBetween(previousLevel: Int?, currentLevel: Int): CurrentTrend = when {
    previousLevel == null -> CurrentTrend.UNKNOWN
    currentLevel > previousLevel -> CurrentTrend.RISING
    currentLevel < previousLevel -> CurrentTrend.FALLING
    else -> CurrentTrend.UNKNOWN
}

/**
 * Corrige el signo de la corriente con la tendencia del nivel.
 *
 * Algunos móviles dan la corriente con el signo invertido. Si el nivel sube,
 * la corriente es de carga (positiva); si baja, es de descarga (negativa).
 * Sin cambio de nivel se deja el valor del sistema tal cual.
 */
fun signedCurrentMa(rawMa: Double, trend: CurrentTrend): Double {
    if (!rawMa.isFinite()) return 0.0
    return when (trend) {
        CurrentTrend.RISING -> abs(rawMa)
        CurrentTrend.FALLING -> -abs(rawMa)
        CurrentTrend.UNKNOWN -> rawMa
    }
}

/** True si el signo corregido no coincide con el que dio el sistema. */
fun isSignCorrected(rawMa: Double, correctedMa: Double): Boolean =
    rawMa != 0.0 && correctedMa != 0.0 && rawMa.sign() != correctedMa.sign()

private fun Double.sign(): Int = if (this >= 0.0) 1 else -1

/** Ritmo de carga en %/hora; null si no hay dos muestras o pasa poco tiempo. */
fun levelRatePercentPerHour(samples: List<ChargeSample>): Double? {
    if (samples.size < 2) return null
    val first = samples.first()
    val last = samples.last()
    val elapsed = last.timestamp - first.timestamp
    if (elapsed < MIN_RATE_WINDOW_MS) return null
    val delta = last.level - first.level
    return delta * 3_600_000.0 / elapsed
}

/** Minutos estimados hasta el 100 % con el ritmo actual; null si no sirve. */
fun minutesToFull(level: Int, ratePerHour: Double?): Int? {
    if (ratePerHour == null || !ratePerHour.isFinite() || ratePerHour <= 0.0) return null
    if (level >= 100) return null
    return ceil((100 - level) * 60.0 / ratePerHour).toInt().coerceAtLeast(1)
}

/** Media de potencia en vatios; null si no hay muestras. */
fun averagePowerWatts(samples: List<ChargeSample>): Double? {
    if (samples.isEmpty()) return null
    return samples.sumOf { sample -> powerWatts(sample.currentMa, sample.voltageV) } / samples.size
}

/** Media de corriente en miliamperios; null si no hay muestras. */
fun averageCurrentMa(samples: List<ChargeSample>): Double? {
    if (samples.isEmpty()) return null
    return samples.sumOf { sample -> abs(sample.currentMa) } / samples.size
}

/** Diferencia de potencia media entre dos tramos; null si falta alguno. */
fun powerDifferenceWatts(before: List<ChargeSample>, after: List<ChargeSample>): Double? {
    val first = averagePowerWatts(before) ?: return null
    val second = averagePowerWatts(after) ?: return null
    return second - first
}
