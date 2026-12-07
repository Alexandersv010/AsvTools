package com.alexandersv010.asvtools.feature.bluetooth.finder

import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceKind

enum class FinderPhase {
    SELECTING,
    SEARCHING,
    STOPPED,
}

enum class FinderTrend {
    UNKNOWN,
    CLOSER,
    FARTHER,
    STABLE,
}

enum class FinderStopReason {
    USER,
    BACKGROUND,
    LEFT_SCREEN,
    SCAN_FAILED,
    BLUETOOTH_OFF,
}

enum class FinderError {
    NO_BLUETOOTH,
    BLUETOOTH_OFF,
    PERMISSION,
    NO_SCANNER,
    SCAN_FAILED,
}

data class FinderDeviceOption(
    val address: String,
    val name: String,
    val rssi: Int?,
    val rssiEma: Double?,
    val kind: BleDeviceKind,
    val lastSeen: Long?,
    val fromHistory: Boolean,
)

data class FinderUiState(
    val phase: FinderPhase = FinderPhase.SELECTING,
    val isDiscovering: Boolean = false,
    val discovered: List<FinderDeviceOption> = emptyList(),
    val history: List<FinderDeviceOption> = emptyList(),
    val selected: FinderDeviceOption? = null,
    val isSearching: Boolean = false,
    val smoothedRssi: Double? = null,
    val trend: FinderTrend = FinderTrend.UNKNOWN,
    val maxRssi: Int? = null,
    val minRssi: Int? = null,
    val elapsedSeconds: Long = 0L,
    val staleSeconds: Int = 0,
    val lastSeenAt: Long? = null,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val stopReason: FinderStopReason? = null,
    val error: FinderError? = null,
    val hasBluetooth: Boolean = true,
    val bluetoothEnabled: Boolean = true,
) {
    val stale: Boolean get() = isSearching && staleSeconds > 10
}

/** Mapa del RSSI suavizado (-100…-40 dBm) a un tamaño de barra de 0…1. */
fun signalFraction(rssi: Double?): Float =
    (((rssi ?: -100.0) + 100.0) / 60.0).coerceIn(0.0, 1.0).toFloat()
