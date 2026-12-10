package com.alexandersv010.asvtools.feature.networktools.dns

import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.nio.charset.StandardCharsets

/** Tipos de registro que se pueden consultar. */
enum class DnsQueryType(val code: Int) {
    A(1),
    NS(2),
    CNAME(5),
    SOA(6),
    PTR(12),
    MX(15),
    TXT(16),
    AAAA(28);

    /** Si el tipo se consulta con un nombre invertido. */
    val isReverse: Boolean get() = this == PTR
}

/** Un registro de la respuesta. */
data class DnsRecord(
    val name: String,
    val type: DnsQueryType?,
    val ttlSeconds: Long,
    val value: String,
)

/** Respuesta DNS ya leída. */
data class DnsReply(
    val records: List<DnsRecord>,
    val rcode: Int,
)

/** Error de una consulta a un resolutor. */
enum class DnsLookupError { NO_RESPONSE, TIMEOUT, NXDOMAIN, SERVFAIL, EMPTY, INVALID }

/** Resultado de consultar un resolutor concreto. */
data class DnsLookupResult(
    val id: String,
    val label: String,
    val address: String,
    val records: List<DnsRecord> = emptyList(),
    val elapsedMs: Long = 0L,
    val error: DnsLookupError? = null,
) {
    val responded: Boolean get() = error == null
}

/** Marca de una fila de propagación. */
enum class PropagationStatus { MATCH, DIFFERENT, ERROR }

/** Fila de la tabla de propagación. */
data class PropagationRow(
    val result: DnsLookupResult,
    val values: List<String>,
    val status: PropagationStatus,
)

/** Resumen de la propagación: valores mayoritarios y filas. */
data class PropagationSummary(
    val rows: List<PropagationRow>,
    val majorityValues: List<String>,
    val majorityCount: Int,
    val responderCount: Int,
) {
    val agreeingCount: Int get() = rows.count { row -> row.status == PropagationStatus.MATCH }
}

/**
 * Lógica pura de las consultas DNS.
 *
 * Construye el paquete, lo parsea con compresión de nombres, invierte las IP
 * para PTR y agrupa los valores para decidir la mayoría. Sin Android.
 */
object DnsLookupMath {

    private val DOMAIN = Regex(
        """^(?=.{1,253}$)([a-zA-Z0-9_]([a-zA-Z0-9_-]{0,61}[a-zA-Z0-9_])?\.)*[a-zA-Z0-9_]([a-zA-Z0-9_-]{0,61}[a-zA-Z0-9_])?$""",
    )

    /** Consulta con recursión deseada para un nombre ya preparado. */
    fun buildQuery(name: String, type: DnsQueryType, id: Int): ByteArray {
        val labels = name.trim('.').split('.').filter { label -> label.isNotBlank() }
        require(labels.isNotEmpty()) { "Nombre vacío" }
        require(labels.all { label -> label.length in 1..63 }) { "Etiqueta demasiado larga" }

        val output = ByteArrayOutputStream()
        writeU16(output, id)
        writeU16(output, 0x0100)
        writeU16(output, 1)
        writeU16(output, 0)
        writeU16(output, 0)
        writeU16(output, 0)

        labels.forEach { label ->
            val bytes = label.toByteArray(StandardCharsets.US_ASCII)
            output.write(bytes.size)
            output.write(bytes)
        }
        output.write(0)
        writeU16(output, type.code)
        writeU16(output, 1)

        return output.toByteArray()
    }

    /** Nombre que se consulta: el dominio o la IP invertida para PTR. */
    fun queryName(input: String, type: DnsQueryType): String? {
        val clean = input.trim()
        if (clean.isEmpty()) return null
        if (type.isReverse) return reverseName(clean)
        return normalizeName(clean)?.takeIf { name -> isValidName(name) }
    }

    /** IP → nombre inverso de PTR (`in-addr.arpa` o `ip6.arpa`). */
    fun reverseName(ip: String): String? {
        if (isIpv4(ip)) {
            val parts = ip.trim().split('.')
            if (parts.size != 4) return null
            return parts.reversed().joinToString(".") + ".in-addr.arpa"
        }

        val bytes = ipv6Bytes(ip) ?: return null
        val nibbles = buildString {
            bytes.forEach { byte ->
                append(HEX[(byte.toInt() shr 4) and 0x0F])
                append('.')
                append(HEX[byte.toInt() and 0x0F])
                append('.')
            }
        }
        return nibbles.trimEnd('.').split('.').reversed().joinToString(".") + ".ip6.arpa"
    }

