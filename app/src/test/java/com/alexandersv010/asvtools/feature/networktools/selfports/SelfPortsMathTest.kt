package com.alexandersv010.asvtools.feature.networktools.selfports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SelfPortsMathTest {

    @Test
    fun `un rango normal se lee`() {
        val range = SelfPortsMath.parseRange("1-1024")!!

        assertEquals(1, range.start)
        assertEquals(1024, range.end)
    }

    @Test
    fun `un solo puerto vale`() {
        val range = SelfPortsMath.parseRange("8080")!!

        assertEquals(8080, range.start)
        assertEquals(8080, range.end)
        assertEquals(listOf(8080), SelfPortsMath.portsFor(range))
    }

    @Test
    fun `el rango al reves se corrige`() {
        val range = SelfPortsMath.parseRange("900-800")!!

        assertEquals(800, range.start)
        assertEquals(900, range.end)
    }

    @Test
    fun `el rango acepta guiones largos`() {
        assertEquals(1, SelfPortsMath.parseRange("1–100")?.start)
        assertEquals(100, SelfPortsMath.parseRange("1—100")?.end)
    }

    @Test
    fun `un rango invalido devuelve null`() {
        assertNull(SelfPortsMath.parseRange(""))
        assertNull(SelfPortsMath.parseRange("0-100"))
        assertNull(SelfPortsMath.parseRange("100-70000"))
        assertNull(SelfPortsMath.parseRange("a-b"))
        assertNull(SelfPortsMath.parseRange("1-2-3"))
    }

    @Test
    fun `un rango enorme se recorta`() {
        assertNull(SelfPortsMath.parseRange("1-65535"))
        assertEquals(
            SelfPortsMath.MAX_PORTS,
            SelfPortsMath.portsFor(SelfPortRange(1, 65535)).size,
        )
    }

    @Test
    fun `los puertos conocidos tienen nombre`() {
        assertEquals("ADB", SelfPortsMath.serviceLabel(5037))
        assertEquals("ADB inalámbrico", SelfPortsMath.serviceLabel(5555))
        assertEquals("HTTP alternativo", SelfPortsMath.serviceLabel(8080))
        assertEquals("TCP", SelfPortsMath.serviceLabel(12345))
    }

    @Test
    fun `los destinos empiezan por loopback y no se repiten`() {
        val targets = SelfPortsMath.targets(
            listOf(
                "192.168.1.20" to "wlan0",
                "127.0.0.1" to "ignorada",
                "192.168.1.20" to "repetida",
                " " to null,
            ),
        )

        assertEquals(listOf("127.0.0.1", "192.168.1.20"), targets.map { it.address })
        assertEquals("wlan0", targets.last().interfaceLabel)
    }

    @Test
    fun `el progreso se queda entre cero y uno`() {
        assertEquals(0.25f, SelfPortsMath.progress(256, 1024), 0.001f)
        assertEquals(1f, SelfPortsMath.progress(2000, 1024), 0.001f)
        assertEquals(0f, SelfPortsMath.progress(1, 0), 0f)
    }

    @Test
    fun `los abiertos se ordenan por direccion y puerto`() {
        val sorted = SelfPortsMath.sortOpen(
            listOf(
                OpenSelfPort("192.168.1.20", "wlan0", 8080, "HTTP alternativo"),
                OpenSelfPort("127.0.0.1", "Loopback", 5037, "ADB"),
                OpenSelfPort("127.0.0.1", "Loopback", 8080, "HTTP alternativo"),
            ),
        )

        assertEquals(listOf(5037, 8080, 8080), sorted.map { it.port })
        assertEquals("127.0.0.1", sorted.first().address)
    }

    @Test
    fun `los puertos comunes estan en rango`() {
        assertTrue(SelfPortsMath.commonPorts.all { port -> SelfPortsMath.isValidPort(port) })
        assertTrue(SelfPortsMath.commonPorts.contains(5555))
    }
}
