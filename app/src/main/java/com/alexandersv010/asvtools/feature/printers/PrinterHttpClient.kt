package com.alexandersv010.asvtools.feature.printers

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLException

/** Excepción HTTP con un motivo que la UI sabe traducir. */
class PrinterHttpException(
    val failure: PrinterFailure,
    cause: Throwable? = null,
) : IOException(failure.name, cause)

data class PrinterHttpResponse(
    val status: Int,
    val headers: Map<String, String>,
    val body: ByteArray,
    val contentType: String?,
)

/** Flujo abierto para la webcam (foto o stream MJPEG). */
class PrinterHttpStream(
    val status: Int,
    val headers: Map<String, String>,
    val contentType: String?,
    val input: InputStream,
    private val closer: () -> Unit,
) : java.io.Closeable {
    override fun close() {
        runCatching { input.close() }
        runCatching { closer() }
    }
}

/**
 * Cliente HTTP propio para hablar con las impresoras.
 *
 * - `https://`: [HttpsURLConnection], con validación normal de certificados.
 * - `http://`: solo si el host es de la red local (ver [PrinterUrlPolicy]);
 *   habla HTTP/1.1 directo por socket, sin pasar por la pila que bloquea el
 *   texto claro. Como la app no tiene `usesCleartextTraffic`, cualquier otra
 *   conexión `http://` sigue prohibida.
 *
 * Respeta Content-Length y Transfer-Encoding: chunked y corta las respuestas
 * por encima de [maxBodyBytes].
 */
@Singleton
class PrinterHttpClient @Inject constructor() {

    fun execute(
        url: String,
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
        body: ByteArray? = null,
        connectTimeoutMs: Int = CONNECT_TIMEOUT_MS,
        readTimeoutMs: Int = READ_TIMEOUT_MS,
        maxBodyBytes: Int = MAX_BODY_BYTES,
    ): PrinterHttpResponse {
        val uri = parseUri(url)
        return if (uri.scheme.equals("https", ignoreCase = true)) {
            executeHttps(uri, method, headers, body, connectTimeoutMs, readTimeoutMs, maxBodyBytes)
        } else {
            executePlain(uri, method, headers, body, connectTimeoutMs, readTimeoutMs, maxBodyBytes)
        }
    }

    fun openStream(
        url: String,
        headers: Map<String, String> = emptyMap(),
        connectTimeoutMs: Int = CONNECT_TIMEOUT_MS,
        readTimeoutMs: Int = STREAM_READ_TIMEOUT_MS,
    ): PrinterHttpStream {
        val uri = parseUri(url)
        return if (uri.scheme.equals("https", ignoreCase = true)) {
            openHttpsStream(uri, headers, connectTimeoutMs, readTimeoutMs)
        } else {
            openPlainStream(uri, headers, connectTimeoutMs, readTimeoutMs)
        }
    }

    private fun parseUri(url: String): URI {
        val uri = try {
            URI(url.trim())
        } catch (_: Exception) {
            throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
        }
        val scheme = uri.scheme?.lowercase()
        if ((scheme != "http" && scheme != "https") || uri.host.isNullOrBlank()) {
            throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
        }
        return uri
    }

