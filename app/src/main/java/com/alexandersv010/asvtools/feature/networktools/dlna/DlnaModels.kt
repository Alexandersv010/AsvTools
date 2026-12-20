package com.alexandersv010.asvtools.feature.networktools.dlna

/** Servicio UPnP anunciado en la descripción del dispositivo. */
data class DlnaService(
    val serviceType: String,
    val controlUrl: String,
)

/** Un dispositivo DLNA/UPnP con su descripción ya leída. */
data class DlnaDevice(
    val key: String,
    val ip: String?,
    val friendlyName: String?,
    val manufacturer: String?,
    val modelName: String?,
    val deviceType: String?,
    val locationUrl: String,
    val port: Int?,
    val udn: String?,
    val services: List<DlnaService> = emptyList(),
    val server: String? = null,
) {
    val displayName: String
        get() = friendlyName?.takeIf { it.isNotBlank() }
            ?: ip?.let { value -> "UPnP $value" }
            ?: locationUrl

    /** URL de control de AVTransport, si el dispositivo lo ofrece. */
    val avTransportUrl: String?
        get() = services.firstOrNull { service ->
            service.serviceType.contains("AVTransport", ignoreCase = true) &&
                service.controlUrl.isNotBlank()
        }?.controlUrl

    val hasAvTransport: Boolean get() = avTransportUrl != null

    val category: DlnaCategory
        get() = DlnaParser.classify(deviceType, friendlyName, modelName)
}

/** Tipo aproximado para la lista. */
enum class DlnaCategory {
    TV,
    SPEAKER,
    RENDERER,
    SERVER,
    OTHER,
}

/** Fase de la búsqueda DLNA/UPnP. */
enum class DlnaPhase {
    IDLE,
    SEARCHING,
    FINISHED,
    CANCELLED,
    FAILED,
}

/** Avisos breves tras una acción de reproducción. */
enum class DlnaNotice {
    SENT,
    STOPPED,
    FAILED,
    NO_TRANSPORT,
    EMPTY_URL,
    INVALID_URL,
}

/** Estado de la pantalla «Dispositivos DLNA/UPnP». */
data class DlnaUiState(
    val phase: DlnaPhase = DlnaPhase.IDLE,
    val progress: Float = 0f,
    val devices: List<DlnaDevice> = emptyList(),
    val mediaUrl: String = "",
    val busyKey: String? = null,
    val notice: DlnaNotice? = null,
    val noticeDetail: String? = null,
) {
    val isSearching: Boolean get() = phase == DlnaPhase.SEARCHING
    val isEmpty: Boolean get() = phase == DlnaPhase.FINISHED && devices.isEmpty()
}

/** Resultado de una búsqueda completa. */
data class DlnaDiscoveryResult(
    val devices: List<DlnaDevice>,
)

/** Resultado de enviar, reproducir o parar. */
data class DlnaActionResult(
    val ok: Boolean,
    val error: String? = null,
)
