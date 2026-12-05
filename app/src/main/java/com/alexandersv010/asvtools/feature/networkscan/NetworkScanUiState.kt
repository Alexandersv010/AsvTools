package com.alexandersv010.asvtools.feature.networkscan

/** Fase del escaneo. */
enum class ScanPhase { IDLE, SCANNING, FINISHED, CANCELLED, FAILED }

/**
 * Avisos de la pantalla. El texto se pone en la UI (recursos en español).
 */
enum class ScanNotice {
    /** No hay ninguna red conectada. */
    NO_NETWORK,

    /** La red actual no es local (datos móviles o VPN). */
    NOT_LOCAL_NETWORK,

    /** La red es más grande que /24 y solo se escanea el bloque local. */
    SUBNET_LIMITED,

    /** Se alcanzó el máximo de hosts por escaneo. */
    HOSTS_CAPPED,

    /** El usuario canceló el escaneo. */
    CANCELLED,

    /** La app pasó a segundo plano y se canceló el escaneo. */
    CANCELLED_BY_BACKGROUND,

    /** El escaneo falló por un error inesperado. */
    FAILED,

    /** El escaneo terminó pero no se pudo guardar. */
    SAVE_FAILED,

    /** El escaneo terminó y se guardó en el historial. */
    SAVED,
}

/** Estado de la pantalla del analizador de red. */
data class NetworkScanUiState(
    val isLoadingNetwork: Boolean = true,
    val network: NetworkSnapshot? = null,
    val phase: ScanPhase = ScanPhase.IDLE,
    val totalHosts: Int = 0,
    val scannedHosts: Int = 0,
    val foundIps: List<String> = emptyList(),
    val devices: List<ScannedDevice> = emptyList(),
    val notice: ScanNotice? = null,
    val savedScanId: Long? = null,
) {

    /** Progreso entre 0 y 1 para la barra de la UI. */
    val progress: Float
        get() = if (totalHosts <= 0) 0f else (scannedHosts.toFloat() / totalHosts).coerceIn(0f, 1f)

    val isScanning: Boolean get() = phase == ScanPhase.SCANNING

    /** Se puede escanear si hay red y no hay un escaneo en marcha. */
    val canScan: Boolean get() = network != null && !isScanning
}
