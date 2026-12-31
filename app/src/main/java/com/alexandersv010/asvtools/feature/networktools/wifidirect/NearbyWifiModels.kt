package com.alexandersv010.asvtools.feature.networktools.wifidirect

/** Qué tecnología se usa al buscar dispositivos cercanos. */
enum class NearbyWifiMode {
    BOTH,
    DIRECT,
    AWARE,
}

/** Estado de la sesión de Wi-Fi Aware. */
enum class AwareStatus {
    IDLE,
    ATTACHING,
    SEARCHING,
    PUBLISHED,
    FAILED,
    ENDED,
}

/** Avisos de la búsqueda cuando algo falla. */
enum class NearbyWifiMessage {
    DIRECT_FAILED,
    DIRECT_BUSY,
    AWARE_FAILED,
}

/** Un dispositivo descubierto por Wi-Fi Direct. */
data class P2pPeer(
    val name: String,
    val address: String,
    val status: Int,
    val isGroupOwner: Boolean,
    val wpsPbc: Boolean,
    val wpsKeypad: Boolean,
    val wpsDisplay: Boolean,
    val serviceDiscovery: Boolean,
)

/** Un dispositivo descubierto por Wi-Fi Aware. */
data class AwarePeer(
    val id: Int,
    val serviceInfo: String?,
)

/** Estado de «Wi-Fi Direct y Aware». */
data class NearbyWifiUiState(
    val directAvailable: Boolean = false,
    val awareAvailable: Boolean = false,
    val mode: NearbyWifiMode = NearbyWifiMode.BOTH,
    val permissionMissing: Boolean = false,
    val isDiscovering: Boolean = false,
    val p2pPeers: List<P2pPeer> = emptyList(),
    val awarePeers: List<AwarePeer> = emptyList(),
    val awareStatus: AwareStatus = AwareStatus.IDLE,
    val message: NearbyWifiMessage? = null,
    val hasSearched: Boolean = false,
    val settingsOpen: Boolean = false,
) {
    val hasAnyHardware: Boolean get() = directAvailable || awareAvailable
}
