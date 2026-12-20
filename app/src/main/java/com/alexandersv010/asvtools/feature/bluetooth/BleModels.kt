package com.alexandersv010.asvtools.feature.bluetooth

import android.bluetooth.le.ScanRecord
import android.bluetooth.le.ScanResult
import java.util.Locale
import kotlin.math.roundToInt

/** Nombre que se muestra cuando el anuncio no trae ni nombre corto ni completo. */
const val UNKNOWN_BLE_NAME = "Desconocido"

enum class BleDeviceKind {
    BEACON,
    AUDIO,
    WEARABLE,
    COMPUTER,
    PHONE,
    NETWORK,
    UNKNOWN,
}

enum class SignalTrend {
    UP,
    DOWN,
    STABLE,
}

/**
 * Una lectura BLE ya interpretada.
 *
 * [rssi] es la última lectura cruda; [rssiEma] es la media exponencial que se
 * usa para ordenar y pintar la señal. Los anuncios se guardan como texto
 * hexadecimal para que el detalle no dependa de arrays mutables.
 */
data class BleDeviceSnapshot(
    val address: String,
    val name: String,
    val rssi: Int,
    val rssiEma: Double,
    val rssiMax: Int,
    val firstSeen: Long,
    val lastSeen: Long,
    val trend: SignalTrend,
    val manufacturerId: Int?,
    val manufacturerName: String?,
    val manufacturerDataHex: String?,
    val serviceUuids: List<String>,
    val connectable: Boolean,
    val rawAdvertisementHex: String?,
    val kind: BleDeviceKind,
    val seenCount: Int,
    /** Fabricante del anuncio o, si no lo trae, el del OUI de la MAC. */
    val vendor: String? = null,
    /** True si el dispositivo ya está emparejado con el móvil. */
    val bonded: Boolean = false,
) {
    val signalLevel: Int
        get() = signalBars(rssiEma)

    val displayRssi: Int
        get() = rssiEma.roundToInt()
}

/** Ordena primero los dispositivos emparejados y, dentro de cada grupo, por señal. */
fun sortBleDevices(devices: List<BleDeviceSnapshot>): List<BleDeviceSnapshot> =
    devices.sortedWith(
        compareByDescending<BleDeviceSnapshot> { device -> device.bonded }
            .thenByDescending { device -> device.rssiEma },
    )

/** Barras de 0 a 4 según la media exponencial. */
fun signalBars(rssi: Double): Int = when {
    rssi >= -55 -> 4
    rssi >= -67 -> 3
    rssi >= -78 -> 2
    rssi >= -90 -> 1
    else -> 0
}

/** Empresa del `manufacturerData`; los identificadores son estables. */
object BleCompanies {

    private val names = mapOf(
        0x004C to "Apple",
        0x0075 to "Samsung",
        0x0006 to "Microsoft",
        0x000F to "Broadcom",
        0x0059 to "Nordic Semiconductor",
        0x00E0 to "Google",
        0x0087 to "Garmin",
        0x0078 to "Nike",
        0x009E to "Bose",
        0x00D2 to "Sonos",
        0x0157 to "Xiaomi",
        0x0171 to "Amazon",
    )

    fun nameOf(id: Int): String? = names[id]

    fun labelOf(id: Int): String {
        val name = nameOf(id)
        return if (name != null) {
            "$name (0x${id.toString(16).uppercase(Locale.US).padStart(4, '0')})"
        } else {
            "0x${id.toString(16).uppercase(Locale.US).padStart(4, '0')}"
        }
    }
}

/** Servicios GATT conocidos; para el resto se muestra el UUID tal cual. */
object BleServices {

    private val names = mapOf(
        "00001800-0000-1000-8000-00805f9b34fb" to "Acceso genérico",
        "00001801-0000-1000-8000-00805f9b34fb" to "Atributo genérico",
        "0000180a-0000-1000-8000-00805f9b34fb" to "Información del dispositivo",
        "0000180d-0000-1000-8000-00805f9b34fb" to "Ritmo cardíaco",
        "0000180f-0000-1000-8000-00805f9b34fb" to "Batería",
        "00001812-0000-1000-8000-00805f9b34fb" to "HID",
        "0000181a-0000-1000-8000-00805f9b34fb" to "Sensores ambientales",
        "0000184e-0000-1000-8000-00805f9b34fb" to "Audio",
        "0000fe9f-0000-1000-8000-00805f9b34fb" to "Google Fast Pair",
        "0000feaa-0000-1000-8000-00805f9b34fb" to "Eddystone",
        "0000fe59-0000-1000-8000-00805f9b34fb" to "Nordic DFU",
        "0000110b-0000-1000-8000-00805f9b34fb" to "Audio sink",
        "0000110e-0000-1000-8000-00805f9b34fb" to "Control de audio",
        "0000111e-0000-1000-8000-00805f9b34fb" to "Manos libres",
        "0000110a-0000-1000-8000-00805f9b34fb" to "Fuente de audio",
    )

