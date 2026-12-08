package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Resumen de una ruta grabada.
 *
 * Mientras la ruta está en curso, [endedAt] es null y los totales se van
 * actualizando con cada punto. Al terminar se guarda también la duración
 * completa y las velocidades calculadas.
 */
@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Nombre visible en el historial. */
    val name: String,
    /** Inicio de la grabación en epoch millis. */
    val startedAt: Long,
    /** Fin de la grabación; null mientras la ruta sigue activa. */
    val endedAt: Long?,
    /** Duración total desde el inicio hasta el fin, en milisegundos. */
    val durationMs: Long,
    /** Distancia acumulada en metros. */
    val distanceMeters: Double,
    /** Desnivel positivo acumulado en metros. */
    val elevationGainMeters: Double,
    /** Velocidad máxima observada en m/s. */
    val maxSpeedMps: Double,
    /** Velocidad media de la ruta en m/s. */
    val averageSpeedMps: Double,
    /** Número de puntos GPS guardados. */
    val pointCount: Int,
)
