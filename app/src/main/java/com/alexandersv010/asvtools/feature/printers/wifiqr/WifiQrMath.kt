package com.alexandersv010.asvtools.feature.printers.wifiqr

/** Tipo de seguridad de la red WiFi. */
enum class WifiQrSecurity(val token: String, val label: String) {
    WPA("WPA", "WPA/WPA2"),
    WEP("WEP", "WEP"),
    OPEN("nopass", "Abierta"),
}

enum class WifiQrError {
    SSID_EMPTY,
    PASSWORD_EMPTY,
    PASSWORD_SHORT,
}

/** Formato del texto `WIFI:T:...;S:...;P:...;;` que leen los móviles al escanear. */
object WifiQrMath {

    fun validate(ssid: String, password: String, security: WifiQrSecurity): WifiQrError? {
        if (ssid.isBlank()) return WifiQrError.SSID_EMPTY
        if (security == WifiQrSecurity.OPEN) return null
        if (password.isEmpty()) return WifiQrError.PASSWORD_EMPTY
        if (security == WifiQrSecurity.WPA && password.length < 8) return WifiQrError.PASSWORD_SHORT
        return null
    }

    /** Escapa con barra invertida los caracteres reservados del formato WIFI. */
    fun escape(value: String): String = buildString {
        value.forEach { character ->
            if (character == '\\' || character == ';' || character == ',' ||
                character == ':' || character == '"'
            ) {
                append('\\')
            }
            append(character)
        }
    }

    fun format(
        ssid: String,
        password: String,
        security: WifiQrSecurity = WifiQrSecurity.WPA,
    ): String? {
        if (validate(ssid, password, security) != null) return null
        val cleanSsid = escape(ssid.trim())
        return if (security == WifiQrSecurity.OPEN) {
            "WIFI:T:nopass;S:$cleanSsid;;"
        } else {
            "WIFI:T:${security.token};S:$cleanSsid;P:${escape(password)};;"
        }
    }
}
