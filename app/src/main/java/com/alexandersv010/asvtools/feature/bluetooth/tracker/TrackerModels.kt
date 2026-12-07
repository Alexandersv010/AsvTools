package com.alexandersv010.asvtools.feature.bluetooth.tracker

import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceSnapshot
import com.alexandersv010.asvtools.feature.bluetooth.UNKNOWN_BLE_NAME
import java.util.Locale
import kotlin.math.abs

enum class TrackerVerdict {
    OBSERVING,
    SUSPICIOUS,
    PROBABLE,
}

enum class WatchPhase {
    IDLE,
    SCANNING,
    RESTING,
    STOPPED,
}

enum class WatchStopReason {
    USER,
    BACKGROUND,
    MAX_DURATION,
    LEFT_SCREEN,
    BLUETOOTH_OFF,
    SCAN_FAILED,
}

enum class TrackerHint {
    IBEACON,
    EDDYSTONE,
    APPLE_FIND_MY,
    TILE,
    CHIPOLO,
    SAMSUNG_SMARTTAG,
    UNNAMED,
    NON_CONNECTABLE,
    TRACKER_VENDOR,
}

/** Evidencia que se muestra y que alimenta la puntuación. */
data class TrackerEvidence(
    val sessions: Int,
    val presentMinutes: Int,
    val meanRssi: Double,
    val recentRssi: Double,
    val maxRssi: Int,
    val movementCorrelation: Double?,
    val movementReversals: Int,
    val movementWindows: Int,
) {
    /** La señal no se ha desplomado respecto al máximo observado. */
    val rssiStable: Boolean
        get() = maxRssi - recentRssi <= 20.0 && meanRssi >= -90.0

    val sessionPoints: Int
        get() = when {
            sessions >= 6 -> 3
            sessions >= 4 -> 2
            sessions >= 2 -> 1
            else -> 0
        }

    val timePoints: Int
        get() = when {
            presentMinutes >= 30 -> 3
            presentMinutes >= 15 -> 2
            presentMinutes >= 5 -> 1
            else -> 0
        }

    val stabilityPoints: Int
        get() = if (rssiStable) 1 else 0

    /**
     * Correlación entre la media de RSSI de cada ventana y el movimiento del
     * teléfono: 2 puntos si es clara, 1 si hay patrón de subida/bajada.
     */
    val movementPoints: Int
        get() {
            val correlation = movementCorrelation?.let(::abs) ?: 0.0
            return when {
                correlation >= 0.55 && movementWindows >= 3 -> 2
                (correlation >= 0.35 && movementWindows >= 2) ||
                    movementReversals >= 3 -> 1
                else -> 0
            }
        }

    val score: Int
        get() = sessionPoints + timePoints + stabilityPoints + movementPoints

    val hasMovementEvidence: Boolean
        get() = movementPoints >= 1

    val verdict: TrackerVerdict
        get() = when {
            sessions >= 3 &&
                presentMinutes >= 15 &&
                rssiStable &&
                hasMovementEvidence &&
                score >= 5 -> TrackerVerdict.PROBABLE

            score >= 3 || (sessions >= 3 && presentMinutes >= 10) ->
                TrackerVerdict.SUSPICIOUS

            else -> TrackerVerdict.OBSERVING
        }
}

data class TrackerDeviceUi(
    val address: String,
    val name: String,
    val verdict: TrackerVerdict,
    val evidence: TrackerEvidence,
    val hints: List<TrackerHint>,
    val manufacturerName: String?,
    val connectable: Boolean,
    val lastSeen: Long,
    val rssiEma: Double,
) {
    val score: Int get() = evidence.score
    val sessions: Int get() = evidence.sessions
    val minutes: Int get() = evidence.presentMinutes
}

data class TrackerDetectorUiState(
    val phase: WatchPhase = WatchPhase.IDLE,
    val isRunning: Boolean = false,
    val devices: List<TrackerDeviceUi> = emptyList(),
    val pendingAlerts: List<TrackerDeviceUi> = emptyList(),
    val elapsedSeconds: Long = 0L,
    val phaseRemainingSeconds: Int = 0,
    val ignoredCount: Int = 0,
    val stopReason: WatchStopReason? = null,
    val hasBluetooth: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val motionSensorAvailable: Boolean = true,
    val error: TrackerError? = null,
)

enum class TrackerError {
    NO_BLUETOOTH,
    BLUETOOTH_OFF,
    PERMISSION,
    SCAN_FAILED,
}

/** Pistas de tipo; nunca se usan como veredicto por sí solas. */
object TrackerHintDetector {

    private const val IBEACON_PREFIX = "0215"
    private const val APPLE_FIND_MY_PREFIX = "1219"
    private const val EDDYSTONE_UUID = "0000feaa-0000-1000-8000-00805f9b34fb"
    private const val TILE_SERVICE = "0000feed-0000-1000-8000-00805f9b34fb"
    private const val TILE_SERVICE_ALT = "0000feec-0000-1000-8000-00805f9b34fb"
    private const val CHIPOLO_SERVICE = "0000fe33-0000-1000-8000-00805f9b34fb"
    private const val SMARTTAG_SERVICE = "0000fd5a-0000-1000-8000-00805f9b34fb"
    private const val SMARTTAG_SERVICE_ALT = "0000fd59-0000-1000-8000-00805f9b34fb"

    fun hintsFor(device: BleDeviceSnapshot): List<TrackerHint> = hintsFor(
        name = device.name,
        manufacturerId = device.manufacturerId,
        manufacturerDataHex = device.manufacturerDataHex,
        serviceUuids = device.serviceUuids,
        connectable = device.connectable,
    )

    fun hintsFor(
        name: String,
        manufacturerId: Int?,
        manufacturerDataHex: String?,
        serviceUuids: List<String>,
        connectable: Boolean,
    ): List<TrackerHint> = buildList {
        val services = serviceUuids.map { uuid -> uuid.lowercase(Locale.ROOT) }.toSet()
        val data = manufacturerDataHex?.replace(" ", "")?.uppercase(Locale.ROOT)

        if (manufacturerId == 0x004C && data?.startsWith(IBEACON_PREFIX) == true) {
            add(TrackerHint.IBEACON)
        }
        if (EDDYSTONE_UUID in services) add(TrackerHint.EDDYSTONE)
        if (manufacturerId == 0x004C && data?.startsWith(APPLE_FIND_MY_PREFIX) == true) {
            add(TrackerHint.APPLE_FIND_MY)
        }
        if (
            TILE_SERVICE in services ||
            TILE_SERVICE_ALT in services ||
            manufacturerId == 0x00C7
        ) {
            add(TrackerHint.TILE)
        }
        if (CHIPOLO_SERVICE in services) add(TrackerHint.CHIPOLO)
        if (SMARTTAG_SERVICE in services || SMARTTAG_SERVICE_ALT in services) {
            add(TrackerHint.SAMSUNG_SMARTTAG)
        }
        if (name == UNKNOWN_BLE_NAME) add(TrackerHint.UNNAMED)
        if (!connectable) add(TrackerHint.NON_CONNECTABLE)
        if (manufacturerId in TRACKER_VENDORS) add(TrackerHint.TRACKER_VENDOR)
    }

    private val TRACKER_VENDORS = setOf(0x004C, 0x0075, 0x00C7)
}
