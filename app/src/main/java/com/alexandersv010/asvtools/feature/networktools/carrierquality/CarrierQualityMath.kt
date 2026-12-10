package com.alexandersv010.asvtools.feature.networktools.carrierquality

/** Una muestra de calidad de la red móvil. */
data class CarrierSample(
    val id: Long,
    val operator: String,
    val roaming: Boolean,
    val networkType: String,
    val latencyMs: Long,
    val jitterMs: Long,
    val lossPercent: Double,
    val downMbps: Double?,
    val createdAt: Long,
)

/** Calidad cualitativa de un operador. */
enum class CarrierQuality { EXCELLENT, GOOD, FAIR, POOR }

/** Resumen de un operador (con o sin roaming). */
data class CarrierGroup(
    val key: String,
    val operator: String,
    val roaming: Boolean,
    val sampleCount: Int,
    val medianLatencyMs: Long,
    val meanJitterMs: Long,
    val meanLossPercent: Double,
    val medianDownMbps: Double?,
    val lastAt: Long,
    val quality: CarrierQuality,
    val samples: List<CarrierSample>,
)

/**
 * Lógica pura de la calidad por operador: nombre del operador, tipo de red,
 * agrupación por operador y roaming, medianas y orden por calidad.
 */
object CarrierQualityMath {

    const val UNKNOWN_OPERATOR = "Operador desconocido"
    const val LATENCY_EXCELLENT_MAX = 50L
    const val LATENCY_GOOD_MAX = 100L
    const val LATENCY_FAIR_MAX = 200L
    const val LOSS_FAIR_MAX = 5.0

    /** Nombre del operador limpio o el texto de desconocido. */
    fun normalizeOperator(name: String?): String {
        val clean = name?.trim().orEmpty()
        return if (clean.isEmpty() || clean.equals("null", ignoreCase = true)) {
            UNKNOWN_OPERATOR
        } else {
            clean
        }
    }

    /**
     * Tipo de red a partir del valor de `TelephonyManager`.
     *
     * Se usan los enteros de Android a propósito: así la función se prueba en
     * la JVM sin la clase de Android.
     */
    fun networkTypeLabel(type: Int): String = when (type) {
        1, 2, 4, 7, 11, 16 -> "2G"
        3, 5, 6, 8, 9, 10, 12, 14, 15, 17 -> "3G"
        13, 18, 19 -> "4G"
        20 -> "5G"
        else -> "Desconocida"
    }

    /** Clave estable de agrupación: operador en minúsculas y roaming. */
    fun groupKey(operator: String, roaming: Boolean): String =
        normalizeOperator(operator).lowercase() + "|" + if (roaming) "roaming" else "local"

    /** Texto visible del grupo: «Movistar — sin roaming». */
    fun groupLabel(operator: String, roaming: Boolean): String {
        val name = normalizeOperator(operator)
        return "$name — " + if (roaming) "roaming" else "sin roaming"
    }

    /** Calidad por latencia mediana y pérdida. */
    fun quality(medianLatencyMs: Long, lossPercent: Double): CarrierQuality = when {
        medianLatencyMs <= LATENCY_EXCELLENT_MAX && lossPercent < 1.0 -> CarrierQuality.EXCELLENT
        medianLatencyMs <= LATENCY_GOOD_MAX && lossPercent <= LOSS_FAIR_MAX -> CarrierQuality.GOOD
        medianLatencyMs <= LATENCY_FAIR_MAX && lossPercent <= LOSS_FAIR_MAX * 2 -> CarrierQuality.FAIR
        else -> CarrierQuality.POOR
    }

    fun median(values: List<Long>): Long {
        if (values.isEmpty()) return 0
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2
        } else {
            sorted[middle]
        }
    }

    fun medianDouble(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        } else {
            sorted[middle]
        }
    }

    /** Agrupa por operador y roaming y ordena de mejor a peor. */
    fun aggregate(samples: List<CarrierSample>): List<CarrierGroup> =
        samples.groupBy { sample -> groupKey(sample.operator, sample.roaming) }
            .map { (key, group) ->
                val ordered = group.sortedBy { sample -> sample.createdAt }
                val medianLatency = median(ordered.map { sample -> sample.latencyMs })
                val meanLoss = ordered.map { sample -> sample.lossPercent }.average()

                CarrierGroup(
                    key = key,
                    operator = normalizeOperator(ordered.first().operator),
                    roaming = ordered.first().roaming,
                    sampleCount = ordered.size,
                    medianLatencyMs = medianLatency,
                    meanJitterMs = ordered.map { sample -> sample.jitterMs }.average().toLong(),
                    meanLossPercent = meanLoss,
                    medianDownMbps = medianDouble(ordered.mapNotNull { sample -> sample.downMbps }),
                    lastAt = ordered.maxOf { sample -> sample.createdAt },
                    quality = quality(medianLatency, meanLoss),
                    samples = ordered,
                )
            }
            .sortedWith(
                compareBy<CarrierGroup> { group -> group.quality.ordinal }
                    .thenBy { group -> group.medianLatencyMs }
                    .thenBy { group -> group.meanLossPercent },
            )

    /** El mejor grupo: el primero tras ordenar. */
    fun best(groups: List<CarrierGroup>): CarrierGroup? = groups.firstOrNull()

    /** Latencia o raya si no hay datos. */
    fun formatLatency(value: Long?): String = value?.let { millis -> "$millis ms" } ?: "—"

    /** Velocidad o raya si no se midió. */
    fun formatMbps(value: Double?): String =
        value?.let { mbps -> String.format(java.util.Locale.US, "%.2f Mbps", mbps) } ?: "—"
}
