package com.alexandersv010.asvtools.feature.networktools.portscan

import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Escáner TCP de puertos.
 *
 * Abre una conexión por puerto con timeout corto y como máximo 12 a la vez.
 * Solo considera abierto el puerto que completa el handshake TCP; si el
 * servidor manda un banner, guarda su primera línea como pista de versión. El
 * fallo de un puerto no cancela el resto.
 */
@Singleton
class PortScanner @Inject constructor(
    private val tlsCertificateProbe: TlsCertificateProbe,
) {

    suspend fun scan(
        host: String,
        ports: List<Int>,
        onProgress: (PortScanProgress) -> Unit,
    ): List<OpenPort> = coroutineScope {
        val uniquePorts = ports.distinct().sorted()
        val total = uniquePorts.size
        if (total == 0) return@coroutineScope emptyList()

        val semaphore = Semaphore(SCAN_CONCURRENCY)
        val completed = AtomicInteger(0)
        val results = Collections.synchronizedList(mutableListOf<OpenPort>())

        uniquePorts.map { port ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    currentCoroutineContext().ensureActive()
                    val result = scanPort(host = host, port = port)
                    if (result != null) results.add(result)
                }
                onProgress(PortScanProgress(completed = completed.incrementAndGet(), total = total))
            }
        }.awaitAll()

        results.toList().sortedBy { result -> result.port }
    }

    private fun scanPort(host: String, port: Int): OpenPort? {
        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress(host, port), SCAN_TIMEOUT_MS)
            val banner = runCatching { readBanner(socket) }.getOrNull()
            val tls = if (port in TLS_PORTS) {
                tlsCertificateProbe.probe(host, port)
            } else {
                null
            }
            OpenPort(
                port = port,
                service = PortScanPorts.serviceFor(port),
                banner = banner,
                tls = tls,
            )
        } catch (_: IOException) {
            null
        } finally {
            runCatching { socket.close() }
        }
    }

    /** Lectura pasiva y corta: nunca envía una petición para fabricar versión. */
    private fun readBanner(socket: Socket): String? {
        socket.soTimeout = BANNER_TIMEOUT_MS
        val buffer = ByteArray(256)
        val read = socket.getInputStream().read(buffer)
        if (read <= 0) return null

        val text = String(buffer, 0, read, Charsets.UTF_8)
        return text.lineSequence()
            .firstOrNull()
            ?.trim()
            ?.take(120)
            ?.takeIf { line -> line.isNotBlank() }
    }

    private companion object {
        const val SCAN_TIMEOUT_MS = 1_200
        const val BANNER_TIMEOUT_MS = 350
        const val SCAN_CONCURRENCY = 12
        val TLS_PORTS = setOf(443, 8443)
    }
}
