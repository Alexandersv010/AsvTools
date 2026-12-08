package com.alexandersv010.asvtools.feature.compass.route.processing

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Distancia en metros entre dos coordenadas (haversine, sin librerías de Android). */
internal fun distanceBetweenMeters(
    startLatitude: Double,
    startLongitude: Double,
    endLatitude: Double,
    endLongitude: Double,
): Double {
    if (!startLatitude.isFinite() || !startLongitude.isFinite() ||
        !endLatitude.isFinite() || !endLongitude.isFinite()
    ) {
        return 0.0
    }
    val startLatRad = startLatitude * PI / 180.0
    val endLatRad = endLatitude * PI / 180.0
    val deltaLat = (endLatitude - startLatitude) * PI / 180.0
    val deltaLon = (endLongitude - startLongitude) * PI / 180.0
    val sinLat = sin(deltaLat / 2.0)
    val sinLon = sin(deltaLon / 2.0)
    val a = sinLat * sinLat + cos(startLatRad) * cos(endLatRad) * sinLon * sinLon
    val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceIn(0.0, 1.0)))
    return EARTH_RADIUS_METERS * c
}

/** Radio medio terrestre usado por el cálculo de distancia. */
internal const val EARTH_RADIUS_METERS = 6_371_000.0

/** Metros por grado de latitud (aproximación suficiente para rutas locales). */
internal const val METERS_PER_DEGREE_LATITUDE = 111_320.0
