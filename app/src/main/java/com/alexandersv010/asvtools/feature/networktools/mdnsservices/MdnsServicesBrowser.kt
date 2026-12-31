package com.alexandersv010.asvtools.feature.networktools.mdnsservices

import android.content.Context
import android.net.wifi.WifiManager
import android.os.SystemClock
import dagger.hilt.android.qualifiers.ApplicationContext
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
 * Explorador de servicios mDNS.
 *
 * Toma el `MulticastLock`, abre un socket en 224.0.0.251:5353, pregunta por
 * los tipos comunes y por los que anuncie `_services._dns-sd._udp.local`, y
 * va publicando los servicios encontrados mientras escucha. La cancelación
 * del trabajo cierra el socket y libera el lock en `finally`.
 */
@Singleton
class MdnsServicesBrowser @Inject constructor(
    @ApplicationContext context: Context,
) {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(WifiManager::class.java)

    suspend fun scan(onUpdate: (List<MdnsServiceEntry>) -> Unit) = withContext(Dispatchers.IO) {
        val multicastLock = runCatching {
            wifiManager?.createMulticastLock("AsvToolsMdnsServices")
                ?.apply { setReferenceCounted(false) }
        }.getOrNull()
        val socket = openSocket()
        try {
            runCatching { multicastLock?.acquire() }
            val packets = mutableListOf<ByteArray>()
            val queried = mutableSetOf<String>()

            fun ask(names: List<String>) {
                val fresh = names
                    .map { name -> name.trimEnd('.').lowercase(Locale.ROOT) }
                    .filter { name -> name.isNotBlank() && queried.add(name) }
                if (fresh.isNotEmpty()) sendQuery(socket, fresh)
            }

            ask(listOf(MdnsServicesMath.BASE_SERVICE_TYPE) + MdnsServicesMath.DEFAULT_SERVICE_TYPES)
            val startedAt = SystemClock.elapsedRealtime()
            val deadline = startedAt + SCAN_WINDOW_MS
            var lastEmit = 0L
            val buffer = ByteArray(MAX_PACKET_BYTES)
            socket.soTimeout = RECEIVE_SLICE_MS

            while (SystemClock.elapsedRealtime() < deadline) {
                currentCoroutineContext().ensureActive()
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                    if (packet.length > 0) {
                        val data = packet.data.copyOfRange(
                            packet.offset,
                            packet.offset + packet.length,
                        )
                        packets.add(data)
                        val found = MdnsServicesMath.discoveredTypes(listOf(data))
                        if (found.isNotEmpty()) ask(found)
                    }
                } catch (_: SocketTimeoutException) {
                    // Sigue escuchando hasta el siguiente corte.
                }

                val now = SystemClock.elapsedRealtime()
                if (now - lastEmit >= EMIT_INTERVAL_MS || now >= deadline) {
                    lastEmit = now
                    onUpdate(MdnsServicesMath.parse(packets))
                }
            }
            currentCoroutineContext().ensureActive()
            onUpdate(MdnsServicesMath.parse(packets))
        } finally {
            runCatching { socket.close() }
            runCatching {
                if (multicastLock?.isHeld == true) multicastLock.release()
            }
        }
    }

    private fun openSocket(): MulticastSocket {
        val socket = MulticastSocket(null as SocketAddress?)
        socket.reuseAddress = true
        socket.bind(InetSocketAddress(MDNS_PORT))
        socket.timeToLive = 2
        val group = InetSocketAddress(InetAddress.getByName(MDNS_GROUP), MDNS_PORT)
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
            .sortedByDescending { networkInterface -> networkInterface.name.startsWith("wlan") }
            .firstOrNull()

    private fun sendQuery(socket: MulticastSocket, names: List<String>) {
        val query = buildPtrQuery(names)
        val group = InetSocketAddress(InetAddress.getByName(MDNS_GROUP), MDNS_PORT)
        socket.send(DatagramPacket(query, query.size, group))
    }

    private fun buildPtrQuery(names: List<String>): ByteArray {
        val output = ByteArrayOutputStream()
        writeU16(output, 0)
        writeU16(output, 0)
        writeU16(output, names.size)
        writeU16(output, 0)
        writeU16(output, 0)
        writeU16(output, 0)
        names.forEach { name ->
            writeName(output, name)
            writeU16(output, DnsClass.TypePtr)
            writeU16(output, DNS_CLASS_IN)
        }
        return output.toByteArray()
    }

    private fun writeName(output: ByteArrayOutputStream, name: String) {
        name.split('.').filter { label -> label.isNotEmpty() }.forEach { label ->
            val bytes = label.toByteArray(StandardCharsets.UTF_8)
            if (bytes.size > MAX_LABEL_BYTES) throw IOException("Etiqueta mDNS demasiado larga")
            output.write(bytes.size)
            output.write(bytes)
        }
        output.write(0)
    }

    private fun writeU16(output: ByteArrayOutputStream, value: Int) {
        output.write((value shr 8) and 0xFF)
        output.write(value and 0xFF)
    }

    private object DnsClass {
        const val TypePtr = 12
    }

    private companion object {
        const val MDNS_GROUP = "224.0.0.251"
        const val MDNS_PORT = 5353
        const val DNS_CLASS_IN = 1
        const val SCAN_WINDOW_MS = 15_000L
        const val EMIT_INTERVAL_MS = 400L
        const val RECEIVE_SLICE_MS = 200
        const val MAX_PACKET_BYTES = 9_000
        const val MAX_LABEL_BYTES = 63
    }
}
