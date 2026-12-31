package com.alexandersv010.asvtools.feature.networktools.wifirtt

import java.util.Locale
import kotlin.math.sqrt

/** Una medida ya convertida a unidades legibles. */
data class RttSample(
    val distanceM: Double,
    val stdDevM: Double,
    val successfulMeasurements: Int,
    val attemptedMeasurements: Int,
)

/**
 * Lógica pura de la distancia Wi-Fi RTT (802.11mc).
 *
 * Redondea y formatea distancias y errores, resume varias medidas y valida
 * que los valores recibidos tengan sentido antes de enseñarlos.
 */
object RttMath {

    /** Máximo de puntos de acceso que se piden en una sola ronda. */
    const val MAX_APS = 10

    const val MIN_VALID_DISTANCE_M = 0.0
    const val MAX_VALID_DISTANCE_M = 500.0

    fun isValidDistance(distanceM: Double): Boolean =
        distanceM.isFinite() && distanceM in MIN_VALID_DISTANCE_M..MAX_VALID_DISTANCE_M

    fun isValidStdDev(stdDevM: Double): Boolean =
        stdDevM.isFinite() && stdDevM >= 0.0 && stdDevM <= MAX_VALID_DISTANCE_M

    fun isValidSample(sample: RttSample): Boolean =
        isValidDistance(sample.distanceM) &&
            isValidStdDev(sample.stdDevM) &&
            sample.attemptedMeasurements >= 0 &&
            sample.successfulMeasurements in 0..sample.attemptedMeasurements

    /** Distancia en metros con dos decimales y coma decimal. */
    fun formatDistance(distanceM: Double): String {
        if (!isValidDistance(distanceM)) return "—"
        return String.format(Locale.ROOT, "%.2f", distanceM).replace('.', ',') + " m"
    }

    /** Error estimado con dos decimales y signo ±. */
    fun formatStdDev(stdDevM: Double): String {
        if (!isValidStdDev(stdDevM)) return "—"
        return "± " + String.format(Locale.ROOT, "%.2f", stdDevM).replace('.', ',') + " m"
    }

    /** Distancia media de las muestras válidas, o null si no hay ninguna. */
    fun meanDistance(samples: List<RttSample>): Double? {
        val valid = samples.filter(::isValidSample)
        if (valid.isEmpty()) return null
        return valid.map { sample -> sample.distanceM }.average()
    }

    /** Desviación media cuadrática de las distancias válidas, o null. */
    fun combinedStdDev(samples: List<RttSample>): Double? {
        val valid = samples.filter(::isValidSample)
        if (valid.isEmpty()) return null
        val variance = valid.map { sample ->
            sample.stdDevM * sample.stdDevM + sample.distanceM * sample.distanceM
        }.average()
        val mean = valid.map { sample -> sample.distanceM }.average()
        return sqrt((variance - mean * mean).coerceAtLeast(0.0))
    }

    /** Medidas correctas y totales en un solo texto corto. */
    fun formatMeasurements(successful: Int, attempted: Int): String {
        val total = attempted.coerceAtLeast(0)
        val ok = successful.coerceIn(0, total)
        return "$ok de $total"
    }

    /** Límite de APs que se piden en una ronda. */
    fun limitAccessPoints(count: Int): Int = count.coerceIn(0, MAX_APS)
}
