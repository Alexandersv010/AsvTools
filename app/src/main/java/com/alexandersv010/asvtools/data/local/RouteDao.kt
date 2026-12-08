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

    /** Actualiza los totales mientras la ruta sigue activa. */
    @Query(
        """
        UPDATE routes SET
            durationMs = :durationMs,
            distanceMeters = :distanceMeters,
            elevationGainMeters = :elevationGainMeters,
            maxSpeedMps = :maxSpeedMps,
            averageSpeedMps = :averageSpeedMps,
            pointCount = :pointCount
        WHERE id = :routeId
        """,
    )
    suspend fun updateLiveSummary(
        routeId: Long,
        durationMs: Long,
        distanceMeters: Double,
        elevationGainMeters: Double,
        maxSpeedMps: Double,
        averageSpeedMps: Double,
        pointCount: Int,
    )

    /** Cierra la ruta y guarda los totales definitivos. */
    @Query(
        """
        UPDATE routes SET
            endedAt = :endedAt,
            durationMs = :durationMs,
            distanceMeters = :distanceMeters,
            elevationGainMeters = :elevationGainMeters,
            maxSpeedMps = :maxSpeedMps,
            averageSpeedMps = :averageSpeedMps,
            pointCount = :pointCount
        WHERE id = :routeId
        """,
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

    /** Borra una ruta; sus puntos se borran en cascada. */
    @Query("DELETE FROM routes WHERE id = :routeId")
    suspend fun deleteRoute(routeId: Long)
}
