package com.alexandersv010.asvtools.feature.networktools.cameras

import android.content.Context
import android.net.wifi.WifiManager
import com.alexandersv010.asvtools.core.net.LocalHttpClient
import com.alexandersv010.asvtools.feature.networktools.discovery.DnsPacketParser
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.Socket
import java.net.SocketAddress
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit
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
 * Descubrimiento de cámaras RTSP/ONVIF en la red local.
 *
 * Solo escucha anuncios (WS-Discovery y mDNS), prueba con un TCP connect los
 * puertos 554, 8554 y 80 donde tiene sentido y, si 554 o 8554 aceptan, envía
 * un OPTIONS de RTSP sin credenciales para leer la cabecera Server. No prueba
 * contraseñas, no envía DESCRIBE autenticado y no modifica ningún equipo.
 */
@Singleton
class CameraDiscovery @Inject constructor(
    @ApplicationContext context: Context,
) {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(WifiManager::class.java)

    suspend fun discover(onProgress: (Float) -> Unit): CameraDiscoveryResult =
        withContext(Dispatchers.IO) {
            val multicastLock = createMulticastLock()
            try {
                runCatching { multicastLock?.acquire() }
                onProgress(0.05f)

                val mdnsServices = runCatching { probeMdns() }.getOrDefault(emptyList())
                onProgress(0.25f)

                val wsDevices = runCatching { probeWsDiscovery() }.getOrDefault(emptyList())
                onProgress(0.40f)

                val onvifInfo = fetchOnvifInfo(wsDevices)
                onProgress(0.55f)

                val localAddresses = localIpv4Addresses()
                val discoveredIps = buildSet {
                    mdnsServices.forEach { service ->
                        (service.ipv4 ?: service.host?.takeIf { host -> CameraParsers.isIpv4(host) })
                            ?.let { ip -> add(ip) }
                    }
                    wsDevices.forEach { device ->
                        device.xaddrs.forEach { xaddr ->
                            xaddrHost(xaddr)?.let { ip -> add(ip) }
                        }
                    }
                }

                val sweepTargets = localSubnetHosts(localAddresses)
                    .filter { ip -> ip !in localAddresses }
                    .filter { ip -> ip !in discoveredIps }
                val openPorts = linkedMapOf<String, MutableSet<Int>>()
                fun markOpen(ip: String, port: Int) {
                    openPorts.getOrPut(ip) { linkedSetOf() }.add(port)
                }

                probeHosts(sweepTargets, ports = listOf(554, 8554)) { ip, port ->
                    markOpen(ip, port)
                }
                onProgress(0.75f)

                val extraTargets = (discoveredIps + localAddresses).distinct()
                if (extraTargets.isNotEmpty()) {
                    probeHosts(extraTargets, ports = listOf(554, 8554)) { ip, port ->
                        markOpen(ip, port)
                    }
                    probeHosts(discoveredIps.toList(), ports = listOf(80)) { ip, port ->
                        markOpen(ip, port)
                    }
                }
                onProgress(0.85f)

                val rtspByIp = linkedMapOf<String, RtspProbeResponse>()
                openPorts.forEach { (ip, ports) ->
                    currentCoroutineContext().ensureActive()
                    val rtspPort = ports.firstOrNull { port -> port == 554 || port == 8554 }
                    if (rtspPort != null) {
                        val response = rtspOptions(ip, rtspPort)
                        if (response != null) rtspByIp[ip] = response
                    }
                }
                onProgress(0.95f)

                val cameras = buildCameras(
                    mdnsServices = mdnsServices,
                    wsDevices = wsDevices,
                    onvifInfo = onvifInfo,
                    openPorts = openPorts,
                    rtspByIp = rtspByIp,
                )
                onProgress(1f)
                CameraDiscoveryResult(cameras = cameras)
            } finally {
                runCatching {
                    if (multicastLock?.isHeld == true) multicastLock.release()
                }
            }
        }

    private fun createMulticastLock(): WifiManager.MulticastLock? = runCatching {
        wifiManager?.createMulticastLock("AsvToolsCameras")?.apply {
            setReferenceCounted(false)
        }
    }.getOrNull()

    private fun probeMdns(): List<MdnsCameraService> {
        val socket = MulticastSocket(null as SocketAddress?)
        return try {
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

            val query = buildPtrQuery(listOf("_rtsp._tcp.local", "_onvif._tcp.local"))
            socket.send(DatagramPacket(query, query.size, group))

            val records = mutableListOf<com.alexandersv010.asvtools.feature.networktools.discovery.DnsRecord>()
            val deadline = System.currentTimeMillis() + MDNS_WINDOW_MS
            val buffer = ByteArray(MAX_PACKET_BYTES)
            socket.soTimeout = RECEIVE_SLICE_MS
            while (System.currentTimeMillis() < deadline) {
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                } catch (_: SocketTimeoutException) {
                    continue
                }
                if (packet.length <= 0) continue
                val data = packet.data.copyOfRange(packet.offset, packet.offset + packet.length)
                records.addAll(DnsPacketParser.parse(data))
            }
            CameraParsers.extractMdnsServices(records)
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun probeWsDiscovery(): List<WsDiscoveryDevice> {
        val probes = listOf(
            WS_PROBE_CAMERA,
            WS_PROBE_DEVICE,
        )
        val found = linkedMapOf<String, WsDiscoveryDevice>()
        DatagramSocket().use { socket ->
            socket.soTimeout = RECEIVE_SLICE_MS
            val group = InetAddress.getByName(WS_DISCOVERY_GROUP)
            probes.forEach { probe ->
                val bytes = probe.toByteArray(StandardCharsets.UTF_8)
                runCatching {
                    socket.send(DatagramPacket(bytes, bytes.size, group, WS_DISCOVERY_PORT))
                }
            }
            val deadline = System.currentTimeMillis() + WS_WINDOW_MS
            val buffer = ByteArray(MAX_WS_BYTES)
            while (System.currentTimeMillis() < deadline) {
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                } catch (_: SocketTimeoutException) {
                    continue
                }
                if (packet.length <= 0) continue
                val text = String(packet.data, packet.offset, packet.length, StandardCharsets.UTF_8)
                val device = CameraParsers.parseWsDiscoveryResponse(text) ?: continue
                val key = device.uuid ?: device.xaddrs.firstOrNull() ?: continue
                found.putIfAbsent(key, device)
            }
        }
        return found.values.toList()
    }

    private suspend fun fetchOnvifInfo(
        wsDevices: List<WsDiscoveryDevice>,
    ): Map<String, OnvifDeviceInfo> = coroutineScope {
        val limit = Semaphore(6)
        wsDevices.take(MAX_ONVIF_FETCH)
            .map { device ->
                async<Pair<String, OnvifDeviceInfo>?>(Dispatchers.IO) {
                    val xaddr = device.xaddrs.firstOrNull() ?: return@async null
                    limit.withPermit {
                        val response = LocalHttpClient.request(
                            url = xaddr,
                            connectTimeoutMs = 700,
                            readTimeoutMs = 900,
                            maxBodyBytes = 128 * 1024,
                        )
                        val info = response?.takeIf { it.status in 200..299 }
                            ?.body
                            ?.let { body -> CameraParsers.parseOnvifDeviceInfo(body) }
                        val ip = xaddrHost(xaddr)
                        if (info == null || ip == null) null else ip to info
                    }
                }
            }
            .awaitAll()
            .filterNotNull()
            .toMap()
    }

    private suspend fun probeHosts(
        hosts: List<String>,
        ports: List<Int>,
        onOpen: (String, Int) -> Unit,
    ) = coroutineScope {
        val limit = Semaphore(PROBE_PARALLEL)
        hosts.flatMap { ip ->
            ports.map { port ->
                async(Dispatchers.IO) {
                    limit.withPermit {
                        if (tcpOpen(ip, port, PROBE_TIMEOUT_MS)) onOpen(ip, port)
                    }
                }
            }
        }.awaitAll()
    }

    private fun tcpOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress(ip, port), timeoutMs)
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun rtspOptions(ip: String, port: Int): RtspProbeResponse? {
        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress(ip, port), 700)
            socket.soTimeout = 900
            val request = "OPTIONS rtsp://$ip:$port/ RTSP/1.0\r\n" +
                "CSeq: 1\r\n" +
                "User-Agent: $USER_AGENT\r\n" +
                "\r\n"
            socket.getOutputStream().apply {
                write(request.toByteArray(StandardCharsets.UTF_8))
                flush()
            }
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(2048)
            val input = socket.getInputStream()
            while (output.size() < MAX_RTSP_BYTES) {
                val read = input.read(buffer)
                if (read <= 0) break
                output.write(buffer, 0, minOf(read, MAX_RTSP_BYTES - output.size()))
                if (output.toString(StandardCharsets.UTF_8.name()).contains("\r\n\r\n")) break
            }
            CameraParsers.parseRtspResponse(output.toString(StandardCharsets.UTF_8.name()))
        } catch (_: Exception) {
            null
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun buildCameras(
        mdnsServices: List<MdnsCameraService>,
        wsDevices: List<WsDiscoveryDevice>,
        onvifInfo: Map<String, OnvifDeviceInfo>,
        openPorts: Map<String, Set<Int>>,
        rtspByIp: Map<String, RtspProbeResponse>,
    ): List<NetworkCamera> {
        // IP -> datos acumulados de todas las fuentes.
        data class Accumulator(
            var name: String? = null,
            var manufacturer: String? = null,
            var model: String? = null,
            val sources: LinkedHashSet<String> = linkedSetOf(),
            var server: String? = null,
            var requiresAuth: Boolean? = null,
            var discovered: Boolean = false,
        )

        val byIp = linkedMapOf<String, Accumulator>()
        fun accumulator(ip: String): Accumulator =
            byIp.getOrPut(ip) { Accumulator() }

        mdnsServices.forEach { service ->
            val ip = service.ipv4
                ?: service.host?.takeIf { host -> CameraParsers.isIpv4(host) }
                ?: return@forEach
            val acc = accumulator(ip)
            acc.discovered = true
            acc.sources += "mDNS"
            if (acc.name == null) {
                acc.name = service.instanceName
                    ?: service.txt["name"]
                    ?: service.txt["model"]
            }
            if (acc.model == null) {
                acc.model = service.txt["model"] ?: service.txt["product"]
            }
            if (acc.manufacturer == null) {
                acc.manufacturer = service.txt["manufacturer"] ?: service.txt["vendor"]
            }
        }

        wsDevices.forEach { device ->
            val ip = device.xaddrs.firstNotNullOfOrNull { xaddr -> xaddrHost(xaddr) }
                ?: return@forEach
            val acc = accumulator(ip)
            acc.discovered = true
            acc.sources += "ONVIF"
            acc.name = acc.name ?: device.name
            acc.manufacturer = acc.manufacturer ?: device.manufacturer
            acc.model = acc.model ?: device.hardware
            val info = onvifInfo[ip]
            if (info != null) {
                acc.manufacturer = info.manufacturer ?: acc.manufacturer
                acc.model = info.model ?: acc.model
            }
        }

        rtspByIp.forEach { (ip, response) ->
            val acc = accumulator(ip)
            acc.sources += "RTSP"
            acc.server = response.server
            acc.requiresAuth = when (response.statusCode) {
                401 -> true
                200 -> false
                else -> acc.requiresAuth
            }
            if (acc.manufacturer == null) {
                acc.manufacturer = CameraParsers.vendorFromServer(response.server)
            }
        }

        val candidates = linkedSetOf<String>()
        candidates += byIp.keys
        openPorts.keys.forEach { ip ->
            if (openPorts[ip].orEmpty().any { port -> port == 554 || port == 8554 }) {
                candidates += ip
            }
        }

        return candidates.mapNotNull { ip ->
            val acc = byIp[ip] ?: Accumulator()
            val ports = openPorts[ip].orEmpty().filter { port -> port != 80 }.sorted()
            val hasRtspPort = ports.any { port -> port == 554 || port == 8554 }
            if (!acc.discovered && !hasRtspPort) return@mapNotNull null

            if (ports.isNotEmpty()) acc.sources += "TCP"
            val rtspPorts = buildList {
                if (hasRtspPort) addAll(ports.filter { port -> port == 554 || port == 8554 })
                if (isEmpty() && acc.discovered) add(554)
            }
            val urls = rtspPorts.flatMap { port ->
                CameraParsers.rtspUrlCandidates(ip, port, acc.manufacturer, acc.model)
            }.distinct()

            NetworkCamera(
                id = ip,
                ip = ip,
                name = acc.name,
                manufacturer = acc.manufacturer,
                model = acc.model,
                openPorts = ports,
                rtspUrls = urls,
                sources = acc.sources.sorted(),
                server = acc.server,
                requiresAuth = acc.requiresAuth,
            )
        }.sortedWith(
            compareBy<NetworkCamera> { camera -> ipSortKey(camera.ip) },
        )
    }

    private fun ipSortKey(ip: String): Long = ip.split('.').fold(0L) { acc, part ->
        (acc shl 8) or (part.toLongOrNull()?.coerceIn(0, 255) ?: 0)
    }

    private fun xaddrHost(xaddr: String): String? = runCatching {
        val host = java.net.URI(xaddr.trim()).host
        host?.takeIf { value -> CameraParsers.isIpv4(value) }
    }.getOrNull()

    private fun localIpv4Addresses(): Set<String> {
        val result = linkedSetOf<String>()
        runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().forEach { iface ->
                if (!iface.isUp || iface.isLoopback) return@forEach
                iface.inetAddresses.toList().forEach { address ->
                    if (address is Inet4Address && !address.isLoopbackAddress) {
                        val host = address.hostAddress
                        if (host != null && CameraParsers.isIpv4(host)) result += host
                    }
                }
            }
        }
        return result
    }

    private fun localSubnetHosts(localAddresses: Set<String>): List<String> {
        val prefixes = localAddresses.mapNotNull { ip ->
            val parts = ip.split('.')
            if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}" else null
        }.distinct()
        return prefixes.flatMap { prefix ->
            (1..254).map { last -> "$prefix.$last" }
        }.distinct()
    }

    private fun selectMulticastInterface(): NetworkInterface? = runCatching {
        NetworkInterface.getNetworkInterfaces()
            ?.toList()
            .orEmpty()
            .filter { iface ->
                runCatching { iface.isUp && iface.supportsMulticast() && !iface.isLoopback }
                    .getOrDefault(false)
            }
            .sortedByDescending { iface -> iface.name.startsWith("wlan") }
            .firstOrNull()
    }.getOrNull()

    private fun buildPtrQuery(names: List<String>): ByteArray {
        val output = ByteArrayOutputStream()
        writeU16(output, 0)
        writeU16(output, 0)
        writeU16(output, names.size)
        writeU16(output, 0)
        writeU16(output, 0)
        writeU16(output, 0)
        names.forEach { name ->
            name.split('.').filter { it.isNotEmpty() }.forEach { label ->
                val bytes = label.toByteArray(StandardCharsets.UTF_8)
                if (bytes.size > 63) throw IOException("Etiqueta mDNS demasiado larga")
                output.write(bytes.size)
                output.write(bytes)
            }
            output.write(0)
            writeU16(output, DnsPacketParser.TYPE_PTR)
            writeU16(output, DNS_CLASS_IN)
        }
        return output.toByteArray()
    }

    private fun writeU16(output: ByteArrayOutputStream, value: Int) {
        output.write((value shr 8) and 0xff)
        output.write(value and 0xff)
    }

    private companion object {
        const val MDNS_GROUP = "224.0.0.251"
        const val MDNS_PORT = 5353
        const val DNS_CLASS_IN = 1
        const val MDNS_WINDOW_MS = 2_400L
        const val WS_DISCOVERY_GROUP = "239.255.255.250"
        const val WS_DISCOVERY_PORT = 3702
        const val WS_WINDOW_MS = 2_400L
        const val RECEIVE_SLICE_MS = 250
        const val MAX_PACKET_BYTES = 9_000
        const val MAX_WS_BYTES = 16_000
        const val MAX_RTSP_BYTES = 4_096
        const val MAX_ONVIF_FETCH = 12
        const val PROBE_PARALLEL = 32
        const val PROBE_TIMEOUT_MS = 180
        const val USER_AGENT = "AsvTools/1.27.0"

        const val WS_PROBE_HEAD = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
            "<e:Envelope xmlns:e=\"http://www.w3.org/2003/05/soap-envelope\" " +
            "xmlns:w=\"http://schemas.xmlsoap.org/ws/2004/08/addressing\" " +
            "xmlns:d=\"http://schemas.xmlsoap.org/ws/2005/04/discovery\" " +
            "xmlns:dn=\"http://www.onvif.org/ver10/network/wsdl\">" +
            "<e:Header><w:MessageID>uuid:asvtools-1</w:MessageID>" +
            "<w:To e:mustUnderstand=\"true\">urn:schemas-xmlsoap-org:ws:2005:04:discovery</w:To>" +
            "<w:Action e:mustUnderstand=\"true\">" +
            "http://schemas.xmlsoap.org/ws/2005/04/discovery/Probe</w:Action></e:Header>" +
            "<e:Body><d:Probe><d:Types>%s</d:Types></d:Probe></e:Body></e:Envelope>"

        val WS_PROBE_CAMERA: String =
            String.format(Locale.ROOT, WS_PROBE_HEAD, "dn:NetworkVideoTransmitter")

        val WS_PROBE_DEVICE: String =
            String.format(Locale.ROOT, WS_PROBE_HEAD, "dn:Device")
    }
}
