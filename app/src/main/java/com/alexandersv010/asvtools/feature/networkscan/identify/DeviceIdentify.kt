package com.alexandersv010.asvtools.feature.networkscan.identify

import java.util.Locale

/**
 * Identificación de dispositivos, sin Android.
 *
 * Android no deja leer la MAC de otros equipos en muchas versiones, así que se
 * combinan pistas: DNS inverso, mDNS, SSDP, puertos y cabecera `Server`. El
 * resultado es un tipo probable con su motivo; nunca una MAC inventada.
 */

/** Tipo probable de un dispositivo de la red. */
enum class DeviceKind {
    ROUTER,
    CHROMECAST,
    APPLE_TV,
    TV,
    PRINTER,
    NAS,
    CAMERA,
    MOBILE,
    COMPUTER,
    IOT,
    UNKNOWN,
}

/** Servicios mDNS que interesan. */
object MdnsService {
    const val GOOGLECAST = "_googlecast._tcp"
    const val AIRPLAY = "_airplay._tcp"
    const val RAOP = "_raop._tcp"
    const val IPP = "_ipp._tcp"
    const val PRINTER = "_printer._tcp"
    const val SMB = "_smb._tcp"
    const val WORKSTATION = "_workstation._tcp"
}

/** Pistas reunidas de un dispositivo. */
data class DeviceHints(
    val ip: String,
    val mac: String? = null,
    val vendor: String? = null,
    val hostname: String? = null,
    val mdnsServices: Set<String> = emptySet(),
    val ssdpFriendlyName: String? = null,
    val ssdpDeviceType: String? = null,
    val ssdpServer: String? = null,
    val httpServer: String? = null,
    val openPorts: Set<Int> = emptySet(),
    val isGateway: Boolean = false,
)

/** Resultado de la identificación. */
data class DeviceIdentity(
    val kind: DeviceKind,
    val reason: String,
    /** Confianza de 0 a 100, según la fuerza de la pista. */
    val confidence: Int,
) {
    val isUnknown: Boolean get() = kind == DeviceKind.UNKNOWN
}

/** Puertos que se prueban en el escaneo ligero. */
val DEVICE_PORTS: List<Int> = listOf(
    22, 53, 80, 443, 445, 554, 631, 1400, 3000, 5000, 62078, 8008, 8009, 8080, 8443, 9100, 32400,
)

/** Calcula el tipo probable con la pista más fuerte primero. */
fun identifyDevice(hints: DeviceHints): DeviceIdentity {
    val services = hints.mdnsServices.map { service -> service.lowercase(Locale.US) }.toSet()
    val ports = hints.openPorts
    val text = listOf(
        hints.hostname,
        hints.vendor,
        hints.ssdpFriendlyName,
        hints.ssdpDeviceType,
        hints.ssdpServer,
        hints.httpServer,
    ).filterNotNull().joinToString(separator = " ").lowercase(Locale.US)

    if (hints.isGateway) {
        return DeviceIdentity(DeviceKind.ROUTER, "Es la puerta de enlace de la red", 100)
    }
    if (53 in ports && 80 in ports) {
        return DeviceIdentity(DeviceKind.ROUTER, "Tiene DNS (53) y web (80) abiertos", 70)
    }
    if (services.any { service -> service.startsWith("_googlecast") }) {
        return DeviceIdentity(DeviceKind.CHROMECAST, "Anuncia el servicio _googlecast._tcp", 95)
    }
    if (8008 in ports || 8009 in ports) {
        return DeviceIdentity(DeviceKind.CHROMECAST, "Tiene abiertos los puertos 8008 o 8009", 85)
    }
    if (services.any { service -> service.startsWith("_airplay") || service.startsWith("_raop") }) {
        return DeviceIdentity(DeviceKind.APPLE_TV, "Anuncia _airplay._tcp o _raop._tcp", 90)
    }
    if (631 in ports || 9100 in ports || services.any { it.startsWith("_ipp") || it.startsWith("_printer") }) {
        return DeviceIdentity(DeviceKind.PRINTER, "Tiene impresión abierta (631 o 9100)", 90)
    }
    if (445 in ports || 5000 in ports || services.any { it.startsWith("_smb") }) {
        return DeviceIdentity(DeviceKind.NAS, "Comparte archivos (445, 5000 o SMB)", 85)
    }
    if (554 in ports || containsAny(text, CAMERA_HINTS)) {
        return DeviceIdentity(DeviceKind.CAMERA, "Tiene vídeo por RTSP (554) o se anuncia como cámara", 85)
    }
    if (containsAny(text, TV_HINTS)) {
        return DeviceIdentity(DeviceKind.TV, "Se anuncia como televisor o reproductor de medios", 70)
    }
    if (containsAny(text, PRINTER_HINTS)) {
        return DeviceIdentity(DeviceKind.PRINTER, "El nombre o el fabricante dicen impresora", 75)
    }
    if (containsAny(text, NAS_HINTS)) {
        return DeviceIdentity(DeviceKind.NAS, "El nombre o el fabricante dicen NAS", 70)
    }
    if (containsAny(text, MOBILE_HINTS)) {
        return DeviceIdentity(DeviceKind.MOBILE, "El nombre o el fabricante dicen móvil", 65)
    }
    if (22 in ports || 3389 in ports || containsAny(text, COMPUTER_HINTS)) {
        return DeviceIdentity(DeviceKind.COMPUTER, "Tiene SSH o escritorio remoto, o se anuncia como ordenador", 60)
    }
    if (containsAny(text, IOT_HINTS)) {
        return DeviceIdentity(DeviceKind.IOT, "Se anuncia como dispositivo domótico", 55)
    }
    return DeviceIdentity(DeviceKind.UNKNOWN, "Sin pistas suficientes para el tipo", 0)
}

