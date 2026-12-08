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

    suspend fun updateLiveSummary(
        routeId: Long,
        durationMs: Long,
        distanceMeters: Double,
        elevationGainMeters: Double,
        maxSpeedMps: Double,
        averageSpeedMps: Double,
        pointCount: Int,
    )

    suspend fun finishRoute(
        routeId: Long,
        endedAt: Long,
        durationMs: Long,
        distanceMeters: Double,
        elevationGainMeters: Double,
        maxSpeedMps: Double,
        averageSpeedMps: Double,
        pointCount: Int,
    )

    suspend fun deleteRoute(routeId: Long)
}
