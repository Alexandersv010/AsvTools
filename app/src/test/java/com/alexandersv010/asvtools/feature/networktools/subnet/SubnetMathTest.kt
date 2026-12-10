package com.alexandersv010.asvtools.feature.networktools.subnet

import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubnetMathTest {

    @Test
    fun `una red 24 clasica`() {
        val result = SubnetMath.calculate("192.168.1.10/24")!!

        assertEquals("192.168.1.0/24", result.network)
        assertEquals("255.255.255.0", result.mask)
        assertEquals("0.0.0.255", result.wildcard)
        assertEquals("192.168.1.1", result.firstAddress)
        assertEquals("192.168.1.254", result.lastAddress)
        assertEquals("192.168.1.255", result.broadcast)
        assertEquals("254", result.usableHosts)
        assertEquals(AddressType.PRIVATE, result.addressType)
        assertEquals("C", result.ipClass)
    }

    @Test
    fun `una red 30 tiene dos hosts`() {
        val result = SubnetMath.calculate("10.0.0.1/30")!!

        assertEquals("10.0.0.0/30", result.network)
        assertEquals("10.0.0.1", result.firstAddress)
        assertEquals("10.0.0.2", result.lastAddress)
        assertEquals("10.0.0.3", result.broadcast)
        assertEquals("2", result.usableHosts)
    }

    @Test
    fun `una red 31 tiene los dos extremos utilizables`() {
        val result = SubnetMath.calculate("10.0.0.5/31")!!

        assertEquals("10.0.0.4/31", result.network)
        assertEquals("10.0.0.4", result.firstAddress)
        assertEquals("10.0.0.5", result.lastAddress)
        assertEquals("2", result.usableHosts)
    }

    @Test
    fun `una red 32 es un solo host`() {
        val result = SubnetMath.calculate("10.0.0.7/32")!!

        assertEquals("10.0.0.7/32", result.network)
        assertEquals("10.0.0.7", result.firstAddress)
        assertEquals("10.0.0.7", result.lastAddress)
        assertEquals("1", result.usableHosts)
        assertEquals("255.255.255.255", result.mask)
        assertEquals("0.0.0.0", result.wildcard)
    }

    @Test
    fun `una red 16 tiene miles de hosts`() {
        val result = SubnetMath.calculate("172.16.5.4/16")!!

        assertEquals("172.16.0.0/16", result.network)
        assertEquals("255.255.0.0", result.mask)
        assertEquals("0.0.255.255", result.wildcard)
        assertEquals("172.16.0.1", result.firstAddress)
        assertEquals("172.16.255.254", result.lastAddress)
        assertEquals("65.534", result.usableHosts)
        assertEquals(AddressType.PRIVATE, result.addressType)
        assertEquals("B", result.ipClass)
    }

    @Test
    fun `una red ipv6 64 muestra su rango`() {
        val result = SubnetMath.calculate("2001:db8::1/64")!!

        assertEquals(6, result.version)
        assertEquals("2001:db8::/64", result.network)
        assertEquals("ffff:ffff:ffff:ffff::", result.mask)
        assertEquals("::ffff:ffff:ffff:ffff", result.wildcard)
        assertEquals("2001:db8::", result.firstAddress)
        assertEquals("2001:db8::ffff:ffff:ffff:ffff", result.lastAddress)
        assertNull(result.broadcast)
        assertEquals("18.446.744.073.709.551.616", result.usableHosts)
        assertEquals("IPv6", result.ipClass)
    }

    @Test
    fun `la mascara se puede escribir como direccion`() {
        val result = SubnetMath.calculate("192.168.1.10 255.255.255.0")!!

        assertEquals("192.168.1.0/24", result.network)
    }

    @Test
    fun `las direcciones publicas se distinguen de las privadas`() {
        assertEquals(AddressType.PUBLIC, SubnetMath.calculate("8.8.8.8/32")!!.addressType)
        assertEquals(AddressType.LOOPBACK, SubnetMath.calculate("127.0.0.1/8")!!.addressType)
        assertEquals(AddressType.LINK_LOCAL, SubnetMath.calculate("169.254.1.1/16")!!.addressType)
        assertEquals(AddressType.MULTICAST, SubnetMath.calculate("224.0.0.1/4")!!.addressType)
    }

    @Test
    fun `las direcciones ipv6 especiales se clasifican`() {
        assertEquals(AddressType.LOOPBACK, SubnetMath.calculate("::1/128")!!.addressType)
        assertEquals(AddressType.LINK_LOCAL, SubnetMath.calculate("fe80::1/64")!!.addressType)
        assertEquals(AddressType.UNIQUE_LOCAL, SubnetMath.calculate("fd00::1/64")!!.addressType)
        assertEquals(AddressType.MULTICAST, SubnetMath.calculate("ff02::1/128")!!.addressType)
    }

    @Test
    fun `la lista de subredes divide la red`() {
        val subnets = SubnetMath.subnets("192.168.1.0/24", newPrefix = 26)

        assertEquals(4, subnets.size)
        assertEquals("192.168.1.0/26", subnets[0].cidr)
        assertEquals("192.168.1.64/26", subnets[1].cidr)
        assertEquals("192.168.1.128/26", subnets[2].cidr)
        assertEquals("192.168.1.192/26", subnets[3].cidr)
        assertEquals("192.168.1.63", subnets[0].lastAddress)
    }

    @Test
    fun `la lista de subredes respeta el tope`() {
        val subnets = SubnetMath.subnets("10.0.0.0/8", newPrefix = 24, limit = 10)

        assertEquals(10, subnets.size)
        assertEquals("10.0.0.0/24", subnets.first().cidr)
        assertEquals("10.0.9.0/24", subnets.last().cidr)
    }

    @Test
    fun `no hay subredes si el prefijo nuevo no es mayor`() {
        assertTrue(SubnetMath.subnets("192.168.1.0/24", newPrefix = 24).isEmpty())
        assertTrue(SubnetMath.subnets("192.168.1.0/24", newPrefix = 20).isEmpty())
    }

    @Test
    fun `una entrada invalida no da resultado`() {
        assertNull(SubnetMath.calculate("192.168.1.300/24"))
        assertNull(SubnetMath.calculate("192.168.1.1/33"))
        assertNull(SubnetMath.calculate("sin barra"))
        assertNull(SubnetMath.calculate("2001:db8::1/129"))
        assertNull(SubnetMath.calculate(""))
    }

    @Test
    fun `los conteos grandes llevan separador de miles`() {
        assertEquals("1.024", SubnetMath.formatCount(BigInteger.valueOf(1024)))
        assertEquals(
            "18.446.744.073.709.551.616",
            SubnetMath.formatCount(BigInteger.ONE.shiftLeft(64)),
        )
    }

    @Test
    fun `una red 30 no puede tener subredes utiles`() {
        assertTrue(SubnetMath.subnets("10.0.0.0/30", newPrefix = 31).size == 2)
        assertTrue(SubnetMath.subnets("10.0.0.0/32", newPrefix = 33).isEmpty())
    }
}
