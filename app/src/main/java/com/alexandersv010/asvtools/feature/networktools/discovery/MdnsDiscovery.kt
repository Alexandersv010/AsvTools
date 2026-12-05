package com.alexandersv010.asvtools.feature.networktools.discovery

import android.os.SystemClock
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.SocketAddress
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Descubrimiento mDNS.
 *
 * Pregunta por los tipos de servicio con `_services._dns-sd._udp.local` y por
 * los tipos comunes, escucha los anuncios y junta PTR → SRV → TXT → A. El
 * `MulticastLock` lo gestiona [DiscoveryEngine] alrededor de toda la búsqueda.
 */
@Singleton
class MdnsDiscovery @Inject constructor() {

    suspend fun discover(): List<DiscoveredService> = withContext(Dispatchers.IO) {
        val startedAt = SystemClock.elapsedRealtime()
        val socket = openSocket()

        try {
            val records = mutableListOf<DnsRecord>()
            sendQuery(
                socket = socket,
                names = listOf(BASE_SERVICE_TYPE) + COMMON_SERVICE_TYPES,
            )

            receiveUntil(
                socket = socket,
                deadline = startedAt + SERVICE_TYPES_WINDOW_MS,
                records = records,
            )

            val discoveredTypes = serviceTypes(records)
                .filterNot { type -> type in COMMON_SERVICE_TYPES }
            if (discoveredTypes.isNotEmpty()) {
                sendQuery(socket = socket, names = discoveredTypes)
            }

            receiveUntil(
                socket = socket,
                deadline = startedAt + TOTAL_WINDOW_MS,
                records = records,
            )

            recordsToServices(records)
        } finally {
            socket.close()
        }
    }

    private fun openSocket(): MulticastSocket {
        val socket = MulticastSocket(null as SocketAddress?)
        socket.reuseAddress = true
        socket.bind(InetSocketAddress(MDNS_PORT))
        socket.timeToLive = 2

        val group = InetSocketAddress(
            InetAddress.getByName(MDNS_GROUP),
            MDNS_PORT,
        )
        val networkInterface = selectMulticastInterface()
        if (networkInterface != null) {
            socket.networkInterface = networkInterface
            socket.joinGroup(group, networkInterface)
        } else {
            socket.joinGroup(group, null)
        }
        return socket
    }

    private fun selectMulticastInterface(): NetworkInterface? =
        NetworkInterface.getNetworkInterfaces()
            ?.toList()
            .orEmpty()
            .filter { networkInterface ->
                runCatching {
                    networkInterface.isUp &&
                        networkInterface.supportsMulticast() &&
                        !networkInterface.isLoopback
                }.getOrDefault(false)
            }
            .sortedByDescending { networkInterface ->
                networkInterface.name.startsWith("wlan")
            }
            .firstOrNull()

    private suspend fun receiveUntil(
        socket: MulticastSocket,
        deadline: Long,
        records: MutableList<DnsRecord>,
    ) {
        val buffer = ByteArray(MAX_PACKET_BYTES)
        socket.soTimeout = RECEIVE_SLICE_MS

        while (SystemClock.elapsedRealtime() < deadline) {
            currentCoroutineContext().ensureActive()

            val packet = DatagramPacket(buffer, buffer.size)
            try {
                socket.receive(packet)
            } catch (_: SocketTimeoutException) {
                continue
            }

            if (packet.length <= 0) continue
            val data = packet.data.copyOfRange(
                packet.offset,
                packet.offset + packet.length,
            )
            records.addAll(DnsPacketParser.parse(data))
        }
    }

    private fun sendQuery(socket: MulticastSocket, names: List<String>) {
        val query = buildPtrQuery(names)
        val group = InetSocketAddress(
            InetAddress.getByName(MDNS_GROUP),
            MDNS_PORT,
        )
        val packet = DatagramPacket(query, query.size, group)
        socket.send(packet)
    }

    private fun buildPtrQuery(names: List<String>): ByteArray {
        val uniqueNames = names
            .map { name -> name.trimEnd('.').lowercase(Locale.ROOT) }
            .filter { name -> name.isNotBlank() }
            .distinct()

        val output = ByteArrayOutputStream()
        writeU16(output, 0)
        writeU16(output, 0)
        writeU16(output, uniqueNames.size)
        writeU16(output, 0)
        writeU16(output, 0)
        writeU16(output, 0)

        uniqueNames.forEach { name ->
            writeName(output, name)
            writeU16(output, DnsPacketParser.TYPE_PTR)
            writeU16(output, DNS_CLASS_IN)
        }
        return output.toByteArray()
    }

    private fun writeName(output: ByteArrayOutputStream, name: String) {
        name.split('.')
            .filter { label -> label.isNotEmpty() }
            .forEach { label ->
                val bytes = label.toByteArray(StandardCharsets.UTF_8)
                if (bytes.size > MAX_LABEL_BYTES) {
                    throw IOException("Etiqueta mDNS demasiado larga")
                }
                output.write(bytes.size)
                output.write(bytes)
            }
        output.write(0)
    }

    private fun writeU16(output: ByteArrayOutputStream, value: Int) {
        output.write((value shr 8) and 0xff)
        output.write(value and 0xff)
    }

