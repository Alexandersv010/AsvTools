package com.alexandersv010.asvtools.feature.networktools.dns

import com.alexandersv010.asvtools.feature.networktools.dnstest.DnsSystemProvider
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** Resolutor al que se puede preguntar. */
data class DnsTarget(
    val id: String,
    val label: String,
    val address: String,
)

/**
 * Consultas DNS por UDP/53 a resolutores públicos y al de la red.
 *
 * No usa servicios web ni claves: cada consulta es un paquete DNS normal y
 * solo envía el nombre y el tipo pedidos. Si un resolutor no responde en
 * [TIMEOUT_MS], su fila queda con error y el resto sigue.
 */
@Singleton
class DnsLookupClient @Inject constructor(
    private val systemProvider: DnsSystemProvider,
) {

    /** Cloudflare, Google, Quad9, OpenDNS y el DNS de la red, sin repetir IPs. */
    suspend fun targets(): List<DnsTarget> {
        val public = PUBLIC_TARGETS
        val used = public.map { target -> target.address }.toMutableSet()

        val system = systemProvider.read().servers
            .mapNotNull { resolver -> resolver.address }
            .distinct()
            .filter { address -> used.add(address) }
            .take(2)
            .mapIndexed { index, address ->
                DnsTarget(
                    id = "system:$address",
                    label = "Red ${index + 1}",
                    address = address,
                )
            }

        return public + system
    }

    /** Consulta todos los resolutores en paralelo. */
    suspend fun queryAll(name: String, type: DnsQueryType): List<DnsLookupResult> {
        val targets = targets()

        return coroutineScope {
            targets.map { target ->
                async(Dispatchers.IO) { query(target, name, type) }
            }.awaitAll()
        }
    }

    /** Una consulta a un resolutor. */
    suspend fun query(
        target: DnsTarget,
        name: String,
        type: DnsQueryType,
    ): DnsLookupResult = withContext(Dispatchers.IO) {
        val id = Random.nextInt(0, 65_536)
        val query = runCatching { DnsLookupMath.buildQuery(name, type, id) }.getOrNull()
            ?: return@withContext failure(target, DnsLookupError.INVALID)

        val startedAt = System.nanoTime()
        try {
            DatagramSocket().use { socket ->
                socket.soTimeout = TIMEOUT_MS
                val server = InetAddress.getByName(target.address)
                socket.send(DatagramPacket(query, query.size, server, DNS_PORT))

                val buffer = ByteArray(MAX_RESPONSE_BYTES)
                val response = DatagramPacket(buffer, buffer.size)
                socket.receive(response)

                val elapsed = elapsedMillis(startedAt)
                val reply = DnsLookupMath.parseReply(response.data, response.length, id)
                    ?: return@withContext failure(target, DnsLookupError.NO_RESPONSE, elapsed)

                val error = when {
                    reply.rcode == 3 -> DnsLookupError.NXDOMAIN
                    reply.rcode == 2 -> DnsLookupError.SERVFAIL
                    reply.rcode != 0 -> DnsLookupError.NO_RESPONSE
                    reply.records.isEmpty() -> DnsLookupError.EMPTY
                    else -> null
                }

                DnsLookupResult(
                    id = target.id,
                    label = target.label,
                    address = target.address,
                    records = reply.records,
                    elapsedMs = elapsed,
                    error = error,
                )
            }
        } catch (_: SocketTimeoutException) {
            failure(target, DnsLookupError.TIMEOUT, elapsedMillis(startedAt))
        } catch (_: Exception) {
            failure(target, DnsLookupError.NO_RESPONSE, elapsedMillis(startedAt))
        }
    }

    private fun failure(
        target: DnsTarget,
        error: DnsLookupError,
        elapsedMs: Long = 0L,
    ) = DnsLookupResult(
        id = target.id,
        label = target.label,
        address = target.address,
        elapsedMs = elapsedMs,
        error = error,
    )

    private fun elapsedMillis(startedAt: Long): Long =
        ((System.nanoTime() - startedAt) / 1_000_000L).coerceAtLeast(0L)

    private companion object {
        const val DNS_PORT = 53
        const val TIMEOUT_MS = 2_500
        const val MAX_RESPONSE_BYTES = 4_096

        val PUBLIC_TARGETS = listOf(
            DnsTarget("cloudflare", "Cloudflare", "1.1.1.1"),
            DnsTarget("google", "Google", "8.8.8.8"),
            DnsTarget("quad9", "Quad9", "9.9.9.9"),
            DnsTarget("opendns", "OpenDNS", "208.67.222.222"),
        )
    }
}
