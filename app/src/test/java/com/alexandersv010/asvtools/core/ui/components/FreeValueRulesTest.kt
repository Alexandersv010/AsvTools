package com.alexandersv010.asvtools.core.ui.components

import com.alexandersv010.asvtools.feature.clients.quotes.QuoteMath
import com.alexandersv010.asvtools.feature.codes.generator.QrImageSize
import com.alexandersv010.asvtools.feature.codes.generator.QrImageSizeRules
import com.alexandersv010.asvtools.feature.docs.ScanResolutionRules
import com.alexandersv010.asvtools.feature.health.food.FastingMath
import com.alexandersv010.asvtools.feature.health.food.WaterMath
import com.alexandersv010.asvtools.feature.health.mind.MindRules
import com.alexandersv010.asvtools.feature.images.pdf.ImagesToPdfMath
import com.alexandersv010.asvtools.feature.images.pdf.PdfPageSize
import com.alexandersv010.asvtools.feature.networktools.portscan.PortScanCustomPorts
import com.alexandersv010.asvtools.feature.networktools.stability.StabilityRules
import com.alexandersv010.asvtools.feature.texttools.json.JsonTools
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeValueRulesTest {

    @Test
    fun `enteros con rango aceptan limites y rechazan texto o fuera de rango`() {
        assertEquals(5, FreeValueRules.parseInteger(" 5 ", 1, 10))
        assertEquals(1, FreeValueRules.parseInteger("1", 1, 10))
        assertEquals(10, FreeValueRules.parseInteger("10", 1, 10))
        assertNull(FreeValueRules.parseInteger("0", 1, 10))
        assertNull(FreeValueRules.parseInteger("11", 1, 10))
        assertNull(FreeValueRules.parseInteger("2.5", 1, 10))
        assertNull(FreeValueRules.parseInteger("", 1, 10))
    }

    @Test
    fun `decimales aceptan coma y punto y rechazan infinitos`() {
        assertEquals(12.5, FreeValueRules.parseDecimal("12,5", 0.0, 100.0)!!, 0.0001)
        assertEquals(99.0, FreeValueRules.parseDecimal("99.0", 0.0, 100.0)!!, 0.0001)
        assertNull(FreeValueRules.parseDecimal("-1", 0.0, 100.0))
        assertNull(FreeValueRules.parseDecimal("101", 0.0, 100.0))
        assertNull(FreeValueRules.parseDecimal("abc", 0.0, 100.0))
        assertNull(FreeValueRules.parseDecimal("NaN", 0.0, 100.0))
    }

    @Test
    fun `el color hex exige seis digitos`() {
        assertEquals(0xFF00AAFFL, FreeValueRules.parseHexColor("#00aaff")!!)
        assertEquals(0xFFFFFFFFL, FreeValueRules.parseHexColor("FFFFFF")!!)
        assertNull(FreeValueRules.parseHexColor("#FFF"))
        assertNull(FreeValueRules.parseHexColor("#GGGGGG"))
        assertNull(FreeValueRules.parseHexColor(""))
    }

    @Test
    fun `el agua admite objetivo 1 a 40 y horas 1 a 24`() {
        assertEquals(20, WaterMath.parseGoal("20"))
        assertEquals(40, WaterMath.parseGoal("40"))
        assertNull(WaterMath.parseGoal("0"))
        assertNull(WaterMath.parseGoal("41"))
        assertEquals(12, WaterMath.parseIntervalHours("12"))
        assertNull(WaterMath.parseIntervalHours("25"))
    }

    @Test
    fun `mente limita pausas ruido meditacion y respiracion`() {
        assertEquals(5, MindRules.parseBreakMinutes("5"))
        assertNull(MindRules.parseBreakMinutes("61"))
        assertEquals(120, MindRules.parseBreakInterval("120"))
        assertNull(MindRules.parseBreakInterval("241"))
        assertEquals(90, MindRules.parseNoiseTimerMinutes("90"))
        assertNull(MindRules.parseNoiseTimerMinutes("481"))
        assertEquals(180, MindRules.parseMeditationMinutes("180"))
        assertNull(MindRules.parseMeditationMinutes("181"))
        assertEquals(30, MindRules.parseBreathingMinutes("30"))
        assertNull(MindRules.parseBreathingMinutes("61"))
    }

    @Test
    fun `el ayuno admite de 4 a 48 horas`() {
        assertEquals(16, FastingMath.parseHours("16"))
        assertEquals(48, FastingMath.parseHours("48"))
        assertNull(FastingMath.parseHours("3"))
        assertNull(FastingMath.parseHours("49"))
        assertNull(FastingMath.parseHours("ocho"))
    }

    @Test
    fun `los puertos libres aceptan sueltos rangos y rechazan lo invalido`() {
        assertEquals(listOf(22), PortScanCustomPorts.parse("22"))
        assertEquals(listOf(22, 80, 443), PortScanCustomPorts.parse("22, 80 443"))
        assertEquals((1000..1004).toList(), PortScanCustomPorts.parse("1000-1004"))
        assertEquals(listOf(8000, 8080), PortScanCustomPorts.parse("8000,8080"))
        assertEquals(listOf(80, 8000, 8001, 8002), PortScanCustomPorts.parse("80, 8000-8002"))
        assertEquals(emptyList<Int>(), PortScanCustomPorts.parse("  "))
        assertNull(PortScanCustomPorts.parse("0"))
        assertNull(PortScanCustomPorts.parse("65536"))
        assertNull(PortScanCustomPorts.parse("100-90"))
        assertNull(PortScanCustomPorts.parse("80,abc"))
        assertNull(PortScanCustomPorts.parse("1-3000"))
    }

    @Test
    fun `la estabilidad admite segundos de 1 a 60`() {
        assertEquals(1, StabilityRules.parseIntervalSeconds("1"))
        assertEquals(60, StabilityRules.parseIntervalSeconds("60"))
        assertNull(StabilityRules.parseIntervalSeconds("0"))
        assertNull(StabilityRules.parseIntervalSeconds("61"))
        assertEquals(10_000L, StabilityRules.intervalMsFor(10))
        assertEquals(60_000L, StabilityRules.intervalMsFor(99))
    }

    @Test
    fun `el IVA admite enteros de 0 a 100`() {
        assertEquals(21, QuoteMath.parseVatPercent("21"))
        assertEquals(100, QuoteMath.parseVatPercent("100"))
        assertNull(QuoteMath.parseVatPercent("101"))
        assertNull(QuoteMath.parseVatPercent("21.5"))
        assertNull(QuoteMath.parseVatPercent("-1"))
    }

    @Test
    fun `el sangrado JSON admite de 0 a 8 y pretty usa el valor`() {
        assertEquals(0, JsonTools.parseIndent("0"))
        assertEquals(8, JsonTools.parseIndent("8"))
        assertNull(JsonTools.parseIndent("9"))
        assertNull(JsonTools.parseIndent("-1"))
        val formatted = JsonTools.pretty("{\"a\":1}", 3)
        assertTrue(formatted.contains("\n   \"a\": 1"))
        val noIndent = JsonTools.pretty("{\"a\":1}", 0)
        assertTrue(noIndent.contains("\"a\": 1"))
    }

    @Test
    fun `el tamano QR y barcode admite de 128 a 4096 px`() {
        assertEquals(512, QrImageSizeRules.parse("512"))
        assertEquals(4096, QrImageSizeRules.parse("4096"))
        assertNull(QrImageSizeRules.parse("127"))
        assertNull(QrImageSizeRules.parse("4097"))
        assertEquals(512, QrImageSizeRules.resolve(QrImageSize.MEDIUM, "512"))
        assertEquals(QrImageSize.MEDIUM.pixels, QrImageSizeRules.resolve(QrImageSize.MEDIUM, "x"))
        assertEquals(QrImageSize.LARGE.pixels, QrImageSizeRules.resolve(QrImageSize.LARGE, ""))
    }

    @Test
    fun `el escaner admite un ancho de 400 a 6000 px`() {
        assertEquals(400, ScanResolutionRules.parseWidthPx("400"))
        assertEquals(6000, ScanResolutionRules.parseWidthPx("6000"))
        assertNull(ScanResolutionRules.parseWidthPx("399"))
        assertNull(ScanResolutionRules.parseWidthPx("6001"))
    }

    @Test
    fun `el PDF admite paginas propias de 10 a 2000 mm con decimales`() {
        assertNotNull(ImagesToPdfMath.customPageSize("210", "297"))
        assertEquals(
            PdfPageSize(
                ImagesToPdfMath.mmToPt(210.0),
                ImagesToPdfMath.mmToPt(297.0),
            ),
            ImagesToPdfMath.customPageSize("210", "297"),
        )
        assertEquals(
            PdfPageSize(
                ImagesToPdfMath.mmToPt(100.5),
                ImagesToPdfMath.mmToPt(148.5),
            ),
            ImagesToPdfMath.customPageSize("100,5", "148.5"),
        )
        assertNull(ImagesToPdfMath.customPageSize("9", "297"))
        assertNull(ImagesToPdfMath.customPageSize("210", "2001"))
        assertNull(ImagesToPdfMath.customPageSize("", "297"))
        assertEquals(595, ImagesToPdfMath.mmToPt(210.0))
    }
}
