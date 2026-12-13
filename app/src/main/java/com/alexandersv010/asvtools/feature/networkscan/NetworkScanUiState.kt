package com.alexandersv010.asvtools.feature.networkscan

import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind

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
    val stage: ScanStage = ScanStage.SWEEP,
    val totalHosts: Int = 0,
    val scannedHosts: Int = 0,
    val foundIps: List<String> = emptyList(),
    /** Lista guardada de la red, ya con las pistas del escaneo si lo hay. */
    val devices: List<DeviceCardModel> = emptyList(),
    /** Dispositivos del último escaneo, para la ficha con pistas. */
    val freshDevices: Map<String, ScannedDevice> = emptyMap(),
    val query: String = "",
    val kindFilter: DeviceKind? = null,
    val notice: ScanNotice? = null,
    val savedScanId: Long? = null,
    /** null mientras no se sabe; false si Android no dejó leer ninguna MAC. */
    val macAvailable: Boolean? = null,
) {

    /** Progreso entre 0 y 1 de la fase actual, para la barra de la UI. */
    val progress: Float
        get() = if (totalHosts <= 0) 0f else (scannedHosts.toFloat() / totalHosts).coerceIn(0f, 1f)

    val isScanning: Boolean get() = phase == ScanPhase.SCANNING

    /** Se puede escanear si hay red y no hay un escaneo en marcha. */
    val canScan: Boolean get() = network != null && !isScanning

    /** Lista después del buscador y del filtro de tipo. */
    val visibleDevices: List<DeviceCardModel>
        get() = filterDevices(devices = devices, query = query, kind = kindFilter)

    /** Cuántos dispositivos de la red son nuevos. */
    val newDeviceCount: Int get() = devices.count { device -> device.isNew }

    /** Tipos presentes en la lista, para el filtro. */
    val availableKinds: List<DeviceKind>
        get() = devices.map { device -> device.kind }.distinct().sorted()
}
