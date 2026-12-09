package com.alexandersv010.asvtools.feature.maps.waypoints

import android.graphics.Bitmap
import android.net.Uri
import com.alexandersv010.asvtools.data.local.entity.WaypointEntity

/** Orden de la lista de waypoints. */
enum class WaypointSort { DATE, NAME }

/** Estado de la lista de puntos guardados. */
data class WaypointsUiState(
    val waypoints: List<WaypointEntity> = emptyList(),
    val query: String = "",
    val sort: WaypointSort = WaypointSort.DATE,
    val isLoading: Boolean = true,
    val deleteTarget: WaypointEntity? = null,
)

/** Estado del formulario de alta y edición. */
data class WaypointEditUiState(
    val isNew: Boolean = true,
    val name: String = "",
    val notes: String = "",
    val latitude: String = "",
    val longitude: String = "",
    val error: WaypointError? = null,
    val locationPermissionMissing: Boolean = false,
    val locationUnavailable: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val saveFailed: Boolean = false,
    val isMissing: Boolean = false,
)

/** Estado del detalle de un waypoint. */
data class WaypointDetailUiState(
    val isLoading: Boolean = true,
    val waypoint: WaypointEntity? = null,
    val isMissing: Boolean = false,
    val distanceMeters: Double? = null,
    val bearingDegrees: Double? = null,
    val locationPermissionMissing: Boolean = false,
    val locationUnavailable: Boolean = false,
    val qrBitmap: Bitmap? = null,
    val qrError: Boolean = false,
    val shareQrUri: Uri? = null,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val deleteError: Boolean = false,
)
