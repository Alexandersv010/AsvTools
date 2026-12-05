package com.alexandersv010.asvtools.feature.speedtest

import java.net.URI
import java.net.URISyntaxException

/**
 * Servidores que usa el test de velocidad.
 *
 * Los valores por defecto son los de Cloudflare (públicos y sin clave) y se
 * pueden cambiar desde Ajustes.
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

/**
 * Validación básica de los campos de Ajustes.
 *
 * Solo se admiten URLs HTTPS: la app ya no permite tráfico en claro global y
 * los servidores incluidos usan TLS. Un servidor personalizado HTTP no se
 * puede proteger por dominio porque el usuario puede escribir cualquiera.
 */
object SpeedTestTargetsValidation {

    fun isValidUrl(value: String): Boolean = try {
        val uri = URI(value.trim())
        val scheme = uri.scheme?.lowercase()
        scheme == "https" && !uri.host.isNullOrBlank()
    } catch (error: URISyntaxException) {
        false
    }

    fun isValidHost(value: String): Boolean {
        val host = value.trim()
        return host.isNotEmpty() && host.none { character ->
            character.isWhitespace() || character == '/' || character == ':'
        }
    }

    fun parsePort(value: String): Int? =
        value.trim().toIntOrNull()?.takeIf { port -> port in 1..65535 }
}
