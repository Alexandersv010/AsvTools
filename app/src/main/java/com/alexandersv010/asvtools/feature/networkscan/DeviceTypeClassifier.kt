package com.alexandersv010.asvtools.feature.networkscan

import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Heurística para estimar el tipo de dispositivo.
 *
 * No es una detección fiable: combina si la IP es la puerta de enlace, palabras
 * del hostname y el fabricante de la OUI. La UI lo marca siempre como
 * estimación para no confundir al usuario.
 */
@Singleton
class DeviceTypeClassifier @Inject constructor() {

    fun classify(
        ip: String,
        gatewayIp: String?,
        hostname: String?,
        vendor: String?,
    ): DeviceType {
        // La puerta de enlace de la red es el caso más seguro.
        if (gatewayIp != null && ip == gatewayIp) {
            return DeviceType.GATEWAY
        }

        val host = hostname?.lowercase(Locale.US).orEmpty()
        val brand = vendor?.lowercase(Locale.US).orEmpty()

        return when {
            // El nombre del host es la pista más concreta.
            containsAny(host, TV_HOST_HINTS) -> DeviceType.TV
            containsAny(host, PRINTER_HOST_HINTS) -> DeviceType.PRINTER
            containsAny(host, IOT_HOST_HINTS) -> DeviceType.IOT
            containsAny(host, MOBILE_HOST_HINTS) -> DeviceType.MOBILE
            containsAny(host, COMPUTER_HOST_HINTS) -> DeviceType.COMPUTER

            // Sin nombre, se usa el fabricante.
            containsAny(brand, IOT_VENDOR_HINTS) -> DeviceType.IOT
            containsAny(brand, PRINTER_VENDOR_HINTS) -> DeviceType.PRINTER
            containsAny(brand, TV_VENDOR_HINTS) -> DeviceType.TV
            containsAny(brand, ROUTER_VENDOR_HINTS) -> DeviceType.GATEWAY
            containsAny(brand, MOBILE_VENDOR_HINTS) -> DeviceType.MOBILE
            containsAny(brand, COMPUTER_VENDOR_HINTS) -> DeviceType.COMPUTER

            else -> DeviceType.UNKNOWN
        }
    }

    private fun containsAny(value: String, hints: List<String>): Boolean =
        value.isNotEmpty() && hints.any { hint -> value.contains(hint) }

    private companion object {
        val TV_HOST_HINTS = listOf(
            "bravia", "roku", "chromecast", "firetv", "fire-tv", "appletv", "apple-tv",
            "androidtv", "android-tv", "smart-tv", "smarttv", "vizio", "tizen-tv",
        )
        val PRINTER_HOST_HINTS = listOf(
            "printer", "impresora", "laserjet", "officejet", "deskjet", "print",
            "epson", "brother", "xerox",
        )
        val IOT_HOST_HINTS = listOf(
            "esp32", "esp8266", "esp-", "shelly", "sonoff", "tasmota", "hue", "nest",
            "echo", "ring-", "wyze", "eufy", "tuya", "aqara", "smart-plug", "smartplug",
        )
        val MOBILE_HOST_HINTS = listOf(
            "iphone", "ipad", "android", "pixel", "galaxy", "redmi", "oneplus",
            "xiaomi", "huawei", "sm-", "moto", "honor", "oppo", "vivo", "realme",
        )
        val COMPUTER_HOST_HINTS = listOf(
            "macbook", "mac-mini", "macmini", "imac", "desktop", "laptop", "thinkpad",
            "surface", "workstation", "pc-", "-pc", "linux",
        )
        val IOT_VENDOR_HINTS = listOf(
            "espressif", "shelly", "tuya", "signify", "sonos", "nest", "wyze", "arlo",
            "ecobee", "aqara", "lumi", "raspberry pi",
        )
        val PRINTER_VENDOR_HINTS = listOf(
            "canon", "epson", "brother", "xerox", "ricoh",
        )
        val TV_VENDOR_HINTS = listOf(
            "roku", "vizio", "tcl", "hisense",
        )
        val ROUTER_VENDOR_HINTS = listOf(
            "tp-link", "netgear", "d-link", "cisco", "ubiquiti", "mikrotik", "ruckus",
            "avm", "technicolor", "sagemcom", "tenda", "mercusys", "cudy", "gl.inet",
            "belkin",
        )
        val MOBILE_VENDOR_HINTS = listOf(
            "samsung", "xiaomi", "huawei", "honor", "oppo", "vivo", "oneplus", "realme",
            "motorola", "nokia", "htc", "zte", "alcatel",
        )
        val COMPUTER_VENDOR_HINTS = listOf(
            "apple", "intel", "dell", "hp", "lenovo", "asus", "acer", "msi", "nvidia",
            "gigabyte", "supermicro", "fujitsu", "toshiba", "razer", "microsoft",
        )
    }
}
