package com.alexandersv010.asvtools.feature.networkscan.identify

/**
 * Lector mínimo de paquetes DNS/mDNS.
 *
 * Solo se usan los registros que interesan para identificar aparatos: PTR
 * (servicio anunciado), SRV (equipo y puerto), TXT (nombre) y A (IPv4). No hay
 * dependencias y no se sigue ninguna redirección rara: si el paquete no se
 * entiende, se descarta.
 */
object DnsPacket {

    /** Un registro de recurso ya leído. */
    data class Record(
        val name: String,
        val type: Int,
        /** Texto del PTR/SRV/TXT ya resuelto, o la IP en los registros A. */
        val value: String?,
        /** Puerto del SRV, si lo hay. */
        val port: Int? = null,
    )

    const val TYPE_A = 1
    const val TYPE_PTR = 12
    const val TYPE_TXT = 16
    const val TYPE_SRV = 33

    /** Cabecera y respuestas de un paquete. Los errores dan una lista vacía. */
    fun parse(data: ByteArray): List<Record> {
        if (data.size < HEADER_SIZE) return emptyList()
        val flags = readUInt16(data, 2)
        // 0 = consulta, 0x8400 con el bit de respuesta. Solo se leen respuestas.
        if (flags and RESPONSE_FLAG == 0) return emptyList()

        val questionCount = readUInt16(data, 4)
        val answerCount = readUInt16(data, 6)
        val authorityCount = readUInt16(data, 8)
        val additionalCount = readUInt16(data, 10)

        var offset = HEADER_SIZE
        repeat(questionCount) {
            val (_, next) = readName(data, offset) ?: return emptyList()
            offset = next + 4
            if (offset > data.size) return emptyList()
        }

        val records = mutableListOf<Record>()
        val total = answerCount + authorityCount + additionalCount
        repeat(total) {
            val (name, afterName) = readName(data, offset) ?: return records
            if (afterName + 10 > data.size) return records
            val type = readUInt16(data, afterName)
            val dataLength = readUInt16(data, afterName + 8)
            val dataStart = afterName + 10
            val dataEnd = dataStart + dataLength
            if (dataEnd > data.size) return records

            records += when (type) {
                TYPE_PTR -> readName(data, dataStart)?.let { (target, _) ->
                    Record(name = name, type = type, value = target)
                } ?: Record(name, type, null)

                TYPE_SRV -> if (dataLength >= 7) {
                    val target = readName(data, dataStart + 6)?.first
                    Record(
                        name = name,
                        type = type,
                        value = target,
                        port = readUInt16(data, dataStart + 4),
                    )
                } else {
                    Record(name, type, null)
                }

                TYPE_TXT -> Record(name = name, type = type, value = readTxt(data, dataStart, dataLength))

                TYPE_A -> if (dataLength == 4) {
                    Record(
                        name = name,
                        type = type,
                        value = "${data[dataStart].toInt() and 0xFF}." +
                            "${data[dataStart + 1].toInt() and 0xFF}." +
                            "${data[dataStart + 2].toInt() and 0xFF}." +
                            "${data[dataStart + 3].toInt() and 0xFF}",
                    )
                } else {
                    Record(name, type, null)
                }

                else -> Record(name, type, null)
            }
            offset = dataEnd
        }
        return records
    }

    /** Nombre DNS con soporte de compresión. Devuelve el nombre y dónde sigue. */
    private fun readName(data: ByteArray, start: Int): Pair<String, Int>? {
        val labels = mutableListOf<String>()
        var position = start
        var nextPosition = -1
        var hops = 0

        while (position < data.size) {
            val length = data[position].toInt() and 0xFF
            if (length == 0) {
                if (nextPosition < 0) nextPosition = position + 1
                break
            }
            if (length and 0xC0 == 0xC0) {
                if (position + 1 >= data.size) return null
                val pointer = ((length and 0x3F) shl 8) or (data[position + 1].toInt() and 0xFF)
                if (nextPosition < 0) nextPosition = position + 2
                if (++hops > MAX_POINTER_HOPS || pointer >= data.size) return null
                position = pointer
                continue
            }
            if (length > MAX_LABEL_LENGTH || position + 1 + length > data.size) return null
            labels += String(data, position + 1, length, Charsets.UTF_8)
            position += 1 + length
        }

        if (nextPosition < 0) return null
        return labels.joinToString(separator = ".") to nextPosition
    }

    /** TXT es una lista de cadenas con su longitud; se unen con espacio. */
    private fun readTxt(data: ByteArray, start: Int, length: Int): String? {
        val parts = mutableListOf<String>()
        var position = start
        val end = start + length
        while (position < end) {
            val size = data[position].toInt() and 0xFF
            if (position + 1 + size > end) break
            val text = String(data, position + 1, size, Charsets.UTF_8)
            if (text.isNotBlank()) parts += text
            position += 1 + size
        }
        return parts.joinToString(separator = " ").takeIf { text -> text.isNotBlank() }
    }

    private fun readUInt16(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

    private const val HEADER_SIZE = 12
    private const val RESPONSE_FLAG = 0x8000
    private const val MAX_POINTER_HOPS = 16
    private const val MAX_LABEL_LENGTH = 63
}
