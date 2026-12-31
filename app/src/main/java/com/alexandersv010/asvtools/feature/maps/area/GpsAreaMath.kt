package com.alexandersv010.asvtools.feature.maps.area

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Punto GPS con su precisión horizontal en metros. */
data class GeoAreaPoint(
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Double,
)

/** Superficie y perímetro de un polígono cerrado con el último punto unido al primero. */
data class GpsAreaResult(
    val areaM2: Double,
    val perimeterM: Double,
) {
    val areaHectares: Double get() = areaM2 / 10_000.0
    val areaAcres: Double get() = areaM2 / 4_046.8564224
}

/** Lógica pura del cálculo de superficie por GPS. */
object GpsAreaMath {

    private const val EARTH_RADIUS_M = 6_371_008.8

    /** Distancia ortodrómica entre dos puntos, en metros. */
    fun distanceM(a: GeoAreaPoint, b: GeoAreaPoint): Double {
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val dLat = lat2 - lat1
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val h = sin(dLat / 2).let { it * it } +
            cos(lat1) * cos(lat2) * sin(dLon / 2).let { it * it }
        return 2 * EARTH_RADIUS_M * asin(min(1.0, sqrt(h)))
    }

    /** Perímetro del polígono; con menos de tres puntos devuelve 0. */
    fun perimeterM(points: List<GeoAreaPoint>): Double {
        if (points.size < 3) return 0.0
        var total = 0.0
        for (index in points.indices) {
            total += distanceM(points[index], points[(index + 1) % points.size])
        }
        return total
    }

    /**
     * Superficie por proyección equirectangular local y fórmula del cordón.
     * Para parcelas de pocos kilómetros el error es despreciable frente a la
     * precisión de un GPS de móvil.
     */
    fun areaM2(points: List<GeoAreaPoint>): Double {
        if (points.size < 3) return 0.0
        val meanLat = points.sumOf { point -> point.latitude } / points.size
        val cosLat = cos(Math.toRadians(meanLat))
        var sum = 0.0
        for (index in points.indices) {
            val current = points[index]
            val next = points[(index + 1) % points.size]
            val x1 = Math.toRadians(current.longitude) * EARTH_RADIUS_M * cosLat
            val y1 = Math.toRadians(current.latitude) * EARTH_RADIUS_M
            val x2 = Math.toRadians(next.longitude) * EARTH_RADIUS_M * cosLat
            val y2 = Math.toRadians(next.latitude) * EARTH_RADIUS_M
            sum += x1 * y2 - x2 * y1
        }
        return abs(sum) / 2.0
    }

    fun calculate(points: List<GeoAreaPoint>): GpsAreaResult =
        GpsAreaResult(areaM2 = areaM2(points), perimeterM = perimeterM(points))

    /**
     * Aviso para parcelas pequeñas: la precisión del GPS puede cambiar mucho
     * la superficie. Se marca con precisión mala, con pocos puntos o con una
     * parcela muy pequeña.
     */
    fun hasSmallPlotWarning(points: List<GeoAreaPoint>): Boolean {
        if (points.size < 3) return false
        val area = areaM2(points)
        if (area <= 0.0 || area >= 1_000.0) return false
        val worstAccuracy = points.maxOf { point -> point.accuracyM }
        return worstAccuracy > 4.0 || points.size < 4 || area < 50.0
    }
}
