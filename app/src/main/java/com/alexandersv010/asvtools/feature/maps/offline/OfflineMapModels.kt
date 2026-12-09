package com.alexandersv010.asvtools.feature.maps.offline

import com.alexandersv010.asvtools.data.local.entity.WaypointEntity
import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon

/** Estado de la pantalla del mapa sin conexión. */
data class OfflineMapUiState(
    val hasLocationPermission: Boolean = false,
    val location: LatLon? = null,
    val hasCompass: Boolean = false,
    val headingDegrees: Float? = null,
    val isOnline: Boolean = true,
    val waypoints: List<WaypointEntity> = emptyList(),
    val selectedWaypoint: WaypointEntity? = null,
    val distanceToWaypoint: Double? = null,
    val bearingToWaypoint: Double? = null,
    val mode: MapMeasureMode = MapMeasureMode.NONE,
    val measurePoints: List<LatLon> = emptyList(),
)
