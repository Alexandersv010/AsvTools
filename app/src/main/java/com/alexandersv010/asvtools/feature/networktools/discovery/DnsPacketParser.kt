package com.alexandersv010.asvtools.feature.networktools.discovery

import java.nio.charset.StandardCharsets

/** Un registro DNS ya parseado. */
data class DnsRecord(
    val name: String,
    val type: Int,
    val data: DnsRecordData,
)

/** Contenido útil de un registro DNS. */
sealed interface DnsRecordData {
    data class Ptr(val target: String) : DnsRecordData
    data class Srv(
        val priority: Int,
        val weight: Int,
        val port: Int,
        val target: String,
    ) : DnsRecordData

    data class Txt(val values: Map<String, String>) : DnsRecordData
    data class A(val address: String) : DnsRecordData
    data object Unknown : DnsRecordData
}

/**
 * Parser de paquetes DNS-SD.
 *
 * Lee la cabecera, las preguntas y las tres secciones de respuesta, sigue los
 * punteros de compresión de nombres y entiende PTR, SRV, TXT y A. Un paquete
 * mal formado devuelve una lista vacía: el descubrimiento no se cae por una
 * respuesta rota.
 */
object DnsPacketParser {

    const val TYPE_A = 1
    const val TYPE_PTR = 12
    const val TYPE_TXT = 16
    const val TYPE_SRV = 33

