package com.alexandersv010.asvtools.feature.networkscan

import android.os.SystemClock
import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceHints
import com.alexandersv010.asvtools.feature.networkscan.identify.detectedName
import com.alexandersv010.asvtools.feature.networkscan.identify.identifyDevice
import com.alexandersv010.asvtools.feature.networkscan.identify.normalizeMac
import java.io.IOException
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Escaneo de la red local en cuatro fases.
 *
 * 1. Barrido de IP con `InetAddress.isReachable`.
 * 2. Nombres por DNS inverso.
 * 3. Servicios: mDNS/Bonjour y SSDP/UPnP de toda la red.
 * 4. Puertos habituales y cabecera `Server` por dispositivo.
 *
 * La MAC se intenta leer de `/proc/net/arp`; si Android no lo permite, queda
 * en null y la app lo dice en pantalla. Todo corre en `Dispatchers.IO` con
 * pocas conexiones a la vez, y la cancelación se comprueba en cada host.
 */
@Singleton
class NetworkScanner @Inject constructor(
    private val arpTableReader: ArpTableReader,
    private val hostnameResolver: HostnameResolver,
    private val ouiLookup: OuiLookup,
    private val mdnsProbe: MdnsProbe,
    private val ssdpProbe: SsdpProbe,
    private val portProbe: PortProbe,
) {

    suspend fun scan(plan: ScanPlan, onProgress: (ScanProgress) -> Unit): ScanResult {
        val startedAt = SystemClock.elapsedRealtime()
        val foundIps = ConcurrentHashMap<String, Long>()
        val scanned = AtomicInteger(0)
        val hostIndex = plan.hosts
            .withIndex()
            .associate { entry -> entry.value to entry.index }
        val total = plan.hosts.size

        onProgress(ScanProgress(ScanStage.SWEEP, scanned = 0, total = total, foundIps = emptyList()))

        coroutineScope {
            val semaphore = Semaphore(PING_CONCURRENCY)
            plan.hosts
                .map { host ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            // Si el usuario cancela, no se lanzan más pings.
                            ensureActive()
                            val responseTime = ping(host)
                            if (responseTime != null) {
                                foundIps[host] = responseTime
                            }
                            onProgress(
                                ScanProgress(
                                    stage = ScanStage.SWEEP,
                                    scanned = scanned.incrementAndGet(),
                                    total = total,
                                    foundIps = foundIps.keys.toList(),
                                ),
                            )
                        }
                    }
                }
                .awaitAll()
        }

        if (foundIps.isEmpty()) {
            return ScanResult(
                devices = emptyList(),
                durationMs = SystemClock.elapsedRealtime() - startedAt,
            )
        }

        // La tabla ARP se llena con los propios pings; se lee al terminar y se
        // reintenta un poco después para las entradas que aún no estén listas.
        val firstArpRead = arpTableReader.read()
        delay(ARP_RETRY_DELAY_MS)
        val secondArpRead = arpTableReader.read()
        val arpByIp = firstArpRead + secondArpRead

        val hosts = foundIps.keys.toList()

        onProgress(ScanProgress(ScanStage.NAMES, 0, hosts.size, hosts))
        val hostnames = resolveHostnames(hosts)

        onProgress(ScanProgress(ScanStage.SERVICES, 0, hosts.size, hosts))
        val (mdns, ssdp) = coroutineScope {
            val mdnsJob = async(Dispatchers.IO) { mdnsProbe.discover() }
            val ssdpJob = async(Dispatchers.IO) { ssdpProbe.discover() }
            mdnsJob.await() to ssdpJob.await()
        }
        onProgress(ScanProgress(ScanStage.SERVICES, hosts.size, hosts.size, hosts))

        // Los puertos tardan más: se prueban los primeros equipos encontrados.
        val portTargets = hosts.take(MAX_PORT_HOSTS)
        val ports = ConcurrentHashMap<String, PortResult>()
        val probed = AtomicInteger(0)
        coroutineScope {
            val semaphore = Semaphore(PORT_HOST_CONCURRENCY)
            portTargets
                .map { host ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            ensureActive()
                            ports[host] = portProbe.probe(host)
                            onProgress(
                                ScanProgress(
                                    stage = ScanStage.PORTS,
                                    scanned = probed.incrementAndGet(),
                                    total = portTargets.size,
                                    foundIps = hosts,
                                ),
                            )
                        }
                    }
                }
                .awaitAll()
        }

        val devices = hosts
            .map { ip ->
                val mac = normalizeMac(arpByIp[ip])
                val hostname = hostnames[ip]
                val vendor = ouiLookup.lookup(mac)
                val mdnsInfo = mdns[ip]
                val ssdpInfo = ssdp[ip]
                val portInfo = ports[ip] ?: PortResult()

                val hints = DeviceHints(
                    ip = ip,
                    mac = mac,
                    vendor = vendor,
                    hostname = hostname,
                    mdnsServices = mdnsInfo?.services.orEmpty(),
                    ssdpFriendlyName = ssdpInfo?.friendlyName,
                    ssdpDeviceType = ssdpInfo?.deviceType,
                    ssdpServer = ssdpInfo?.server,
                    httpServer = shortenServerHeader(portInfo.serverHeader),
                    openPorts = portInfo.openPorts,
                    isGateway = plan.gatewayIp == ip,
                )
                val identity = identifyDevice(hints)

                ScannedDevice(
                    ip = ip,
                    mac = mac,
                    hostname = hostname,
                    vendor = vendor,
                    kind = identity.kind,
                    reason = identity.reason,
                    name = mdnsInfo?.name ?: detectedName(hints),
                    mdnsServices = hints.mdnsServices.toList().sorted(),
                    openPorts = portInfo.openPorts.sorted(),
                    serverHeader = shortenServerHeader(portInfo.serverHeader),
                    responseTimeMs = foundIps[ip] ?: 0L,
                )
            }
            .sortedBy { device -> hostIndex[device.ip] ?: Int.MAX_VALUE }

        return ScanResult(
            devices = devices,
            durationMs = SystemClock.elapsedRealtime() - startedAt,
            macAvailable = devices.any { device -> device.mac != null },
        )
    }

    private fun ping(host: String): Long? = try {
        val address = InetAddress.getByName(host)
        val startedAt = SystemClock.elapsedRealtime()
        if (address.isReachable(PING_TIMEOUT_MS)) {
            SystemClock.elapsedRealtime() - startedAt
        } else {
            null
        }
    } catch (error: IOException) {
        null
    }

    private suspend fun resolveHostnames(hosts: List<String>): Map<String, String?> =
        coroutineScope {
            val semaphore = Semaphore(HOSTNAME_CONCURRENCY)
            hosts
                .map { host ->
                    async(Dispatchers.IO) {
                        val hostname = semaphore.withPermit { hostnameResolver.resolve(host) }
                        host to hostname
                    }
                }
                .awaitAll()
                .toMap()
        }

    private companion object {
        /** Pings simultáneos. */
        const val PING_CONCURRENCY = 32

        /** Resoluciones de nombre simultáneas. */
        const val HOSTNAME_CONCURRENCY = 16

        /** Equipos a los que se prueban los puertos. */
        const val MAX_PORT_HOSTS = 64

        /** Equipos con escaneo de puertos a la vez. */
        const val PORT_HOST_CONCURRENCY = 4

        /** Tiempo máximo por host; si no responde, se considera apagado. */
        const val PING_TIMEOUT_MS = 1000

        /** Espera antes de releer la tabla ARP. */
        const val ARP_RETRY_DELAY_MS = 300L
    }
}
