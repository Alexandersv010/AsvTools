package com.alexandersv010.asvtools.feature.networktools.wifidirect

/** Errores de validación del nombre y la información del servicio Aware. */
enum class NearbyWifiError {
    EMPTY_SERVICE_NAME,
    SERVICE_NAME_TOO_LONG,
    INVALID_CHARACTERS,
    SERVICE_INFO_TOO_LONG,
}

/**
 * Validaciones puras de Wi-Fi Direct y Wi-Fi Aware.
 *
 * El servicio de Wi-Fi Aware admite hasta 255 bytes UTF-8 de nombre y 255
 * bytes de información específica; los caracteres de control no se permiten.
 */
object NearbyWifiMath {

    const val MAX_SERVICE_NAME_BYTES = 255
    const val MAX_SERVICE_INFO_BYTES = 255
    const val DEFAULT_SERVICE_NAME = "asvtools-nearby"
    const val DEFAULT_SERVICE_INFO = "AsvTools"

    fun validateServiceName(name: String): NearbyWifiError? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return NearbyWifiError.EMPTY_SERVICE_NAME
        if (trimmed.any { character -> character.code < 0x20 || character.code == 0x7F }) {
            return NearbyWifiError.INVALID_CHARACTERS
        }
        if (trimmed.toByteArray(Charsets.UTF_8).size > MAX_SERVICE_NAME_BYTES) {
            return NearbyWifiError.SERVICE_NAME_TOO_LONG
        }
        return null
    }

    fun validateServiceInfo(info: String): NearbyWifiError? =
        if (info.toByteArray(Charsets.UTF_8).size > MAX_SERVICE_INFO_BYTES) {
            NearbyWifiError.SERVICE_INFO_TOO_LONG
        } else {
            null
        }

    /** Nombre visible de un dispositivo: nunca vacío ni la IP comodín. */
    fun cleanDeviceName(raw: String?): String {
        val name = raw?.trim().orEmpty()
        return if (name.isEmpty() || name == "0.0.0.0") "Dispositivo sin nombre" else name
    }

    /** Estados de WifiP2pDevice (Android) en texto legible. */
    fun p2pStatusLabel(status: Int): String = when (status) {
        0 -> "Conectado"
        1 -> "Invitado"
        2 -> "Error"
        3 -> "Disponible"
        4 -> "No disponible"
        else -> "Estado desconocido"
    }

    /** Resumen corto de las capacidades WPS de un dispositivo. */
    fun wpsSummary(pbc: Boolean, keypad: Boolean, display: Boolean): String? {
        val methods = buildList {
            if (pbc) add("PBC")
            if (keypad) add("Teclado")
            if (display) add("Pantalla")
        }
        return methods.takeIf { it.isNotEmpty() }?.joinToString(" · ")
    }

    /** MAC en mayúsculas con dos puntos, o "—" si no parece válida. */
    fun formatAddress(raw: String?): String {
        val value = raw?.trim().orEmpty()
        if (!Regex("^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$").matches(value)) return "—"
        return value.uppercase()
    }
}
