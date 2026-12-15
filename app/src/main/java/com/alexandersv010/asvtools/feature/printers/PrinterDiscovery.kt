package com.alexandersv010.asvtools.feature.printers

import android.content.Context
import android.net.wifi.WifiManager
import com.alexandersv010.asvtools.feature.networktools.discovery.DnsPacketParser
import com.alexandersv010.asvtools.feature.networktools.discovery.DnsRecordData
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.net.URI
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/** Impresora encontrada en la red local, lista para ofrecerla como perfil. */
data class DiscoveredPrinter(
    val name: String,
    val type: PrinterType,
    val host: String,
    val port: Int,
    val source: String,
    val evidence: String,
    val useHttps: Boolean = false,
) {
    val baseUrl: String
        get() {
            val scheme = if (useHttps) "https" else "http"
            val hostPart = if (host.contains(':')) "[$host]" else host
            val defaultPort = if (useHttps) 443 else 80
            return if (port == defaultPort) "$scheme://$hostPart" else "$scheme://$hostPart:$port"
        }

    val key: String get() = "${type.name}|$host|$port"
}

data class PrinterDiscoveryResult(
    val printers: List<DiscoveredPrinter>,
    val scannedSubnet: Boolean,
)

/** Cómo de seguro es que una página corresponda a OctoPrint o a Moonraker. */
enum class PrinterDiscoveryKind {
    OCTOPRINT,
    MOONRAKER,
    MOONRAKER_WEB,
    UNKNOWN,
}

object PrinterDiscoveryClassifier {

    fun pageTitle(body: String): String? = Regex(
        pattern = "<title[^>]*>(.*?)</title>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    ).find(body)?.groupValues?.getOrNull(1)
        ?.replace(Regex("\\s+"), " ")
        ?.trim()
        ?.takeIf { it.isNotEmpty() && it.length <= 60 }

    fun classify(headers: Map<String, String>, body: String): PrinterDiscoveryKind {
        val title = pageTitle(body)?.lowercase().orEmpty()
        if (title.contains("octoprint")) return PrinterDiscoveryKind.OCTOPRINT
        if (title.contains("mainsail") || title.contains("fluidd")) {
            return PrinterDiscoveryKind.MOONRAKER_WEB
        }
        if (title.contains("moonraker") || title.contains("klipper")) {
            return PrinterDiscoveryKind.MOONRAKER_WEB
        }

        val headerText = headers.entries.joinToString(" ") { (name, value) -> "$name:$value" }.lowercase()
        if (headerText.contains("octoprint")) return PrinterDiscoveryKind.OCTOPRINT
        if (headerText.contains("moonraker") || headerText.contains("klipper")) {
            return PrinterDiscoveryKind.MOONRAKER
        }

        val page = body.lowercase()
        if (page.contains("octoprint")) return PrinterDiscoveryKind.OCTOPRINT
        if (page.contains("mainsail") || page.contains("fluidd")) {
            return PrinterDiscoveryKind.MOONRAKER_WEB
        }
        if (page.contains("moonraker") || page.contains("klipper")) {
            return PrinterDiscoveryKind.MOONRAKER_WEB
        }
        return PrinterDiscoveryKind.UNKNOWN
    }

    /** Texto corto que explica por qué se ofreció la impresora. */
    fun evidence(kind: PrinterDiscoveryKind, headers: Map<String, String>, body: String): String {
        val title = pageTitle(body)
        if (title != null) return "Título: $title"
        val server = headers["server"]?.takeIf { it.isNotBlank() }
        if (server != null) return "Servidor: $server"
        return when (kind) {
            PrinterDiscoveryKind.OCTOPRINT -> "OctoPrint"
            PrinterDiscoveryKind.MOONRAKER -> "Moonraker"
            PrinterDiscoveryKind.MOONRAKER_WEB -> "Klipper"
            PrinterDiscoveryKind.UNKNOWN -> ""
        }
    }
}

/** Utilidades puras para barrer el /24 de una IP local. */
object PrinterSubnets {

