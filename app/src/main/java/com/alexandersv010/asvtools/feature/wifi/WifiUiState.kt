package com.alexandersv010.asvtools.feature.wifi

/** Avisos de la pantalla WiFi. */
enum class WifiNotice {
    /** Faltan permisos de ubicación/dispositivos cercanos. */
    PERMISSION_MISSING,
    /** Los servicios de ubicación están apagados (Android los exige para escanear). */
    LOCATION_DISABLED,
    /** Android limita los escaneos; hay que esperar. */
    THROTTLED,
    /** El escaneo terminó sin ninguna red. */
    EMPTY,
    /** El escaneo falló. */
    FAILED,
}

/** Filtro de la lista de redes cercanas. */
enum class WifiFilter {
    ALL,
    BAND_24,
    BAND_5,
    BAND_6,
    SECURE,
    OPEN,
}

/** Estado de la pantalla WiFi. */
data class WifiUiState(
    val isLoadingConnected: Boolean = true,
    val connected: ConnectedNetworkInfo? = null,
    /** Si la tarjeta de la red conectada está plegada. */
    val isConnectedCollapsed: Boolean = false,
    val isScanning: Boolean = false,
    val networks: List<NearbyNetwork> = emptyList(),
    val groups: List<NearbyGroup> = emptyList(),
    val channelLoads: List<ChannelLoad> = emptyList(),
    val filter: WifiFilter = WifiFilter.ALL,
    /** Momento (elapsedRealtime) en que terminó el último escaneo. */
    val lastScanElapsedMs: Long? = null,
    val notice: WifiNotice? = null,
    /** Segundos que faltan para poder reintentar (throttling). */
    val retryInSeconds: Int? = null,
    val selectedNetwork: NearbyNetwork? = null,
) {
    val isRefreshing: Boolean
        get() = isLoadingConnected || isScanning

    val hasScanned: Boolean
        get() = lastScanElapsedMs != null
}
