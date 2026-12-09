package com.alexandersv010.asvtools.feature.maps.waypoints

import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Motivo por el que un waypoint no se puede guardar. */
enum class WaypointError {
    EMPTY_NAME,
    NAME_TOO_LONG,
    INVALID_LATITUDE,
    INVALID_LONGITUDE,
}

/** Longitud máxima del nombre visible. */
const val WAYPOINT_NAME_MAX_LENGTH = 80

private const val EARTH_RADIUS_METERS = 6_371_000.0

/** Valida nombre y coordenadas antes de guardar. */
fun validateWaypoint(name: String, latitude: Double, longitude: Double): WaypointError? {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return WaypointError.EMPTY_NAME
    if (trimmed.length > WAYPOINT_NAME_MAX_LENGTH) return WaypointError.NAME_TOO_LONG
    if (!latitude.isFinite() || latitude !in -90.0..90.0) return WaypointError.INVALID_LATITUDE
    if (!longitude.isFinite() || longitude !in -180.0..180.0) {
        return WaypointError.INVALID_LONGITUDE
    }
    return null
}

/** Distancia en metros con la fórmula de Haversine. */
fun distanceMeters(from: LatLon, to: LatLon): Double {
    val lat1 = Math.toRadians(from.latitude)
    val lat2 = Math.toRadians(to.latitude)
    val deltaLat = Math.toRadians(to.latitude - from.latitude)
    val deltaLon = Math.toRadians(to.longitude - from.longitude)
    val a = sin(deltaLat / 2.0).pow(2) +
        cos(lat1) * cos(lat2) * sin(deltaLon / 2.0).pow(2)
    return 2.0 * EARTH_RADIUS_METERS * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

/** Rumbo inicial en grados desde el norte, de 0 a 360. */
fun bearingDegrees(from: LatLon, to: LatLon): Double {
    val lat1 = Math.toRadians(from.latitude)
    val lat2 = Math.toRadians(to.latitude)
    val deltaLon = Math.toRadians(to.longitude - from.longitude)
    val y = sin(deltaLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)
    return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
}

/** Punto cardinal de 8 posiciones para un rumbo. */
fun cardinalDirection(degrees: Double): String {
    val directions = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val normalized = ((degrees % 360.0) + 360.0) % 360.0
    val index = (((normalized + 22.5) / 45.0).toInt()) % 8
    return directions[index]
}

/**
 * Enlace `geo:0,0?q=lat,lon(nombre)`.
 *
 * El nombre va codificado para que el enlace funcione con espacios y acentos;
 * los paréntesis exteriores se conservan.
 */
fun geoUri(latitude: Double, longitude: Double, name: String): String {
    val safeName = name.trim().ifEmpty { "Waypoint" }
    val encoded = URLEncoder.encode(safeName, "UTF-8").replace("+", "%20")
    return String.format(
        Locale.US,
        "geo:0,0?q=%.6f,%.6f(%s)",
        latitude,
        longitude,
        encoded,
    )
}

/** Distancia corta para la ficha: metros hasta 1 km y kilómetros después. */
fun formatDistance(meters: Double): String {
    if (!meters.isFinite() || meters < 0.0) return "—"
    return if (meters < 1_000.0) {
        String.format(Locale.US, "%.0f m", meters)
    } else {
        String.format(Locale.US, "%.2f km", meters / 1_000.0).replace('.', ',')
    }
}

/** Rumbo con grados y punto cardinal. */
fun formatBearing(degrees: Double): String {
    if (!degrees.isFinite()) return "—"
    return String.format(
        Locale.US,
        "%.0f° %s",
        ((degrees % 360.0) + 360.0) % 360.0,
        cardinalDirection(degrees),
    )
}
