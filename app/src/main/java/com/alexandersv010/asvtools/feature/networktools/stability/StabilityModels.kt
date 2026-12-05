package com.alexandersv010.asvtools.feature.networktools.stability

import kotlin.math.abs

/** Fase del monitor que ve la UI. */
enum class StabilityPhase { IDLE, MONITORING, STOPPED }

/** Quién mantiene la medición: la app abierta o el servicio en primer plano. */
enum class StabilityRunMode { LOCAL, SERVICE }

/**
 * Método real de una muestra o de una sesión.
 *
 * ICMP significa `InetAddress.isReachable`, que Android puede resolver por TCP
 * internamente: la UI lo aclara y nunca promete un ping ICMP puro.
 */
enum class StabilityProbeMethod { ICMP, TCP, MIXED, NONE }

/** Calidad cualitativa de una sesión. */
enum class StabilityQuality { EXCELLENT, GOOD, FAIR, BAD }

/** Una muestra individual del monitor. */
data class StabilitySample(
    /** Momento de la muestra en epoch millis. */
    val timestamp: Long,
    /** Latencia en milisegundos, o null si no hubo respuesta. */
    val latencyMs: Long?,
    /** Método usado en esta muestra. */
    val method: StabilityProbeMethod,
)

/**
 * Umbrales visibles de calidad.
 *
 * Se usan tanto en el cálculo como en el texto de ayuda de la UI para que el
 * usuario sepa por qué una sesión es Excelente, Buena, Regular o Mala.
 */
object StabilityThresholds {
    const val EXCELLENT_MAX_LOSS_PERCENT = 0.0
    const val EXCELLENT_MAX_JITTER_MS = 20.0

    const val GOOD_MAX_LOSS_PERCENT = 2.0
    const val GOOD_MAX_JITTER_MS = 50.0

    const val FAIR_MAX_LOSS_PERCENT = 5.0
    const val FAIR_MAX_JITTER_MS = 100.0
}

/** Estadísticas calculadas de una lista de muestras. */
data class StabilityMetrics(
    val sampleCount: Int = 0,
    val lostCount: Int = 0,
    val lossPercent: Double = 0.0,
    val averageMs: Double? = null,
    val minMs: Long? = null,
    val maxMs: Long? = null,
    val jitterMs: Double? = null,
    val quality: StabilityQuality? = null,
) {
    companion object {

        /**
         * Calcula media, mínimo, máximo, jitter y pérdida.
         *
         * El jitter solo compara muestras consecutivas que ambas respondieron:
         * si una se perdió, no se inventa una diferencia contra null.
         */
        fun from(samples: List<StabilitySample>): StabilityMetrics {
            if (samples.isEmpty()) return StabilityMetrics()

            val successful = samples.mapNotNull { sample -> sample.latencyMs }
            val lost = samples.size - successful.size
            val lossPercent = (lost.toDouble() / samples.size.toDouble()) * 100.0

            val average = successful.takeIf { it.isNotEmpty() }?.average()
            val min = successful.minOrNull()
            val max = successful.maxOrNull()

            var jitterSum = 0.0
            var jitterCount = 0
            for (index in 1 until samples.size) {
                val previous = samples[index - 1].latencyMs ?: continue
                val current = samples[index].latencyMs ?: continue
                jitterSum += abs((current - previous).toDouble())
                jitterCount++
            }
            val jitter = if (jitterCount > 0) jitterSum / jitterCount else null

            return StabilityMetrics(
                sampleCount = samples.size,
                lostCount = lost,
                lossPercent = lossPercent,
                averageMs = average,
                minMs = min,
                maxMs = max,
                jitterMs = jitter,
                quality = qualityFor(lossPercent = lossPercent, jitterMs = jitter),
            )
        }

        /** Método de toda la sesión a partir de los métodos de sus muestras. */
        fun methodOf(samples: List<StabilitySample>): StabilityProbeMethod {
            val methods = samples.map { sample -> sample.method }.toSet()
            val usedIcmp = StabilityProbeMethod.ICMP in methods
            val usedTcp = StabilityProbeMethod.TCP in methods

            return when {
                usedIcmp && usedTcp -> StabilityProbeMethod.MIXED
                usedIcmp -> StabilityProbeMethod.ICMP
                usedTcp -> StabilityProbeMethod.TCP
                else -> StabilityProbeMethod.NONE
            }
        }

        /** Calidad según pérdida y jitter; sin respuestas siempre es mala. */
        fun qualityFor(lossPercent: Double, jitterMs: Double?): StabilityQuality {
            val jitter = jitterMs ?: 0.0

            return when {
                lossPercent <= StabilityThresholds.EXCELLENT_MAX_LOSS_PERCENT &&
                    jitter <= StabilityThresholds.EXCELLENT_MAX_JITTER_MS ->
                    StabilityQuality.EXCELLENT

                lossPercent <= StabilityThresholds.GOOD_MAX_LOSS_PERCENT &&
                    jitter <= StabilityThresholds.GOOD_MAX_JITTER_MS ->
                    StabilityQuality.GOOD

                lossPercent <= StabilityThresholds.FAIR_MAX_LOSS_PERCENT &&
                    jitter <= StabilityThresholds.FAIR_MAX_JITTER_MS ->
                    StabilityQuality.FAIR

                else -> StabilityQuality.BAD
            }
        }
    }
}

/**
 * Estado vivo del monitor.
 *
 * Es un `StateFlow` compartido: lo escribe el servicio (o la medición local) y
 * lo leen la pantalla y la notificación.
 */
data class StabilityLiveState(
    val phase: StabilityPhase = StabilityPhase.IDLE,
    val host: String = "",
    val intervalMs: Long = 1_000L,
    val mode: StabilityRunMode? = null,
    val samples: List<StabilitySample> = emptyList(),
    val currentLatencyMs: Long? = null,
    val currentMethod: StabilityProbeMethod? = null,
    val metrics: StabilityMetrics = StabilityMetrics(),
    val sessionMethod: StabilityProbeMethod? = null,
    val sessionId: Long? = null,
    val saveError: Boolean = false,
)