    /** Parsea la respuesta; null si no es una respuesta válida para ese id. */
    fun parseReply(packet: ByteArray, length: Int, expectedId: Int): DnsReply? {
        if (length < HEADER_SIZE || length > packet.size) return null
        val data = packet.copyOf(length)
        val id = readU16(data, 0)
        if (id != expectedId) return null

        val flags = readU16(data, 2)
        if (flags and 0x8000 == 0) return null
        val rcode = flags and 0x000F

        val questionCount = readU16(data, 4)
        val answerCount = readU16(data, 6)
        if (answerCount <= 0) return DnsReply(records = emptyList(), rcode = rcode)

        var offset = HEADER_SIZE
        repeat(questionCount) {
            offset = skipName(data, offset) ?: return DnsReply(emptyList(), rcode)
            offset += 4
        }

        val records = mutableListOf<DnsRecord>()
        repeat(answerCount) {
            val nameResult = readName(data, offset) ?: return DnsReply(records, rcode)
            offset = nameResult.second
            if (offset + 10 > data.size) return DnsReply(records, rcode)

            val typeCode = readU16(data, offset)
            val ttl = readU32(data, offset + 4)
            val dataLength = readU16(data, offset + 8)
            val dataStart = offset + 10
            val dataEnd = dataStart + dataLength
            if (dataEnd > data.size) return DnsReply(records, rcode)

            val type = DnsQueryType.entries.firstOrNull { entry -> entry.code == typeCode }
            val value = when (type) {
                DnsQueryType.A -> ipv4Text(data, dataStart, dataLength)
                DnsQueryType.AAAA -> ipv6Text(data, dataStart, dataLength)
                DnsQueryType.NS, DnsQueryType.CNAME, DnsQueryType.PTR ->
                    readName(data, dataStart)?.first

                DnsQueryType.MX -> {
                    val preference = readU16(data, dataStart)
                    val exchange = readName(data, dataStart + 2)?.first
                    if (exchange == null) null else "$preference $exchange"
                }

                DnsQueryType.TXT -> txtText(data, dataStart, dataEnd)
                DnsQueryType.SOA -> soaText(data, dataStart, dataEnd)
                null -> null
            }

            if (value != null) {
                records.add(
                    DnsRecord(
                        name = nameResult.first,
                        type = type,
                        ttlSeconds = ttl,
                        value = value,
                    ),
                )
            }
            offset = dataEnd
        }

        return DnsReply(records = records, rcode = rcode)
    }

    /** Agrupa los valores de todos los resolutores y decide la mayoría. */
    fun propagation(results: List<DnsLookupResult>): PropagationSummary {
        val responders = results.filter { result ->
            result.error == null && result.records.isNotEmpty()
        }

        val groups = LinkedHashMap<String, MutableList<DnsLookupResult>>()
        responders.forEach { result ->
            val key = comparisonKey(result.records.map { record -> record.value })
            groups.getOrPut(key) { mutableListOf() }.add(result)
        }

        val winner = groups.maxByOrNull { entry -> entry.value.size }
        val majorityValues = winner?.key
            ?.split('|')
            ?.filter { value -> value.isNotEmpty() }
            ?: emptyList()

        val rows = results.map { result ->
            val values = normalizeValues(result.records.map { record -> record.value })
            val status = when {
                result.error != null || result.records.isEmpty() -> PropagationStatus.ERROR
                comparisonKey(result.records.map { record -> record.value }) == winner?.key ->
                    PropagationStatus.MATCH

                else -> PropagationStatus.DIFFERENT
            }
            PropagationRow(result = result, values = values, status = status)
        }

        return PropagationSummary(
            rows = rows,
            majorityValues = majorityValues,
            majorityCount = winner?.value?.size ?: 0,
            responderCount = responders.size,
        )
    }

    /** Normaliza un valor para comparar: sin punto final y en minúsculas. */
    fun normalizeValue(value: String): String =
        value.trim().trimEnd('.').lowercase()

    /** TTL corto y legible. */
    fun formatTtl(seconds: Long): String = when {
        seconds < 60 -> "$seconds s"
        seconds < 3_600 -> "${seconds / 60} min"
        seconds < 86_400 -> "${seconds / 3_600} h"
        else -> "${seconds / 86_400} d"
    }

    fun isValidName(name: String): Boolean {
        val clean = name.trim().trimEnd('.')
        if (clean.isEmpty() || clean.length > 253) return false
        return DOMAIN.matches(clean) && clean.split('.').all { label ->
            label.isNotEmpty() && label.length <= 63
        }
    }

