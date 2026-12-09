package com.alexandersv010.asvtools.feature.sensors.speedometer

import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Unidad visible de velocidad y distancia. */
enum class SpeedUnit {
    KMH,
    MPH,
}

/** Calidad de la señal GPS según la precisión de la última posición. */
enum class SignalQuality {
    SEARCHING,
    GOOD,
    WEAK,
}

/**
 * Lógica pura del velocímetro.
 *
 * Convierte m/s, calcula velocidad derivada con la distancia y el tiempo,
 * suaviza lecturas, acumula distancia y formatea las cifras. No usa Android.
 */
object SpeedometerMath {

    const val MPS_TO_KMH = 3.6
    const val MPS_TO_MPH = 2.2369362920544
    const val METERS_PER_MILE = 1609.344

    /** Por encima de esto la lectura se descarta como error del GPS. */
    const val MAX_SPEED_MPS = 120.0

    /** Un salto mayor entre dos posiciones no cuenta como distancia. */
    const val MAX_SEGMENT_METERS = 1000.0

    /** Por debajo de esta velocidad no se acumula distancia (ruido parado). */
    const val MIN_MOVING_SPEED_MPS = 0.5

    const val GOOD_ACCURACY_M = 20f
    const val DEFAULT_SMOOTHING_SAMPLES = 5
    const val BASE_SMOOTHING_ALPHA = 0.35

    private const val EARTH_RADIUS_METERS = 6_371_008.8

    fun isValidSpeed(speedMps: Double): Boolean =
        speedMps.isFinite() && speedMps >= 0.0 && speedMps <= MAX_SPEED_MPS

    fun toKmh(speedMps: Double): Double =
        if (speedMps.isFinite()) speedMps * MPS_TO_KMH else 0.0

    fun toMph(speedMps: Double): Double =
        if (speedMps.isFinite()) speedMps * MPS_TO_MPH else 0.0

    fun convert(speedMps: Double, unit: SpeedUnit): Double = when (unit) {
        SpeedUnit.KMH -> toKmh(speedMps)
        SpeedUnit.MPH -> toMph(speedMps)
    }

    /** Distancia entre dos coordenadas en metros (haversine). */
    fun distanceMeters(
        fromLatitude: Double,
        fromLongitude: Double,
        toLatitude: Double,
        toLongitude: Double,
    ): Double {
        if (!fromLatitude.isFinite() || !fromLongitude.isFinite() ||
            !toLatitude.isFinite() || !toLongitude.isFinite()
        ) {
            return 0.0
        }
        val fromLat = Math.toRadians(fromLatitude)
        val toLat = Math.toRadians(toLatitude)
        val deltaLat = toLat - fromLat
        val deltaLon = Math.toRadians(toLongitude - fromLongitude)
        val sinLat = sin(deltaLat / 2.0)
        val sinLon = sin(deltaLon / 2.0)
        val h = sinLat * sinLat + cos(fromLat) * cos(toLat) * sinLon * sinLon
        return 2.0 * EARTH_RADIUS_METERS * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    /** Velocidad a partir de la distancia y el tiempo, o null si no vale. */
    fun derivedSpeedMps(distanceMeters: Double, elapsedMillis: Long): Double? {
        if (elapsedMillis <= 0L) return null
        if (!distanceMeters.isFinite() || distanceMeters < 0.0) return null
        val speed = distanceMeters / (elapsedMillis / 1000.0)
        return if (isValidSpeed(speed)) speed else null
    }

    /** Media de las últimas [window] lecturas; 0 si la lista está vacía. */
    fun movingAverage(values: List<Double>, window: Int = DEFAULT_SMOOTHING_SAMPLES): Double {
        val valid = values.filter { value -> value.isFinite() && value >= 0.0 }
        if (valid.isEmpty()) return 0.0
        val size = window.coerceAtLeast(1)
        val tail = valid.takeLast(size)
        return tail.sum() / tail.size
    }

    /** Suavizado exponencial; la primera lectura se devuelve tal cual. */
    fun smoothedSpeed(
        previousSmoothed: Double?,
        reading: Double,
        alpha: Double = BASE_SMOOTHING_ALPHA,
    ): Double {
        if (!isValidSpeed(reading)) return previousSmoothed ?: 0.0
        if (previousSmoothed == null || !previousSmoothed.isFinite()) return reading
        val factor = alpha.coerceIn(0.0, 1.0)
        return previousSmoothed + factor * (reading - previousSmoothed)
    }

    /** Suma un tramo válido; los saltos grandes no cuentan. */
    fun accumulateDistance(previousMeters: Double, segmentMeters: Double): Double {
        val base = if (previousMeters.isFinite() && previousMeters >= 0.0) previousMeters else 0.0
        if (!segmentMeters.isFinite() || segmentMeters < 0.0) return base
        if (segmentMeters > MAX_SEGMENT_METERS) return base
        return base + segmentMeters
    }

    fun updateMax(previousMax: Double, speedMps: Double): Double {
        val base = if (previousMax.isFinite() && previousMax >= 0.0) previousMax else 0.0
        return if (isValidSpeed(speedMps)) maxOf(base, speedMps) else base
    }

    /** Velocidad media del viaje, o 0 si no hay tiempo. */
    fun averageSpeedMps(distanceMeters: Double, elapsedMillis: Long): Double {
        if (!distanceMeters.isFinite() || distanceMeters < 0.0) return 0.0
        if (elapsedMillis <= 0L) return 0.0
        return distanceMeters / (elapsedMillis / 1000.0)
    }

    /** Cifra redondeada, sin decimales, para la pantalla grande. */
    fun formatSpeed(speedMps: Double, unit: SpeedUnit): String {
        val value = convert(speedMps, unit).coerceAtLeast(0.0)
        return String.format(Locale.ROOT, "%.0f", value)
    }

    /** Distancia en metros o en la unidad de la velocidad elegida. */
    fun formatDistance(distanceMeters: Double, unit: SpeedUnit): String {
        val meters = if (distanceMeters.isFinite()) {
            distanceMeters.coerceAtLeast(0.0)
        } else {
            0.0
        }
        return when (unit) {
            SpeedUnit.KMH -> if (meters < 1000.0) {
                "${String.format(Locale.ROOT, "%.0f", meters)} m"
            } else {
                "${(meters / 1000.0).twoDecimals()} km"
            }

            SpeedUnit.MPH -> if (meters < METERS_PER_MILE / 10.0) {
                "${String.format(Locale.ROOT, "%.0f", meters)} m"
            } else {
                "${(meters / METERS_PER_MILE).twoDecimals()} mi"
            }
        }
    }

    fun signalQuality(accuracyMeters: Float?, hasFix: Boolean): SignalQuality {
        if (!hasFix) return SignalQuality.SEARCHING
        if (accuracyMeters == null || !accuracyMeters.isFinite()) return SignalQuality.GOOD
        return if (accuracyMeters <= GOOD_ACCURACY_M) {
            SignalQuality.GOOD
        } else {
            SignalQuality.WEAK
        }
    }

    /** Precisión en metros para la pantalla, o null si no hay dato. */
    fun formatAccuracy(accuracyMeters: Float?): String? {
        if (accuracyMeters == null || !accuracyMeters.isFinite()) return null
        return String.format(Locale.ROOT, "±%.0f m", accuracyMeters.coerceAtLeast(0f))
    }

    private fun Double.twoDecimals(): String =
        String.format(Locale.ROOT, "%.2f", this).replace('.', ',')
}
