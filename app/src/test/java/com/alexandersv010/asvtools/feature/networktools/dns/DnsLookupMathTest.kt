package com.alexandersv010.asvtools.feature.networktools.dns

import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsLookupMathTest {

    private fun u16(value: Int): ByteArray =
        byteArrayOf((value ushr 8).toByte(), value.toByte())

    private fun u32(value: Long): ByteArray = byteArrayOf(
        (value ushr 24).toByte(),
        (value ushr 16).toByte(),
        (value ushr 8).toByte(),
        value.toByte(),
    )

    private fun nameBytes(name: String): ByteArray {
        val output = ByteArrayOutputStream()
        name.split('.').filter { it.isNotEmpty() }.forEach { label ->
            output.write(label.length)
            output.write(label.toByteArray())
        }
        output.write(0)
        return output.toByteArray()
    }

    private fun answer(type: Int, ttl: Long, rdata: ByteArray): ByteArray =
        byteArrayOf(0xC0.toByte(), 0x0C) + u16(type) + u16(1) + u32(ttl) + u16(rdata.size) + rdata

    private fun response(
        id: Int,
        rcode: Int,
        qname: String,
        qtype: Int,
        answers: List<ByteArray>,
    ): ByteArray {
        val output = ByteArrayOutputStream()
        output.write(u16(id))
        output.write(u16(0x8180 or rcode))
        output.write(u16(1))
        output.write(u16(answers.size))
        output.write(u16(0))
        output.write(u16(0))
        output.write(nameBytes(qname))
        output.write(u16(qtype))
        output.write(u16(1))
        answers.forEach { item -> output.write(item) }
        return output.toByteArray()
    }

    private fun result(
        label: String,
        values: List<String>,
        error: DnsLookupError? = null,
    ) = DnsLookupResult(
        id = label,
        label = label,
        address = label,
        records = values.map { value ->
            DnsRecord(name = "example.com", type = DnsQueryType.A, ttlSeconds = 60, value = value)
        },
        elapsedMs = 10,
        error = error,
    )

    @Test
    fun `la consulta lleva el id la recursion y el tipo`() {
        val query = DnsLookupMath.buildQuery("example.com", DnsQueryType.MX, id = 0x1234)

        assertEquals(0x12, query[0].toInt() and 0xFF)
        assertEquals(0x34, query[1].toInt() and 0xFF)
        assertEquals(0x01, query[2].toInt() and 0xFF)
        assertEquals(0x00, query[3].toInt() and 0xFF)
        assertEquals(1, query[5].toInt())
        assertEquals(0, query[query.size - 4].toInt())
        assertEquals(15, query[query.size - 3].toInt() and 0xFF)
        assertEquals(1, query[query.size - 1].toInt())
    }

    @Test
    fun `se lee una respuesta A con su ttl`() {
        val aRecord = byteArrayOf(93, 184.toByte(), 216.toByte(), 34)
        val packet = response(7, 0, "example.com", 1, listOf(answer(1, 300, aRecord)))
        val reply = DnsLookupMath.parseReply(
            packet = packet,
            length = packet.size,
            expectedId = 7,
        )!!

        assertEquals(0, reply.rcode)
        assertEquals(1, reply.records.size)
        assertEquals("93.184.216.34", reply.records.first().value)
        assertEquals(300, reply.records.first().ttlSeconds)
        assertEquals(DnsQueryType.A, reply.records.first().type)
    }

    @Test
    fun `se lee una respuesta AAAA`() {
        val rdata = byteArrayOf(0x20, 0x01, 0x0D, 0xB8.toByte()) + ByteArray(11) + byteArrayOf(0x01)
        val packet = response(1, 0, "example.com", 28, listOf(answer(28, 60, rdata)))

        val record = DnsLookupMath.parseReply(packet, packet.size, 1)!!.records.first()

        assertEquals(DnsQueryType.AAAA, record.type)
        assertTrue(record.value.startsWith("2001:db8"))
    }

    @Test
    fun `se lee un CNAME comprimido`() {
        val packet = response(
            2,
            0,
            "www.example.com",
            5,
            listOf(answer(5, 120, byteArrayOf(0xC0.toByte(), 0x10))),
        )

        val record = DnsLookupMath.parseReply(packet, packet.size, 2)!!.records.first()

        assertEquals(DnsQueryType.CNAME, record.type)
        assertEquals("example.com", record.value)
    }

    @Test
    fun `se lee un MX con preferencia`() {
        val rdata = u16(10) + nameBytes("mail.example.com")
        val packet = response(3, 0, "example.com", 15, listOf(answer(15, 300, rdata)))

        val record = DnsLookupMath.parseReply(packet, packet.size, 3)!!.records.first()

        assertEquals("10 mail.example.com", record.value)
    }

    @Test
    fun `se lee un TXT de varias cadenas`() {
        val rdata = byteArrayOf(5) + "v=spf".toByteArray() + byteArrayOf(5) + " -all".toByteArray()
        val packet = response(4, 0, "example.com", 16, listOf(answer(16, 300, rdata)))

        val record = DnsLookupMath.parseReply(packet, packet.size, 4)!!.records.first()

        assertEquals("v=spf  -all", record.value)
        assertEquals(DnsQueryType.TXT, record.type)
    }

    @Test
    fun `se lee un SOA con sus numeros`() {
        val rdata = nameBytes("ns1.example.com") +
            nameBytes("hostmaster.example.com") +
            u32(2024010101) + u32(7200) + u32(3600) + u32(1209600) + u32(300)
        val packet = response(5, 0, "example.com", 6, listOf(answer(6, 900, rdata)))

        val record = DnsLookupMath.parseReply(packet, packet.size, 5)!!.records.first()

        assertEquals(DnsQueryType.SOA, record.type)
        assertTrue(record.value.startsWith("ns1.example.com hostmaster.example.com"))
        assertTrue(record.value.contains("serial 2024010101"))
    }

    @Test
    fun `se lee un PTR`() {
        val rdata = nameBytes("host.example.com")
        val packet = response(6, 0, "4.3.2.1.in-addr.arpa", 12, listOf(answer(12, 60, rdata)))

        val record = DnsLookupMath.parseReply(packet, packet.size, 6)!!.records.first()

        assertEquals(DnsQueryType.PTR, record.type)
        assertEquals("host.example.com", record.value)
        assertEquals("4.3.2.1.in-addr.arpa", record.name)
    }

    @Test
    fun `un nxdomain conserva el codigo`() {
        val packet = response(8, 3, "noexiste.example", 1, emptyList())

        val reply = DnsLookupMath.parseReply(packet, packet.size, 8)!!

        assertEquals(3, reply.rcode)
        assertTrue(reply.records.isEmpty())
    }

    @Test
    fun `un id distinto o un paquete corto no valen`() {
        val packet = response(9, 0, "example.com", 1, emptyList())

        assertNull(DnsLookupMath.parseReply(packet, packet.size, 10))
        assertNull(DnsLookupMath.parseReply(packet, 5, 9))
        assertNull(DnsLookupMath.parseReply(packet, packet.size, 9)?.takeIf { it.rcode != 0 })
    }

    @Test
    fun `la ipv4 se invierte para ptr`() {
        assertEquals("4.3.2.1.in-addr.arpa", DnsLookupMath.reverseName("1.2.3.4"))
        assertNull(DnsLookupMath.reverseName("1.2.3"))
    }

    @Test
    fun `la ipv6 se invierte por nibbles`() {
        val name = DnsLookupMath.reverseName("2001:db8::1")!!

        assertTrue(name.startsWith("1."))
        assertTrue(name.endsWith("8.b.d.0.1.0.0.2.ip6.arpa"))
    }

    @Test
    fun `el nombre de consulta se limpia`() {
        assertEquals("example.com", DnsLookupMath.queryName(" Example.COM. ", DnsQueryType.A))
        assertEquals("4.3.2.1.in-addr.arpa", DnsLookupMath.queryName("1.2.3.4", DnsQueryType.PTR))
        assertNull(DnsLookupMath.queryName("con espacio.com", DnsQueryType.A))
        assertNull(DnsLookupMath.queryName("", DnsQueryType.A))
    }

    @Test
    fun `la mayoria marca los que coinciden`() {
        val summary = DnsLookupMath.propagation(
            listOf(
                result("cloudflare", listOf("1.2.3.4")),
                result("google", listOf("1.2.3.4")),
                result("quad9", listOf("1.2.3.4")),
                result("opendns", listOf("9.9.9.9")),
            ),
        )

        assertEquals(listOf("1.2.3.4"), summary.majorityValues)
        assertEquals(3, summary.majorityCount)
        assertEquals(4, summary.responderCount)
        assertEquals(3, summary.agreeingCount)
        assertEquals(PropagationStatus.DIFFERENT, summary.rows.last().status)
    }

    @Test
    fun `sin respuesta la fila queda en error`() {
        val summary = DnsLookupMath.propagation(
            listOf(
                result("cloudflare", listOf("1.2.3.4")),
                result("google", emptyList(), DnsLookupError.TIMEOUT),
            ),
        )

        assertEquals(PropagationStatus.MATCH, summary.rows.first().status)
        assertEquals(PropagationStatus.ERROR, summary.rows.last().status)
        assertEquals(1, summary.responderCount)
    }

    @Test
    fun `la comparacion ignora mayusculas y punto final`() {
        val summary = DnsLookupMath.propagation(
            listOf(
                result("uno", listOf("Mail.Example.COM.")),
                result("dos", listOf("mail.example.com")),
            ),
        )

        assertEquals(2, summary.majorityCount)
        assertEquals("mail.example.com", summary.majorityValues.first())
    }

    @Test
    fun `el ttl se muestra en la unidad adecuada`() {
        assertEquals("45 s", DnsLookupMath.formatTtl(45))
        assertEquals("5 min", DnsLookupMath.formatTtl(300))
        assertEquals("2 h", DnsLookupMath.formatTtl(7200))
        assertEquals("1 d", DnsLookupMath.formatTtl(86_400))
    }

    @Test
    fun `un valor normalizado sirve para comparar`() {
        assertEquals("example.com", DnsLookupMath.normalizeValue("Example.COM."))
    }

    @Test
    fun `los nombres dns se validan`() {
        assertTrue(DnsLookupMath.isValidName("example.com"))
        assertTrue(DnsLookupMath.isValidName("_dmarc.example.com"))
        assertTrue(!DnsLookupMath.isValidName("no valido.com"))
        assertNotNull(DnsLookupMath.queryName("example.com", DnsQueryType.AAAA))
    }
}