    private fun normalizeName(name: String): String? {
        val clean = name.trim().trimEnd('.').lowercase()
        return clean.takeIf { value -> value.isNotEmpty() }
    }

    private fun normalizeValues(values: List<String>): List<String> =
        values.map { value -> normalizeValue(value) }.sorted()

    private fun comparisonKey(values: List<String>): String =
        normalizeValues(values).joinToString("|")

    private fun ipv4Text(data: ByteArray, start: Int, length: Int): String? {
        if (length != 4 || start + 4 > data.size) return null
        return (0 until 4).joinToString(".") { index -> (data[start + index].toInt() and 0xFF).toString() }
    }

    private fun ipv6Text(data: ByteArray, start: Int, length: Int): String? {
        if (length != 16 || start + 16 > data.size) return null
        val bytes = data.copyOfRange(start, start + 16)
        return runCatching { InetAddress.getByAddress(bytes).hostAddress }.getOrNull()
    }

    private fun txtText(data: ByteArray, start: Int, end: Int): String? {
        val parts = mutableListOf<String>()
        var offset = start
        while (offset < end) {
            val size = data[offset].toInt() and 0xFF
            offset++
            if (offset + size > end) break
            parts.add(String(data, offset, size, StandardCharsets.UTF_8))
            offset += size
        }
        return parts.joinToString(" ").takeIf { text -> text.isNotEmpty() }
    }

    private fun soaText(data: ByteArray, start: Int, end: Int): String? {
        val primary = readName(data, start)?.let { result -> result.first to result.second } ?: return null
        val mailbox = readName(data, primary.second) ?: return null

        var offset = mailbox.second
        val numbers = mutableListOf<Long>()
        repeat(5) {
            if (offset + 4 > end) return null
            numbers.add(readU32(data, offset))
            offset += 4
        }

        return "${primary.first} ${mailbox.first} " +
            "serial ${numbers[0]} refresh ${numbers[1]} retry ${numbers[2]} " +
            "expire ${numbers[3]} min ${numbers[4]}"
    }

    /** Lee un nombre con compresión; devuelve el texto y el offset siguiente. */
    private fun readName(data: ByteArray, start: Int): Pair<String, Int>? {
        val labels = mutableListOf<String>()
        var offset = start
        var next = start
        var jumps = 0
        var jumped = false

        while (offset < data.size) {
            val size = data[offset].toInt() and 0xFF
            if (size == 0) {
                offset++
                if (!jumped) next = offset
                return labels.joinToString(".") to next
            }
            if (size and 0xC0 == 0xC0) {
                if (offset + 1 >= data.size) return null
                val pointer = ((size and 0x3F) shl 8) or (data[offset + 1].toInt() and 0xFF)
                if (!jumped) {
                    next = offset + 2
                    jumped = true
                }
                if (pointer >= data.size || jumps++ > 20) return null
                offset = pointer
                continue
            }
            if (offset + 1 + size > data.size) return null
            labels.add(String(data, offset + 1, size, StandardCharsets.US_ASCII))
            offset += 1 + size
            if (!jumped) next = offset
        }
        return null
    }

    private fun skipName(data: ByteArray, start: Int): Int? {
        var offset = start
        while (offset < data.size) {
            val size = data[offset].toInt() and 0xFF
            if (size == 0) return offset + 1
            if (size and 0xC0 == 0xC0) return offset + 2
            offset += 1 + size
        }
        return null
    }

    private fun isIpv4(text: String): Boolean {
        val parts = text.trim().split('.')
        return parts.size == 4 && parts.all { part ->
            val value = part.toIntOrNull()
            value != null && value in 0..255
        }
    }

    private fun ipv6Bytes(text: String): ByteArray? = runCatching {
        val address = InetAddress.getByName(text.trim())
        val bytes = address.address
        if (bytes.size == 16) bytes else null
    }.getOrNull()

    private fun writeU16(output: ByteArrayOutputStream, value: Int) {
        output.write((value ushr 8) and 0xFF)
        output.write(value and 0xFF)
    }

    private fun readU16(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

    private fun readU32(data: ByteArray, offset: Int): Long =
        ((data[offset].toLong() and 0xFF) shl 24) or
            ((data[offset + 1].toLong() and 0xFF) shl 16) or
            ((data[offset + 2].toLong() and 0xFF) shl 8) or
            (data[offset + 3].toLong() and 0xFF)

    private const val HEADER_SIZE = 12
    private const val HEX = "0123456789abcdef"
}
