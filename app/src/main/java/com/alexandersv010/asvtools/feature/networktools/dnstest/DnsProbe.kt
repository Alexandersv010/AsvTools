package com.alexandersv010.asvtools.feature.networktools.dnstest

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.HttpsURLConnection
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Consulta A contra un resolutor.
 *
 * UDP/53 y DoH usan el mismo mensaje DNS binario y un timeout de 2 s. Cada
 * análisis hace tres intentos con dominios populares distintos; las consultas
 * que fallan se cuentan, no se reintentan en el mismo dominio.
 */
@Singleton
class DnsProbe @Inject constructor() {

    suspend fun probe(
        resolver: DnsResolver,
        domains: List<String>,
    ): DnsResult = withContext(Dispatchers.IO) {
        val latencies = mutableListOf<Long>()
        val allAddresses = mutableSetOf<String>()
        var failures = 0

        domains.forEach { domain ->
            currentCoroutineContext().ensureActive()
            val answer = queryOnceInternal(resolver = resolver, domain = domain)
            if (answer == null || answer.addresses.isEmpty()) {
                failures++
            } else {
                latencies.add(answer.latencyMs)
                allAddresses.addAll(answer.addresses)
            }
        }

        val average = latencies.takeIf { values -> values.isNotEmpty() }?.average()
        val min = latencies.minOrNull()
        val p95 = percentile95(latencies)

        DnsResult(
            resolver = resolver,
            averageMs = average,
            minMs = min,
            p95Ms = p95,
            failures = failures,
            attempts = domains.size,
            addresses = allAddresses,
        )
    }

    /** Una única consulta para el control de secuestro; no entra en las medias. */
    internal suspend fun queryOnce(
        resolver: DnsResolver,
        domain: String,
    ): DnsAnswer? = withContext(Dispatchers.IO) {
        queryOnceInternal(resolver = resolver, domain = domain)
    }

    private fun queryOnceInternal(resolver: DnsResolver, domain: String): DnsAnswer? =
        when (resolver.transport) {
            DnsResolverTransport.UDP -> queryUdp(resolver = resolver, domain = domain)
            DnsResolverTransport.DOH -> queryDoh(resolver = resolver, domain = domain)
        }

    private fun queryUdp(resolver: DnsResolver, domain: String): DnsAnswer? {
        val id = Random.nextInt(0, 65_536)
        val query = DnsWire.buildQuery(domain = domain, id = id)
        val startedAt = System.nanoTime()

        return try {
            val server = InetAddress.getByName(resolver.endpointLabel)
            DatagramSocket().use { socket ->
                socket.soTimeout = TIMEOUT_MS
                socket.send(DatagramPacket(query, query.size, server, DNS_PORT))

                val buffer = ByteArray(MAX_UDP_RESPONSE_BYTES)
                val response = DatagramPacket(buffer, buffer.size)
                socket.receive(response)

                val addresses = DnsWire.parseARecords(
                    packet = response.data,
                    length = response.length,
                    expectedId = id,
                )
                if (addresses.isEmpty()) {
                    null
                } else {
                    DnsAnswer(
                        latencyMs = elapsedMillis(startedAt),
                        addresses = addresses,
                    )
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

    private fun queryDoh(resolver: DnsResolver, domain: String): DnsAnswer? {
        val url = resolver.dohUrl ?: return null
        val id = Random.nextInt(0, 65_536)
        val query = DnsWire.buildQuery(domain = domain, id = id)
        val startedAt = System.nanoTime()
        var connection: HttpsURLConnection? = null

        return try {
            val http = (URL(url).openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                useCaches = false
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setFixedLengthStreamingMode(query.size)
                setRequestProperty("Content-Type", "application/dns-message")
                setRequestProperty("Accept", "application/dns-message")
            }
            connection = http

            http.outputStream.use { output -> output.write(query) }
            if (http.responseCode != 200) return null

            val response = http.inputStream.use { input -> input.readBytes() }
            val addresses = DnsWire.parseARecords(
                packet = response,
                length = response.size,
                expectedId = id,
            )
            if (addresses.isEmpty()) {
                null
            } else {
                DnsAnswer(
                    latencyMs = elapsedMillis(startedAt),
                    addresses = addresses,
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun elapsedMillis(startedAt: Long): Long =
        ((System.nanoTime() - startedAt) / 1_000_000L).coerceAtLeast(0L)

    private fun percentile95(values: List<Long>): Long? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val index = ((sorted.size - 1) * 0.95)
            .roundToInt()
            .coerceIn(0, sorted.lastIndex)
        return sorted[index]
    }

    private companion object {
        const val DNS_PORT = 53
        const val TIMEOUT_MS = 2_000
        const val MAX_UDP_RESPONSE_BYTES = 4_096
    }
}
