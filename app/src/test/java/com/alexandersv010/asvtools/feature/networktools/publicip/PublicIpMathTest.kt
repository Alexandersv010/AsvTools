package com.alexandersv010.asvtools.feature.networktools.publicip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicIpMathTest {

    private val geoJson = """
        {
          "ip": "80.24.1.2",
          "city": "Madrid",
          "country_name": "Spain",
          "org": "AS3352 TELEFONICA DE ESPANA S.A.U.",
          "asn": "AS3352",
          "proxy": false,
          "hosting": false
        }
    """.trimIndent()

    @Test
    fun `la ip de ipify se lee de la respuesta`() {
        assertEquals("80.24.1.2", PublicIpMath.ipFromJson("""{"ip":"80.24.1.2"}"""))
    }

    @Test
    fun `ipify tambien puede devolver una ipv6`() {
        assertEquals("2a02:9000::1", PublicIpMath.ipFromJson("""{"ip":"2a02:9000::1"}"""))
    }

    @Test
    fun `una respuesta rota no da ip`() {
        assertNull(PublicIpMath.ipFromJson(null))
        assertNull(PublicIpMath.ipFromJson(""))
        assertNull(PublicIpMath.ipFromJson("""{"foo":"bar"}"""))
        assertNull(PublicIpMath.ipFromJson("no es json"))
    }

    @Test
    fun `el asn se separa en numero y nombre`() {
        val asn = PublicIpMath.parseAsn("AS15169 Google LLC")

        assertEquals(15169, asn.number)
        assertEquals("Google LLC", asn.name)
    }

    @Test
    fun `un asn sin nombre deja el nombre vacio`() {
        val asn = PublicIpMath.parseAsn("AS3352")

        assertEquals(3352, asn.number)
        assertNull(asn.name)
    }

    @Test
    fun `un texto sin as no inventa el numero`() {
        val asn = PublicIpMath.parseAsn("Telefonica")

        assertNull(asn.number)
        assertEquals("Telefonica", asn.name)
    }

    @Test
    fun `los datos geograficos se leen completos`() {
        val geo = PublicIpMath.parseGeo(geoJson)!!

        assertEquals("80.24.1.2", geo.ip)
        assertEquals("Spain", geo.country)
        assertEquals("Madrid", geo.city)
        assertEquals("AS3352 TELEFONICA DE ESPANA S.A.U.", geo.organization)
        assertEquals(3352, geo.asn.number)
        assertEquals("TELEFONICA DE ESPANA S.A.U.", geo.asn.name)
        assertFalse(geo.isProxy)
        assertFalse(geo.isHosting)
    }

    @Test
    fun `un error del servicio no se toma como datos`() {
        assertNull(PublicIpMath.parseGeo("""{"error":true,"reason":"RateLimited"}"""))
        assertNull(PublicIpMath.parseGeo("""{"city":"Madrid"}"""))
        assertNull(PublicIpMath.parseGeo(null))
    }

    @Test
    fun `las marcas de proxy y alojamiento se leen`() {
        val geo = PublicIpMath.parseGeo(
            """{"ip":"1.1.1.1","country_name":"Australia","proxy":true,"hosting":true}""",
        )!!

        assertTrue(geo.isProxy)
        assertTrue(geo.isHosting)
    }

    @Test
    fun `las direcciones privadas se detectan`() {
        assertTrue(PublicIpMath.isPrivateIpv4("10.0.0.1"))
        assertTrue(PublicIpMath.isPrivateIpv4("172.16.5.4"))
        assertTrue(PublicIpMath.isPrivateIpv4("172.31.255.1"))
        assertTrue(PublicIpMath.isPrivateIpv4("192.168.1.20"))
        assertTrue(PublicIpMath.isPrivateIpv4("127.0.0.1"))
        assertTrue(PublicIpMath.isPrivateIpv4("169.254.1.1"))
    }

    @Test
    fun `una direccion publica no es privada`() {
        assertFalse(PublicIpMath.isPrivateIpv4("80.24.1.2"))
        assertFalse(PublicIpMath.isPrivateIpv4("172.32.0.1"))
        assertFalse(PublicIpMath.isPrivateIpv4("8.8.8.8"))
        assertFalse(PublicIpMath.isPrivateIpv4("no-es-ip"))
    }

    @Test
    fun `el rango 100 64 solo abarca hasta 100 127`() {
        assertTrue(PublicIpMath.isCgnatIpv4("100.64.0.1"))
        assertTrue(PublicIpMath.isCgnatIpv4("100.127.255.254"))
        assertFalse(PublicIpMath.isCgnatIpv4("100.63.0.1"))
        assertFalse(PublicIpMath.isCgnatIpv4("100.128.0.1"))
    }

    @Test
    fun `sin nat cuando las dos direcciones son iguales`() {
        assertEquals(
            NatSituation.NONE,
            PublicIpMath.natSituation("80.24.1.2", "80.24.1.2"),
        )
    }

    @Test
    fun `nat del router cuando la local es privada`() {
        assertEquals(
            NatSituation.ROUTER,
            PublicIpMath.natSituation("192.168.1.20", "80.24.1.2"),
        )
    }

    @Test
    fun `cgnat cuando la publica esta en el rango compartido`() {
        assertEquals(
            NatSituation.CGNAT,
            PublicIpMath.natSituation("100.64.1.2", "100.100.4.8"),
        )
    }

    @Test
    fun `sin datos la situacion es desconocida`() {
        assertEquals(NatSituation.UNKNOWN, PublicIpMath.natSituation(null, "80.24.1.2"))
        assertEquals(NatSituation.UNKNOWN, PublicIpMath.natSituation("192.168.1.20", null))
        assertEquals(NatSituation.UNKNOWN, PublicIpMath.natSituation("2a02::1", "80.24.1.2"))
    }

    @Test
    fun `la vpn del sistema no la apaga el servicio`() {
        assertTrue(PublicIpMath.vpnActive(systemVpn = true, serviceProxy = false))
        assertTrue(PublicIpMath.vpnActive(systemVpn = false, serviceProxy = true))
        assertFalse(PublicIpMath.vpnActive(systemVpn = false, serviceProxy = false))
    }

    @Test
    fun `las ipv4 e ipv6 se distinguen`() {
        assertTrue(PublicIpMath.isIpv4("192.168.1.1"))
        assertFalse(PublicIpMath.isIpv4("192.168.1.300"))
        assertTrue(PublicIpMath.isIpv6("2a02:9000::1"))
        assertFalse(PublicIpMath.isIpv6("80.24.1.2"))
    }
}
