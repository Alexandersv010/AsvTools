package com.alexandersv010.asvtools.feature.networkscan

import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pistas que da SSDP/UPnP para una IP. */
data class SsdpHints(
    val server: String? = null,
    val deviceType: String? = null,
    val friendlyName: String? = null,
    val manufacturer: String? = null,
)

/**
 * Busca dispositivos UPnP con un `M-SEARCH` por multicast.
 *
 * Después lee el XML de descripción (`LOCATION`) de los primeros equipos, con
 * tiempo de espera corto, para sacar el nombre y el fabricante. Si la red corta
 * el multicast o el XML no está, se sigue sin esas pistas.
 */
@Singleton
class SsdpProbe @Inject constructor() {

    suspend fun discover(): Map<String, SsdpHints> = withContext(Dispatchers.IO) {
        val responses = collectResponses()
        val hints = mutableMapOf<String, SsdpHints>()

        for ((ip, headers) in responses) {
            val location = headers["location"]
            val info = if (location != null && hints.size < MAX_DESCRIPTIONS) {
                fetchDescription(location)
            } else {
                null
            }
            val previous = hints[ip] ?: SsdpHints()
            hints[ip] = SsdpHints(
                server = headers["server"] ?: previous.server,
                deviceType = headers["st"] ?: previous.deviceType,
                friendlyName = info?.first ?: previous.friendlyName,
                manufacturer = info?.second ?: previous.manufacturer,
            )
        }
        hints
    }

    private fun collectResponses(): Map<String, Map<String, String>> {
        val found = mutableMapOf<String, MutableMap<String, String>>()
        try {
            DatagramSocket().use { socket ->
                socket.soTimeout = SOCKET_TIMEOUT_MS
                val message = SEARCH_MESSAGE.toByteArray(Charsets.US_ASCII)
                socket.send(
                    DatagramPacket(
                        message,
                        message.size,
                        InetAddress.getByName(MULTICAST_ADDRESS),
                        SSDP_PORT,
                    ),
                )

                val deadline = System.currentTimeMillis() + TIMEOUT_MS
                val buffer = ByteArray(BUFFER_SIZE)
                while (System.currentTimeMillis() < deadline) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                    } catch (timeout: SocketTimeoutException) {
                        continue
                    }
                    val ip = packet.address?.hostAddress ?: continue
                    val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val headers = parseHeaders(text)
                    found.getOrPut(ip) { mutableMapOf() }.putAll(headers)
                }
            }
        } catch (error: Exception) {
            // Multicast bloqueado: se sigue con el resto de pistas.
        }
        return found
    }

    private fun parseHeaders(text: String): Map<String, String> = text.lineSequence()
        .dropWhile { line -> !line.startsWith("HTTP/", ignoreCase = true) }
        .drop(1)
        .mapNotNull { line ->
            val index = line.indexOf(':')
            if (index <= 0) return@mapNotNull null
            line.substring(0, index).trim().lowercase(Locale.US) to line.substring(index + 1).trim()
        }
        .toMap()

    /** Nombre visible y fabricante del XML de descripción. */
    private fun fetchDescription(location: String): Pair<String, String?>? {
        if (!location.startsWith("http://", ignoreCase = true)) return null
        var connection: HttpURLConnection? = null
        return try {
            connection = URL(location).openConnection() as HttpURLConnection
            connection.connectTimeout = FETCH_TIMEOUT_MS
            connection.readTimeout = FETCH_TIMEOUT_MS
            connection.requestMethod = "GET"
            connection.setRequestProperty("Connection", "close")
            if (connection.responseCode !in 200..299) return null

            val output = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(BUFFER_SIZE)
                var total = 0
                while (total < MAX_XML_BYTES) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    total += read
                }
            }
            val xml = output.toString(Charsets.UTF_8.name())
            val name = firstTag(xml, "friendlyName") ?: return null
            name to firstTag(xml, "manufacturer")
        } catch (error: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun firstTag(xml: String, tag: String): String? {
        val match = Regex("<$tag[^>]*>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)
            ?: return null
        return match.groupValues[1].trim().takeIf { value -> value.isNotEmpty() }
    }

    private companion object {
        const val MULTICAST_ADDRESS = "239.255.255.250"
        const val SSDP_PORT = 1900
        const val TIMEOUT_MS = 2200L
        const val SOCKET_TIMEOUT_MS = 300
        const val FETCH_TIMEOUT_MS = 1500
        const val MAX_DESCRIPTIONS = 12
        const val MAX_XML_BYTES = 64 * 1024
        const val BUFFER_SIZE = 8192

        const val SEARCH_MESSAGE = "M-SEARCH * HTTP/1.1\r\n" +
            "HOST: 239.255.255.250:1900\r\n" +
            "MAN: \"ssdp:discover\"\r\n" +
            "MX: 1\r\n" +
            "ST: ssdp:all\r\n" +
            "\r\n"
    }
}
