package com.alexandersv010.asvtools.feature.networktools.wol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WolMathTest {

    @Test
    fun `la mac con dos puntos se normaliza`() {
        assertEquals("AA:BB:CC:DD:EE:FF", WolMath.normalizeMac("aa:bb:cc:dd:ee:ff"))
        assertEquals("AA:BB:CC:DD:EE:FF", WolMath.normalizeMac(" AA-BB-CC-DD-EE-FF "))
    }

    @Test
    fun `la mac sin separadores tambien vale`() {
        assertEquals("AA:BB:CC:DD:EE:FF", WolMath.normalizeMac("aabbccddeeff"))
        assertEquals("AA:BB:CC:DD:EE:FF", WolMath.normalizeMac("aabb.ccdd.eeff"))
    }

    @Test
    fun `una mac invalida devuelve null`() {
        assertNull(WolMath.normalizeMac(null))
        assertNull(WolMath.normalizeMac(""))
        assertNull(WolMath.normalizeMac("AA:BB:CC:DD:EE"))
        assertNull(WolMath.normalizeMac("ZZ:BB:CC:DD:EE:FF"))
    }

    @Test
    fun `el paquete magico mide lo que debe`() {
        val packet = WolMath.magicPacket("AA:BB:CC:DD:EE:FF")!!

        assertEquals(102, packet.size)
        assertEquals(WolMath.MAGIC_LENGTH, packet.size)
    }

    @Test
    fun `el paquete magico empieza con seis 0xFF`() {
        val packet = WolMath.magicPacket("AA:BB:CC:DD:EE:FF")!!

        assertArrayEquals(ByteArray(6) { 0xFF.toByte() }, packet.copyOfRange(0, 6))
    }

    @Test
    fun `el paquete magico repite la mac dieciseis veces`() {
        val packet = WolMath.magicPacket("AA:BB:CC:DD:EE:FF")!!
        val mac = byteArrayOf(
            0xAA.toByte(), 0xBB.toByte(), 0xCC.toByte(),
            0xDD.toByte(), 0xEE.toByte(), 0xFF.toByte(),
        )

        for (repeat in 0 until 16) {
            assertArrayEquals(
                mac,
                packet.copyOfRange(6 + repeat * 6, 12 + repeat * 6),
            )
        }
    }

    @Test
    fun `el paquete magico es igual con la mac en minusculas`() {
        assertArrayEquals(
            WolMath.magicPacket("AA:BB:CC:DD:EE:FF"),
            WolMath.magicPacket("aa-bb-cc-dd-ee-ff"),
        )
    }

    @Test
    fun `una mac invalida no genera paquete`() {
        assertNull(WolMath.magicPacket("no es una mac"))
    }

    @Test
    fun `los puertos validos van de 1 a 65535`() {
        assertTrue(WolMath.isValidPort(9))
        assertTrue(WolMath.isValidPort(7))
        assertTrue(WolMath.isValidPort(65535))
        assertFalse(WolMath.isValidPort(0))
        assertFalse(WolMath.isValidPort(-1))
        assertFalse(WolMath.isValidPort(65536))
        assertFalse(WolMath.isValidPort(null))
    }

    @Test
    fun `un puerto invalido usa el 9`() {
        assertEquals(9, WolMath.safePort(0))
        assertEquals(9, WolMath.safePort(null))
        assertEquals(7, WolMath.safePort(7))
    }

    @Test
    fun `la difusion de una red 24`() {
        assertEquals("192.168.1.255", WolMath.broadcastFor("192.168.1.10", 24))
    }

    @Test
    fun `la difusion de una red 16 y una 25`() {
        assertEquals("172.16.255.255", WolMath.broadcastFor("172.16.5.4", 16))
        assertEquals("192.168.1.127", WolMath.broadcastFor("192.168.1.40", 25))
    }

    @Test
    fun `sin ip o sin prefijo no hay difusion`() {
        assertNull(WolMath.broadcastFor(null, 24))
        assertNull(WolMath.broadcastFor("192.168.1.10", null))
        assertNull(WolMath.broadcastFor("192.168.1.300", 24))
        assertNull(WolMath.broadcastFor("192.168.1.10", 33))
    }

    @Test
    fun `sin datos se usa la difusion general`() {
        assertEquals("255.255.255.255", WolMath.broadcastOrDefault(null, null))
        assertEquals("10.0.0.255", WolMath.broadcastOrDefault("10.0.0.5", 24))
    }
}
