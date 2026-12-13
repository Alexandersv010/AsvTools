package com.alexandersv010.asvtools.feature.networktools.routerdiagnosis

import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lo que el router contó por UPnP sobre sus puertos. */
data class IgdResult(
    val available: Boolean,
    val externalIp: String?,
    val mappings: List<UpnpPortMapping>,
    val message: String,
)

/**
 * Pregunta al router por su servicio UPnP IGD.
 *
 * Primero busca el XML de descripción con un `M-SEARCH`, después encuentra el
 * servicio WANIPConnection/WANPPPConnection y pide la IP externa y las
 * redirecciones con SOAP. Si el router no lo ofrece o no responde, se dice tal
 * cual: muchos routers traen UPnP apagado y eso no es un fallo del móvil.
 */
@Singleton
class UpnpIgdClient @Inject constructor() {

    suspend fun query(gatewayIp: String): IgdResult = withContext(Dispatchers.IO) {
        val location = discoverLocation(gatewayIp)
            ?: return@withContext unavailable()

        val description = fetch(location) ?: return@withContext unavailable()

        val controlUrl = RouterDiagnosisMath.parseControlUrl(description) ?: return@withContext unavailable()
        val serviceType = RouterDiagnosisMath.parseServiceType(description)
            ?: return@withContext unavailable()
        val endpoint = RouterDiagnosisMath.resolveUrl(location, controlUrl)
            ?: return@withContext unavailable()

        val externalIp = soap(
            endpoint = endpoint,
            serviceType = serviceType,
            action = "GetExternalIPAddress",
            body = "<u:GetExternalIPAddress xmlns:u=\"$serviceType\"/>",
        )?.let { response -> RouterDiagnosisMath.parseExternalIp(response) }

        val mappings = mutableListOf<UpnpPortMapping>()
        for (index in 0 until MAX_MAPPINGS) {
            val response = soap(
                endpoint = endpoint,
                serviceType = serviceType,
                action = "GetGenericPortMappingEntry",
                body = "<u:GetGenericPortMappingEntry xmlns:u=\"$serviceType\">" +
                    "<NewPortMappingIndex>$index</NewPortMappingIndex>" +
                    "</u:GetGenericPortMappingEntry>",
            ) ?: break

            val mapping = RouterDiagnosisMath.parsePortMapping(response) ?: break
            mappings += mapping
        }

        IgdResult(
            available = true,
            externalIp = externalIp,
            mappings = mappings,
            message = if (mappings.isEmpty()) {
                "El router ofrece UPnP y no tiene redirecciones activas."
            } else {
                "El router ofrece UPnP y tiene ${mappings.size} redirección(es)."
            },
        )
    }

    /** Busca el XML de descripción del IGD; null si el router no contesta. */
    private fun discoverLocation(gatewayIp: String): String? {
        val targets = listOf(
            InetAddress.getByName(gatewayIp),
            InetAddress.getByName(MULTICAST_ADDRESS),
        )

        targets.forEach { address ->
            val location = try {
                DatagramSocket().use { socket ->
                    socket.soTimeout = SOCKET_TIMEOUT_MS
                    val message = searchMessage().toByteArray(Charsets.US_ASCII)
                    socket.send(
                        DatagramPacket(message, message.size, address, SSDP_PORT),
                    )

                    val deadline = System.currentTimeMillis() + TIMEOUT_MS
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (System.currentTimeMillis() < deadline) {
                        val packet = DatagramPacket(buffer, buffer.size)
                        try {
                            socket.receive(packet)
                        } catch (_: SocketTimeoutException) {
                            continue
                        }
                        val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        locationOf(text)?.let { location -> return location }
                    }
                }
                null
            } catch (_: Exception) {
                null
            }
            if (location != null) return location
        }
        return null
    }

    private fun locationOf(response: String): String? = response.lineSequence()
        .firstOrNull { line -> line.startsWith("LOCATION:", ignoreCase = true) }
        ?.substringAfter(':')
        ?.trim()
        ?.takeIf { value -> value.startsWith("http://", ignoreCase = true) }

    private fun searchMessage(): String = "M-SEARCH * HTTP/1.1\r\n" +
        "HOST: $MULTICAST_ADDRESS:$SSDP_PORT\r\n" +
        "MAN: \"ssdp:discover\"\r\n" +
        "MX: 1\r\n" +
        "ST: urn:schemas-upnp-org:device:InternetGatewayDevice:1\r\n" +
        "\r\n"

    private fun fetch(url: String): String? = getOrPost(url = url, body = null)

    /** Llamada SOAP; null si el router devuelve error (por ejemplo, no hay más). */
    private fun soap(
        endpoint: String,
        serviceType: String,
        action: String,
        body: String,
    ): String? {
        val envelope = "<?xml version=\"1.0\"?>" +
            "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
            "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
            "<s:Body>$body</s:Body></s:Envelope>"
        return getOrPost(
            url = endpoint,
            body = envelope,
            soapAction = "\"$serviceType#$action\"",
        )
    }

    private fun getOrPost(
        url: String,
        body: String?,
        soapAction: String? = null,
    ): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS.toInt()
                readTimeout = TIMEOUT_MS.toInt()
                requestMethod = if (body == null) "GET" else "POST"
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"")
                    soapAction?.let { action -> setRequestProperty("SOAPAction", action) }
                }
                setRequestProperty("Connection", "close")
                setRequestProperty("User-Agent", "AsvTools")
            }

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
            output.toString(Charsets.UTF_8.name())
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun unavailable(): IgdResult = IgdResult(
        available = false,
        externalIp = null,
        mappings = emptyList(),
        message = "El router no ofreció el servicio UPnP (IGD). Puede estar apagado en el " +
            "router o no existir. Las redirecciones se pueden ver en su página de configuración.",
    )

    private companion object {
        const val MULTICAST_ADDRESS = "239.255.255.250"
        const val SSDP_PORT = 1900
        const val TIMEOUT_MS = 1_500L
        const val SOCKET_TIMEOUT_MS = 350
        const val MAX_MAPPINGS = 20
        const val MAX_XML_BYTES = 64 * 1024
        const val BUFFER_SIZE = 8192
    }
}
