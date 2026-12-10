package com.alexandersv010.asvtools.feature.networktools.alerts

import com.alexandersv010.asvtools.feature.networkscan.DeviceType

/**
 * Dispositivo recordado de la red local.
 *
 * [key] es estable: la MAC normalizada si se conoce y, si no, la IP. Así el
 * mismo aparato no se duplica entre escaneos aunque cambie de IP.
 */
data class KnownDevice(
    val key: String,
    val name: String,
    val ip: String,
    val mac: String?,
    val vendor: String?,
    val deviceType: DeviceType,
    val firstSeen: Long,
    val lastSeen: Long,
    val seenCount: Int,
    /** true si el dueño lo marcó como conocido; si no, se pinta como nuevo. */
    val isKnown: Boolean,
)

/** Una aparición concreta de un dispositivo, para el historial de Room. */
data class DeviceSighting(
    val key: String,
    val ip: String,
    val seenAt: Long,
)

/** Tipo de tiempo relativo, sin texto, para poder probarlo. */
enum class RelativeAgeKind { JUST_NOW, MINUTES, HOURS, DAYS }

/** Edad de un avistamiento en la unidad más cómoda. */
data class RelativeAge(val kind: RelativeAgeKind, val amount: Int)

/** Aviso breve que la pantalla muestra encima de la lista. */
enum class AlertsNotice {
    SAVED,
    SCAN_FAILED,
    NO_NETWORK,
    NOT_LOCAL_NETWORK,
    FORGOTTEN,
    FORGOTTEN_ALL,
    MARKED_ALL,
}

/** Estado completo de la pantalla de alertas de red. */
data class NetworkAlertsUiState(
    val devices: List<KnownDevice> = emptyList(),
    val alertsEnabled: Boolean = false,
    val isScanning: Boolean = false,
    val scannedHosts: Int = 0,
    val totalHosts: Int = 0,
    val lastScanAt: Long? = null,
    val networkName: String? = null,
    val newDeviceKeys: Set<String> = emptySet(),
    val notice: AlertsNotice? = null,
    val showForgetAllDialog: Boolean = false,
) {
    /** Dispositivos que el dueño aún no ha marcado como conocidos. */
    val newDevices: List<KnownDevice> get() = devices.filter { device -> !device.isKnown }

    /** Dispositivos ya marcados como conocidos. */
    val knownDevices: List<KnownDevice> get() = devices.filter { device -> device.isKnown }

    val isFirstScan: Boolean get() = lastScanAt == null
}
