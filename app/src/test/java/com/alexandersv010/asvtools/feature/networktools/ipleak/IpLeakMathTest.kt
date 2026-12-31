package com.alexandersv010.asvtools.feature.networktools.ipleak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IpLeakMathTest {

    @Test
    fun `vpn activa con ip estable y dns publico es correcto`() {
        val report = IpLeakMath.assess(
            rawPublicIps = listOf("203.0.113.10", "203.0.113.10", null),
            vpnActive = true,
            systemDns = listOf("1.1.1.1", "1.0.0.1"),
            rawDohAnswers = listOf("198.51.100.1", "198.51.100.1"),
        )
        assertEquals(LeakStatus.VPN_OK, report.status)
        assertEquals(listOf("203.0.113.10"), report.distinctIps)
        assertTrue(report.ipConsistent)
        assertTrue(report.dohConsistent)
        assertTrue(report.localDns.isEmpty())
    }

    @Test
    fun `dos ip publicas distintas marcan posible fuga o proxy`() {
        val report = IpLeakMath.assess(
            rawPublicIps = listOf("203.0.113.10", "198.51.100.7"),
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            rawDohAnswers = listOf("198.51.100.1"),
        )
        assertEquals(LeakStatus.IP_MISMATCH, report.status)
        assertFalse(report.ipConsistent)
    }

    @Test
    fun `vpn activa con dns del router avisa de riesgo`() {
        val report = IpLeakMath.assess(
            rawPublicIps = listOf("203.0.113.10"),
            vpnActive = true,
            systemDns = listOf("192.168.1.1"),
            rawDohAnswers = listOf("198.51.100.1"),
        )
        assertEquals(LeakStatus.DNS_RISK, report.status)
        assertEquals(listOf("192.168.1.1"), report.localDns)
    }

    @Test
    fun `sin vpn activa lo indica claramente`() {
        val report = IpLeakMath.assess(
            rawPublicIps = listOf("203.0.113.10"),
            vpnActive = false,
            systemDns = listOf("1.1.1.1"),
            rawDohAnswers = emptyList(),
        )
        assertEquals(LeakStatus.NO_VPN, report.status)
    }

    @Test
    fun `sin datos devuelve desconocido`() {
        val report = IpLeakMath.assess(
            rawPublicIps = listOf(null, " "),
            vpnActive = false,
            systemDns = emptyList(),
            rawDohAnswers = emptyList(),
        )
        assertEquals(LeakStatus.UNKNOWN, report.status)
        assertFalse(report.hasPublicIp)
    }

    @Test
    fun `reconoce ips privadas y publicas conocidas`() {
        assertTrue(IpLeakMath.isPrivateOrLocalIp("10.0.0.1"))
        assertTrue(IpLeakMath.isPrivateOrLocalIp("172.16.4.2"))
        assertTrue(IpLeakMath.isPrivateOrLocalIp("192.168.0.1"))
        assertTrue(IpLeakMath.isPrivateOrLocalIp("127.0.0.1"))
        assertTrue(IpLeakMath.isPrivateOrLocalIp("fe80::1"))
        assertFalse(IpLeakMath.isPrivateOrLocalIp("1.1.1.1"))
        assertTrue(IpLeakMath.isKnownPublicDns("8.8.8.8"))
        assertFalse(IpLeakMath.isKnownPublicDns("192.168.1.1"))
    }

    @Test
    fun `normaliza ip y descarta basura`() {
        assertEquals("203.0.113.10", IpLeakMath.normalizeIp("  203.0.113.10 \n"))
        assertNull(IpLeakMath.normalizeIp("no-es-ip"))
        assertNull(IpLeakMath.normalizeIp(""))
    }
}
