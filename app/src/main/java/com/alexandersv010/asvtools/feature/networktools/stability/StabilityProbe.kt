package com.alexandersv010.asvtools.feature.networktools.stability

import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Resultado de una muestra: método real y latencia, o pérdida si no hubo. */
data class StabilityProbeResult(
    val latencyMs: Long?,
    val method: StabilityProbeMethod,
)

/**
 * Mide una muestra contra un host.
 *
 * Primero usa `InetAddress.isReachable` (ICMP si el sistema lo permite) con un
 * timeout corto; si no responde, prueba TCP 443 y luego TCP 53 cronometrados.
 * Con [timeoutMs] de 500 ms el total se queda alrededor de 1,5 s. Bufferbloat
 * usa 150 ms por método para poder tomar una muestra cada 500 ms sin que una
 * lectura lenta desplace la siguiente. Cuando no hay respuesta devuelve un
 * método NONE y latencia null: es una muestra perdida, no un error fatal.
 */
@Singleton
class StabilityProbe @Inject constructor() {

    suspend fun measure(
        host: String,
        timeoutMs: Int = DEFAULT_TIMEOUT_MS,
    ): StabilityProbeResult = withContext(Dispatchers.IO) {
        val trimmedHost = host.trim()
        if (trimmedHost.isEmpty()) {
            return@withContext StabilityProbeResult(
                latencyMs = null,
                method = StabilityProbeMethod.NONE,
            )
        }

        val icmpStart = System.nanoTime()
        val reachable = try {
            InetAddress.getByName(trimmedHost).isReachable(timeoutMs)
        } catch (_: Exception) {
            false
        }

        if (reachable) {
            return@withContext StabilityProbeResult(
                latencyMs = elapsedMillis(icmpStart).coerceAtLeast(1L),
                method = StabilityProbeMethod.ICMP,
            )
        }

        for (port in TCP_PORTS) {
            val latency = tcpConnect(host = trimmedHost, port = port, timeoutMs = timeoutMs)
            if (latency != null) {
                return@withContext StabilityProbeResult(
                    latencyMs = latency.coerceAtLeast(1L),
                    method = StabilityProbeMethod.TCP,
                )
            }
        }

        StabilityProbeResult(
            latencyMs = null,
            method = StabilityProbeMethod.NONE,
        )
    }

    private fun tcpConnect(host: String, port: Int, timeoutMs: Int): Long? {
        val startedAt = System.nanoTime()
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }
            elapsedMillis(startedAt)
        } catch (_: Exception) {
            null
        }
    }

    private fun elapsedMillis(startedAt: Long): Long =
        (System.nanoTime() - startedAt) / 1_000_000L

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 500
        val TCP_PORTS = listOf(443, 53)
    }
}
