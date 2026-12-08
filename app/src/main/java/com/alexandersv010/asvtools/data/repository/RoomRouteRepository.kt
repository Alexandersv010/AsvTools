package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.RouteDao
import com.alexandersv010.asvtools.data.local.entity.RouteEntity
import com.alexandersv010.asvtools.data.local.entity.RoutePointEntity
import com.alexandersv010.asvtools.data.local.entity.RouteWithPoints
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Implementación de [RouteRepository] sobre Room. */
@Singleton
class RoomRouteRepository @Inject constructor(
    private val routeDao: RouteDao,
) : RouteRepository {

    override fun observeRoutes(): Flow<List<RouteEntity>> = routeDao.observeRoutes()

    override suspend fun getRoute(routeId: Long): RouteWithPoints? =
        routeDao.getRouteWithPoints(routeId)?.let { routeWithPoints ->
            routeWithPoints.copy(
                points = routeWithPoints.points.sortedBy { point -> point.pointIndex },
            )
        }

    override suspend fun insertRoute(route: RouteEntity): Long = routeDao.insertRoute(route)

    override suspend fun insertPoint(point: RoutePointEntity): Long = routeDao.insertPoint(point)

    override suspend fun updateLiveSummary(
        routeId: Long,
        durationMs: Long,
        distanceMeters: Double,
        elevationGainMeters: Double,
        maxSpeedMps: Double,
        averageSpeedMps: Double,
        pointCount: Int,
    ) = routeDao.updateLiveSummary(
        routeId = routeId,
        durationMs = durationMs,
        distanceMeters = distanceMeters,
        elevationGainMeters = elevationGainMeters,
        maxSpeedMps = maxSpeedMps,
        averageSpeedMps = averageSpeedMps,
        pointCount = pointCount,
    )

    override suspend fun finishRoute(
        routeId: Long,
        endedAt: Long,
        durationMs: Long,
        distanceMeters: Double,
        elevationGainMeters: Double,
        maxSpeedMps: Double,
        averageSpeedMps: Double,
        pointCount: Int,
    ) = routeDao.finishRoute(
        routeId = routeId,
        endedAt = endedAt,
        durationMs = durationMs,
        distanceMeters = distanceMeters,
        elevationGainMeters = elevationGainMeters,
        maxSpeedMps = maxSpeedMps,
        averageSpeedMps = averageSpeedMps,
        pointCount = pointCount,
    )

    override suspend fun deleteRoute(routeId: Long) = routeDao.deleteRoute(routeId)
}
