package com.alexandersv010.asvtools.feature.networktools.portscan

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    private fun utc(date: String): Long =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .parse(date)!!
            .time
}
