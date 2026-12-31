package com.alexandersv010.asvtools.feature.networktools.wifiqr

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

/** Datos leídos de un QR de WiFi. */
data class WifiQrParsed(
    val ssid: String,
    val password: String,
    val security: WifiQrSecurity,
    val hidden: Boolean,
)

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
        hidden: Boolean = false,
    ): String? {
        if (validate(ssid, password, security) != null) return null
        val cleanSsid = escape(ssid.trim())
        val hiddenField = if (hidden) "H:true;" else ""
        return if (security == WifiQrSecurity.OPEN) {
            "WIFI:T:nopass;S:$cleanSsid;$hiddenField;"
        } else {
            "WIFI:T:${security.token};S:$cleanSsid;P:${escape(password)};$hiddenField;"
        }
    }

    /**
     * Lee un texto `WIFI:` generado por cualquier app de QR WiFi. Acepta campos
     * en cualquier orden, valores escapados con barra invertida y la marca
     * `H:true` de red oculta.
     */
    fun parse(content: String): WifiQrParsed? {
        val text = content.trim()
        if (!text.startsWith("WIFI:", ignoreCase = true)) return null
        val body = text.substring(5)
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false
        body.forEach { character ->
            when {
                escaped -> {
                    current.append(character)
                    escaped = false
                }

                character == '\\' -> escaped = true
                character == ';' -> {
                    parts += current.toString()
                    current.clear()
                }

                else -> current.append(character)
            }
        }
        if (current.isNotEmpty()) parts += current.toString()
        val fields = mutableMapOf<String, String>()
        parts.forEach { part ->
            if (part.isEmpty()) return@forEach
            val separator = part.indexOf(':')
            if (separator <= 0) return@forEach
            val key = part.substring(0, separator).trim().uppercase()
            val value = part.substring(separator + 1)
            fields[key] = value
        }
        val ssid = fields["S"]?.takeIf { value -> value.isNotBlank() } ?: return null
        val type = fields["T"]?.trim()?.uppercase().orEmpty()
        val security = when {
            type.startsWith("WEP") -> WifiQrSecurity.WEP
            type == "NOPASS" || type == "NONE" || type.isEmpty() -> WifiQrSecurity.OPEN
            else -> WifiQrSecurity.WPA
        }
        val password = if (security == WifiQrSecurity.OPEN) "" else fields["P"].orEmpty()
        if (security != WifiQrSecurity.OPEN && password.isEmpty()) return null
        val hidden = fields["H"]?.trim()?.lowercase() in setOf("true", "1", "yes", "sí")
        return WifiQrParsed(
            ssid = ssid,
            password = password,
            security = security,
            hidden = hidden,
        )
    }
}
