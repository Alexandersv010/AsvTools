package com.alexandersv010.asvtools.feature.networkscan

import android.os.SystemClock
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
 * Escaneo de la red local tipo ping sweep.
 *
 * Prueba host por host con `InetAddress.isReachable` en paralelo, pero como
 * mucho [PING_CONCURRENCY] a la vez para no saturar la red ni agotar los
 * sockets. Todo el trabajo corre en `Dispatchers.IO`; el progreso se avisa
 * desde ahí, así que el ViewModel debe actualizar estado de forma segura.
 */
@Singleton
class NetworkScanner @Inject constructor(
    private val arpTableReader: ArpTableReader,
    private val hostnameResolver: HostnameResolver,
    private val ouiLookup: OuiLookup,
    private val deviceTypeClassifier: DeviceTypeClassifier,
) {

    suspend fun scan(plan: ScanPlan, onProgress: (ScanProgress) -> Unit): ScanResult {
        val startedAt = SystemClock.elapsedRealtime()
        val foundIps = ConcurrentHashMap<String, Long>()
        val scanned = AtomicInteger(0)
        val hostIndex = plan.hosts
            .withIndex()
            .associate { entry -> entry.value to entry.index }
        val total = plan.hosts.size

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

        val hostnames = resolveHostnames(foundIps.keys.toList())

        val devices = foundIps.entries
            .map { (ip, responseTimeMs) ->
                val mac = arpByIp[ip]
                val vendor = ouiLookup.lookup(mac)
                val hostname = hostnames[ip]
                ScannedDevice(
                    ip = ip,
                    mac = mac,
                    hostname = hostname,
                    vendor = vendor,
                    deviceType = deviceTypeClassifier.classify(
                        ip = ip,
                        gatewayIp = plan.gatewayIp,
                        hostname = hostname,
                        vendor = vendor,
                    ),
                    responseTimeMs = responseTimeMs,
                )
            }
            .sortedBy { device -> hostIndex[device.ip] ?: Int.MAX_VALUE }

        return ScanResult(
            devices = devices,
            durationMs = SystemClock.elapsedRealtime() - startedAt,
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

        /** Tiempo máximo por host; si no responde, se considera apagado. */
        const val PING_TIMEOUT_MS = 1000

        /** Espera antes de releer la tabla ARP. */
        const val ARP_RETRY_DELAY_MS = 300L
    }
}