    private fun executePlain(
        uri: URI,
        method: String,
        headers: Map<String, String>,
        body: ByteArray?,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        maxBodyBytes: Int,
    ): PrinterHttpResponse {
        val host = requireLocalHost(uri)
        val port = if (uri.port > 0) uri.port else 80
        val socket = Socket()
        try {
            socket.connect(InetSocketAddress(host, port), connectTimeoutMs)
            socket.soTimeout = readTimeoutMs
            val request = buildRequest(method, host, port, false, targetOf(uri), headers, body)
            socket.getOutputStream().apply {
                write(request)
                flush()
            }
            val input = BufferedInputStream(socket.getInputStream())
            val head = readHead(input)
            val stream = wrapBody(input, head.headers)
            val bytes = readBodyLimited(stream, head.headers, maxBodyBytes)
            return PrinterHttpResponse(
                status = head.status,
                headers = head.headers,
                body = bytes,
                contentType = head.headers["content-type"],
            )
        } catch (e: PrinterHttpException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw PrinterHttpException(PrinterFailure.TIMEOUT, e)
        } catch (e: SSLException) {
            throw PrinterHttpException(PrinterFailure.TLS, e)
        } catch (e: IOException) {
            throw PrinterHttpException(PrinterFailure.UNREACHABLE, e)
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun openPlainStream(
        uri: URI,
        headers: Map<String, String>,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
    ): PrinterHttpStream {
        val host = requireLocalHost(uri)
        val port = if (uri.port > 0) uri.port else 80
        val socket = Socket()
        try {
            socket.connect(InetSocketAddress(host, port), connectTimeoutMs)
            socket.soTimeout = readTimeoutMs
            val request = buildRequest("GET", host, port, false, targetOf(uri), headers, null)
            socket.getOutputStream().apply {
                write(request)
                flush()
            }
            val input = BufferedInputStream(socket.getInputStream())
            val head = readHead(input)
            val stream = wrapBody(input, head.headers)
            return PrinterHttpStream(
                status = head.status,
                headers = head.headers,
                contentType = head.headers["content-type"],
                input = stream,
                closer = { runCatching { socket.close() } },
            )
        } catch (e: PrinterHttpException) {
            runCatching { socket.close() }
            throw e
        } catch (e: SocketTimeoutException) {
            runCatching { socket.close() }
            throw PrinterHttpException(PrinterFailure.TIMEOUT, e)
        } catch (e: IOException) {
            runCatching { socket.close() }
            throw PrinterHttpException(PrinterFailure.UNREACHABLE, e)
        }
    }

    private fun requireLocalHost(uri: URI): String {
        val host = uri.host ?: throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
        if (!PrinterUrlPolicy.isLocalHost(host)) {
            throw PrinterHttpException(PrinterFailure.INSECURE_HTTP)
        }
        return host
    }

    private fun targetOf(uri: URI): String {
        val path = uri.rawPath?.takeIf { it.isNotEmpty() } ?: "/"
        val query = uri.rawQuery?.let { "?$it" }.orEmpty()
        return path + query
    }

    private fun buildRequest(
        method: String,
        host: String,
        port: Int,
        tls: Boolean,
        target: String,
        headers: Map<String, String>,
        body: ByteArray?,
    ): ByteArray {
        val hostHeader = if (host.contains(':')) "[$host]" else host
        val hostLine = when {
            tls && port == 443 -> hostHeader
            !tls && port == 80 -> hostHeader
            else -> "$hostHeader:$port"
        }
        val builder = StringBuilder()
        builder.append(method.uppercase()).append(' ').append(target).append(" HTTP/1.1\r\n")
        builder.append("Host: ").append(hostLine).append("\r\n")
        builder.append("Connection: close\r\n")
        builder.append("Accept-Encoding: identity\r\n")
        var hasContentType = false
        headers.forEach { (name, value) ->
            if (name.equals("Host", ignoreCase = true) ||
                name.equals("Connection", ignoreCase = true) ||
                name.equals("Content-Length", ignoreCase = true)
            ) {
                return@forEach
            }
            if (name.equals("Content-Type", ignoreCase = true)) hasContentType = true
            builder.append(name).append(": ").append(value.replace("\r", "").replace("\n", "")).append("\r\n")
        }
        if (body != null) {
            if (!hasContentType) builder.append("Content-Type: application/json\r\n")
            builder.append("Content-Length: ").append(body.size).append("\r\n")
        }
        builder.append("\r\n")
        val headBytes = builder.toString().toByteArray(Charsets.ISO_8859_1)
        if (body == null) return headBytes
        return headBytes + body
    }

    private fun executeHttps(
        uri: URI,
        method: String,
        headers: Map<String, String>,
        body: ByteArray?,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        maxBodyBytes: Int,
    ): PrinterHttpResponse {
        var connection: HttpsURLConnection? = null
        try {
            connection = URL(uri.toString()).openConnection() as HttpsURLConnection
            connection.requestMethod = method
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            connection.setRequestProperty("Accept-Encoding", "identity")
            headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
            if (body != null) {
                connection.doOutput = true
                if (headers.keys.none { it.equals("Content-Type", ignoreCase = true) }) {
                    connection.setRequestProperty("Content-Type", "application/json")
                }
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { output -> output.write(body) }
            }
            val status = connection.responseCode
            val responseHeaders = linkedMapOf<String, String>()
            connection.headerFields.forEach { (name, values) ->
                if (!name.isNullOrBlank()) {
                    responseHeaders[name.lowercase()] = values.joinToString(", ")
                }
            }
            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream ?: InputStream.nullInputStream()
            }
            val bytes = stream.use { readAllLimited(it, maxBodyBytes) }
            return PrinterHttpResponse(
                status = status,
                headers = responseHeaders,
                body = bytes,
                contentType = responseHeaders["content-type"],
            )
        } catch (e: SocketTimeoutException) {
            throw PrinterHttpException(PrinterFailure.TIMEOUT, e)
        } catch (e: SSLException) {
            throw PrinterHttpException(PrinterFailure.TLS, e)
        } catch (e: PrinterHttpException) {
            throw e
        } catch (e: IOException) {
            throw PrinterHttpException(PrinterFailure.UNREACHABLE, e)
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun openHttpsStream(
        uri: URI,
        headers: Map<String, String>,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
    ): PrinterHttpStream {
        var connection: HttpsURLConnection? = null
        try {
            val opened = URL(uri.toString()).openConnection() as HttpsURLConnection
            connection = opened
            opened.requestMethod = "GET"
            opened.instanceFollowRedirects = false
            opened.useCaches = false
            opened.connectTimeout = connectTimeoutMs
            opened.readTimeout = readTimeoutMs
            opened.setRequestProperty("Accept-Encoding", "identity")
            headers.forEach { (name, value) -> opened.setRequestProperty(name, value) }
            val status = opened.responseCode
            val responseHeaders = linkedMapOf<String, String>()
            opened.headerFields.forEach { (name, values) ->
                if (!name.isNullOrBlank()) {
                    responseHeaders[name.lowercase()] = values.joinToString(", ")
                }
            }
            if (status !in 200..299) {
                runCatching { opened.errorStream?.close() }
                runCatching { opened.disconnect() }
                throw PrinterHttpException(PrinterFailure.UNREACHABLE)
            }
            val stream = opened.inputStream
            return PrinterHttpStream(
                status = status,
                headers = responseHeaders,
                contentType = responseHeaders["content-type"],
                input = stream,
                closer = { runCatching { opened.disconnect() } },
            )
        } catch (e: PrinterHttpException) {
            throw e
        } catch (e: SocketTimeoutException) {
            runCatching { connection?.disconnect() }
            throw PrinterHttpException(PrinterFailure.TIMEOUT, e)
        } catch (e: SSLException) {
            runCatching { connection?.disconnect() }
            throw PrinterHttpException(PrinterFailure.TLS, e)
        } catch (e: IOException) {
            runCatching { connection?.disconnect() }
            throw PrinterHttpException(PrinterFailure.UNREACHABLE, e)
        }
    }

    private data class Head(
        val status: Int,
        val headers: Map<String, String>,
    )

    private fun readHead(input: InputStream): Head {
        val statusLine = readLine(input) ?: throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
        val parts = statusLine.split(' ')
        if (parts.size < 2 || !parts[0].uppercase().startsWith("HTTP/")) {
            throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
        }
        val status = parts[1].toIntOrNull()?.takeIf { it in 100..599 }
            ?: throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
        val headers = linkedMapOf<String, String>()
        var total = statusLine.length
        while (true) {
            val line = readLine(input) ?: throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
            if (line.isEmpty()) break
            total += line.length
            if (total > MAX_HEADER_BYTES) throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
            val colon = line.indexOf(':')
            if (colon > 0) {
                val name = line.substring(0, colon).trim().lowercase()
                val value = line.substring(colon + 1).trim()
                val previous = headers[name]
                headers[name] = if (previous == null) value else "$previous\n$value"
            }
        }
        return Head(status, headers)
    }

    private fun readLine(input: InputStream): String? {
        val out = ByteArrayOutputStream()
        while (true) {
            val value = input.read()
            if (value == -1) {
                if (out.size() == 0) return null
                break
            }
            if (value == '\n'.code) break
            out.write(value)
            if (out.size() > MAX_HEADER_LINE_BYTES) {
                throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
            }
        }
        return out.toString("ISO-8859-1").trimEnd('\r')
    }

    private fun wrapBody(input: InputStream, headers: Map<String, String>): InputStream {
        val encoding = headers["transfer-encoding"]?.lowercase().orEmpty()
        return if (encoding.contains("chunked")) ChunkedInputStream(input) else input
    }

    private fun readBodyLimited(
        input: InputStream,
        headers: Map<String, String>,
        maxBodyBytes: Int,
    ): ByteArray {
        val length = headers["content-length"]?.trim()?.toLongOrNull()
        if (length != null) {
            if (length < 0 || length > maxBodyBytes) {
                throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
            }
            return readExactlyLimited(input, length.toInt(), maxBodyBytes)
        }
        return readAllLimited(input, maxBodyBytes)
    }

    private fun readExactlyLimited(input: InputStream, length: Int, maxBodyBytes: Int): ByteArray {
        if (length > maxBodyBytes) throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var remaining = length
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size, remaining))
            if (read == -1) break
            out.write(buffer, 0, read)
            remaining -= read
        }
        return out.toByteArray()
    }

