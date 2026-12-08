package com.alexandersv010.asvtools.feature.compass.route.processing

/** Punto ya filtrado que entra en el cálculo de estadísticas y exportaciones. */
data class RouteSample(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val accuracy: Double,
    val timestamp: Long,
)

/**
 * Resumen numérico de una ruta.
 *
 * [averageSpeedMps] usa la duración total (incluye pausas), igual que antes;
 * [movingDurationMs] suma solo los tramos en movimiento y [bestPaceMps] es el
 * mejor kilómetro de la ruta. Los tiempos sin señal descuentan el margen
 * normal de [RouteStatisticsCalculator.SIGNAL_LOST_GAP_MILLIS].
 */
data class RouteStatistics(
    val distanceMeters: Double = 0.0,
    val movingDurationMs: Long = 0L,
    val averageSpeedMps: Double = 0.0,
    val maxSpeedMps: Double = 0.0,
    val currentSpeedMps: Double = 0.0,
    val bestPaceMps: Double = 0.0,
    val elevationGainMeters: Double = 0.0,
    val elevationLossMeters: Double = 0.0,
    val minAltitudeMeters: Double? = null,
    val maxAltitudeMeters: Double? = null,
    val averageAccuracyMeters: Double = 0.0,
    val signalLostMs: Long = 0L,
    val signalLostPercent: Double = 0.0,
    val pointCount: Int = 0,
)

/**
 * Calcula todas las métricas a partir de los puntos aceptados.
 *
 * Las velocidades salen siempre de la distancia y del tiempo entre puntos, no
 * del campo `speed` del GPS. Es puro Kotlin para poder probarlo en la JVM.
 */
object RouteStatisticsCalculator {

    /** Un tramo más corto que esto se considera ruido y no suma distancia. */
    const val MIN_DISTANCE_STEP_METERS = 0.5

    /** Por debajo de esta velocidad el tramo no cuenta como movimiento. */
    const val MOVING_SPEED_THRESHOLD_MPS = 0.3

    /** Un hueco mayor que esto se interpreta como pérdida de señal. */
    const val SIGNAL_LOST_GAP_MILLIS = 10_000L

    /** Cambio de altitud mínimo que cuenta como desnivel. */
    const val ELEVATION_STEP_METERS = 0.5

    /** Ventana del «mejor ritmo»: el kilómetro más rápido. */
    const val BEST_PACE_WINDOW_METERS = 1_000.0

    /**
     * @param samples puntos aceptados, en orden temporal.
     * @param totalDurationMs duración del reloj de grabación, con pausas incluidas.
     */
    fun calculate(samples: List<RouteSample>, totalDurationMs: Long): RouteStatistics {
        if (samples.isEmpty()) return RouteStatistics()

        var distanceMeters = 0.0
        var movingDurationMs = 0L
        var maxSpeedMps = 0.0
        var currentSpeedMps = 0.0
        var elevationGainMeters = 0.0
        var elevationLossMeters = 0.0
        var signalLostMs = 0L
        var accuracySum = 0.0
        var accuracyCount = 0
        var minAltitudeMeters: Double? = null
        var maxAltitudeMeters: Double? = null

        val cumulativeDistance = DoubleArray(samples.size)
        val timestamps = LongArray(samples.size)

        samples.forEachIndexed { index, sample ->
            if (sample.accuracy.isFinite() && sample.accuracy > 0.0) {
                accuracySum += sample.accuracy
                accuracyCount++
            }
            val altitude = sample.altitude?.takeIf { it.isFinite() }
            if (altitude != null) {
                minAltitudeMeters = minAltitudeMeters?.let { minOf(it, altitude) } ?: altitude
                maxAltitudeMeters = maxAltitudeMeters?.let { maxOf(it, altitude) } ?: altitude
            }
            timestamps[index] = sample.timestamp

            if (index == 0) {
                cumulativeDistance[index] = 0.0
                return@forEachIndexed
            }

            val previous = samples[index - 1]
            val deltaMs = sample.timestamp - previous.timestamp
            val stepMeters = distanceBetweenMeters(
                previous.latitude,
                previous.longitude,
                sample.latitude,
                sample.longitude,
            )
            val countedStep = if (
                deltaMs > 0L && stepMeters.isFinite() && stepMeters >= MIN_DISTANCE_STEP_METERS
            ) {
                stepMeters
            } else {
                0.0
            }
            distanceMeters += countedStep
            cumulativeDistance[index] = distanceMeters

            val previousAltitude = previous.altitude?.takeIf { it.isFinite() }
            if (previousAltitude != null && altitude != null) {
                val difference = altitude - previousAltitude
                if (difference >= ELEVATION_STEP_METERS) {
                    elevationGainMeters += difference
                } else if (difference <= -ELEVATION_STEP_METERS) {
                    elevationLossMeters += -difference
                }
            }

            if (deltaMs > 0L) {
                val speedMps = countedStep * 1_000.0 / deltaMs
                currentSpeedMps = speedMps
                if (speedMps.isFinite() && speedMps > maxSpeedMps) {
                    maxSpeedMps = speedMps
                }
                if (speedMps >= MOVING_SPEED_THRESHOLD_MPS &&
                    deltaMs <= SIGNAL_LOST_GAP_MILLIS
                ) {
                    movingDurationMs += deltaMs
                }
                if (deltaMs > SIGNAL_LOST_GAP_MILLIS) {
                    signalLostMs += deltaMs - SIGNAL_LOST_GAP_MILLIS
                }
            } else {
                currentSpeedMps = 0.0
            }
        }

        val spanMs = (samples.last().timestamp - samples.first().timestamp).coerceAtLeast(0L)
        return RouteStatistics(
            distanceMeters = distanceMeters,
            movingDurationMs = movingDurationMs,
            averageSpeedMps = if (totalDurationMs > 0L) {
                distanceMeters * 1_000.0 / totalDurationMs
            } else {
                0.0
            },
            maxSpeedMps = maxSpeedMps,
            currentSpeedMps = currentSpeedMps,
            bestPaceMps = bestPaceMps(cumulativeDistance, timestamps),
            elevationGainMeters = elevationGainMeters,
            elevationLossMeters = elevationLossMeters,
            minAltitudeMeters = minAltitudeMeters,
            maxAltitudeMeters = maxAltitudeMeters,
            averageAccuracyMeters = if (accuracyCount > 0) accuracySum / accuracyCount else 0.0,
            signalLostMs = signalLostMs,
            signalLostPercent = if (spanMs > 0L) {
                (signalLostMs.toDouble() / spanMs).coerceIn(0.0, 1.0)
            } else {
                0.0
            },
            pointCount = samples.size,
        )
    }

    /**
     * Mejor ritmo: el kilómetro más rápido de la ruta.
     *
     * Se recorre la distancia acumulada con dos índices; si la ruta no llega a
     * un kilómetro devuelve 0 y la UI muestra «—».
     */
    private fun bestPaceMps(cumulativeDistance: DoubleArray, timestamps: LongArray): Double {
        if (cumulativeDistance.size < 2) return 0.0
        var best = 0.0
        var start = 0
        for (end in 1 until cumulativeDistance.size) {
            while (
                start < end &&
                cumulativeDistance[end] - cumulativeDistance[start] >= BEST_PACE_WINDOW_METERS
            ) {
                val splitMs = timestamps[end] - timestamps[start]
                if (splitMs > 0L) {
                    val pace = BEST_PACE_WINDOW_METERS * 1_000.0 / splitMs
                    if (pace.isFinite() && pace > best) best = pace
                }
                start++
            }
        }
        return best
    }
}
