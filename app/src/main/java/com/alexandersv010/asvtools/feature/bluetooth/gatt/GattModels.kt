package com.alexandersv010.asvtools.feature.bluetooth.gatt

import java.util.Locale

enum class GattPhase {
    IDLE,
    CONNECTING,
    DISCOVERING,
    CONNECTED,
    ERROR,
}

enum class GattError {
    NO_BLUETOOTH,
    BLUETOOTH_OFF,
    PERMISSION,
    SCAN_FAILED,
    CONNECT_FAILED,
    CONNECT_TIMEOUT,
    GATT_133_FAILED,
    DISCOVERY_FAILED,
    DISCOVERY_TIMEOUT,
    READ_FAILED,
    WRITE_FAILED,
    NOTIFY_FAILED,
    NO_CCCD,
    DISCONNECTED,
}

enum class GattNotice {
    RETRYING_133,
    DISCONNECTED,
    BACKGROUND_CLOSED,
}

enum class GattLogKind {
    READ,
    WRITE,
    NOTIFY,
    ERROR,
}

enum class GattInterpretationKind {
    DEVICE_NAME,
    BATTERY_LEVEL,
    MODEL_NUMBER,
    SERIAL_NUMBER,
    FIRMWARE_REVISION,
    HARDWARE_REVISION,
    MANUFACTURER_NAME,
    HEART_RATE,
    TEMPERATURE,
    HUMIDITY,
    PRESSURE,
}

data class GattInterpretation(
    val kind: GattInterpretationKind,
    val value: String,
)

data class GattDeviceOption(
    val address: String,
    val name: String,
    val rssi: Int?,
    val fromHistory: Boolean,
)

data class GattDescriptorItem(
    val uuid: String,
    val name: String?,
)

data class GattCharacteristicItem(
    val key: String,
    val uuid: String,
    val name: String?,
    val readable: Boolean,
    val writable: Boolean,
    val writeNoResponse: Boolean,
    val notifiable: Boolean,
    val indicatable: Boolean,
    val descriptors: List<GattDescriptorItem>,
) {
    val hasNotifications: Boolean
        get() = notifiable || indicatable
}

data class GattServiceItem(
    val key: String,
    val uuid: String,
    val name: String?,
    val characteristics: List<GattCharacteristicItem>,
)

data class GattLogEntry(
    val id: Long,
    val at: Long,
    val kind: GattLogKind,
    val characteristicUuid: String,
    val characteristicName: String?,
    val hex: String,
    val ascii: String,
    val interpretation: GattInterpretation?,
    val changed: Boolean,
    val status: Int? = null,
)

data class GattUiState(
    val phase: GattPhase = GattPhase.IDLE,
    val isScanning: Boolean = false,
    val discovered: List<GattDeviceOption> = emptyList(),
    val history: List<GattDeviceOption> = emptyList(),
    val selected: GattDeviceOption? = null,
    val services: List<GattServiceItem> = emptyList(),
    val mtu: Int? = null,
    val error: GattError? = null,
    val errorStatus: Int? = null,
    val notice: GattNotice? = null,
    val readLog: List<GattLogEntry> = emptyList(),
    val notificationLog: List<GattLogEntry> = emptyList(),
    val notifyingKeys: Set<String> = emptySet(),
    val pendingNotificationKeys: Set<String> = emptySet(),
    val hasBluetooth: Boolean = true,
    val bluetoothEnabled: Boolean = true,
) {
    val isBusy: Boolean
        get() = phase == GattPhase.CONNECTING || phase == GattPhase.DISCOVERING
}

/** UUID estándar del descriptor de configuración de notificaciones. */
const val CCCD_UUID: String = "00002902-0000-1000-8000-00805f9b34fb"

/** Etiqueta corta y estable para un UUID estándar de 16 bits. */
fun shortUuid(uuid: String): String? {
    val lower = uuid.lowercase(Locale.ROOT)
    val short = when {
        lower.length == 4 -> lower
        lower.startsWith("0000") &&
            lower.endsWith("-0000-1000-8000-00805f9b34fb") &&
            lower.length == 36 -> lower.substring(4, 8)
        else -> null
    }
    return short?.let { "0x${it.uppercase(Locale.ROOT)}" }
}
