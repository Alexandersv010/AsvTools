package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.alexandersv010.asvtools.data.local.entity.RouteEntity
import com.alexandersv010.asvtools.data.local.entity.RoutePointEntity
import com.alexandersv010.asvtools.data.local.entity.RouteWithPoints
import kotlinx.coroutines.flow.Flow

/** Acceso a las rutas grabadas y a sus puntos. */
@Dao
interface RouteDao {

    @Insert
    suspend fun insertRoute(route: RouteEntity): Long

    @Insert
    suspend fun insertPoint(point: RoutePointEntity): Long

    /** Rutas terminadas del historial, de la más reciente a la más antigua. */
    @Query("SELECT * FROM routes WHERE endedAt IS NOT NULL ORDER BY startedAt DESC")
    fun observeRoutes(): Flow<List<RouteEntity>>

    /** Una ruta con sus puntos, o null si ya no existe. */
    @Transaction
    @Query("SELECT * FROM routes WHERE id = :routeId")
    suspend fun getRouteWithPoints(routeId: Long): RouteWithPoints?

    /** Una ruta concreta, sin cargar los puntos. */
    @Query("SELECT * FROM routes WHERE id = :routeId")
    suspend fun getRoute(routeId: Long): RouteEntity?

    /**
     * Actualiza los totales y las estadísticas mientras la ruta sigue activa.
     *
     * Se llama con cada punto aceptado; no toca `endedAt`.
     */
    @Query(
        """
        UPDATE routes SET
            durationMs = :durationMs,
            movingDurationMs = :movingDurationMs,
            distanceMeters = :distanceMeters,
            elevationGainMeters = :elevationGainMeters,
            elevationLossMeters = :elevationLossMeters,
            maxSpeedMps = :maxSpeedMps,
            averageSpeedMps = :averageSpeedMps,
            currentSpeedMps = :currentSpeedMps,
            bestPaceMps = :bestPaceMps,
            minAltitudeMeters = :minAltitudeMeters,
            maxAltitudeMeters = :maxAltitudeMeters,
            averageAccuracyMeters = :averageAccuracyMeters,
            signalLostMs = :signalLostMs,
            signalLostPercent = :signalLostPercent,
            pointCount = :pointCount
        WHERE id = :routeId
        """,
    )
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

    /** Marca el fin de la ruta; la duración ya se guardó con [updateSummary]. */
    @Query("UPDATE routes SET endedAt = :endedAt WHERE id = :routeId")
    suspend fun markFinished(routeId: Long, endedAt: Long)

    /**
     * Cierra la ruta y guarda los totales definitivos en una sola transacción,
     * para que `endedAt` y las estadísticas no queden desacompasados.
     */
    @Transaction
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
    ) {
        updateSummary(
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
        markFinished(routeId = routeId, endedAt = endedAt)
    }

    /** Borra una ruta; sus puntos se borran en cascada. */
    @Query("DELETE FROM routes WHERE id = :routeId")
    suspend fun deleteRoute(routeId: Long)

    @Query("DELETE FROM routes")
    suspend fun deleteAllRoutes()
}
