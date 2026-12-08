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

    override suspend fun updateSummary(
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
    ) = routeDao.updateSummary(
        routeId = routeId,
        durationMs = durationMs,
        movingDurationMs = movingDurationMs,
        distanceMeters = distanceMeters,
        elevationGainMeters = elevationGainMeters,
        elevationLossMeters = elevationLossMeters,
        maxSpeedMps = maxSpeedMps,
        averageSpeedMps = averageSpeedMps,
        currentSpeedMps = currentSpeedMps,
        bestPaceMps = bestPaceMps,
        minAltitudeMeters = minAltitudeMeters,
        maxAltitudeMeters = maxAltitudeMeters,
        averageAccuracyMeters = averageAccuracyMeters,
        signalLostMs = signalLostMs,
        signalLostPercent = signalLostPercent,
        pointCount = pointCount,
    )

    override suspend fun finishRoute(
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
    ) = routeDao.finishRoute(
        routeId = routeId,
        endedAt = endedAt,
        durationMs = durationMs,
        movingDurationMs = movingDurationMs,
        distanceMeters = distanceMeters,
        elevationGainMeters = elevationGainMeters,
        elevationLossMeters = elevationLossMeters,
        maxSpeedMps = maxSpeedMps,
        averageSpeedMps = averageSpeedMps,
        currentSpeedMps = currentSpeedMps,
        bestPaceMps = bestPaceMps,
        minAltitudeMeters = minAltitudeMeters,
        maxAltitudeMeters = maxAltitudeMeters,
        averageAccuracyMeters = averageAccuracyMeters,
        signalLostMs = signalLostMs,
        signalLostPercent = signalLostPercent,
        pointCount = pointCount,
    )

    override suspend fun deleteRoute(routeId: Long) = routeDao.deleteRoute(routeId)
}
