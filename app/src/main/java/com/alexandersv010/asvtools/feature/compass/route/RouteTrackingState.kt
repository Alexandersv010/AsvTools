package com.alexandersv010.asvtools.feature.compass.route

import com.alexandersv010.asvtools.data.local.entity.RoutePointEntity

/** Estado observable del rastreador, compartido por la pantalla y el servicio. */
data class RouteTrackingState(
    val status: RouteTrackingStatus = RouteTrackingStatus.IDLE,
    val routeId: Long? = null,
    val routeName: String = "",
    val points: List<RoutePointEntity> = emptyList(),
    val distanceMeters: Double = 0.0,
    val durationMs: Long = 0L,
    val movingDurationMs: Long = 0L,
    val elevationGainMeters: Double = 0.0,
    val elevationLossMeters: Double = 0.0,
    val minAltitudeMeters: Double? = null,
    val maxAltitudeMeters: Double? = null,
    val maxSpeedMps: Double = 0.0,
    val averageSpeedMps: Double = 0.0,
    val bestPaceMps: Double = 0.0,
    val averageAccuracyMeters: Double = 0.0,
    val signalLostMs: Long = 0L,
    val signalLostPercent: Double = 0.0,
    val pointCount: Int = 0,
    val currentSpeedMps: Double? = null,
    val altitudeMeters: Double? = null,
    val accuracyMeters: Double? = null,
    val currentPoint: RouteMapPoint? = null,
    val startedAt: Long? = null,
    val isSignalLost: Boolean = false,
    val isAccuracyPoor: Boolean = false,
    val isApproximate: Boolean = false,
    val isRestoring: Boolean = true,
    val serviceActive: Boolean = false,
    val isRecovered: Boolean = false,
    val error: RouteRecordingError? = null,
) {
    val isActive: Boolean
        get() = status == RouteTrackingStatus.RECORDING ||
            status == RouteTrackingStatus.PAUSED

    val hasRoute: Boolean
        get() = routeId != null && points.isNotEmpty()

    val canStartNew: Boolean
        get() = status == RouteTrackingStatus.IDLE || status == RouteTrackingStatus.FINISHED
}

/** Estado del motor de grabación. */
enum class RouteTrackingStatus {
    IDLE,
    RECORDING,
    PAUSED,
    FINISHED,
}

/** Fallos que la pantalla puede explicar sin exponer detalles internos. */
enum class RouteRecordingError {
    PERMISSION,
    LOCATION_DISABLED,
    START_FAILED,
    SAVE_FAILED,
}

/** Punto mínimo que necesita el mapa; separa la UI de la entidad de Room. */
data class RouteMapPoint(
    val latitude: Double,
    val longitude: Double,
)
