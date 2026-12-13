package com.alexandersv010.asvtools.feature.networkscan

import com.alexandersv010.asvtools.feature.networkscan.identify.DnsPacket
import com.alexandersv010.asvtools.feature.networkscan.identify.MdnsService
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pistas que da mDNS/Bonjour para una IP. */
data class MdnsHints(
    val services: Set<String> = emptySet(),
    val name: String? = null,
)

/**
 * Escucha mDNS/Bonjour de la red local.
 *
 * Se preguntan los servicios que delatan a un aparato (Chromecast, AirPlay,
 * impresora, NAS...) y se leen las respuestas durante [TIMEOUT_MS]. Es «best
 * effort»: muchos equipos no responden, y eso no es un error.
 */
@Singleton
class MdnsProbe @Inject constructor() {

    suspend fun discover(): Map<String, MdnsHints> = withContext(Dispatchers.IO) {
        val servicesByInstance = mutableMapOf<String, String>()
        val instanceByHost = mutableMapOf<String, String>()
        val nameByInstance = mutableMapOf<String, String>()
        val ipByHost = mutableMapOf<String, String>()

        try {
            MulticastSocket(null).use { socket ->
                socket.reuseAddress = true
                socket.bind(InetSocketAddress(MDNS_PORT))
                socket.timeToLive = 255
                socket.soTimeout = SOCKET_TIMEOUT_MS

                val group = InetAddress.getByName(MULTICAST_ADDRESS)
                runCatching { socket.joinGroup(group) }

                for (service in SERVICES) {
                    sendQuery(socket, service)
                }

                val deadline = System.currentTimeMillis() + TIMEOUT_MS
                val buffer = ByteArray(BUFFER_SIZE)
                while (System.currentTimeMillis() < deadline) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                    } catch (timeout: Exception) {
                        continue
                    }
                    val records = DnsPacket.parse(packet.data.copyOf(packet.length))
                    val packetsByHost = records
                        .filter { record -> record.type == DnsPacket.TYPE_A }
                        .mapNotNull { record -> record.value?.let { ip -> record.name.lowercase() to ip } }

                    val srvHosts = records
                        .filter { record -> record.type == DnsPacket.TYPE_SRV }
                        .mapNotNull { record ->
                            record.value?.let { target ->
                                record.name.lowercase() to target.lowercase()
                            }
                        }

                    val ptr = records.filter { record -> record.type == DnsPacket.TYPE_PTR }
                    for (record in ptr) {
                        val instance = record.value?.lowercase() ?: continue
                        val service = serviceOf(record.name) ?: continue
                        servicesByInstance[instance] = service
                    }
                    for ((instance, host) in srvHosts) {
                        instanceByHost[host] = instance
                    }
                    for ((host, ip) in packetsByHost) {
                        ipByHost[host] = ip
                    }
                    for (record in records.filter { it.type == DnsPacket.TYPE_TXT }) {
                        val instance = record.name.lowercase()
                        val friendly = parseFriendlyName(record.value)
                        if (friendly != null) nameByInstance[instance] = friendly
                    }
                }

                runCatching { socket.leaveGroup(group) }
            }
        } catch (error: Exception) {
            // Sin multicast (red aislada, VPN o política del móvil).
            return@withContext emptyMap()
        }

        buildMap {
            for ((host, ip) in ipByHost) {
                val instance = instanceByHost[host] ?: host
                val service = servicesByInstance[instance]
                val name = nameByInstance[instance]
                    ?: instance.substringBefore("._").takeIf { it.isNotBlank() }
                val previous = get(ip) ?: MdnsHints()
                put(
                    ip,
                    MdnsHints(
                        services = previous.services + listOfNotNull(service),
                        name = previous.name ?: name,
                    ),
                )
            }
            // Instancias con SRV pero sin registro A en el mismo paquete.
            for ((instance, service) in servicesByInstance) {
                val host = instanceByHost.entries.firstOrNull { (_, value) -> value == instance }?.key
                val ip = host?.let { ipByHost[it] } ?: continue
                val previous = get(ip) ?: MdnsHints()
                put(
                    ip,
                    MdnsHints(
                        services = previous.services + service,
                        name = previous.name ?: nameByInstance[instance],
                    ),
                )
            }
        }
    }

    /** El servicio es el sufijo del nombre del PTR: `_googlecast._tcp.local`. */
    private fun serviceOf(owner: String): String? {
        val lower = owner.lowercase(Locale.US)
        val index = lower.indexOf("._")
        if (index < 0) return null
        val service = lower.substring(index + 1)
        return service.takeIf { text -> SERVICES.any { text.startsWith(it) } }
    }

    /** En TXT suele venir `fn=Nombre visible`. */
    private fun parseFriendlyName(txt: String?): String? {
        if (txt == null) return null
        return txt.split(' ')
            .firstOrNull { part -> part.startsWith("fn=", ignoreCase = true) }
            ?.substringAfter('=')
            ?.trim()
            ?.takeIf { value -> value.isNotEmpty() }
    }

    private fun sendQuery(socket: MulticastSocket, service: String) {
        try {
            val query = buildQuery(service)
            val packet = DatagramPacket(
                query,
                query.size,
                InetAddress.getByName(MULTICAST_ADDRESS),
                MDNS_PORT,
            )
            socket.send(packet)
        } catch (error: Exception) {
            // Una consulta que falla no para las demás.
        }
    }

    /** Consulta PTR estándar para un servicio mDNS. */
    private fun buildQuery(service: String): ByteArray {
        val output = ByteArrayOutputStream()
        output.write(
            byteArrayOf(
                0, 0, // ID 0
                0, 0, // flags: consulta estándar
                0, 1, // 1 pregunta
                0, 0, 0, 0, 0, 0, // sin respuestas
            ),
        )

        val labels = service.split('.').filter { label -> label.isNotBlank() } + "local"
        for (label in labels) {
            val bytes = label.toByteArray(Charsets.UTF_8)
            output.write(bytes.size)
            output.write(bytes)
        }
        output.write(0)
        output.write(byteArrayOf(0, 12)) // PTR
        output.write(byteArrayOf(0, 1)) // clase IN
        return output.toByteArray()
    }

    private companion object {
        const val MULTICAST_ADDRESS = "224.0.0.251"
        const val MDNS_PORT = 5353
        const val TIMEOUT_MS = 2500L
        const val SOCKET_TIMEOUT_MS = 300
        const val BUFFER_SIZE = 4096

        val SERVICES = listOf(
            "_services._dns-sd._udp.local",
            MdnsService.GOOGLECAST + ".local",
            MdnsService.AIRPLAY + ".local",
            MdnsService.RAOP + ".local",
            MdnsService.IPP + ".local",
            MdnsService.PRINTER + ".local",
            MdnsService.SMB + ".local",
            MdnsService.WORKSTATION + ".local",
        )
    }
}
