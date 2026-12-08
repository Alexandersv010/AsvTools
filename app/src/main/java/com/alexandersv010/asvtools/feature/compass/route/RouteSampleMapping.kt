package com.alexandersv010.asvtools.feature.compass.route

import com.alexandersv010.asvtools.data.local.entity.RoutePointEntity
import com.alexandersv010.asvtools.feature.compass.route.processing.RouteSample

/**
 * Convierte los puntos de Room en la muestra pura que usan estadísticas,
 * gráficas y exportaciones. Se conserva el orden de `pointIndex`.
 */
internal fun List<RoutePointEntity>.toRouteSamples(): List<RouteSample> =
    map { point ->
        RouteSample(
            latitude = point.latitude,
            longitude = point.longitude,
            altitude = point.altitude,
            accuracy = point.accuracy,
            timestamp = point.timestamp,
        )
    }
