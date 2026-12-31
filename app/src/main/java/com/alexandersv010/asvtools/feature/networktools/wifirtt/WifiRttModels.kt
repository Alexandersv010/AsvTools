package com.alexandersv010.asvtools.feature.networktools.wifirtt

/** Motivo por el que Wi-Fi RTT no se puede usar en este móvil. */
enum class RttUnsupported {
    OLD_ANDROID,
    NO_FEATURE,
    NO_SERVICE,
    NO_PERMISSION,
}

/** Aviso de una búsqueda sin resultados o de un fallo. */
enum class RttMessage {
    NO_COMPATIBLE_APS,
    SCAN_FAILED,
    RANGING_FAILED,
}

/** Por qué falló una medida concreta. */
enum class RttFailure {
    DOES_NOT_SUPPORT,
    FAILED,
}

/** Punto de acceso compatible con 802.11mc. */
data class RttAccessPoint(
    val ssid: String?,
    val bssid: String,
    val frequencyMhz: Int,
    val levelDbm: Int,
)

/** Medida de un punto de acceso, con su error y el número de intentos. */
data class RttMeasurement(
    val bssid: String,
    val distanceM: Double,
    val stdDevM: Double,
    val successfulMeasurements: Int,
    val attemptedMeasurements: Int,
    val rssiDbm: Int?,
    val failure: RttFailure? = null,
)

/** Estado de la pantalla «Distancia al router». */
data class WifiRttUiState(
    val unsupported: RttUnsupported? = null,
    val isScanning: Boolean = false,
    val isRanging: Boolean = false,
    val accessPoints: List<RttAccessPoint> = emptyList(),
    val measurements: List<RttMeasurement> = emptyList(),
    val message: RttMessage? = null,
    val hasSearched: Boolean = false,
    val showDetails: Boolean = true,
    val settingsOpen: Boolean = false,
) {
    val isWorking: Boolean get() = isScanning || isRanging
}