    fun parse(packet: ByteArray): List<DnsRecord> {
        if (packet.size < DNS_HEADER_SIZE) return emptyList()

        return try {
            val questionCount = readU16(packet, 4)
            val answerCount = readU16(packet, 6)
            val authorityCount = readU16(packet, 8)
            val additionalCount = readU16(packet, 10)

            if (questionCount > MAX_SECTION_ENTRIES ||
                answerCount > MAX_SECTION_ENTRIES ||
                authorityCount > MAX_SECTION_ENTRIES ||
                additionalCount > MAX_SECTION_ENTRIES
            ) {
                return emptyList()
            }

            var offset = DNS_HEADER_SIZE
            repeat(questionCount) {
                val name = readName(packet, offset, packet.size)
                offset = name.nextOffset + 4
                if (offset > packet.size) throw DnsFormatException()
            }

            val records = mutableListOf<DnsRecord>()
            repeat(answerCount) { offset = readRecord(packet, offset, records) }
            repeat(authorityCount) { offset = readRecord(packet, offset, records) }
            repeat(additionalCount) { offset = readRecord(packet, offset, records) }
            records
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun readRecord(
        packet: ByteArray,
        offset: Int,
        records: MutableList<DnsRecord>,
    ): Int {
        val name = readName(packet, offset, packet.size)
        var cursor = name.nextOffset
        if (cursor + 10 > packet.size) throw DnsFormatException()

        val type = readU16(packet, cursor)
        val recordClass = readU16(packet, cursor + 2)
        readU32(packet, cursor + 4)
        val dataLength = readU16(packet, cursor + 8)
        val dataStart = cursor + 10
        val dataEnd = dataStart + dataLength
        if (dataEnd > packet.size) throw DnsFormatException()

        val data = when {
            type == TYPE_A && dataLength == 4 -> DnsRecordData.A(
                address = "${packet[dataStart].toInt() and 0xff}." +
                    "${packet[dataStart + 1].toInt() and 0xff}." +
                    "${packet[dataStart + 2].toInt() and 0xff}." +
                    "${packet[dataStart + 3].toInt() and 0xff}",
            )

            type == TYPE_PTR -> {
                val target = readName(packet, dataStart, dataEnd).name
                DnsRecordData.Ptr(target = target)
            }

            type == TYPE_SRV && dataLength >= 7 -> {
                val priority = readU16(packet, dataStart)
                val weight = readU16(packet, dataStart + 2)
                val port = readU16(packet, dataStart + 4)
                val target = readName(packet, dataStart + 6, dataEnd).name
                DnsRecordData.Srv(
                    priority = priority,
                    weight = weight,
                    port = port,
                    target = target,
                )
            }

            type == TYPE_TXT -> DnsRecordData.Txt(
                values = parseTxt(packet, dataStart, dataEnd),
            )

            else -> DnsRecordData.Unknown
        }

        records.add(
            DnsRecord(
                name = name.name,
                type = type,
                data = data,
            ),
        )
        cursor = dataEnd

        // La clase se lee para avanzar, aunque el descubrimiento no la use.
        @Suppress("UNUSED_VARIABLE")
        val unusedClass = recordClass
        return cursor
    }

    private fun parseTxt(packet: ByteArray, start: Int, end: Int): Map<String, String> {
        val values = linkedMapOf<String, String>()
        var cursor = start

        while (cursor < end) {
            val length = packet[cursor].toInt() and 0xff
            if (length == 0) break
            val valueStart = cursor + 1
            val valueEnd = valueStart + length
            if (valueEnd > end) break

            val text = String(packet, valueStart, length, StandardCharsets.UTF_8)
            val separator = text.indexOf('=')
            if (separator >= 0) {
                val key = text.substring(0, separator).trim().lowercase()
                if (key.isNotEmpty()) {
                    values[key] = text.substring(separator + 1)
                }
            } else {
                val key = text.trim().lowercase()
                if (key.isNotEmpty()) values[key] = ""
            }

            cursor = valueEnd
        }
        return values
    }

    private fun readName(packet: ByteArray, start: Int, limit: Int): NameResult {
        if (start !in 0 until limit) throw DnsFormatException()

        val labels = StringBuilder()
        var position = start
        var nextOffset = start
        var jumped = false
        var jumps = 0

        while (true) {
            if (position !in 0 until limit) throw DnsFormatException()

            val length = packet[position].toInt() and 0xff
            when {
                length == 0 -> {
                    if (!jumped) nextOffset = position + 1
                    return NameResult(name = labels.toString(), nextOffset = nextOffset)
                }

                length and 0xc0 == 0xc0 -> {
                    if (position + 1 >= limit) throw DnsFormatException()
                    val pointer = ((length and 0x3f) shl 8) or
                        (packet[position + 1].toInt() and 0xff)
                    if (pointer >= packet.size) throw DnsFormatException()
                    if (!jumped) nextOffset = position + 2
                    position = pointer
                    jumped = true
                    jumps++
                    if (jumps > MAX_COMPRESSION_JUMPS) throw DnsFormatException()
                }

                length and 0xc0 != 0 -> throw DnsFormatException()

                else -> {
                    val labelEnd = position + 1 + length
                    if (labelEnd > limit) throw DnsFormatException()
                    if (labels.isNotEmpty()) labels.append('.')
                    labels.append(
                        String(packet, position + 1, length, StandardCharsets.UTF_8),
                    )
                    position = labelEnd
                }
            }
        }
    }

    private fun readU16(packet: ByteArray, offset: Int): Int {
        if (offset + 2 > packet.size) throw DnsFormatException()
        return ((packet[offset].toInt() and 0xff) shl 8) or
            (packet[offset + 1].toInt() and 0xff)
    }

    private fun readU32(packet: ByteArray, offset: Int): Long {
        if (offset + 4 > packet.size) throw DnsFormatException()
        return ((packet[offset].toLong() and 0xff) shl 24) or
            ((packet[offset + 1].toLong() and 0xff) shl 16) or
            ((packet[offset + 2].toLong() and 0xff) shl 8) or
            (packet[offset + 3].toLong() and 0xff)
    }

    private data class NameResult(
        val name: String,
        val nextOffset: Int,
    )

    private class DnsFormatException : Exception()

    private const val DNS_HEADER_SIZE = 12
    private const val MAX_SECTION_ENTRIES = 256
    private const val MAX_COMPRESSION_JUMPS = 24
}