    private fun serviceTypes(records: List<DnsRecord>): List<String> =
        records
            .asSequence()
            .filter { record ->
                record.type == DnsPacketParser.TYPE_PTR &&
                    record.name.equals(BASE_SERVICE_TYPE, ignoreCase = true)
            }
            .mapNotNull { record ->
                (record.data as? DnsRecordData.Ptr)?.target
            }
            .filter { target -> isServiceType(target) }
            .map { target -> target.trimEnd('.').lowercase(Locale.ROOT) }
            .distinct()
            .toList()

    /**
     * Junta los registros: la PTR da instancia y tipo, la SRV el host y el
     * puerto, la TXT los campos, y la A la IPv4 del host. Puede haber SRV/TXT
     * sin PTR; en ese caso el tipo se saca del sufijo de la instancia.
     */
    private fun recordsToServices(records: List<DnsRecord>): List<DiscoveredService> {
        data class InstanceEntry(
            val displayName: String,
            val type: String,
        )

        val instances = linkedMapOf<String, InstanceEntry>()

        records.forEach { record ->
            if (record.type != DnsPacketParser.TYPE_PTR) return@forEach
            val owner = record.name
            if (!owner.startsWith("_") || !isServiceType(owner)) return@forEach

            val target = (record.data as? DnsRecordData.Ptr)?.target ?: return@forEach
            if (target.startsWith("_")) return@forEach

            val key = target.lowercase(Locale.ROOT)
            instances.putIfAbsent(key, InstanceEntry(displayName = target, type = owner))
        }

        records.forEach { record ->
            if (record.type != DnsPacketParser.TYPE_SRV &&
                record.type != DnsPacketParser.TYPE_TXT
            ) {
                return@forEach
            }

            val instance = record.name
            if (instance.startsWith("_")) return@forEach

            val key = instance.lowercase(Locale.ROOT)
            if (instances.containsKey(key)) return@forEach

            val type = serviceTypeFromInstance(instance) ?: return@forEach
            instances[key] = InstanceEntry(displayName = instance, type = type)
        }

        val srvByInstance = records
            .filter { record -> record.type == DnsPacketParser.TYPE_SRV }
            .associateBy { record -> record.name.lowercase(Locale.ROOT) }
        val txtByInstance = records
            .filter { record -> record.type == DnsPacketParser.TYPE_TXT }
            .associateBy { record -> record.name.lowercase(Locale.ROOT) }
        val ipv4ByHost = records
            .asSequence()
            .filter { record -> record.type == DnsPacketParser.TYPE_A }
            .mapNotNull { record ->
                val address = (record.data as? DnsRecordData.A)?.address
                if (address == null) {
                    null
                } else {
                    record.name.trimEnd('.').lowercase(Locale.ROOT) to address
                }
            }
            .toMap()

        return instances.mapNotNull { (key, entry) ->
            val srv = srvByInstance[key]?.data as? DnsRecordData.Srv
            val txt = txtByInstance[key]?.data as? DnsRecordData.Txt
            val host = srv?.target?.trimEnd('.')?.takeIf { value -> value.isNotBlank() }
            val ipv4 = host
                ?.lowercase(Locale.ROOT)
                ?.let { hostKey -> ipv4ByHost[hostKey] }
            val instanceName = entry.displayName
                .substringBefore("._", entry.displayName)
                .trim()
                .takeIf { value -> value.isNotBlank() }

            DiscoveredService(
                type = entry.type.trimEnd('.'),
                instanceName = instanceName,
                host = host,
                port = srv?.port,
                ipv4 = ipv4,
                txt = txt?.values.orEmpty(),
                source = DiscoverySource.MDNS,
            )
        }.sortedWith(
            compareBy<DiscoveredService> { service -> service.type.lowercase(Locale.ROOT) }
                .thenBy { service -> service.instanceName.orEmpty().lowercase(Locale.ROOT) },
        )
    }

    private fun serviceTypeFromInstance(instance: String): String? {
        val suffix = instance.substringAfter('.', missingDelimiterValue = "")
        return suffix
            .takeIf { value -> value.startsWith("_") && isServiceType(value) }
    }

    private fun isServiceType(value: String): Boolean {
        val normalized = value.trimEnd('.').lowercase(Locale.ROOT)
        return normalized.startsWith("_") &&
            (normalized.contains("._tcp.") || normalized.contains("._udp."))
    }

    private companion object {
        const val MDNS_GROUP = "224.0.0.251"
        const val MDNS_PORT = 5353
        const val DNS_CLASS_IN = 1
        const val BASE_SERVICE_TYPE = "_services._dns-sd._udp.local"
        const val SERVICE_TYPES_WINDOW_MS = 1_500L
        const val TOTAL_WINDOW_MS = 5_000L
        const val RECEIVE_SLICE_MS = 200
        const val MAX_PACKET_BYTES = 9_000
        const val MAX_LABEL_BYTES = 63

        val COMMON_SERVICE_TYPES = listOf(
            "_http._tcp.local",
            "_googlecast._tcp.local",
            "_ipp._tcp.local",
            "_airplay._tcp.local",
            "_raop._tcp.local",
            "_smb._tcp.local",
            "_ssh._tcp.local",
            "_printer._tcp.local",
        )
    }
}
