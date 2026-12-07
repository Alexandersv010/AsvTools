package com.alexandersv010.asvtools.feature.networktools.discovery

import android.os.SystemClock
import android.util.Xml
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale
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
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

/**
 * Descubrimiento SSDP/UPnP.
 *
 * Envía un M-SEARCH a 239.255.255.250:1900, escucha respuestas 4 s y, si hay
 * LOCATION, descarga el XML con timeout corto para leer friendlyName,
 * manufacturer y modelName. Si el XML falta o viene mal, se conservan los
 * datos de la cabecera SSDP.
 */
@Singleton
class SsdpDiscovery @Inject constructor() {

    suspend fun discover(): List<DiscoveredDevice> = withContext(Dispatchers.IO) {
        val responses = mutableMapOf<String, SsdpResponse>()

        DatagramSocket().use { socket ->
            socket.soTimeout = RECEIVE_SLICE_MS
            socket.send(
                DatagramPacket(
                    M_SEARCH.toByteArray(StandardCharsets.UTF_8),
                    M_SEARCH.toByteArray(StandardCharsets.UTF_8).size,
                    InetAddress.getByName(SSDP_GROUP),
                    SSDP_PORT,
                ),
            )

            val deadline = SystemClock.elapsedRealtime() + SEARCH_WINDOW_MS
            val buffer = ByteArray(MAX_RESPONSE_BYTES)

            while (SystemClock.elapsedRealtime() < deadline) {
                currentCoroutineContext().ensureActive()

                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                } catch (_: SocketTimeoutException) {
                    continue
                }

                if (packet.length <= 0) continue
                val headers = parseHeaders(
                    buffer = packet.data,
                    offset = packet.offset,
                    length = packet.length,
                ) ?: continue

                val st = headers["st"]?.trim()?.takeIf { it.isNotBlank() }
                val usn = headers["usn"]?.trim()?.takeIf { it.isNotBlank() }
                val location = headers["location"]?.trim()?.takeIf { it.isNotBlank() }
                val server = headers["server"]?.trim()?.takeIf { it.isNotBlank() }

                val fromIp = packet.address?.hostAddress
                val key = listOf(usn, location, st, fromIp)
                    .joinToString(separator = "|")
                responses.putIfAbsent(
                    key,
                    SsdpResponse(
                        st = st,
                        usn = usn,
                        location = location,
                        server = server,
                        fromIp = fromIp,
                    ),
                )
            }
        }

