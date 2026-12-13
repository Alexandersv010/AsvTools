package com.alexandersv010.asvtools.feature.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas locales de «Analizar enlace», sin red. */
class LinkAnalysisTest {

    private fun issues(url: String): List<LinkIssue> =
        analyzeLink(url).findings.map { finding -> finding.issue }

    @Test
    fun `a clean https link has no findings`() {
        val report = analyzeLink("https://www.ejemplo.com/ruta")
        assertEquals(0, report.score)
        assertEquals(RiskLevel.LOW, report.level)
        assertTrue(report.findings.isEmpty())
        assertEquals("www.ejemplo.com", report.host)
        assertEquals(443, report.port)
    }

    @Test
    fun `only http and https are web links`() {
        assertEquals(listOf(LinkIssue.NOT_WEB), issues("ftp://ejemplo.com/archivo"))
        assertEquals(listOf(LinkIssue.NOT_WEB), issues("ejemplo.com/ruta"))
        assertEquals(listOf(LinkIssue.NOT_WEB), issues(""))
        assertEquals(40, analyzeLink("javascript:alert(1)").score)
    }

    @Test
    fun `credentials inside the link are flagged`() {
        assertTrue(
            LinkIssue.CREDENTIALS in issues("http://usuario:clave@ejemplo.com/"),
        )
    }

    @Test
    fun `literal ip instead of domain is flagged`() {
        assertTrue(LinkIssue.IP_HOST in issues("http://192.168.1.1/login"))
        assertTrue(LinkIssue.IP_HOST in issues("https://[::1]/"))
        assertFalse(LinkIssue.IP_HOST in issues("https://ejemplo.com/"))
        assertTrue(isIpLiteral("10.0.0.255"))
        assertFalse(isIpLiteral("10.0.0.256"))
        assertFalse(isIpLiteral("ejemplo.com"))
    }

    @Test
    fun `punycode or odd characters are flagged`() {
        assertTrue(LinkIssue.PUNYCODE in issues("https://xn--banc-9qa.com/"))
        assertTrue(isPunycodeOrOdd("bancó.com"))
        assertFalse(LinkIssue.PUNYCODE in issues("https://banco.com/"))
    }

    @Test
    fun `more than four subdomains are flagged`() {
        assertTrue(LinkIssue.MANY_SUBDOMAINS in issues("https://a.b.c.d.e.ejemplo.com/"))
        assertFalse(LinkIssue.MANY_SUBDOMAINS in issues("https://a.b.c.ejemplo.com/"))
        assertEquals(5, subdomainCount("a.b.c.d.e.ejemplo.com"))
        assertEquals(0, subdomainCount("192.168.1.1"))
    }

    @Test
    fun `known shorteners are flagged`() {
        assertTrue(LinkIssue.SHORTENER in issues("https://bit.ly/abc"))
        assertTrue(LinkIssue.SHORTENER in issues("https://www.tinyurl.com/abc"))
        assertTrue(isShortener("t.co"))
        assertFalse(isShortener("ejemplo.com"))
    }

    @Test
    fun `phishing words in domain or path are flagged`() {
        assertTrue(LinkIssue.PHISHING_WORDS in issues("https://mi-banco.com/"))
        assertTrue(LinkIssue.PHISHING_WORDS in issues("https://ejemplo.com/actualizar-cuenta"))
        assertTrue(
            LinkIssue.PHISHING_WORDS in issues("https://ejemplo.com/verify?account=1"),
        )
        assertTrue(hasPhishingWords("ejemplo.com", "/contraseña"))
        assertFalse(hasPhishingWords("ejemplo.com", "/blog/nota"))
    }

    @Test
    fun `unusual port is flagged`() {
        assertTrue(LinkIssue.UNUSUAL_PORT in issues("https://ejemplo.com:8443/x"))
        assertFalse(LinkIssue.UNUSUAL_PORT in issues("https://ejemplo.com:443/x"))
        assertFalse(LinkIssue.UNUSUAL_PORT in issues("http://ejemplo.com:80/x"))
    }

    @Test
    fun `executable endings are flagged`() {
        assertTrue(LinkIssue.EXECUTABLE in issues("https://ejemplo.com/descarga/app.apk"))
        assertTrue(LinkIssue.EXECUTABLE in issues("https://ejemplo.com/setup.EXE"))
        assertFalse(LinkIssue.EXECUTABLE in issues("https://ejemplo.com/foto.jpg"))
        assertFalse(hasExecutableEnding("/app.apk/preview"))
    }

    @Test
    fun `scores add up and stop at one hundred`() {
        val report = analyzeLink("http://192.168.1.1:8080/login/app.apk")
        assertEquals(65, report.score)
        assertEquals(RiskLevel.MEDIUM, report.level)
        assertTrue(analyzeLink("http://192.168.1.1:8080/login/app.apk?x=bb").score <= 100)
    }

    @Test
    fun `port is read from the url`() {
        val target = parseLinkTarget("https://ejemplo.com:9443/ruta?x=1")
        assertEquals("https", target?.scheme)
        assertEquals("ejemplo.com", target?.host)
        assertEquals(9443, target?.port)
        assertEquals("/ruta?x=1", target?.pathAndQuery)
    }

    @Test
    fun `each finding has its text and severity`() {
        val findings = analyzeLink("http://10.0.0.1/app.apk").findings
        assertTrue(findings.all { finding -> finding.text.isNotBlank() })
        assertEquals(
            LinkSeverity.WARNING,
            findings.first { finding -> finding.issue == LinkIssue.IP_HOST }.issue.severity,
        )
        assertEquals(
            LinkSeverity.HIGH,
            findings.first { finding -> finding.issue == LinkIssue.EXECUTABLE }.issue.severity,
        )
    }
}
