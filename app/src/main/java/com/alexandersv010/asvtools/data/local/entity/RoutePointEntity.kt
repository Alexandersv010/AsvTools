package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Un punto GPS de una ruta.
 *
 * El índice compuesto lógico es [routeId] + [pointIndex]. Los índices de Room
 * aceleran la lectura ordenada de una ruta y la ordenación por tiempo.
 */
@Entity(
    tableName = "route_points",
    foreignKeys = [
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["id"],
            childColumns = ["routeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["routeId"]),
        Index(value = ["timestamp"]),
    ],
)
data class RoutePointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Ruta a la que pertenece el punto. */
    val routeId: Long,
    /** Posición del punto dentro de la ruta, empezando en 0. */
    val pointIndex: Int,
    val latitude: Double,
    val longitude: Double,
    /** Altitud en metros, si el proveedor la ofrece. */
    val altitude: Double?,
    /** Precisión horizontal en metros. */
    val accuracy: Double,
    /** Velocidad en m/s, si el proveedor la ofrece. */
    val speedMps: Double?,
    /** Rumbo en grados, si el proveedor lo ofrece. */
    val bearing: Double?,
    /** Momento del fix en epoch millis. */
    val timestamp: Long,
)