    fun isPrivateIpv4(ip: String): Boolean {
        val parts = ip.split('.')
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        return when (octets[0]) {
            10 -> true
            172 -> octets[1] in 16..31
            192 -> octets[1] == 168
            else -> false
        }
    }

    /** Los 254 hosts vecinos del /24 de [ip], sin incluir la propia IP. */
    fun hosts(ip: String): List<String> {
        if (!isPrivateIpv4(ip)) return emptyList()
        val parts = ip.split('.')
        val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
        return (1..254).map { last -> "$prefix.$last" }.filter { host -> host != ip }
    }
}

/**
 * Descubrimiento de impresoras en la red local, todo best effort y con tope de
 * tiempo:
 *
 * 1. mDNS: consulta `_octoprint._tcp.local` y `_http._tcp.local` /
 *    `_https._tcp.local`, y clasifica lo que contesta.
 * 2. SSDP: M-SEARCH y solo hace caso a respuestas que hablan de OctoPrint o
 *    Klipper/Moonraker/Mainsail/Fluidd.
 * 3. Sondas TCP+HTTP a los puertos 80 y 4408 de los /24 locales, en paralelo y
 *    con un tope global de tiempo.
 *
 * No lanza excepciones por fallos de red: si algo no responde, se ignora.
 */
@Singleton
class PrinterDiscoveryEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val http: PrinterHttpClient,
) {

    suspend fun discover(onProgress: (Float) -> Unit = {}): PrinterDiscoveryResult =
        withContext(Dispatchers.IO) {
            val wifi = context.applicationContext
                .getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val lock = wifi?.createMulticastLock("asvtools-printer-discovery")?.apply {
                setReferenceCounted(false)
                runCatching { acquire() }
            }
            try {
                val found = linkedMapOf<String, DiscoveredPrinter>()
                onProgress(0.02f)
                ignoreFailure { mdns(found) }
                coroutineContext.ensureActive()
                onProgress(0.15f)
                ignoreFailure { ssdp(found) }
                coroutineContext.ensureActive()
                onProgress(0.22f)
                val hosts = localHosts()
                if (hosts.isNotEmpty()) {
                    probeHosts(hosts, found, onProgress)
                }
                coroutineContext.ensureActive()
                onProgress(1f)
                PrinterDiscoveryResult(
                    printers = found.values.sortedWith(
                        compareBy<DiscoveredPrinter> { it.name.lowercase() }
                            .thenBy { it.host }
                            .thenBy { it.port },
                    ),
                    scannedSubnet = hosts.isNotEmpty(),
                )
            } finally {
                runCatching { lock?.release() }
            }
        }

    private inline fun ignoreFailure(block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best effort: un fallo de mDNS o SSDP no cancela la búsqueda.
        }
    }

    private fun add(found: MutableMap<String, DiscoveredPrinter>, candidate: DiscoveredPrinter) {
        found.putIfAbsent(candidate.key, candidate)
    }

    // ---------- mDNS ----------

    private fun mdns(found: MutableMap<String, DiscoveredPrinter>) {
        val socket = MulticastSocket(null)
        try {
            socket.reuseAddress = true
            socket.bind(InetSocketAddress(MDNS_PORT))
            socket.timeToLive = 255
            socket.soTimeout = 250
            val group = InetSocketAddress(InetAddress.getByName(MDNS_GROUP), MDNS_PORT)
            socket.joinGroup(group, null)

            val queries = listOf("_octoprint._tcp.local", "_http._tcp.local", "_https._tcp.local")
            queries.forEach { name ->
                val bytes = dnsQuery(name)
                socket.send(DatagramPacket(bytes, bytes.size, group))
            }

            val ptrs = mutableMapOf<String, String>() // instancia -> servicio
            val srvs = mutableMapOf<String, DnsRecordData.Srv>()
            val addresses = mutableMapOf<String, String>()
            val txts = mutableMapOf<String, Map<String, String>>()
            val deadline = System.currentTimeMillis() + MDNS_WINDOW_MS
            val buffer = ByteArray(4096)
            while (System.currentTimeMillis() < deadline) {
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                } catch (_: SocketTimeoutException) {
                    continue
                }
                val records = DnsPacketParser.parse(packet.data.copyOf(packet.length))
                records.forEach { record ->
                    val name = record.name.lowercase().trimEnd('.')
                    when (val data = record.data) {
                        is DnsRecordData.Ptr -> ptrs[data.target.lowercase().trimEnd('.')] = name
                        is DnsRecordData.Srv -> srvs[name] = data
                        is DnsRecordData.A -> addresses[name] = data.address
                        is DnsRecordData.Txt -> txts[name] = data.values
                        else -> Unit
                    }
                }
            }

            ptrs.forEach { (instance, service) ->
                val srv = srvs[instance] ?: return@forEach
                val target = srv.target.lowercase().trimEnd('.')
                val host = addresses[target] ?: resolveHost(target) ?: return@forEach
                val port = srv.port
                if (port !in 1..65535) return@forEach
                val txt = txts[instance].orEmpty()
                val hint = (instance + " " + txt.entries.joinToString(" ") { "${it.key}=${it.value}" }).lowercase()
                val displayName = displayName(instance)
                val scheme = if (service.startsWith("_https")) true else false

                when {
                    service.contains("octoprint") || hint.contains("octoprint") -> {
                        add(
                            found,
                            DiscoveredPrinter(
                                name = displayName ?: "OctoPrint ($host)",
                                type = PrinterType.OCTOPRINT,
                                host = host,
                                port = port,
                                source = "mDNS",
                                evidence = "Servicio mDNS de OctoPrint",
                                useHttps = scheme,
                            ),
                        )
                    }

                    service.startsWith("_http") || service.startsWith("_https") -> {
                        val candidate = probeEndpoint(
                            host = host,
                            port = port,
                            tls = scheme,
                            fallbackName = displayName ?: "Impresora $host",
                            source = "mDNS",
                            httpTimeoutMs = 900,
                        )
                        if (candidate != null) add(found, candidate)
                    }
                }
            }
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun displayName(instance: String): String? {
        val cut = instance.substringBefore("._").trim()
        return cut.takeIf { it.isNotEmpty() && it.length <= 60 }
    }

    private fun resolveHost(target: String): String? = runCatching {
        InetAddress.getByName(target).hostAddress?.substringBefore('%')
    }.getOrNull()

    private fun dnsQuery(name: String): ByteArray {
        val out = ByteArrayOutputStream()
        // Cabecera: id 0, flags 0, 1 pregunta.
        out.write(byteArrayOf(0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0))
        name.split('.').forEach { label ->
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size)
            out.write(bytes, 0, bytes.size)
        }
        out.write(0)
        // Tipo PTR (12), clase IN (1).
        out.write(byteArrayOf(0, 12, 0, 1))
        return out.toByteArray()
    }

    // ---------- SSDP ----------

    private fun ssdp(found: MutableMap<String, DiscoveredPrinter>) {
        DatagramSocket().use { socket ->
            socket.soTimeout = 250
            val message = (
                "M-SEARCH * HTTP/1.1\r\n" +
                    "HOST: 239.255.255.250:1900\r\n" +
                    "MAN: \"ssdp:discover\"\r\n" +
                    "MX: 1\r\n" +
                    "ST: ssdp:all\r\n\r\n"
                ).toByteArray(Charsets.US_ASCII)
            socket.send(
                DatagramPacket(
                    message,
                    message.size,
                    InetAddress.getByName("239.255.255.250"),
                    SSDP_PORT,
                ),
            )
            val deadline = System.currentTimeMillis() + SSDP_WINDOW_MS
            val buffer = ByteArray(2048)
            while (System.currentTimeMillis() < deadline) {
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                } catch (_: SocketTimeoutException) {
                    continue
                }
                val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                ignoreFailure { handleSsdp(text, found) }
            }
        }
    }

    private fun handleSsdp(text: String, found: MutableMap<String, DiscoveredPrinter>) {
        val lower = text.lowercase()
        val looksOcto = lower.contains("octoprint")
        val looksKlipper = lower.contains("moonraker") || lower.contains("klipper") ||
            lower.contains("mainsail") || lower.contains("fluidd")
        if (!looksOcto && !looksKlipper) return

        val headers = text.split("\r\n").mapNotNull { line ->
            val colon = line.indexOf(':')
            if (colon <= 0) null else line.substring(0, colon).trim().lowercase() to
                line.substring(colon + 1).trim()
        }.toMap()
        val location = headers["location"] ?: return
        val uri = runCatching { URI(location) }.getOrNull() ?: return
        val host = uri.host ?: return
        val tls = uri.scheme.equals("https", ignoreCase = true)
        val port = if (uri.port > 0) uri.port else if (tls) 443 else 80
        if (looksOcto) {
            add(
                found,
                DiscoveredPrinter(
                    name = "OctoPrint ($host)",
                    type = PrinterType.OCTOPRINT,
                    host = host,
                    port = port,
                    source = "SSDP",
                    evidence = "SSDP: ${headers["server"] ?: "OctoPrint"}",
                    useHttps = tls,
                ),
            )
        } else {
            confirmMoonraker(host, "SSDP", headers["server"]?.let { "Servidor: $it" })?.let { candidate ->
                add(found, candidate)
            }
        }
    }

    // ---------- Sondas /24 ----------

    private fun localHosts(): List<String> {
        val addresses = mutableListOf<String>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                for (address in iface.inetAddresses.toList()) {
                    if (address !is Inet4Address) continue
                    if (address.isLoopbackAddress || !address.isSiteLocalAddress) continue
                    val ip = address.hostAddress ?: continue
                    if (PrinterSubnets.isPrivateIpv4(ip) && ip !in addresses) addresses += ip
                }
            }
        }
        return addresses
            .take(MAX_SUBNETS)
            .flatMap { ip -> PrinterSubnets.hosts(ip) }
            .distinct()
    }

    private suspend fun probeHosts(
        hosts: List<String>,
        found: MutableMap<String, DiscoveredPrinter>,
        onProgress: (Float) -> Unit,
    ) = coroutineScope {
        val targets = hosts.flatMap { host -> PROBE_PORTS.map { port -> host to port } }
        val total = targets.size.coerceAtLeast(1)
        val done = AtomicInteger(0)
        val semaphore = Semaphore(PROBE_CONCURRENCY)
        val deadline = System.currentTimeMillis() + PROBE_WINDOW_MS
        targets.map { (host, port) ->
            async {
                semaphore.withPermit {
                    if (System.currentTimeMillis() < deadline) {
                        val candidate = try {
                            probeEndpoint(
                                host = host,
                                port = port,
                                tls = false,
                                fallbackName = "Impresora $host",
                                source = "Puerto $port",
                                httpTimeoutMs = 800,
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                        if (candidate != null) {
                            synchronized(found) { add(found, candidate) }
                        }
                    }
                    val progressed = done.incrementAndGet().toFloat() / total
                    onProgress(0.22f + 0.76f * progressed)
                }
            }
        }.awaitAll()
    }

    private fun probeEndpoint(
        host: String,
        port: Int,
        tls: Boolean,
        fallbackName: String,
        source: String,
        httpTimeoutMs: Int,
    ): DiscoveredPrinter? {
        val scheme = if (tls) "https" else "http"
        val url = "$scheme://$host:$port/"
        val response = try {
            http.execute(
                url = url,
                connectTimeoutMs = PROBE_CONNECT_TIMEOUT_MS,
                readTimeoutMs = httpTimeoutMs,
                maxBodyBytes = PROBE_MAX_BYTES,
            )
        } catch (_: Exception) {
            return null
        }
        if (response.status !in 200..499) return null
        val body = response.body.toString(Charsets.UTF_8)

        if (body.trimStart().startsWith("{")) {
            val jsonKind = PrinterResponseParser.detectedKindFromJson(body)
            if (jsonKind == PrinterType.MOONRAKER) {
                return DiscoveredPrinter(
                    name = fallbackName,
                    type = PrinterType.MOONRAKER,
                    host = host,
                    port = port,
                    source = source,
                    evidence = "API Moonraker",
                    useHttps = tls,
                )
            }
            if (jsonKind == PrinterType.OCTOPRINT) {
                return DiscoveredPrinter(
                    name = fallbackName,
                    type = PrinterType.OCTOPRINT,
                    host = host,
                    port = port,
                    source = source,
                    evidence = "API OctoPrint",
                    useHttps = tls,
                )
            }
        }

        return when (val kind = PrinterDiscoveryClassifier.classify(response.headers, body)) {
            PrinterDiscoveryKind.OCTOPRINT -> {
                val title = PrinterDiscoveryClassifier.pageTitle(body)
                DiscoveredPrinter(
                    name = title?.takeIf { it.length <= 40 } ?: "OctoPrint ($host)",
                    type = PrinterType.OCTOPRINT,
                    host = host,
                    port = port,
                    source = source,
                    evidence = PrinterDiscoveryClassifier.evidence(kind, response.headers, body),
                    useHttps = tls,
                )
            }

            PrinterDiscoveryKind.MOONRAKER -> DiscoveredPrinter(
                name = fallbackName,
                type = PrinterType.MOONRAKER,
                host = host,
                port = port,
                source = source,
                evidence = PrinterDiscoveryClassifier.evidence(kind, response.headers, body),
                useHttps = tls,
            )

            PrinterDiscoveryKind.MOONRAKER_WEB -> {
                val title = PrinterDiscoveryClassifier.pageTitle(body)
                if (tls) return null
                confirmMoonraker(
                    host = host,
                    source = source,
                    evidence = title?.let { "Título: $it" },
                )
            }

            PrinterDiscoveryKind.UNKNOWN -> null
        }
    }

    /** Comprueba el puerto 7125 de Moonraker cuando la web es Mainsail o Fluidd. */
    private fun confirmMoonraker(
        host: String,
        source: String,
        evidence: String?,
    ): DiscoveredPrinter? {
        val response = try {
            http.execute(
                url = "http://$host:$MOONRAKER_PORT/printer/info",
                connectTimeoutMs = PROBE_CONNECT_TIMEOUT_MS,
                readTimeoutMs = 900,
                maxBodyBytes = PROBE_MAX_BYTES,
            )
        } catch (_: Exception) {
            return null
        }
        if (response.status !in 200..299) return null
        val body = response.body.toString(Charsets.UTF_8)
        if (PrinterResponseParser.detectedKindFromJson(body) != PrinterType.MOONRAKER) return null
        return DiscoveredPrinter(
            name = "Klipper ($host)",
            type = PrinterType.MOONRAKER,
            host = host,
            port = MOONRAKER_PORT,
            source = source,
            evidence = evidence ?: "API Moonraker",
        )
    }

    companion object {
        private const val MDNS_GROUP = "224.0.0.251"
        private const val MDNS_PORT = 5353
        private const val MDNS_WINDOW_MS = 1_800L
        private const val SSDP_PORT = 1900
        private const val SSDP_WINDOW_MS = 1_500L
        private const val MOONRAKER_PORT = 7125
        private const val PROBE_CONNECT_TIMEOUT_MS = 350
        private const val PROBE_WINDOW_MS = 7_000L
        private const val PROBE_MAX_BYTES = 8 * 1024
        private const val PROBE_CONCURRENCY = 32
        private const val MAX_SUBNETS = 2
        private val PROBE_PORTS = listOf(80, 4408)
    }
}