private fun containsAny(value: String, hints: List<String>): Boolean =
    value.isNotEmpty() && hints.any { hint -> value.contains(hint) }

private val CAMERA_HINTS = listOf("camera", "camara", "ipcam", "hikvision", "dahua", "reolink", "foscam")
private val TV_HINTS = listOf("tv", "television", "mediarenderer", "roku", "bravia", "firetv")
private val PRINTER_HINTS = listOf("printer", "impresora", "laserjet", "officejet", "deskjet", "epson")
private val NAS_HINTS = listOf("nas", "synology", "qnap", "diskstation", "fileserver")
private val MOBILE_HINTS = listOf(
    "iphone", "ipad", "android", "pixel", "galaxy", "redmi", "oneplus", "xiaomi", "huawei",
    "honor", "oppo", "realme", "samsung",
)
private val COMPUTER_HINTS = listOf(
    "windows", "mac os", "macintosh", "linux", "desktop", "laptop", "thinkpad", "rapsberry",
    "raspberry", "nginx", "apache", "workstation", "intel",
)
private val IOT_HINTS = listOf(
    "shelly", "tasmota", "sonoff", "espressif", "esp32", "tuya", "hue", "nest", "aqara",
)

/**
 * Nombre más fiable, sin contar el que haya puesto Alex.
 *
 * Primero el nombre de UPnP, después el nombre de host. Se descarta un nombre
 * que sea la propia IP.
 */
fun detectedName(hints: DeviceHints): String? {
    val friendly = normalizeDeviceName(hints.ssdpFriendlyName)
    if (friendly != null) return friendly
    val host = normalizeDeviceName(hints.hostname)
    if (host != null && host != hints.ip) return host
    return null
}

/** Texto de nombre limpio: sin controles, sin espacios dobles y corto. */
fun normalizeDeviceName(raw: String?): String? {
    if (raw == null) return null
    val cleaned = raw
        .replace(NEWLINES, " ")
        .filter { character -> !character.isISOControl() }
        .trim()
        .replace(MULTIPLE_SPACES, " ")
    if (cleaned.isEmpty()) return null
    return cleaned.take(MAX_NAME_LENGTH).trim()
}

/** MAC normalizada `AA:BB:CC:DD:EE:FF`, o null si no es válida. */
fun normalizeMac(raw: String?): String? {
    if (raw == null) return null
    val hex = raw.filter { character -> character.isLetterOrDigit() }.uppercase(Locale.US)
    if (hex.length != MAC_HEX_LENGTH) return null
    if (hex.any { character -> character !in HEX_DIGITS }) return null
    return hex.chunked(2).joinToString(separator = ":")
}

/** Prefijo OUI de una MAC normalizada (`AA:BB:CC`). */
fun ouiOf(mac: String?): String? = normalizeMac(mac)?.take(OUI_LENGTH)

/** Fabricante del prefijo OUI, o null si no está en la tabla local. */
fun macVendor(mac: String?, prefixes: Map<String, String>): String? {
    val oui = ouiOf(mac) ?: return null
    return prefixes[oui.uppercase(Locale.US)] ?: prefixes[oui]
}

/** True si la MAC es localmente administrada (suele ser aleatoria). */
fun isLocallyAdministeredMac(mac: String?): Boolean {
    val normalized = normalizeMac(mac) ?: return false
    val first = normalized.take(2).toIntOrNull(16) ?: return false
    return first and 0x02 != 0
}

/** Clave de un dispositivo: la MAC si existe y, si no, la IP. */
fun deviceKey(ip: String, mac: String?): String {
    val normalized = normalizeMac(mac)
    return if (normalized != null) "mac:$normalized" else "ip:$ip"
}

/** Dispositivo mínimo para comparar escaneos. */
data class SeenDeviceKey(
    val ip: String,
    val mac: String? = null,
)

/**
 * Claves de los dispositivos que no estaban en el escaneo anterior.
 *
 * Se compara por MAC cuando existe, así un móvil que cambia de IP no sale como
 * nuevo. Sin MAC se compara por IP, que es lo único que queda.
 */
fun newDeviceKeys(
    current: List<SeenDeviceKey>,
    previous: List<SeenDeviceKey>,
): Set<String> {
    val old = previous.map { device -> deviceKey(device.ip, device.mac) }.toSet()
    return current
        .map { device -> deviceKey(device.ip, device.mac) }
        .filter { key -> key !in old }
        .toSet()
}

/** Texto de la MAC para la pantalla; nunca se inventa una. */
fun macLabel(mac: String?, unavailable: String): String =
    normalizeMac(mac) ?: unavailable

private val NEWLINES = Regex("[\\r\\n\\t]+")
private val MULTIPLE_SPACES = Regex("\\s{2,}")
private const val MAX_NAME_LENGTH = 60
private const val MAC_HEX_LENGTH = 12
private const val OUI_LENGTH = 8
private const val HEX_DIGITS = "0123456789ABCDEF"
