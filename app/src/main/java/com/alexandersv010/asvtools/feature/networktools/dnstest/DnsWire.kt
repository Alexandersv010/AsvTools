package com.alexandersv010.asvtools.feature.networktools.dnstest

import com.alexandersv010.asvtools.feature.networktools.discovery.DnsPacketParser
import com.alexandersv010.asvtools.feature.networktools.discovery.DnsRecordData
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

/** Construye y parsea mensajes DNS binarios para las consultas A. */
internal object DnsWire {

    /**
     * Consulta A con recursión deseada.
     *
     * La lista de dominios es propia y ASCII; aun así se valida cada etiqueta
     * para no enviar un paquete mal formado.
     */
    fun buildQuery(domain: String, id: Int): ByteArray {
        val labels = domain.trim('.').split('.').filter { label -> label.isNotBlank() }
        require(labels.isNotEmpty()) { "Dominio vacío" }
        require(labels.all { label -> label.length in 1..MAX_LABEL_LENGTH }) {
            "Etiqueta DNS demasiado larga"
        }

        val output = ByteArrayOutputStream()
        writeU16(output, id)
        writeU16(output, FLAG_RECURSION_DESIRED)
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
        writeU16(output, TYPE_A)
        writeU16(output, CLASS_IN)

        return output.toByteArray()
    }

    /**
     * Extrae las respuestas A de un paquete DNS.
     *
     * Comprueba el id, que sea respuesta y que el código de respuesta sea 0.
     * Reutiliza el parser de DNS-SD del descubrimiento; si el paquete está
     * roto devuelve un conjunto vacío en lugar de caerse.
     */
    fun parseARecords(
        packet: ByteArray,
        length: Int,
        expectedId: Int,
    ): Set<String> {
        if (length < DNS_HEADER_SIZE || length > packet.size) return emptySet()

        val id = readU16(packet, 0)
        if (id != expectedId) return emptySet()

        val flags = readU16(packet, 2)
        if (flags and FLAG_RESPONSE == 0) return emptySet()
        if (flags and FLAG_RCODE_MASK != 0) return emptySet()

        val response = packet.copyOf(length)
        return DnsPacketParser.parse(response)
            .asSequence()
            .filter { record -> record.type == DnsPacketParser.TYPE_A }
            .mapNotNull { record -> (record.data as? DnsRecordData.A)?.address }
            .toSet()
    }

    private fun writeU16(output: ByteArrayOutputStream, value: Int) {
        output.write((value ushr 8) and 0xff)
        output.write(value and 0xff)
    }

    private fun readU16(packet: ByteArray, offset: Int): Int =
        ((packet[offset].toInt() and 0xff) shl 8) or
            (packet[offset + 1].toInt() and 0xff)

    private const val DNS_HEADER_SIZE = 12
    private const val MAX_LABEL_LENGTH = 63
    private const val TYPE_A = 1
    private const val CLASS_IN = 1
    private const val FLAG_RESPONSE = 0x8000
    private const val FLAG_RECURSION_DESIRED = 0x0100
    private const val FLAG_RCODE_MASK = 0x000f
}
