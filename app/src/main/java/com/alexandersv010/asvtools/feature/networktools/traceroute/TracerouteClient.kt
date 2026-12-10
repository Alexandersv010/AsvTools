package com.alexandersv010.asvtools.feature.networktools.traceroute

import android.os.Build
import android.os.SystemClock
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructCmsghdr
import android.system.StructMsghdr
import android.system.StructPollfd
import androidx.annotation.RequiresApi
import java.io.FileDescriptor
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.UnknownHostException
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** El sistema no deja abrir el socket ICMP sin privilegios. */
class IcmpUnavailableException : Exception("Sin socket ICMP sin privilegios")

/**
 * Traceroute y MTU con ICMP sin root.
 *
 * Usa un «ping socket» de Linux (`SOCK_DGRAM` + `IPPROTO_ICMP`) a través de
 * [Os]. Cada sondeo lleva un TTL creciente: el router que lo descarta responde
 * «tiempo excedido» y el kernel deja esa respuesta en la cola de errores del
 * socket. Se lee con `recvmsg(MSG_ERRQUEUE)` y se saca la IP del router. Cuando
 * el destino contesta el eco, el salto se marca alcanzado.
 *
 * Límites: el eco va solo por IPv4; la cola de errores necesita Android 12
 * (API 31), así que antes solo se puede saber si el destino responde; si la red
 * filtra ICMP, los saltos salen sin respuesta; y si el fabricante cierra
 * `ping_group_range`, no hay socket y se avisa.
 */
@Singleton
class TracerouteClient @Inject constructor() {

    /** Recorre los saltos; [onHop] recibe cada uno según se mide. */
    suspend fun trace(
        host: String,
        maxHops: Int,
        onHop: (TracerouteHop) -> Unit,
    ): TraceSummary = withContext(Dispatchers.IO) {
        val limit = TracerouteMath.clampMaxHops(maxHops)
        val address = resolveIpv4(host)
        val hops = mutableListOf<TracerouteHop>()
        val startedAt = SystemClock.elapsedRealtime()

        val fd = openPingSocket()
        try {
            for (ttl in 1..limit) {
                currentCoroutineContext().ensureActive()
                if (SystemClock.elapsedRealtime() - startedAt > TOTAL_BUDGET_MS) break

                val hop = probe(fd, address, ttl)
                hops.add(hop)
                onHop(hop)
                if (hop.status == HopStatus.REACHED) break
            }
        } finally {
            closeQuietly(fd)
        }

        TracerouteMath.summary(hops, limit)
    }

    /**
     * Estima el MTU del camino con el bit de no fragmentar.
     *
     * Pone `IP_MTU_DISCOVER` en «no fragmentar»: el kernel rechaza con EMSGSIZE
     * lo que no cabe en el MTU que conoce. Se baja desde 1500 bytes con una
     * búsqueda binaria. Es una estimación: si nadie informa al kernel del MTU
     * real, el resultado coincide con el de la interfaz del móvil.
     */
    suspend fun estimateMtu(host: String): MtuEstimate = withContext(Dispatchers.IO) {
        val address = resolveIpv4(host)
        val fd = openPingSocket()

        try {
            Os.setsockoptInt(fd, OsConstants.IPPROTO_IP, IP_MTU_DISCOVER, IP_PMTUDISC_DO)

            if (canSend(fd, address, TracerouteMath.MTU_MAX)) {
                return@withContext MtuEstimate(
                    maxPayloadBytes = TracerouteMath.MTU_MAX,
                    atLeastMaximum = true,
                    testedUpTo = TracerouteMath.MTU_MAX,
                )
            }

            var low = TracerouteMath.MTU_MIN
            var high = TracerouteMath.MTU_MAX - 1
            var best: Int? = null

            while (true) {
                val middle = TracerouteMath.nextMtuProbe(low, high) ?: break
                currentCoroutineContext().ensureActive()
                if (canSend(fd, address, middle)) {
                    best = middle
                    low = middle + 1
                } else {
                    high = middle - 1
                }
            }

            MtuEstimate(
                maxPayloadBytes = best,
                atLeastMaximum = false,
                testedUpTo = TracerouteMath.MTU_MAX,
            )
        } finally {
            closeQuietly(fd)
        }
    }

    private fun probe(fd: FileDescriptor, address: InetAddress, ttl: Int): TracerouteHop {
        Os.setsockoptInt(fd, OsConstants.IPPROTO_IP, OsConstants.IP_TTL, ttl)

        val packet = echoRequest(sequence = ttl, size = ECHO_BYTES)
        val startedAt = SystemClock.elapsedRealtime()

        val sent = try {
            Os.sendto(fd, packet, 0, packet.size, 0, InetSocketAddress(address, 0))
            true
        } catch (_: ErrnoException) {
            false
        }
        if (!sent) return TracerouteHop(ttl, null, null, HopStatus.NO_ANSWER)

        val deadline = startedAt + PROBE_TIMEOUT_MS
        var now = startedAt

        while (now < deadline) {
            val slice = (deadline - now).coerceAtMost(POLL_SLICE_MS).toInt().coerceAtLeast(1)
            val ready = try {
                val pollFd = StructPollfd().apply {
                    this.fd = fd
                    events = OsConstants.POLLIN.toShort()
                    revents = 0
                }
                Os.poll(arrayOf(pollFd), slice)
            } catch (_: ErrnoException) {
                0
            }

            if (ready > 0 && receiveEcho(fd, ttl)) {
                return TracerouteHop(
                    number = ttl,
                    address = address.hostAddress,
                    latencyMs = SystemClock.elapsedRealtime() - startedAt,
                    status = HopStatus.REACHED,
                )
            }

            val hopAddress = readErrorQueue(fd)
            if (hopAddress != null) {
                return TracerouteHop(
                    number = ttl,
                    address = hopAddress,
                    latencyMs = SystemClock.elapsedRealtime() - startedAt,
                    status = HopStatus.NO_ANSWER,
                )
            }

            now = SystemClock.elapsedRealtime()
        }

        return TracerouteHop(
            number = ttl,
            address = null,
            latencyMs = null,
            status = HopStatus.NO_ANSWER,
        )
    }

