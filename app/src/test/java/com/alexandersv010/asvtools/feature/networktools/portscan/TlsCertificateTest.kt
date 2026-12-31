package com.alexandersv010.asvtools.feature.networktools.portscan

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TlsCertificateTest {

    private val expiry = utc("2027-01-01")
    private val now = utc("2026-12-20")

    @Test
    fun `saca el CN de un nombre distinguido`() {
        assertEquals("Router", commonNameOf("CN=Router,O=Local,C=ES"))
        assertEquals("Mi Router", commonNameOf("O=Local, CN=Mi Router, C=ES"))
        assertEquals("Router", commonNameOf("cn=Router"))
        assertNull(commonNameOf("O=Local,C=ES"))
        assertNull(commonNameOf(""))
        assertNull(commonNameOf(null))
    }

    @Test
    fun `resume un certificado autofirmado con su caducidad`() {
        val info = TlsCertificateInfo(
            subject = "Router",
            issuer = "Router",
            validToEpochMs = expiry,
            selfSigned = true,
        )
        assertEquals("Router · autofirmado · caduca 2027-01-01", formatTlsCertificate(info, now))
    }

    @Test
    fun `resume un certificado emitido por una autoridad`() {
        val info = TlsCertificateInfo(
            subject = "router.local",
            issuer = "AsvTools CA",
            validToEpochMs = expiry,
            selfSigned = false,
        )
        assertEquals(
            "router.local · emitido por AsvTools CA · caduca 2027-01-01",
            formatTlsCertificate(info, now),
        )
    }

    @Test
    fun `marca un certificado caducado`() {
        val info = TlsCertificateInfo(
            subject = "Router",
            issuer = null,
            validToEpochMs = utc("2026-01-01"),
            selfSigned = true,
        )
        assertEquals("Router · autofirmado · caducado el 2026-01-01", formatTlsCertificate(info, now))
    }

    @Test
    fun `sin datos devuelve un texto neutro`() {
        assertEquals(
            "sin datos",
            formatTlsCertificate(
                TlsCertificateInfo(subject = null, issuer = null, validToEpochMs = null, selfSigned = false),
                now,
            ),
        )
    }

    @Test
    fun `compara el nombre del host con CN y comodines`() {
        assertTrue(hostnameMatchesCertificate("router.local", listOf("router.local")))
        assertTrue(hostnameMatchesCertificate("Router.Local.", listOf("router.local")))
        assertTrue(hostnameMatchesCertificate("www.ejemplo.com", listOf("*.ejemplo.com")))
        assertTrue(hostnameMatchesCertificate("a.ejemplo.com", listOf("ejemplo.com", "*.ejemplo.com")))
        assertTrue(!hostnameMatchesCertificate("ejemplo.com", listOf("*.ejemplo.com")))
        assertTrue(!hostnameMatchesCertificate("a.b.ejemplo.com", listOf("*.ejemplo.com")))
        assertTrue(!hostnameMatchesCertificate("otro.com", listOf("ejemplo.com")))
        assertTrue(hostnameMatchesCertificate("192.168.1.1", listOf("192.168.1.1")))
        assertTrue(!hostnameMatchesCertificate("", listOf("router.local")))
        assertTrue(!hostnameMatchesCertificate("router.local", emptyList()))
    }

    @Test
    fun `calcula los dias para caducar`() {
        assertEquals(12L, daysUntilExpiry(expiry, now))
        assertEquals(-10L, daysUntilExpiry(utc("2026-12-10"), now))
        assertNull(daysUntilExpiry(null, now))
        assertEquals("caduca en 12 días", tlsExpiryText(expiry, now))
        assertEquals("caduca en 1 día", tlsExpiryText(utc("2026-12-21"), now))
        assertEquals("caduca hoy", tlsExpiryText(utc("2026-12-20"), now))
        assertEquals("caducado ayer", tlsExpiryText(utc("2026-12-19"), now))
        assertEquals("caducado hace 10 días", tlsExpiryText(utc("2026-12-10"), now))
        assertEquals("sin datos", tlsExpiryText(null, now))
    }

    @Test
    fun `resume el resultado TLS ampliado`() {
        val info = TlsCertificateInfo(
            subject = "router.local",
            issuer = "AsvTools CA",
            validToEpochMs = expiry,
            selfSigned = false,
            tlsVersions = listOf("TLS 1.2", "TLS 1.3"),
            chainTrusted = true,
            hostnameMatches = true,
            hsts = false,
        )
        assertEquals(
            "Versiones TLS: TLS 1.2, TLS 1.3\n" +
                "Cadena de confianza: válida\n" +
                "Nombre del certificado: coincide\n" +
                "Caducidad: caduca en 12 días\n" +
                "HSTS: no",
            formatTlsDetails(info, now),
        )
        assertEquals(
            "router.local · emitido por AsvTools CA · caduca 2027-01-01",
            formatTlsCertificate(info, now),
        )
    }

    @Test
    fun `sin comprobaciones el detalle TLS queda neutro`() {
        val info = TlsCertificateInfo(
            subject = null,
            issuer = null,
            validToEpochMs = null,
            selfSigned = false,
            chainTrusted = false,
            hostnameMatches = false,
            hsts = true,
        )
        assertEquals(
            "Versiones TLS: sin datos\n" +
                "Cadena de confianza: no válida\n" +
                "Nombre del certificado: no coincide\n" +
                "Caducidad: sin datos\n" +
                "HSTS: sí",
            formatTlsDetails(info, now),
        )
        val empty = TlsCertificateInfo(null, null, null, false)
        assertEquals(
            "Versiones TLS: sin datos\n" +
                "Cadena de confianza: sin datos\n" +
                "Nombre del certificado: sin datos\n" +
                "Caducidad: sin datos\n" +
                "HSTS: sin datos",
            formatTlsDetails(empty, now),
        )
    }

    private fun utc(date: String): Long =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .parse(date)!!
            .time
}
