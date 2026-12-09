package com.alexandersv010.asvtools.feature.maps.offline

import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon
import com.alexandersv010.asvtools.feature.maps.waypoints.distanceMeters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos

/** Modo de trabajo del mapa: navegar o medir. */
enum class MapMeasureMode { NONE, DISTANCE, AREA }

private const val EARTH_RADIUS_METERS = 6_371_000.0

/** Un punto solo vale si es finito y está dentro de los rangos de latitud y longitud. */
fun isValidMeasurePoint(point: LatLon): Boolean =
    point.latitude.isFinite() &&
        point.longitude.isFinite() &&
        point.latitude in -90.0..90.0 &&
        point.longitude in -180.0..180.0

/** Longitud total de la línea que une los puntos, en metros. */
fun totalDistanceMeters(points: List<LatLon>): Double {
    if (points.size < 2 || points.any { !isValidMeasurePoint(it) }) return 0.0
    return points.zipWithNext().sumOf { (from, to) -> distanceMeters(from, to) }
}

/**
 * Superficie del polígono cerrado, en metros cuadrados.
 *
 * Proyecta los puntos a un plano local en metros alrededor del centro del
 * polígono y aplica la fórmula del área con signo. Para zonas pequeñas o
 * medianas el error es despreciable.
 */
fun polygonAreaSquareMeters(points: List<LatLon>): Double {
    if (points.size < 3 || points.any { !isValidMeasurePoint(it) }) return 0.0
    val centerLat = points.map { it.latitude }.average()
    val centerLon = points.map { it.longitude }.average()
    val cosLat = cos(Math.toRadians(centerLat))
    val projected = points.map { point ->
        val x = Math.toRadians(point.longitude - centerLon) * EARTH_RADIUS_METERS * cosLat
        val y = Math.toRadians(point.latitude - centerLat) * EARTH_RADIUS_METERS
        x to y
    }
    var sum = 0.0
    for (index in projected.indices) {
        val (x1, y1) = projected[index]
        val (x2, y2) = projected[(index + 1) % projected.size]
        sum += x1 * y2 - x2 * y1
    }
    return abs(sum) / 2.0
}

/** Distancia de una medida: metros hasta 1 km y kilómetros después. */
fun formatMeasureDistance(meters: Double): String {
    if (!meters.isFinite() || meters < 0.0) return "—"
    return if (meters < 1_000.0) {
        String.format(Locale.US, "%.0f m", meters)
    } else {
        String.format(Locale.US, "%.2f km", meters / 1_000.0).replace('.', ',')
    }
}

/** Superficie de una medida: m², hectáreas o km² según el tamaño. */
fun formatMeasureArea(squareMeters: Double): String {
    if (!squareMeters.isFinite() || squareMeters < 0.0) return "—"
    return when {
        squareMeters < 10_000.0 ->
            String.format(Locale.US, "%.0f m²", squareMeters)

        squareMeters < 1_000_000.0 ->
            String.format(Locale.US, "%.2f ha", squareMeters / 10_000.0).replace('.', ',')

        else ->
            String.format(Locale.US, "%.2f km²", squareMeters / 1_000_000.0).replace('.', ',')
    }
}
