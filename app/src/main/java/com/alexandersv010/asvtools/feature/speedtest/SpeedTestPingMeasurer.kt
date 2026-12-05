package com.alexandersv010.asvtools.feature.speedtest

import android.os.SystemClock
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Mide el ping de cada servidor del desplegable en segundo plano.
 *
 * Hace dos peticiones ligeras y se queda con la mediana. Cualquier error o
 * timeout (2,5 s) devuelve null: un servidor caído no tumba la lista.
 */
@Singleton
class SpeedTestPingMeasurer @Inject constructor() {

    suspend fun measure(server: SpeedTestServer): Long? = withContext(Dispatchers.IO) {
        val samples = ArrayList<Long>(SAMPLES)
        repeat(SAMPLES) {
            val sample = if (server.isCustom) {
                tcpSample(server.latencyHost, server.latencyPort)
            } else {
                httpSample(server.pingUrl)
            }
            if (sample != null) samples.add(sample)
        }

        if (samples.isEmpty()) null else samples.sorted()[samples.size / 2]
    }

    private fun httpSample(url: String): Long? {
        val connection = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", USER_AGENT)
            }
        } catch (error: IOException) {
            return null
        }

        return try {
            val startedAt = SystemClock.elapsedRealtime()
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.use { input -> input.read() }
            SystemClock.elapsedRealtime() - startedAt
        } catch (error: SocketTimeoutException) {
            null
        } catch (error: IOException) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun tcpSample(host: String, port: Int): Long? {
        val socket = Socket()
        return try {
            val startedAt = SystemClock.elapsedRealtime()
            socket.connect(InetSocketAddress(host, port), TIMEOUT_MS)
            SystemClock.elapsedRealtime() - startedAt
        } catch (error: IOException) {
            null
        } finally {
            runCatching { socket.close() }
        }
    }

    private companion object {
        const val SAMPLES = 2
        const val TIMEOUT_MS = 2_500
        const val USER_AGENT = "AsvTools/1.0.0"
    }
}
