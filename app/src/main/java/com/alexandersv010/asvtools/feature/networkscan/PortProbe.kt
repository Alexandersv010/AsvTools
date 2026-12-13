package com.alexandersv010.asvtools.feature.networkscan

import com.alexandersv010.asvtools.feature.networkscan.identify.DEVICE_PORTS
import java.net.InetSocketAddress
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** Puertos abiertos y cabecera `Server` de un dispositivo. */
data class PortResult(
    val openPorts: Set<Int> = emptySet(),
    val serverHeader: String? = null,
)

/**
 * Escaneo ligero de los puertos habituales de un dispositivo.
 *
 * Solo abre una conexión TCP, sin enviar nada. Si el 80 o un puerto web
 * responde, se pide la cabecera y se lee `Server`. Los tiempos son cortos para
 * no castigar la red ni la batería.
 */
@Singleton
class PortProbe @Inject constructor() {

    suspend fun probe(ip: String): PortResult = coroutineScope {
        val semaphore = Semaphore(PORT_CONCURRENCY)
        val open = DEVICE_PORTS
            .map { port ->
                async(Dispatchers.IO) {
                    semaphore.withPermit { port.takeIf { isOpen(ip, it) } }
                }
            }
            .awaitAll()
            .filterNotNull()
            .toSet()

        val serverHeader = open
            .filter { port -> port in HTTP_PORTS }
            .sorted()
            .firstNotNullOfOrNull { port -> readServerHeader(ip, port) }

        PortResult(openPorts = open, serverHeader = serverHeader)
    }

    private fun isOpen(ip: String, port: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), CONNECT_TIMEOUT_MS)
                true
            }
        } catch (error: Exception) {
            false
        }
    }

    private fun readServerHeader(ip: String, port: Int): String? {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), CONNECT_TIMEOUT_MS)
                socket.soTimeout = READ_TIMEOUT_MS
                socket.getOutputStream().write(
                    "HEAD / HTTP/1.0\r\nHost: $ip\r\nConnection: close\r\n\r\n"
                        .toByteArray(Charsets.US_ASCII),
                )
                socket.getOutputStream().flush()

                val reader = socket.getInputStream().bufferedReader()
                val text = StringBuilder()
                repeat(MAX_HEADER_LINES) {
                    val line = reader.readLine() ?: return@repeat
                    text.append(line).append('\n')
                }
                text.lineSequence()
                    .firstOrNull { line -> line.startsWith("Server:", ignoreCase = true) }
                    ?.substringAfter(':')
                    ?.trim()
                    ?.takeIf { value -> value.isNotEmpty() }
            }
        } catch (error: Exception) {
            null
        }
    }

    private companion object {
        /** Conexiones simultáneas por dispositivo. */
        const val PORT_CONCURRENCY = 8
        const val CONNECT_TIMEOUT_MS = 350
        const val READ_TIMEOUT_MS = 700
        const val MAX_HEADER_LINES = 20
        val HTTP_PORTS = setOf(80, 3000, 5000, 8008, 8080, 8443, 32400)
    }
}

/** Normaliza la cabecera `Server` para mostrarla corta. */
internal fun shortenServerHeader(value: String?): String? = value
    ?.replace(Regex("\\s+"), " ")
    ?.trim()
    ?.take(80)
    ?.takeIf { text -> text.isNotEmpty() }
