package com.alexandersv010.asvtools.feature.speedtest

import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Sondas reales para la lista cercana: latencia TCP y comprobación HTTPS.
 *
 * La comprobación abre la URL de descarga del servidor por HTTPS: Android
 * valida el certificado con las autoridades del sistema y cualquier error
 * (certificado inválido, HTTP, timeout o respuesta que no sea 2xx) la rechaza.
 */
@Singleton
class SpeedTestNearbyProber @Inject constructor() {

    /** Handshake TCP a [host]:[port]; null si falla o no llega en [timeoutMs]. */
    suspend fun probeLatency(host: String, port: Int, timeoutMs: Long): Long? =
        withContext(Dispatchers.IO) {
            val socket = Socket()
            try {
                val startedAt = System.nanoTime()
                socket.connect(
                    InetSocketAddress(host, port),
                    timeoutMs.coerceAtLeast(1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                )
                (System.nanoTime() - startedAt) / 1_000_000L
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            } finally {
                runCatching { socket.close() }
            }
        }

    /**
     * Comprueba que la URL de descarga responde por HTTPS con certificado
     * válido. Solo acepta una respuesta 2xx sin redirecciones.
     */
    suspend fun verifyHttps(server: SpeedTestNearbyServer, timeoutMs: Long): Boolean =
        withContext(Dispatchers.IO) {
            val timeout = timeoutMs.coerceAtLeast(1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            var connection: HttpsURLConnection? = null
            try {
                val opened = URL(server.downloadUrl).openConnection() as? HttpsURLConnection
                    ?: return@withContext false
                connection = opened.apply {
                    requestMethod = "GET"
                    useCaches = false
                    instanceFollowRedirects = false
                    connectTimeout = timeout
                    readTimeout = timeout
                    setRequestProperty("Accept-Encoding", "identity")
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", USER_AGENT)
                }
                if (opened.responseCode !in 200..299) return@withContext false
                opened.inputStream.use { input -> input.read() }
                true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                false
            } finally {
                connection?.disconnect()
            }
        }

    private companion object {
        const val USER_AGENT = "AsvTools/1.25.1"
    }
}