    private fun readAllLimited(input: InputStream, maxBodyBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBodyBytes) {
                throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    /** Flujo de un cuerpo `Transfer-Encoding: chunked`. */
    internal class ChunkedInputStream(private val source: InputStream) : InputStream() {
        private var remaining = 0L
        private var finished = false

        override fun read(): Int {
            if (finished) return -1
            if (remaining == 0L && !nextChunk()) return -1
            val value = source.read()
            if (value == -1) {
                finished = true
                return -1
            }
            remaining--
            if (remaining == 0L) consumeCrlf()
            return value
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (finished) return -1
            if (length == 0) return 0
            if (remaining == 0L && !nextChunk()) return -1
            val toRead = minOf(length.toLong(), remaining).toInt()
            val read = source.read(buffer, offset, toRead)
            if (read == -1) {
                finished = true
                return -1
            }
            remaining -= read
            if (remaining == 0L) consumeCrlf()
            return read
        }

        private fun nextChunk(): Boolean {
            val line = readAsciiLine()
            if (line == null) {
                finished = true
                return false
            }
            val size = line.substringBefore(';').trim().toLongOrNull(16)
            if (size == null) {
                finished = true
                return false
            }
            if (size == 0L) {
                // Consumir trailers hasta la línea vacía.
                while (true) {
                    val trailer = readAsciiLine() ?: break
                    if (trailer.isEmpty()) break
                }
                finished = true
                return false
            }
            remaining = size
            return true
        }

        private fun consumeCrlf() {
            val first = source.read()
            if (first == '\r'.code) source.read()
        }

        private fun readAsciiLine(): String? {
            val out = ByteArrayOutputStream()
            while (true) {
                val value = source.read()
                if (value == -1) {
                    return if (out.size() == 0) null else out.toString("ISO-8859-1")
                }
                if (value == '\n'.code) break
                out.write(value)
                if (out.size() > MAX_HEADER_LINE_BYTES) throw PrinterHttpException(PrinterFailure.INVALID_RESPONSE)
            }
            return out.toString("ISO-8859-1").trimEnd('\r')
        }

        override fun close() {
            source.close()
        }
    }

    companion object {
        const val CONNECT_TIMEOUT_MS = 4_000
        const val READ_TIMEOUT_MS = 8_000
        const val STREAM_READ_TIMEOUT_MS = 10_000
        const val MAX_BODY_BYTES = 2 * 1024 * 1024
        const val MAX_SNAPSHOT_BYTES = 8 * 1024 * 1024
        const val MAX_HEADER_BYTES = 32 * 1024
        const val MAX_HEADER_LINE_BYTES = 8 * 1024
    }
}
