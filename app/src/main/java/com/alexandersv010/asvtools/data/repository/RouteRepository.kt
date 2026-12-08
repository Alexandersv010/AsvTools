package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.RouteEntity
import com.alexandersv010.asvtools.data.local.entity.RoutePointEntity
import com.alexandersv010.asvtools.data.local.entity.RouteWithPoints
import kotlinx.coroutines.flow.Flow

/** Contrato de persistencia de las rutas. */
interface RouteRepository {

    fun observeRoutes(): Flow<List<RouteEntity>>

    suspend fun getRoute(routeId: Long): RouteWithPoints?

    suspend fun insertRoute(route: RouteEntity): Long

    suspend fun insertPoint(point: RoutePointEntity): Long

    /** Totales y estadísticas de una ruta en curso. */
    suspend fun updateSummary(
        routeId: Long,
        durationMs: Long,
        movingDurationMs: Long,
        distanceMeters: Double,
        elevationGainMeters: Double,
        elevationLossMeters: Double,
        maxSpeedMps: Double,
        averageSpeedMps: Double,
        currentSpeedMps: Double,
        bestPaceMps: Double,
        minAltitudeMeters: Double?,
        maxAltitudeMeters: Double?,
        averageAccuracyMeters: Double,
        signalLostMs: Long,
        signalLostPercent: Double,
        pointCount: Int,
    )

    suspend fun finishRoute(
        routeId: Long,
        endedAt: Long,
        durationMs: Long,
        movingDurationMs: Long,
        distanceMeters: Double,
        elevationGainMeters: Double,
        elevationLossMeters: Double,
        maxSpeedMps: Double,
        averageSpeedMps: Double,
        currentSpeedMps: Double,
        bestPaceMps: Double,
        minAltitudeMeters: Double?,
        maxAltitudeMeters: Double?,
        averageAccuracyMeters: Double,
        signalLostMs: Long,
        signalLostPercent: Double,
        pointCount: Int,
    )

    suspend fun deleteRoute(routeId: Long)
}
