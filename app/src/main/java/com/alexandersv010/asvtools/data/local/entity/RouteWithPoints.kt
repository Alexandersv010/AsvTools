package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

/** Una ruta con todos sus puntos, ordenados por [RoutePointEntity.pointIndex]. */
data class RouteWithPoints(
    @Embedded val route: RouteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "routeId",
    )
    val points: List<RoutePointEntity>,
)
