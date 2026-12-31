package com.alexandersv010.asvtools.feature.networktools.mdnsservices

import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parseo de paquetes mDNS, agrupación por tipo y resumen del TXT. */
class MdnsServicesParserTest {

    @Test
    fun `junta PTR, SRV, TXT y A en un servicio completo`() {
        val packet = packet(
            ptr("_ipp._tcp.local", "Imprenta._ipp._tcp.local"),
            srv("Imprenta._ipp._tcp.local", 631, "imprenta.local"),
            txt(
                "Imprenta._ipp._tcp.local",
                mapOf("ty" to "HP LaserJet", "rp" to "ipp/print", "color" to "T", "duplex" to "T", "note" to "Oficina"),
            ),
            a("imprenta.local", "192.168.1.40"),
        )
        val services = MdnsServicesMath.parse(listOf(packet))
        assertEquals(1, services.size)
        val service = services.first()
        assertEquals("_ipp._tcp.local", service.type)
        assertEquals("Imprenta", service.name)
        assertEquals("imprenta.local", service.host)
        assertEquals(631, service.port)
        assertEquals("192.168.1.40", service.ipv4)
        assertEquals("HP LaserJet", service.txt["ty"])
        assertEquals("ipp/print", service.txt["rp"])
    }

    @Test
    fun `agrupa por tipo y ordena los servicios`() {
        val packets = listOf(
            packet(
                ptr("_ipp._tcp.local", "Zeta._ipp._tcp.local"),
                srv("Zeta._ipp._tcp.local", 631, "zeta.local"),
                a("zeta.local", "192.168.1.50"),
                ptr("_ipp._tcp.local", "Alfa._ipp._tcp.local"),
                srv("Alfa._ipp._tcp.local", 631, "alfa.local"),
                a("alfa.local", "192.168.1.20"),
            ),
            packet(
                ptr("_airplay._tcp.local", "Salon._airplay._tcp.local"),
                srv("Salon._airplay._tcp.local", 7000, "salon.local"),
                a("salon.local", "192.168.1.30"),
            ),
        )
        val groups = MdnsServicesMath.group(MdnsServicesMath.parse(packets))
        assertEquals(listOf("_airplay._tcp.local", "_ipp._tcp.local"), groups.map { it.type })
        assertEquals(listOf("Alfa", "Zeta"), groups[1].services.map { it.name })
        assertEquals("192.168.1.30", groups[0].services.first().ipv4)
    }

    @Test
    fun `sin PTR el tipo se saca del sufijo de la instancia`() {
        val packet = packet(
            srv("TV._googlecast._tcp.local", 8009, "tv.local"),
            txt("TV._googlecast._tcp.local", mapOf("md" to "Chromecast")),
        )
        val services = MdnsServicesMath.parse(listOf(packet))
        assertEquals(1, services.size)
        assertEquals("_googlecast._tcp.local", services.first().type)
        assertEquals("TV", services.first().name)
        assertEquals(8009, services.first().port)
        assertNull(services.first().ipv4)
    }

    @Test
    fun `detecta los tipos anunciados y los presentes`() {
        val packet = packet(
            ptr("_services._dns-sd._udp.local", "_http._tcp.local"),
            ptr("_services._dns-sd._udp.local", "_printer._tcp.local"),
            ptr("_ipp._tcp.local", "Imprenta._ipp._tcp.local"),
        )
        val types = MdnsServicesMath.discoveredTypes(listOf(packet))
        assertTrue(types.contains("_http._tcp.local"))
        assertTrue(types.contains("_printer._tcp.local"))
        assertTrue(types.contains("_ipp._tcp.local"))
    }

    @Test
    fun `resume el TXT y quita el sufijo local`() {
        val txt = linkedMapOf(
            "a" to "1",
            "b" to "2",
            "c" to "3",
            "d" to "4",
            "e" to "5",
        )
        assertEquals("a=1; b=2; c=3; d=4 (+1)", MdnsServicesMath.summarizeTxt(txt))
        assertEquals("a=1; b=2 (+3)", MdnsServicesMath.summarizeTxt(txt, maxFields = 2))
        assertEquals("", MdnsServicesMath.summarizeTxt(emptyMap()))
        assertEquals("_ipp._tcp", MdnsServicesMath.displayType("_ipp._tcp.local"))
        assertEquals("_custom._udp", MdnsServicesMath.displayType("_custom._udp"))
    }

    @Test
    fun `un paquete roto o vacio no rompe el parseo`() {
        assertTrue(MdnsServicesMath.parse(emptyList()).isEmpty())
        assertTrue(MdnsServicesMath.parse(listOf(byteArrayOf(1, 2, 3))).isEmpty())
        val good = packet(ptr("_http._tcp.local", "Panel._http._tcp.local"))
        val services = MdnsServicesMath.parse(listOf(byteArrayOf(0, 1, 2), good))
        assertEquals(1, services.size)
        assertEquals("Panel", services.first().name)
    }

    // --- Construcción de paquetes DNS de prueba -------------------------------

    private fun packet(vararg records: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        writeU16(out, 0)
        writeU16(out, 0x8400)
        writeU16(out, 0)
        writeU16(out, records.size)
        writeU16(out, 0)
        writeU16(out, 0)
        records.forEach { record -> out.write(record) }
        return out.toByteArray()
    }

    private fun ptr(owner: String, target: String): ByteArray =
        record(owner, 12, name(target))

    private fun a(owner: String, address: String): ByteArray {
        val bytes = address.split('.').map { part -> part.toInt().toByte() }.toByteArray()
        return record(owner, 1, bytes)
    }

    private fun srv(owner: String, port: Int, target: String): ByteArray {
        val out = ByteArrayOutputStream()
        writeU16(out, 0)
        writeU16(out, 0)
        writeU16(out, port)
        out.write(name(target))
        return record(owner, 33, out.toByteArray())
    }

    private fun txt(owner: String, values: Map<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        values.forEach { (key, value) ->
            val text = "$key=$value".toByteArray(Charsets.UTF_8)
            out.write(text.size)
            out.write(text)
        }
        return record(owner, 16, out.toByteArray())
    }

    private fun record(owner: String, type: Int, rdata: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(name(owner))
        writeU16(out, type)
        writeU16(out, 0x8001)
        writeU32(out, 120)
        writeU16(out, rdata.size)
        out.write(rdata)
        return out.toByteArray()
    }

    private fun name(value: String): ByteArray {
        val out = ByteArrayOutputStream()
        value.trim('.').split('.').filter { it.isNotEmpty() }.forEach { label ->
            val bytes = label.toByteArray(Charsets.UTF_8)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0)
        return out.toByteArray()
    }

    private fun writeU16(out: ByteArrayOutputStream, value: Int) {
        out.write((value shr 8) and 0xFF)
        out.write(value and 0xFF)
    }

    private fun writeU32(out: ByteArrayOutputStream, value: Long) {
        out.write(((value shr 24) and 0xFF).toInt())
        out.write(((value shr 16) and 0xFF).toInt())
        out.write(((value shr 8) and 0xFF).toInt())
        out.write((value and 0xFF).toInt())
    }
}