        val locations = responses.values
            .mapNotNull { response -> response.location }
            .distinct()
        val descriptions = fetchDescriptions(locations)
        buildDevices(responses.values.toList(), descriptions)
    }

    private suspend fun fetchDescriptions(
        locations: List<String>,
    ): Map<String, SsdpDescription> = coroutineScope {
        val semaphore = Semaphore(MAX_PARALLEL_DESCRIPTIONS)
        locations
            .take(MAX_DESCRIPTIONS)
            .map { location ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        location to fetchDescription(location)
                    }
                }
            }
            .awaitAll()
            .mapNotNull { (location, description) ->
                if (description == null) {
                    null
                } else {
                    location.trimEnd('/').lowercase(Locale.ROOT) to description
                }
            }
            .toMap()
    }

    private fun fetchDescription(location: String): SsdpDescription? {
        val url = runCatching { URL(location) }.getOrNull() ?: return null
        if (url.protocol != "http" && url.protocol != "https") return null

        val connection = runCatching {
            url.openConnection() as? HttpURLConnection
        }.getOrNull() ?: return null

        return try {
            connection.connectTimeout = DESCRIBE_CONNECT_TIMEOUT_MS
            connection.readTimeout = DESCRIBE_READ_TIMEOUT_MS
            connection.instanceFollowRedirects = true
            connection.requestMethod = "GET"
            connection.setRequestProperty("Connection", "close")
            connection.setRequestProperty("User-Agent", "AsvTools/1.3.0")

            if (connection.responseCode !in 200..299) return null
            val xml = connection.inputStream.use { input ->
                readLimited(input, MAX_DESCRIPTION_BYTES)
            }
            parseDescription(xml)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { connection.disconnect() }
        }
    }

    private fun readLimited(input: InputStream, maxBytes: Int): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(4_096)
        var total = 0

        while (total < maxBytes) {
            val remaining = maxBytes - total
            val read = input.read(buffer, 0, minOf(buffer.size, remaining))
            if (read <= 0) break
            output.write(buffer, 0, read)
            total += read
        }

        return String(output.toByteArray(), StandardCharsets.UTF_8)
    }

    private fun parseDescription(xml: String): SsdpDescription {
        var friendlyName: String? = null
        var manufacturer: String? = null
        var modelName: String? = null

        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(xml.reader())

            while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG) {
                    when (parser.name.substringAfter(':').lowercase(Locale.ROOT)) {
                        "friendlyname" -> friendlyName = parser.nextText()
                            .trim()
                            .take(MAX_TEXT_CHARS)
                            .takeIf { it.isNotBlank() }

                        "manufacturer" -> manufacturer = parser.nextText()
                            .trim()
                            .take(MAX_TEXT_CHARS)
                            .takeIf { it.isNotBlank() }

                        "modelname" -> modelName = parser.nextText()
                            .trim()
                            .take(MAX_TEXT_CHARS)
                            .takeIf { it.isNotBlank() }
                    }
                }
                parser.next()
            }
        } catch (_: Exception) {
            // XML tolerante: lo que se haya leído antes del error se conserva.
        }

        return SsdpDescription(
            friendlyName = friendlyName,
            manufacturer = manufacturer,
            modelName = modelName,
        )
    }

    private fun buildDevices(
        responses: List<SsdpResponse>,
        descriptions: Map<String, SsdpDescription>,
    ): List<DiscoveredDevice> {
        val grouped = responses.groupBy { response ->
            response.location
                ?.trimEnd('/')
                ?.lowercase(Locale.ROOT)
                ?: response.usn
                ?: response.st
                ?: response.fromIp
                ?: "ssdp"
        }

        return grouped.mapNotNull { (_, group) ->
            val first = group.first()
            val description = first.location
                ?.trimEnd('/')
                ?.lowercase(Locale.ROOT)
                ?.let { key -> descriptions[key] }
            val url = first.location?.let { location ->
                runCatching { URL(location) }.getOrNull()
            }
            val host = url?.host ?: first.fromIp
            val ipv4 = (host?.takeIf { it.isIpv4() } ?: first.fromIp?.takeIf { it.isIpv4() })
            val port = when {
                url == null -> null
                url.port > 0 -> url.port
                url.protocol == "http" -> 80
                url.protocol == "https" -> 443
                else -> null
            }

            val services = group
                .map { response ->
                    DiscoveredService(
                        type = response.st.orEmpty(),
                        instanceName = description?.friendlyName,
                        host = host,
                        port = port,
                        ipv4 = ipv4,
                        txt = emptyMap(),
                        source = DiscoverySource.SSDP,
                    )
                }
                .distinctBy { service ->
                    "${service.type}|${service.port}|${service.instanceName}|${service.host}"
                }

            if (services.isEmpty()) return@mapNotNull null

            DiscoveredDevice(
                key = (ipv4 ?: host ?: first.usn ?: first.st ?: "ssdp")
                    .lowercase(Locale.ROOT),
                name = description?.friendlyName,
                ipv4 = ipv4,
                host = host,
                services = services,
                friendlyName = description?.friendlyName,
                manufacturer = description?.manufacturer,
                modelName = description?.modelName,
                ssdpServer = first.server,
                usn = first.usn,
                location = first.location,
            )
        }
    }

    private fun parseHeaders(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Map<String, String>? {
        if (length <= 0) return null
        val text = String(buffer, offset, length, StandardCharsets.UTF_8)
        val lines = text.split("\r\n", "\n")
        val statusLine = lines.firstOrNull().orEmpty()
        if (!statusLine.startsWith("HTTP/1.1 200") &&
            !statusLine.startsWith("HTTP/1.0 200")
        ) {
            return null
        }

        val headers = linkedMapOf<String, String>()
        lines.drop(1).forEach { line ->
            if (line.isBlank()) return headers
            val separator = line.indexOf(':')
            if (separator <= 0) return@forEach
            val key = line.substring(0, separator).trim().lowercase(Locale.ROOT)
            val value = line.substring(separator + 1).trim()
            if (key.isNotEmpty()) headers[key] = value
        }
        return headers
    }

    private fun String.isIpv4(): Boolean = IPV4_PATTERN.matches(this)

    private data class SsdpResponse(
        val st: String?,
        val usn: String?,
        val location: String?,
        val server: String?,
        val fromIp: String?,
    )

    private data class SsdpDescription(
        val friendlyName: String?,
        val manufacturer: String?,
        val modelName: String?,
    )

    private companion object {
        const val SSDP_GROUP = "239.255.255.250"
        const val SSDP_PORT = 1900
        const val SEARCH_WINDOW_MS = 4_000L
        const val RECEIVE_SLICE_MS = 250
        const val MAX_RESPONSE_BYTES = 9_000
        const val DESCRIBE_CONNECT_TIMEOUT_MS = 700
        const val DESCRIBE_READ_TIMEOUT_MS = 800
        const val MAX_DESCRIPTION_BYTES = 256 * 1024
        const val MAX_DESCRIPTIONS = 20
        const val MAX_PARALLEL_DESCRIPTIONS = 4
        const val MAX_TEXT_CHARS = 200

        val IPV4_PATTERN = Regex(
            "^((25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})\\.){3}" +
                "(25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})$",
        )

        val M_SEARCH = buildString {
            append("M-SEARCH * HTTP/1.1\r\n")
            append("HOST: 239.255.255.250:1900\r\n")
            append("MAN: \"ssdp:discover\"\r\n")
            append("MX: 2\r\n")
            append("ST: ssdp:all\r\n")
            append("\r\n")
        }
    }
}
