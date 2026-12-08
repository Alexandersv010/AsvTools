package com.alexandersv010.asvtools.feature.compass.route.processing

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Punto que sale del filtro listo para guardarse en `route_points`.
 *
 * La velocidad no viaja aquí: las estadísticas la calculan siempre con el
 * tiempo transcurrido entre puntos, nunca con el campo del GPS.
 */
data class FilteredFix(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val accuracy: Double,
    val timestamp: Long,
)

/**
 * Filtro de Kalman 1D por eje (posición y velocidad) y puerta de calidad.
 *
 * Se trabaja en un plano local en metros: la posición se mide respecto al
 * primer fix aceptado. Cada eje tiene el estado `[posición, velocidad]` y una
 * matriz de covarianza 2×2; el modelo es de velocidad constante con ruido de
 * proceso. Con `smoothingEnabled = false` el filtro solo deja pasar los fixes
 * válidos, sin suavizar, para que el ajuste se pueda desactivar.
 *
 * Reglas de descarte:
 * - precisión peor que [maxAccuracyMeters] o coordenadas no finitas;
 * - tiempo que no avanza (fix duplicado o anterior);
 * - salto que implicaría más de [maxPlausibleSpeedMps] (por defecto 45 m/s,
 *   unos 162 km/h) entre el último punto filtrado y el nuevo.
 *
 * La instancia es de un solo hilo: el motor de grabación la usa dentro de su
 * mutex, un fix cada vez.
 */
