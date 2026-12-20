package com.alexandersv010.asvtools.core.net

import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.Locale

/** Respuesta de una petición HTTP local ya leída. */
data class LocalHttpResponse(
    val status: Int,
    val headers: Map<String, String>,
    val body: String,
)

/**
 * Cliente HTTP mínimo para equipos de la red local (cámaras ONVIF y DLNA).
 *
 * La app prohíbe el HTTP sin cifrar en general. Este cliente solo abre sockets
 * a direcciones IPv4 privadas o de enlace local, como ya hace el de impresoras.
 * No sigue redirecciones a otros hosts, no usa cookies ni credenciales y lee
 * como mucho [MAX_BODY_BYTES] para no agotar la memoria.
 */
object LocalHttpClient {

    private const val CONNECT_TIMEOUT_MS = 900
    private const val READ_TIMEOUT_MS = 1_500
    private const val MAX_BODY_BYTES = 512 * 1024
    private const val USER_AGENT = "AsvTools/1.27.0"

    fun isLocalHost(host: String): Boolean {
        val parts = host.trim().split('.')
        if (parts.size != 4) return false
        val numbers = parts.map { part -> part.toIntOrNull() ?: return false }
        if (numbers.any { value -> value !in 0..255 }) return false
        return when (numbers[0]) {
            10 -> true
            127 -> true
            169 -> numbers[1] == 254
            172 -> numbers[1] in 16..31
            192 -> numbers[1] == 168
            else -> false
        }
    }

    fun request(
        url: String,
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
        connectTimeoutMs: Int = CONNECT_TIMEOUT_MS,
        readTimeoutMs: Int = READ_TIMEOUT_MS,
        maxBodyBytes: Int = MAX_BODY_BYTES,
    ): LocalHttpResponse? {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("http", ignoreCase = true)) return null
        val host = uri.host ?: return null
        if (!isLocalHost(host)) return null

        val port = if (uri.port > 0) uri.port else 80
        val target = buildString {
            append(uri.rawPath?.takeIf { it.isNotEmpty() } ?: "/")
            uri.rawQuery?.let { query -> append('?').append(query) }
        }
        val bodyBytes = body?.toByteArray(StandardCharsets.UTF_8)
        val requestHead = buildString {
            append(method).append(' ').append(target).append(" HTTP/1.1\r\n")
            append("Host: ").append(host)
            if (port != 80) append(':').append(port)
            append("\r\n")
            append("Connection: close\r\n")
            append("Accept: */*\r\n")
            append("User-Agent: ").append(USER_AGENT).append("\r\n")
            headers.forEach { (name, value) ->
                append(name).append(": ").append(value).append("\r\n")
            }
            if (bodyBytes != null) {
                append("Content-Length: ").append(bodyBytes.size).append("\r\n")
            }
            append("\r\n")
        }.toByteArray(StandardCharsets.UTF_8)

        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress(host, port), connectTimeoutMs)
            socket.soTimeout = readTimeoutMs
            socket.getOutputStream().apply {
                write(requestHead)
                if (bodyBytes != null) write(bodyBytes)
                flush()
            }
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            val limit = maxBodyBytes + MAX_HEADER_BYTES
            socket.getInputStream().use { input ->
                while (output.size() < limit) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    val remaining = limit - output.size()
                    output.write(buffer, 0, minOf(read, remaining))
                }
            }
            parseResponse(output.toByteArray(), maxBodyBytes)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { socket.close() }
        }
    }

    private const val MAX_HEADER_BYTES = 32 * 1024

    /** Lee una respuesta HTTP en bruto; separada para poder probarla sin red. */
    fun parseResponse(raw: ByteArray, maxBodyBytes: Int = MAX_BODY_BYTES): LocalHttpResponse? {
        val headerEnd = findHeaderEnd(raw)
        if (headerEnd < 0) return null
        val head = String(raw, 0, headerEnd, StandardCharsets.ISO_8859_1)
        val lines = head.split("\r\n")
        val statusLine = lines.firstOrNull() ?: return null
        if (!statusLine.startsWith("HTTP/")) return null
        val status = statusLine.substringAfter(' ').substringBefore(' ').trim().toIntOrNull()
            ?: return null

        val headers = linkedMapOf<String, String>()
        lines.drop(1).forEach { line ->
            val separator = line.indexOf(':')
            if (separator > 0) {
                val name = line.substring(0, separator).trim().lowercase(Locale.ROOT)
                val value = line.substring(separator + 1).trim()
                if (name.isNotEmpty()) headers[name] = value
            }
        }

        val rawBody = raw.copyOfRange(headerEnd + 4, raw.size)
        val transferEncoding = headers["transfer-encoding"].orEmpty().lowercase(Locale.ROOT)
        val decoded = if ("chunked" in transferEncoding) decodeChunked(rawBody) else rawBody
        val limited = if (decoded.size > maxBodyBytes) decoded.copyOf(maxBodyBytes) else decoded
        val charset = charsetOf(headers["content-type"])
        return LocalHttpResponse(
            status = status,
            headers = headers,
            body = String(limited, charset),
        )
    }

    private fun findHeaderEnd(raw: ByteArray): Int {
        for (index in 0..(raw.size - 4)) {
            if (raw[index] == 13.toByte() &&
                raw[index + 1] == 10.toByte() &&
                raw[index + 2] == 13.toByte() &&
                raw[index + 3] == 10.toByte()
            ) {
                return index
            }
        }
        return -1
    }

    private fun charsetOf(contentType: String?): java.nio.charset.Charset {
        val name = contentType
            ?.substringAfter("charset=", missingDelimiterValue = "")
            ?.substringBefore(';')
            ?.trim()
            ?.trim('"')
            ?.takeIf { it.isNotEmpty() }
        return runCatching { java.nio.charset.Charset.forName(name) }
            .getOrDefault(StandardCharsets.UTF_8)
    }

    private fun decodeChunked(body: ByteArray): ByteArray {
        val output = ByteArrayOutputStream()
        var position = 0
        while (position < body.size) {
            val lineEnd = indexOfCrlf(body, position)
            if (lineEnd < 0) break
            val sizeText = String(body, position, lineEnd - position, StandardCharsets.ISO_8859_1)
                .substringBefore(';')
                .trim()
            val size = sizeText.toIntOrNull(16) ?: break
            if (size <= 0) break
            val start = lineEnd + 2
            val end = minOf(start + size, body.size)
            if (end <= start) break
            output.write(body, start, end - start)
            position = minOf(end + 2, body.size)
        }
        return output.toByteArray()
    }

    private fun indexOfCrlf(bytes: ByteArray, from: Int): Int {
        for (index in from..(bytes.size - 2)) {
            if (bytes[index] == 13.toByte() && bytes[index + 1] == 10.toByte()) return index
        }
        return -1
    }
}