    fun nameOf(uuid: String): String? = names[uuid.lowercase(Locale.ROOT)]

    fun labelOf(uuid: String): String = nameOf(uuid) ?: uuid

    fun inferKind(services: List<String>, manufacturerId: Int?, name: String): BleDeviceKind {
        val normalized = services.map { it.lowercase(Locale.ROOT) }
        val lowerName = name.lowercase(Locale.ROOT)

        if (
            normalized.any { it == "0000feaa-0000-1000-8000-00805f9b34fb" } ||
            normalized.any { it == "0000fe9f-0000-1000-8000-00805f9b34fb" } ||
            "beacon" in lowerName
        ) {
            return BleDeviceKind.BEACON
        }
        if (normalized.any { uuid -> uuid in AUDIO_SERVICES }) return BleDeviceKind.AUDIO
        if (normalized.any { uuid -> uuid in WEARABLE_SERVICES }) return BleDeviceKind.WEARABLE
        if (normalized.any { uuid -> uuid in HID_SERVICES }) return BleDeviceKind.COMPUTER
        if (manufacturerId == 0x004C && "iphone" in lowerName) return BleDeviceKind.PHONE
        return BleDeviceKind.UNKNOWN
    }

    private val AUDIO_SERVICES = setOf(
        "0000184e-0000-1000-8000-00805f9b34fb",
        "0000110b-0000-1000-8000-00805f9b34fb",
        "0000110a-0000-1000-8000-00805f9b34fb",
        "0000111e-0000-1000-8000-00805f9b34fb",
    )

    private val WEARABLE_SERVICES = setOf(
        "0000180d-0000-1000-8000-00805f9b34fb",
        "0000180f-0000-1000-8000-00805f9b34fb",
    )

    private val HID_SERVICES = setOf(
        "00001812-0000-1000-8000-00805f9b34fb",
    )
}

/** Interpreta el anuncio BLE más allá de lo que expone ScanRecord. */
object BleAdvertisementParser {

    /** Nombre GAP completo (0x09) o corto (0x08) del anuncio en bruto. */
    fun gapName(bytes: ByteArray?): String? {
        if (bytes == null || bytes.isEmpty()) return null
        var index = 0
        var shorthand: String? = null
        while (index < bytes.size) {
            val length = bytes[index].toInt() and 0xFF
            if (length == 0 || index + length >= bytes.size) break
            val type = bytes[index + 1].toInt() and 0xFF
            if (type == 0x09 || type == 0x08) {
                val text = runCatching {
                    String(bytes, index + 2, length - 1, Charsets.UTF_8).trim()
                }.getOrNull()
                if (!text.isNullOrBlank()) {
                    if (type == 0x09) return text
                    shorthand = shorthand ?: text
                }
            }
            index += length + 1
        }
        return shorthand
    }

    fun rawHex(bytes: ByteArray?): String? {
        if (bytes == null || bytes.isEmpty()) return null
        return bytes.joinToString(separator = " ") { byte ->
            (byte.toInt() and 0xFF).toString(16).uppercase(Locale.US).padStart(2, '0')
        }
    }

    fun manufacturerId(record: ScanRecord): Int? {
        val data = record.manufacturerSpecificData ?: return null
        return if (data.size() > 0) data.keyAt(0) else null
    }

    fun manufacturerHex(record: ScanRecord): String? {
        val data = record.manufacturerSpecificData ?: return null
        if (data.size() == 0) return null
        return rawHex(data.valueAt(0))
    }

    fun serviceUuids(record: ScanRecord): List<String> =
        record.serviceUuids.orEmpty().map { it.uuid.toString() }.distinct()

    fun nameOf(result: ScanResult): String {
        val advertised = result.scanRecord?.deviceName?.trim()
        if (!advertised.isNullOrEmpty()) return advertised

        val gap = gapName(result.scanRecord?.bytes)
        if (!gap.isNullOrEmpty()) return gap

        // BluetoothDevice.name puede requerir BLUETOOTH_CONNECT y no forma
        // parte del anuncio; se deja vacío para no pedir un dato de conexión.
        return UNKNOWN_BLE_NAME
    }

    fun isConnectable(result: ScanResult): Boolean = result.isConnectable


}