class KalmanRouteFilter(
    private val maxAccuracyMeters: Double = 30.0,
    private val maxPlausibleSpeedMps: Double = 45.0,
    private val altitudeSmoothingFactor: Double = 0.3,
) {

    /** Permite desactivar el suavizado sin perder la puerta de calidad. */
    var smoothingEnabled: Boolean = true

    private val latitudeAxis = Axis()
    private val longitudeAxis = Axis()

    private var originLatitude = 0.0
    private var originLongitude = 0.0
    private var metersPerDegreeLongitude = METERS_PER_DEGREE_LATITUDE
    private var initialized = false
    private var lastTimestamp = 0L
    private var lastFix: FilteredFix? = null
    private var smoothedAltitude: Double? = null

    /** Olvida todo el estado; se llama al empezar una ruta nueva. */
    fun reset() {
        latitudeAxis.clear()
        longitudeAxis.clear()
        initialized = false
        lastTimestamp = 0L
        lastFix = null
        smoothedAltitude = null
    }

    /**
     * Arranca el filtro en un punto ya guardado (ruta recuperada o reanudada).
     *
     * Se usa posición conocida y velocidad 0 con covarianza amplia para que el
     * primer fix nuevo corrija rápido sin arrastrar un salto artificial.
     */
    fun seed(latitude: Double, longitude: Double, altitude: Double?, timestamp: Long) {
        reset()
        if (!latitude.isFinite() || !longitude.isFinite()) return
        originLatitude = latitude
        originLongitude = longitude
        metersPerDegreeLongitude = metersPerDegreeLongitudeAt(latitude)
        latitudeAxis.initialize(velocityVariance = SEED_VELOCITY_VARIANCE)
        longitudeAxis.initialize(velocityVariance = SEED_VELOCITY_VARIANCE)
        initialized = true
        lastTimestamp = timestamp
        smoothedAltitude = altitude
        lastFix = FilteredFix(
            latitude = latitude,
            longitude = longitude,
            altitude = altitude,
            accuracy = 0.0,
            timestamp = timestamp,
        )
    }

    /**
     * Procesa un fix crudo. Devuelve null si hay que descartarlo.
     */
    fun update(
        latitude: Double,
        longitude: Double,
        altitude: Double?,
        accuracy: Double,
        timestamp: Long,
    ): FilteredFix? {
        if (!latitude.isFinite() || !longitude.isFinite()) return null
        if (accuracy.isFinite() && accuracy > maxAccuracyMeters) return null

        if (!initialized) {
            originLatitude = latitude
            originLongitude = longitude
            metersPerDegreeLongitude = metersPerDegreeLongitudeAt(latitude)
            latitudeAxis.initialize(velocityVariance = INITIAL_VELOCITY_VARIANCE)
            longitudeAxis.initialize(velocityVariance = INITIAL_VELOCITY_VARIANCE)
            initialized = true
            lastTimestamp = timestamp
            smoothedAltitude = altitude
            return FilteredFix(latitude, longitude, altitude, accuracy, timestamp)
                .also { lastFix = it }
        }

        val deltaSeconds = (timestamp - lastTimestamp) / 1_000.0
        if (deltaSeconds <= 0.0) return null

        val previous = lastFix
        if (previous != null) {
            val jumpMeters = distanceBetweenMeters(
                previous.latitude,
                previous.longitude,
                latitude,
                longitude,
            )
            val impliedSpeed = jumpMeters / deltaSeconds
            if (impliedSpeed.isFinite() && impliedSpeed > maxPlausibleSpeedMps) {
                // Salto imposible: se descarta el fix y se conserva el estado.
                return null
            }
        }

        val measuredX = (longitude - originLongitude) * metersPerDegreeLongitude
        val measuredY = (latitude - originLatitude) * METERS_PER_DEGREE_LATITUDE
        val measurementVariance = accuracy.coerceAtLeast(MIN_ACCURACY_METERS).let { it * it }

        val filteredLatitude: Double
        val filteredLongitude: Double
        if (smoothingEnabled) {
            latitudeAxis.predict(deltaSeconds)
            longitudeAxis.predict(deltaSeconds)
            latitudeAxis.update(measuredY, measurementVariance)
            longitudeAxis.update(measuredX, measurementVariance)
            filteredLatitude = originLatitude + latitudeAxis.position / METERS_PER_DEGREE_LATITUDE
            filteredLongitude = originLongitude + longitudeAxis.position / metersPerDegreeLongitude
        } else {
            latitudeAxis.trackRaw(measuredY)
            longitudeAxis.trackRaw(measuredX)
            filteredLatitude = latitude
            filteredLongitude = longitude
        }

        val filteredAltitude = smoothAltitude(altitude)
        val fix = FilteredFix(
            latitude = filteredLatitude,
            longitude = filteredLongitude,
            altitude = filteredAltitude,
            accuracy = accuracy,
            timestamp = timestamp,
        )
        lastTimestamp = timestamp
        lastFix = fix
        return fix
    }

    /** Media exponencial simple para que el perfil de altitud no vibre. */
    private fun smoothAltitude(rawAltitude: Double?): Double? {
        if (rawAltitude == null || !rawAltitude.isFinite()) return smoothedAltitude
        val previous = smoothedAltitude
        val value = if (!smoothingEnabled || previous == null) {
            rawAltitude
        } else {
            previous + altitudeSmoothingFactor * (rawAltitude - previous)
        }
        smoothedAltitude = value
        return value
    }

    private fun metersPerDegreeLongitudeAt(latitude: Double): Double =
        (METERS_PER_DEGREE_LATITUDE * cos(latitude * Math.PI / 180.0))
            .coerceAtLeast(MIN_LONGITUDE_SCALE)

    /** Estado y covarianza de un eje en el plano local (metros). */
    private class Axis {
        var position = 0.0
        var velocity = 0.0
        var p00 = 0.0
        var p01 = 0.0
        var p11 = 0.0

        fun clear() {
            position = 0.0
            velocity = 0.0
            p00 = 0.0
            p01 = 0.0
            p11 = 0.0
        }

        /** Fija el estado en el origen con incertidumbre alta. */
        fun initialize(velocityVariance: Double) {
            position = 0.0
            velocity = 0.0
            p00 = INITIAL_POSITION_VARIANCE
            p01 = 0.0
            p11 = velocityVariance
        }

        /** Predicción con velocidad constante y ruido de aceleración. */
        fun predict(deltaSeconds: Double) {
            position += velocity * deltaSeconds
            val dt2 = deltaSeconds * deltaSeconds
            val dt3 = dt2 * deltaSeconds
            val q = PROCESS_NOISE
            val newP00 = p00 + 2.0 * deltaSeconds * p01 + dt2 * p11 + q * dt3 / 3.0
            val newP01 = p01 + deltaSeconds * p11 + q * dt2 / 2.0
            val newP11 = p11 + q * deltaSeconds
            p00 = newP00
            p01 = newP01
            p11 = newP11
        }

        /** Corrección con la medida de posición y su varianza. */
        fun update(measurement: Double, measurementVariance: Double) {
            val innovation = measurement - position
            val innovationVariance = p00 + measurementVariance
            if (innovationVariance <= 0.0) return
            val gainPosition = p00 / innovationVariance
            val gainVelocity = p01 / innovationVariance
            position += gainPosition * innovation
            velocity += gainVelocity * innovation
            val newP00 = (1.0 - gainPosition) * p00
            val newP01 = (1.0 - gainPosition) * p01
            val newP11 = p11 - gainVelocity * p01
            p00 = newP00
            p01 = newP01
            p11 = newP11.coerceAtLeast(MIN_COVARIANCE)
        }

        /** Sin suavizado: el estado sigue al valor crudo con velocidad 0. */
        fun trackRaw(measurement: Double) {
            position = measurement
            velocity = 0.0
            p00 = INITIAL_POSITION_VARIANCE
            p01 = 0.0
            p11 = INITIAL_VELOCITY_VARIANCE
        }
    }

    private companion object {
        /** Varianza del ruido de proceso (m²/s³). */
        const val PROCESS_NOISE = 1.5

        /** Varianza inicial de posición: ~100 m de desviación típica. */
        const val INITIAL_POSITION_VARIANCE = 10_000.0

        /** Varianza inicial de velocidad: ~10 m/s de desviación típica. */
        const val INITIAL_VELOCITY_VARIANCE = 100.0

        /** Al recuperar una ruta no se arrastra velocidad previa. */
        const val SEED_VELOCITY_VARIANCE = 400.0

        /** La precisión medida nunca es menor de 1 m. */
        const val MIN_ACCURACY_METERS = 1.0

        /** Evita divisiones por cero cerca de los polos. */
        const val MIN_LONGITUDE_SCALE = 1.0

        /** La covarianza de velocidad no debe quedar negativa por redondeo. */
        const val MIN_COVARIANCE = 1e-6
    }

    /** Velocidad suavizada del estado, en m/s (solo informativa). */
    fun smoothedSpeedMps(): Double = hypot(latitudeAxis.velocity, longitudeAxis.velocity)

    /** Desviación de posición del filtro, útil en pruebas. */
    internal fun positionSigmaMeters(): Double = sqrt(latitudeAxis.p00.coerceAtLeast(0.0))
}
