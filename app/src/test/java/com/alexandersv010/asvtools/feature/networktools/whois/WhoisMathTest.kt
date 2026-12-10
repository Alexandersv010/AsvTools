package com.alexandersv010.asvtools.feature.networktools.whois

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhoisMathTest {

    private val domainJson = """
        {
          "objectClassName": "domain",
          "handle": "2336799_DOMAIN_COM-VRSN",
          "ldhName": "EXAMPLE.COM",
          "status": ["client transfer prohibited"],
          "events": [
            {"eventAction": "registration", "eventDate": "1995-08-14T04:00:00Z"},
            {"eventAction": "expiration", "eventDate": "2027-08-13T04:00:00Z"},
            {"eventAction": "last changed", "eventDate": "2024-08-14T07:01:38Z"}
          ],
          "entities": [
            {
              "roles": ["registrar"],
              "vcardArray": ["vcard", [["version", {}, "text", "4.0"], ["fn", {}, "text", "RESERVED-Internet Assigned Numbers Authority"]]]
            },
            {
              "roles": ["registrant"],
              "vcardArray": ["vcard", [["fn", {}, "text", "Example Org"]]]
            }
          ],
          "nameservers": [
            {"ldhName": "A.IANA-SERVERS.NET"},
            {"ldhName": "B.IANA-SERVERS.NET"}
          ]
        }
    """.trimIndent()

    private val ipJson = """
        {
          "objectClassName": "ip network",
          "handle": "80.0.0.0 - 80.63.255.255",
          "name": "TELEFONICA",
          "country": "ES",
          "startAddress": "80.0.0.0",
          "endAddress": "80.63.255.255",
          "ipVersion": "v4",
          "events": [{"eventAction": "registration", "eventDate": "2001-09-05T00:00:00Z"}]
        }
    """.trimIndent()

    @Test
    fun `un dominio valido se reconoce`() {
        assertEquals(WhoisTarget.Domain("example.com"), WhoisMath.target("Example.COM."))
        assertTrue(WhoisMath.isValidDomain("sub.example.co.uk"))
    }

    @Test
    fun `un dominio invalido no pasa`() {
        assertNull(WhoisMath.target("ejemplo"))
        assertNull(WhoisMath.target("con espacio.com"))
        assertNull(WhoisMath.target(""))
        assertFalse(WhoisMath.isValidDomain("ejemplo..com"))
    }

    @Test
    fun `una ip se reconoce como ip`() {
        assertEquals(WhoisTarget.Ip("8.8.8.8"), WhoisMath.target("8.8.8.8"))
        assertEquals(WhoisTarget.Ip("2001:db8::1"), WhoisMath.target("2001:db8::1"))
    }

    @Test
    fun `las fechas iso se formatean en espanol`() {
        assertEquals("14 ago 1995", WhoisMath.formatDate("1995-08-14T04:00:00Z"))
        assertEquals("1 ene 2026", WhoisMath.formatDate("2026-01-01T00:00:00+01:00"))
        assertEquals("9 dic 2026", WhoisMath.formatDate("2026-12-09"))
    }

    @Test
    fun `una fecha rota no rompe la pantalla`() {
        assertNull(WhoisMath.formatDate(null))
        assertNull(WhoisMath.formatDate(""))
        assertNull(WhoisMath.formatDate("ayer"))
        assertNull(WhoisMath.formatDate("1995-13-40T00:00:00Z"))
    }

    @Test
    fun `un dominio rdap se parsea por bloques`() {
        val record = WhoisMath.parse(domainJson)!!

        assertEquals("domain", record.kind)
        assertEquals("EXAMPLE.COM", record.name)
        assertEquals("2336799_DOMAIN_COM-VRSN", record.handle)
        assertEquals(listOf("client transfer prohibited"), record.statuses)
        assertEquals(listOf("A.IANA-SERVERS.NET", "B.IANA-SERVERS.NET"), record.nameservers)
        assertEquals("RESERVED-Internet Assigned Numbers Authority", record.entityFor("registrar")?.name)
        assertEquals("Example Org", record.entityFor("registrant")?.name)
        assertEquals("1995-08-14T04:00:00Z", record.eventDate("registration"))
        assertEquals(domainJson, record.raw)
    }

    @Test
    fun `los eventos se guardan con su accion`() {
        val record = WhoisMath.parse(domainJson)!!

        assertEquals(3, record.events.size)
        assertEquals("expiration", record.events[1].action)
    }

    @Test
    fun `una red ip rdap se parsea`() {
        val record = WhoisMath.parse(ipJson)!!

        assertEquals("ip network", record.kind)
        assertEquals("80.0.0.0", record.startAddress)
        assertEquals("80.63.255.255", record.endAddress)
        assertEquals("ES", record.country)
        assertEquals("v4", record.ipVersion)
        assertEquals("TELEFONICA", record.name)
    }

    @Test
    fun `una entidad sin nombre no inventa contacto`() {
        val json = """{"objectClassName":"domain","ldhName":"X.COM","entities":[{"roles":["registrar"]}]}"""
        val record = WhoisMath.parse(json)!!

        assertEquals(1, record.entities.size)
        assertNull(record.entities.first().name)
    }

    @Test
    fun `una respuesta que no es rdap devuelve null`() {
        assertNull(WhoisMath.parse("no es json"))
        assertNull(WhoisMath.parse("""{"foo":"bar"}"""))
        assertNull(WhoisMath.parse("{}"))
    }

    @Test
    fun `los campos que faltan quedan vacios`() {
        val record = WhoisMath.parse("""{"objectClassName":"domain","ldhName":"X.COM"}""")!!

        assertNull(record.country)
        assertTrue(record.statuses.isEmpty())
        assertTrue(record.nameservers.isEmpty())
        assertTrue(record.events.isEmpty())
        assertTrue(record.entities.isEmpty())
    }

    @Test
    fun `el rol del contacto no distingue mayusculas`() {
        val record = WhoisMath.parse(domainJson)!!

        assertEquals("RESERVED-Internet Assigned Numbers Authority", record.entityFor("REGISTRAR")?.name)
    }
}
