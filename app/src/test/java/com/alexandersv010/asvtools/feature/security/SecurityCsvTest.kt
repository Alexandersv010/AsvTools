package com.alexandersv010.asvtools.feature.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** CSV de la auditoría: cabecera, filas y escapado. */
class SecurityCsvTest {

    private fun app(
        label: String = "App",
        packageName: String = "com.test.app",
        signals: AppSignals = AppSignals(targetSdk = 34),
        signature: AppSignature? = null,
    ): InstalledAppInfo = InstalledAppInfo(
        packageName = packageName,
        label = label,
        versionName = "1.0",
        installer = null,
        sideloaded = true,
        isSystem = false,
        apkBytes = 2_048L,
        targetSdk = 34,
        minSdk = 26,
        installedAt = 0L,
        updatedAt = 0L,
        signature = signature,
        signals = signals,
        permissions = emptyList(),
    )

    @Test
    fun `header has twelve columns`() {
        assertEquals(12, AUDIT_CSV_HEADER.size)
        assertEquals("Nombre", AUDIT_CSV_HEADER.first())
        assertEquals("Firma SHA-256", AUDIT_CSV_HEADER.last())
    }

    @Test
    fun `row keeps the main risk reason`() {
        val entry = app(signals = AppSignals(accessibility = true, sideloaded = true))
        val row = auditCsvRows(listOf(entry)).single()
        assertEquals(12, row.size)
        assertEquals("App", row[0])
        assertEquals("No consta", row[3])
        assertEquals("Sí", row[4])
        assertEquals("35", row[5])
        assertEquals("Bajo", row[6])
        assertEquals(riskReasonText(RiskReason.ACCESSIBILITY), row[7])
    }

    @Test
    fun `row without signature leaves the column empty`() {
        val row = auditCsvRows(listOf(app())).single()
        assertEquals("", row[11])
    }

    @Test
    fun `commas and quotes are escaped`() {
        val entry = app(label = "App, con \"comillas\"")
        val text = auditCsvText(listOf(entry))
        assertTrue(text.contains("\"App, con \"\"comillas\"\"\""))
    }

    @Test
    fun `text has a header and one line per app`() {
        val text = auditCsvText(listOf(app(label = "Uno"), app(label = "Dos", packageName = "com.dos")))
        val lines = text.trim().lines()
        assertEquals(3, lines.size)
        assertEquals(AUDIT_CSV_HEADER.first(), lines.first().substringBefore(','))
        assertTrue(lines[1].startsWith("Uno"))
        assertTrue(lines[2].startsWith("Dos"))
    }
}
