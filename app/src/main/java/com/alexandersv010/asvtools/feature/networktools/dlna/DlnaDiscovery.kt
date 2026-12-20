package com.alexandersv010.asvtools.feature.networktools.dlna

import android.content.Context
import android.net.wifi.WifiManager
import com.alexandersv010.asvtools.core.net.LocalHttpClient
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URI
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

/**
 * Descubrimiento DLNA/UPnP y control básico de AVTransport.
 *
 * Envía M-SEARCH por SSDP, descarga la descripción de cada dispositivo por
 * HTTP local (solo IPv4 privadas) y guarda el controlURL de AVTransport. Para
 * reproducir envía SetAVTransportURI y Play por SOAP; para parar, Stop.
 */
@Singleton
class DlnaDiscovery @Inject constructor(
    @ApplicationContext context: Context,
) {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(WifiManager::class.java)

    suspend fun discover(onProgress: (Float) -> Unit): DlnaDiscoveryResult =
        withContext(Dispatchers.IO) {
            val multicastLock = createMulticastLock()
            try {
                runCatching { multicastLock?.acquire() }
                onProgress(0.1f)

                val responses = searchSsdp()
                onProgress(0.45f)

                val descriptions = fetchDescriptions(responses.mapNotNull { it.location }.distinct())
                onProgress(0.9f)

                val devices = buildDevices(responses, descriptions)
                onProgress(1f)
                DlnaDiscoveryResult(devices = devices)
            } finally {
                runCatching {
                    if (multicastLock?.isHeld == true) multicastLock.release()
                }
            }
        }

    private fun createMulticastLock(): WifiManager.MulticastLock? = runCatching {
        wifiManager?.createMulticastLock("AsvToolsDlna")?.apply {
            setReferenceCounted(false)
        }
    }.getOrNull()

    private suspend fun searchSsdp(): List<DlnaSsdpResponse> {
        val responses = linkedMapOf<String, DlnaSsdpResponse>()
        DatagramSocket().use { socket ->
            socket.soTimeout = RECEIVE_SLICE_MS
            val group = InetAddress.getByName(SSDP_GROUP)
            listOf(
                "urn:schemas-upnp-org:device:MediaRenderer:1",
                "urn:schemas-upnp-org:device:MediaServer:1",
                "ssdp:all",
            ).forEach { searchTarget ->
                val message = mSearchMessage(searchTarget).toByteArray(StandardCharsets.UTF_8)
                runCatching {
                    socket.send(DatagramPacket(message, message.size, group, SSDP_PORT))
                }
            }

            val deadline = System.currentTimeMillis() + SEARCH_WINDOW_MS
            val buffer = ByteArray(MAX_RESPONSE_BYTES)
            while (System.currentTimeMillis() < deadline) {
                currentCoroutineContext().ensureActive()
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                } catch (_: SocketTimeoutException) {
                    continue
                }
                if (packet.length <= 0) continue
                val text = String(packet.data, packet.offset, packet.length, StandardCharsets.UTF_8)
                val parsed = DlnaParser.parseSsdpResponse(
                    text = text,
                    fromIp = packet.address?.hostAddress,
                ) ?: continue
                val key = parsed.usn ?: parsed.location ?: continue
                responses.putIfAbsent(key, parsed)
            }
        }
        return responses.values.toList()
    }

    private suspend fun fetchDescriptions(
        locations: List<String>,
    ): Map<String, DlnaDescription> = coroutineScope {
        val limit = Semaphore(6)
        locations.take(MAX_DESCRIPTIONS)
            .map { location ->
                async(Dispatchers.IO) {
                    val xml = limit.withPermit {
                        LocalHttpClient.request(
                            url = location,
                            connectTimeoutMs = 800,
                            readTimeoutMs = 1_100,
                            maxBodyBytes = 256 * 1024,
                        )?.takeIf { response -> response.status in 200..299 }?.body
                    } ?: return@async null
                    val description = DlnaParser.parseDeviceDescription(xml, location)
                    if (description == null) null else location to description
                }
            }
            .awaitAll()
            .filterNotNull()
            .toMap()
    }

    private fun buildDevices(
        responses: List<DlnaSsdpResponse>,
        descriptions: Map<String, DlnaDescription>,
    ): List<DlnaDevice> {
        val uniqueByLocation = responses
            .groupBy { response -> response.location.orEmpty().trimEnd('/').lowercase(Locale.ROOT) }
            .mapValues { (_, group) -> group.first() }

        return uniqueByLocation.mapNotNull { (locationKey, response) ->
            val location = response.location ?: return@mapNotNull null
            val description = descriptions[location]
            val uri = runCatching { URI(location) }.getOrNull()
            val ip = uri?.host?.takeIf { host -> isIpv4(host) } ?: response.fromIp
            if (ip == null) return@mapNotNull null
            val port = when {
                uri == null -> 80
                uri.port > 0 -> uri.port
                else -> 80
            }

            val deviceType = description?.deviceType
            val services = description?.services.orEmpty()
            val isMedia = description != null && (
                deviceType?.contains("MediaRenderer", ignoreCase = true) == true ||
                    deviceType?.contains("MediaServer", ignoreCase = true) == true ||
                    services.any { service ->
                        service.serviceType.contains("AVTransport", ignoreCase = true) ||
                            service.serviceType.contains("ContentDirectory", ignoreCase = true)
                    } ||
                    DlnaParser.classify(deviceType, description.friendlyName, description.modelName) !=
                    DlnaCategory.OTHER
                )
            val stIsMedia = response.st.orEmpty().let { st ->
                st.contains("MediaRenderer", ignoreCase = true) ||
                    st.contains("MediaServer", ignoreCase = true)
            }
            if (!isMedia && !stIsMedia) return@mapNotNull null

            DlnaDevice(
                key = description?.udn ?: response.usn ?: locationKey,
                ip = ip,
                friendlyName = description?.friendlyName,
                manufacturer = description?.manufacturer,
                modelName = description?.modelName,
                deviceType = deviceType ?: response.st,
                locationUrl = location,
                port = port,
                udn = description?.udn ?: response.usn,
                services = services,
                server = response.server,
            )
        }.sortedWith(
            compareBy<DlnaDevice> { device ->
                device.displayName.lowercase(Locale.ROOT)
            }.thenBy { device -> device.ip.orEmpty() },
        )
    }

    /** Envía la URL y ordena reproducir. */
    suspend fun sendMedia(device: DlnaDevice, mediaUrl: String): DlnaActionResult =
        withContext(Dispatchers.IO) {
            val controlUrl = device.avTransportUrl
                ?: return@withContext DlnaActionResult(ok = false, error = null)
            val serviceType = device.services.firstOrNull { service ->
                service.serviceType.contains("AVTransport", ignoreCase = true)
            }?.serviceType ?: DlnaParser.AV_TRANSPORT_SERVICE

            val setResult = soapCall(
                controlUrl = controlUrl,
                serviceType = serviceType,
                action = "SetAVTransportURI",
                body = DlnaParser.setAvTransportUriEnvelope(mediaUrl, serviceType),
            )
            if (!setResult.ok) return@withContext setResult

            soapCall(
                controlUrl = controlUrl,
                serviceType = serviceType,
                action = "Play",
                body = DlnaParser.playEnvelope(serviceType),
            )
        }

    suspend fun stopMedia(device: DlnaDevice): DlnaActionResult =
        withContext(Dispatchers.IO) {
            val controlUrl = device.avTransportUrl
                ?: return@withContext DlnaActionResult(ok = false, error = null)
            val serviceType = device.services.firstOrNull { service ->
                service.serviceType.contains("AVTransport", ignoreCase = true)
            }?.serviceType ?: DlnaParser.AV_TRANSPORT_SERVICE
            soapCall(
                controlUrl = controlUrl,
                serviceType = serviceType,
                action = "Stop",
                body = DlnaParser.stopEnvelope(serviceType),
            )
        }

    private fun soapCall(
        controlUrl: String,
        serviceType: String,
        action: String,
        body: String,
    ): DlnaActionResult {
        val response = LocalHttpClient.request(
            url = controlUrl,
            method = "POST",
            headers = mapOf(
                "Content-Type" to "text/xml; charset=\"utf-8\"",
                "SOAPAction" to "\"$serviceType#$action\"",
            ),
            body = body,
            connectTimeoutMs = 1_000,
            readTimeoutMs = 2_000,
            maxBodyBytes = 64 * 1024,
        ) ?: return DlnaActionResult(ok = false, error = null)
        if (response.status !in 200..299) {
            return DlnaActionResult(
                ok = false,
                error = DlnaParser.parseSoapError(response.body) ?: "HTTP ${response.status}",
            )
        }
        return DlnaActionResult(ok = true)
    }

    private fun mSearchMessage(searchTarget: String): String = buildString {
        append("M-SEARCH * HTTP/1.1\r\n")
        append("HOST: $SSDP_GROUP:$SSDP_PORT\r\n")
        append("MAN: \"ssdp:discover\"\r\n")
        append("MX: 2\r\n")
        append("ST: $searchTarget\r\n")
        append("\r\n")
    }

    private fun isIpv4(value: String): Boolean =
        IPV4_PATTERN.matches(value.trim())

    private companion object {
        const val SSDP_GROUP = "239.255.255.250"
        const val SSDP_PORT = 1900
        const val SEARCH_WINDOW_MS = 4_000L
        const val RECEIVE_SLICE_MS = 250
        const val MAX_RESPONSE_BYTES = 9_000
        const val MAX_DESCRIPTIONS = 24

        val IPV4_PATTERN = Regex(
            "^((25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})\\.){3}(25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})$",
        )
    }
}
