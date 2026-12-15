package com.alexandersv010.asvtools.feature.printers

/** Tipo de conexión local con la impresora. */
enum class PrinterType {
    OCTOPRINT,
    MOONRAKER,
    ;

    companion object {
        fun fromToken(token: String?): PrinterType? =
            entries.firstOrNull { type -> type.name == token }
    }
}

/** Perfil guardado de una impresora. La clave de API no entra aquí. */
data class PrinterProfile(
    val id: Long,
    val name: String,
    val type: PrinterType,
    val baseUrl: String,
    val webcamUrl: String,
    val createdAt: Long,
    val updatedAt: Long,
) {
    val hasWebcam: Boolean get() = webcamUrl.isNotBlank()
}

/** Estado unificado de la impresora, venga de OctoPrint o de Moonraker. */
enum class PrinterStatus {
    PRINTING,
    PAUSED,
    READY,
    ERROR,
    UNKNOWN,
}

/** Foto del estado de la impresora en un momento dado. */
data class PrinterSnapshot(
    val status: PrinterStatus,
    val nozzleTemp: Double? = null,
    val nozzleTarget: Double? = null,
    val bedTemp: Double? = null,
    val bedTarget: Double? = null,
    /** Porcentaje de 0 a 100. */
    val progress: Double? = null,
    /** Segundos que faltan, si la impresora lo sabe. */
    val remainingSeconds: Long? = null,
    val fileName: String? = null,
    val stateMessage: String? = null,
)

/** Motivos de error con mensaje claro en pantalla. */
enum class PrinterFailure {
    INSECURE_HTTP,
    TIMEOUT,
    UNREACHABLE,
    TLS,
    UNAUTHORIZED,
    INVALID_RESPONSE,
    KEY_MISSING,
    KEY_UNREADABLE,
    COMMAND_FAILED,
}

class PrinterApiException(
    val failure: PrinterFailure,
    cause: Throwable? = null,
) : Exception(failure.name, cause)

enum class PrinterCommand {
    PAUSE,
    RESUME,
    CANCEL,
}

enum class PrinterWatchEvent {
    FINISHED,
    FAILED,
}

/** Campos del formulario que pueden fallar la validación. */
enum class PrinterField {
    NAME,
    BASE_URL,
    API_KEY,
    WEBCAM_URL,
}

enum class PrinterUrlResult {
    VALID,
    EMPTY,
    MALFORMED,
    HTTP_NOT_LOCAL,
}

/** Datos escritos en el formulario de una impresora. */
data class PrinterFormInput(
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val webcamUrl: String,
    /** Al editar, dejar la clave vacía conserva la que ya está guardada. */
    val isEditing: Boolean,
)

/**
 * Reglas de las direcciones de impresora.
 *
 * `https://` vale con cualquier host; `http://` solo con hosts de la red local
 * (IP privada, localhost, `.local` o un nombre sin puntos). Así las conexiones
 * sin cifrar quedan acotadas a la red de casa y nunca salen a Internet.
 */
object PrinterUrlPolicy {

    fun isLocalHost(host: String): Boolean {
        val raw = host.trim().trim('[', ']').lowercase().trimEnd('.')
        if (raw.isEmpty()) return false
        if (raw == "localhost" || raw == "localhost.localdomain") return true
        if (raw.contains(':')) return isLocalIpv6(raw)

        val localSuffixes = listOf(".local", ".lan", ".home", ".internal", ".localdomain", ".home.arpa")
        if (localSuffixes.any { suffix -> raw.endsWith(suffix) }) return true

        val parts = raw.split('.')
        val allNumeric = parts.all { part -> part.isNotEmpty() && part.length <= 3 && part.all { it.isDigit() } }
        if (allNumeric) {
            if (parts.size != 4) return false
            val octets = parts.map { part -> part.toIntOrNull() ?: return false }
            if (octets.any { octet -> octet !in 0..255 }) return false
            return isLocalIpv4(octets[0], octets[1])
        }

        // Un nombre sin puntos (por ejemplo "octopi") se resuelve en la red local.
        return !raw.contains('.')
    }

    private fun isLocalIpv4(first: Int, second: Int): Boolean = when (first) {
        10 -> true
        127 -> true
        172 -> second in 16..31
        192 -> second == 168
        169 -> second == 254
        else -> false
    }

    private fun isLocalIpv6(address: String): Boolean {
        val value = address.removePrefix("::ffff:")
        if (value != address) {
            return value.contains('.') && isLocalHost(value)
        }
        if (address == "::1") return true
        if (address.startsWith("fe8") || address.startsWith("fe9") ||
            address.startsWith("fea") || address.startsWith("feb")
        ) {
            return true
        }
        return address.startsWith("fc") || address.startsWith("fd")
    }

    /**
     * Comprueba una URL de impresora o de webcam.
     *
     * @param allowQuery la webcam sí puede llevar parámetros (action=stream).
     * @param allowFragment la webcam MJPEG de OctoPrint usa #fragment.
     */
    fun checkUrl(
        value: String,
        allowQuery: Boolean = false,
        allowFragment: Boolean = false,
    ): PrinterUrlResult {
        val text = value.trim()
        if (text.isEmpty()) return PrinterUrlResult.EMPTY
        if (text.any { it.isWhitespace() }) return PrinterUrlResult.MALFORMED

        val uri = try {
            java.net.URI(text)
        } catch (_: Exception) {
            return PrinterUrlResult.MALFORMED
        }
        val scheme = uri.scheme?.lowercase() ?: return PrinterUrlResult.MALFORMED
        if (scheme != "http" && scheme != "https") return PrinterUrlResult.MALFORMED
        val host = uri.host
        if (host.isNullOrBlank()) return PrinterUrlResult.MALFORMED
        if (uri.rawUserInfo != null) return PrinterUrlResult.MALFORMED
        if (!allowQuery && uri.rawQuery != null) return PrinterUrlResult.MALFORMED
        if (!allowFragment && uri.rawFragment != null) return PrinterUrlResult.MALFORMED
        val port = uri.port
        if (port != -1 && port !in 1..65535) return PrinterUrlResult.MALFORMED
        if (scheme == "http" && !isLocalHost(host)) return PrinterUrlResult.HTTP_NOT_LOCAL
        return PrinterUrlResult.VALID
    }

    /** Quita espacios y barras finales de la dirección base. */
    fun normalizeBaseUrl(value: String): String = value.trim().trimEnd('/')

    fun normalizeWebcamUrl(value: String): String = value.trim()
}

/** Validación del formulario, sin Android. */
object PrinterProfileValidation {

    fun invalidFields(input: PrinterFormInput): Set<PrinterField> {
        val invalid = mutableSetOf<PrinterField>()
        if (input.name.isBlank()) invalid += PrinterField.NAME
        if (PrinterUrlPolicy.checkUrl(PrinterUrlPolicy.normalizeBaseUrl(input.baseUrl)) != PrinterUrlResult.VALID) {
            invalid += PrinterField.BASE_URL
        }
        if (input.apiKey.isBlank() && !input.isEditing) {
            invalid += PrinterField.API_KEY
        }
        val webcam = input.webcamUrl.trim()
        if (webcam.isNotEmpty()) {
            val result = PrinterUrlPolicy.checkUrl(
                value = webcam,
                allowQuery = true,
                allowFragment = true,
            )
            if (result != PrinterUrlResult.VALID) invalid += PrinterField.WEBCAM_URL
        }
        return invalid
    }
}
