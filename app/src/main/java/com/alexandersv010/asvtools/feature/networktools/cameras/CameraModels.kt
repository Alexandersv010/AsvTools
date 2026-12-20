package com.alexandersv010.asvtools.feature.networktools.cameras

/** Fase de la búsqueda de cámaras. */
enum class CameraPhase {
    IDLE,
    SEARCHING,
    FINISHED,
    CANCELLED,
    FAILED,
}

/**
 * Cámara o pista de cámara encontrada en la red local.
 *
 * Los campos que no llegan por ningún servicio se quedan en null o vacíos; la
 * interfaz no inventa fabricante, modelo ni URL.
 */
data class NetworkCamera(
    val id: String,
    val ip: String,
    val name: String? = null,
    val manufacturer: String? = null,
    val model: String? = null,
    val openPorts: List<Int> = emptyList(),
    val rtspUrls: List<String> = emptyList(),
    val sources: List<String> = emptyList(),
    val server: String? = null,
    /** true si el OPTIONS de RTSP respondió 401 (pide credenciales). */
    val requiresAuth: Boolean? = null,
)

/** Estado de la pantalla «Cámaras en la red». */
data class CameraDiscoveryUiState(
    val phase: CameraPhase = CameraPhase.IDLE,
    val progress: Float = 0f,
    val cameras: List<NetworkCamera> = emptyList(),
) {
    val isSearching: Boolean get() = phase == CameraPhase.SEARCHING
    val isEmpty: Boolean get() = phase == CameraPhase.FINISHED && cameras.isEmpty()
}

/** Resultado de una búsqueda completa. */
data class CameraDiscoveryResult(
    val cameras: List<NetworkCamera>,
    val hadFailure: Boolean = false,
)
