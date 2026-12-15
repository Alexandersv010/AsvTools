package com.alexandersv010.asvtools.feature.speedtest

import java.net.URI
import java.net.URISyntaxException

/**
 * Servidores que usa el test de velocidad.
 *
 * Los valores por defecto son los de Cloudflare (públicos y sin clave) y se
 * pueden cambiar desde la hoja de ajustes de la herramienta.
 */
data class SpeedTestTargets(
    /** Endpoint de descarga; admite `?bytes=<N>`. */
    val downloadUrl: String = DEFAULT_DOWNLOAD_URL,
    /** Endpoint de subida (POST). */
    val uploadUrl: String = DEFAULT_UPLOAD_URL,
    /** Host del handshake TCP para medir la latencia. */
    val latencyHost: String = DEFAULT_LATENCY_HOST,
    /** Puerto del handshake TCP. */
    val latencyPort: Int = DEFAULT_LATENCY_PORT,
) {

    companion object {
        const val DEFAULT_DOWNLOAD_URL = "https://speed.cloudflare.com/__down?bytes=25000000"
        const val DEFAULT_UPLOAD_URL = "https://speed.cloudflare.com/__up"
        const val DEFAULT_LATENCY_HOST = "speed.cloudflare.com"
        const val DEFAULT_LATENCY_PORT = 443
    }
}

/** Campo del servidor propio que puede estar mal escrito. */
enum class SpeedTestField {
    DOWNLOAD_URL,
    UPLOAD_URL,
    LATENCY_HOST,
    LATENCY_PORT,
}

/** Resultado de revisar una URL escrita a mano. */
enum class SpeedTestUrlStatus {
    /** URL completa con https:// y host. */
    VALID,
    /** Campo vacío. */
    EMPTY,
    /** Falta el esquema, el host o tiene caracteres raros. */
    MALFORMED,
    /** Usa http://, que Android bloquea en esta app. */
    NOT_SECURE,
}

/**
 * Validación de los campos del servidor propio.
 *
 * La app no permite tráfico sin cifrar, así que una URL `http://` es válida
 * como texto pero no se guarda: el test fallaría siempre.
 */
object SpeedTestTargetsValidation {

    const val MIN_PORT = 1
    const val MAX_PORT = 65535

    fun checkUrl(value: String): SpeedTestUrlStatus {
        val text = value.trim()
        if (text.isEmpty()) return SpeedTestUrlStatus.EMPTY

        val uri = try {
            URI(text)
        } catch (error: URISyntaxException) {
            return SpeedTestUrlStatus.MALFORMED
        }

        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return SpeedTestUrlStatus.MALFORMED
        if (uri.host.isNullOrBlank()) return SpeedTestUrlStatus.MALFORMED
        if (text.any { character -> character.isWhitespace() }) return SpeedTestUrlStatus.MALFORMED
        if (scheme == "http") return SpeedTestUrlStatus.NOT_SECURE

        return SpeedTestUrlStatus.VALID
    }

    /** Una URL sirve para el test solo si es HTTPS y tiene host. */
    fun isValidUrl(value: String): Boolean = checkUrl(value) == SpeedTestUrlStatus.VALID

    /** Host sin esquema, sin barras y sin puerto: el puerto va en su campo. */
    fun isValidHost(value: String): Boolean {
        val host = value.trim()
        if (host.isEmpty()) return false
        if (host.contains("://")) return false
        return host.none { character ->
            character.isWhitespace() ||
                character == '/' ||
                character == ':' ||
                character == '?' ||
                character == '#' ||
                character == '@'
        }
    }

    fun parsePort(value: String): Int? =
        value.trim().toIntOrNull()?.takeIf { port -> port in MIN_PORT..MAX_PORT }

    /** Un puerto válido está entre 1 y 65535. */
    fun isValidPort(port: Int): Boolean = port in MIN_PORT..MAX_PORT

    /**
     * Servidor de la lista cercana: id y nombre visibles, las dos URLs HTTPS
     * con host y la latencia por TCP con host sin esquema y puerto válido.
     */
    fun isValidNearbyServer(
        id: String,
        name: String,
        downloadUrl: String,
        uploadUrl: String,
        pingHost: String,
        pingPort: Int?,
    ): Boolean = id.isNotBlank() &&
        name.isNotBlank() &&
        isValidUrl(downloadUrl) &&
        isValidUrl(uploadUrl) &&
        isValidHost(pingHost) &&
        pingPort != null &&
        isValidPort(pingPort)

    /** Campos mal escritos de un servidor propio, en el orden del formulario. */
    fun invalidFields(
        downloadUrl: String,
        uploadUrl: String,
        latencyHost: String,
        latencyPort: String,
    ): List<SpeedTestField> = buildList {
        if (!isValidUrl(downloadUrl)) add(SpeedTestField.DOWNLOAD_URL)
        if (!isValidUrl(uploadUrl)) add(SpeedTestField.UPLOAD_URL)
        if (!isValidHost(latencyHost)) add(SpeedTestField.LATENCY_HOST)
        if (parsePort(latencyPort) == null) add(SpeedTestField.LATENCY_PORT)
    }
}
