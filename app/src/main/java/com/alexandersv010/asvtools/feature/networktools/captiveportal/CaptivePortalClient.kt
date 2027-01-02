package com.alexandersv010.asvtools.feature.networktools.captiveportal

import com.alexandersv010.asvtools.core.net.LocalHttpClient
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Hace una sola petición GET a la URL de detección, sin seguir redirecciones.
 *
 * HTTPS usa [HttpsURLConnection]. HTTP usa un socket propio porque la app
 * bloquea el tráfico sin cifrar en general y la URL del sistema suele ser
 * `http://…/generate_204`. No envía cookies ni credenciales.
 */
class CaptivePortalClient @Inject constructor() {

    suspend fun fetch(url: String): PortalHttpResponse = withContext(Dispatchers.IO) {
        val uri = runCatching { URI(url) }.getOrNull()
            ?: return@withContext PortalHttpResponse(requestedUrl = url, error = "URL no válida")
        when (uri.scheme?.lowercase()) {
            "https" -> fetchHttps(url, uri)
            "http" -> fetchHttp(url, uri)
            else -> PortalHttpResponse(requestedUrl = url, error = "Esquema no compatible")
        }
    }

    private fun fetchHttps(url: String, uri: URI): PortalHttpResponse {
        var connection: HttpsURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpsURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                requestMethod = "GET"
                useCaches = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "*/*")
                setRequestProperty("Connection", "close")
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { input -> readLimited(input, MAX_BODY_BYTES) }.orEmpty()
            PortalHttpResponse(
                requestedUrl = url,
                status = status,
                reason = connection.responseMessage,
                location = connection.getHeaderField("Location"),
                contentType = connection.contentType,
                body = body,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            PortalHttpResponse(
                requestedUrl = url,
                error = error.message ?: error::class.java.simpleName,
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun fetchHttp(url: String, uri: URI): PortalHttpResponse {
        val host = uri.host ?: return PortalHttpResponse(url, error = "Falta el host")
        val port = if (uri.port > 0) uri.port else 80
        val target = buildString {
            append(uri.rawPath?.takeIf { it.isNotEmpty() } ?: "/")
            uri.rawQuery?.let { query -> append('?').append(query) }
        }
        val head = buildString {
            append("GET ").append(target).append(" HTTP/1.1\r\n")
            append("Host: ").append(host)
            if (port != 80) append(':').append(port)
            append("\r\n")
            append("User-Agent: ").append(USER_AGENT).append("\r\n")
            append("Accept: */*\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(StandardCharsets.ISO_8859_1)

        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress(host, port), TIMEOUT_MS)
            socket.soTimeout = TIMEOUT_MS
            socket.getOutputStream().apply {
                write(head)
                flush()
            }
            val raw = socket.getInputStream().use { input ->
                readLimitedBytes(input, MAX_BODY_BYTES + MAX_HEADER_BYTES)
            }
            val parsed = LocalHttpClient.parseResponse(raw, MAX_BODY_BYTES)
                ?: return PortalHttpResponse(requestedUrl = url, error = "Respuesta HTTP no válida")
            val location = parsed.headers["location"]
            val contentType = parsed.headers["content-type"]
            PortalHttpResponse(
                requestedUrl = url,
                status = parsed.status,
                location = location,
                contentType = contentType,
                body = parsed.body,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            PortalHttpResponse(
                requestedUrl = url,
                error = error.message ?: error::class.java.simpleName,
            )
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun readLimited(input: java.io.InputStream, limit: Int): String =
        String(readLimitedBytes(input, limit), StandardCharsets.UTF_8)

    private fun readLimitedBytes(input: java.io.InputStream, limit: Int): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (output.size() < limit) {
            val read = input.read(buffer)
            if (read <= 0) break
            output.write(buffer, 0, minOf(read, limit - output.size()))
        }
        return output.toByteArray()
    }

    private companion object {
        const val TIMEOUT_MS = 6_000
        const val MAX_BODY_BYTES = 16 * 1024
        const val MAX_HEADER_BYTES = 16 * 1024
        const val USER_AGENT = "AsvTools/1.41.0"
    }
}