    /** true si hay un eco de respuesta con nuestra secuencia. */
    private fun receiveEcho(fd: FileDescriptor, sequence: Int): Boolean {
        val buffer = ByteArray(MAX_PACKET_BYTES)
        val read = try {
            Os.recvfrom(fd, buffer, 0, buffer.size, 0, null)
        } catch (_: ErrnoException) {
            return false
        }
        if (read < 8) return false
        val type = buffer[0].toInt() and 0xFF
        val replySequence = ((buffer[6].toInt() and 0xFF) shl 8) or (buffer[7].toInt() and 0xFF)
        return type == ICMP_ECHO_REPLY && replySequence == sequence
    }

    /**
     * Lee la cola de errores y devuelve la IP del router que avisó.
     *
     * Solo en Android 12 o superior y si la clase de control message existe.
     */
    private fun readErrorQueue(fd: FileDescriptor): String? {
        if (!supportsErrorQueue) return null
        return try {
            readErrorQueueApi31(fd)
        } catch (_: ErrnoException) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun readErrorQueueApi31(fd: FileDescriptor): String? {
        val buffer = ByteBuffer.allocate(MAX_PACKET_BYTES)
        val control = arrayOf(StructCmsghdr(OsConstants.IPPROTO_IP, IP_RECVERR, ByteArray(512)))
        val message = StructMsghdr(null, arrayOf(buffer), control, 0)
        Os.recvmsg(fd, message, MSG_ERRQUEUE)

        for (cmsg in message.msg_control ?: emptyArray()) {
            if (cmsg.cmsg_level != OsConstants.IPPROTO_IP || cmsg.cmsg_type != IP_RECVERR) continue
            val data = cmsg.cmsg_data ?: continue
            if (data.size < 24) continue
            // sock_extended_err: origen en el byte 4, tipo ICMP en el 5 y la
            // dirección IPv4 del router en los bytes 20 a 23.
            if ((data[4].toInt() and 0xFF) != SO_EE_ORIGIN_ICMP) continue
            val icmpType = data[5].toInt() and 0xFF
            if (icmpType != ICMP_TIME_EXCEEDED && icmpType != ICMP_DEST_UNREACH) continue
            return (0 until 4).joinToString(".") { index ->
                (data[20 + index].toInt() and 0xFF).toString()
            }
        }
        return null
    }

    private fun canSend(fd: FileDescriptor, address: InetAddress, packetSize: Int): Boolean {
        val payload = (packetSize - IPV4_ICMP_HEADERS).coerceAtLeast(8)
        return try {
            val packet = echoRequest(sequence = 1, size = payload)
            Os.sendto(fd, packet, 0, packet.size, 0, InetSocketAddress(address, 0))
            true
        } catch (_: ErrnoException) {
            false
        }
    }

    private fun openPingSocket(): FileDescriptor = try {
        Os.socket(OsConstants.AF_INET, OsConstants.SOCK_DGRAM, OsConstants.IPPROTO_ICMP).also { fd ->
            Os.setsockoptInt(fd, OsConstants.IPPROTO_IP, IP_RECVERR, 1)
        }
    } catch (_: ErrnoException) {
        throw IcmpUnavailableException()
    }

    private fun resolveIpv4(host: String): InetAddress {
        val addresses = InetAddress.getAllByName(host)
        return addresses.firstOrNull { address -> address is Inet4Address }
            ?: throw UnknownHostException(host)
    }

    /** Eco ICMP con secuencia; el kernel pone el identificador y el checksum. */
    private fun echoRequest(sequence: Int, size: Int): ByteArray {
        val packet = ByteArray(size.coerceAtLeast(8))
        packet[0] = ICMP_ECHO_REQUEST.toByte()
        packet[1] = 0
        packet[4] = ((sequence shr 8) and 0xFF).toByte()
        packet[5] = (sequence and 0xFF).toByte()
        for (index in 8 until packet.size) {
            packet[index] = (index + sequence).toByte()
        }
        return packet
    }

    private fun closeQuietly(fd: FileDescriptor) {
        runCatching { Os.close(fd) }
    }

    private val supportsErrorQueue: Boolean by lazy {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            false
        } else {
            runCatching { Class.forName("android.system.StructMsghdr") }.isSuccess
        }
    }

    private companion object {
        const val PROBE_TIMEOUT_MS = 1_200L
        const val POLL_SLICE_MS = 150L
        const val TOTAL_BUDGET_MS = 40_000L
        const val MAX_PACKET_BYTES = 1_500
        const val ECHO_BYTES = 32
        const val IPV4_ICMP_HEADERS = 28

        const val ICMP_ECHO_REPLY = 0
        const val ICMP_ECHO_REQUEST = 8
        const val ICMP_DEST_UNREACH = 3
        const val ICMP_TIME_EXCEEDED = 11
        const val SO_EE_ORIGIN_ICMP = 2

        // Valores de Linux que OsConstants no expone.
        const val IP_RECVERR = 11
        const val IP_MTU_DISCOVER = 10
        const val IP_PMTUDISC_DO = 2
        const val MSG_ERRQUEUE = 0x2000
    }
}
