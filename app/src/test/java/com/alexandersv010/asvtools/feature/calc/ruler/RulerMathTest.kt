package com.alexandersv010.asvtools.feature.calc.ruler

import org.junit.Assert.assertEquals
import org.junit.Test

/** Regla en cm y pulgadas, calibración con tarjeta y transportador. */
class RulerMathTest {

    @Test
    fun `convierte cm y pulgadas con el dpi`() {
        assertEquals(440f, RulerMath.dpiFromDensity(2.75f), 0.001f)
        assertEquals(160f, RulerMath.pxFromCm(2.54f, 160f), 0.01f)
        assertEquals(2.54f, RulerMath.cmFromPx(160f, 160f), 0.01f)
        assertEquals(440f, RulerMath.pxFromInches(1f, 440f), 0.01f)
        assertEquals(1f, RulerMath.inchesFromPx(440f, 440f), 0.01f)
        assertEquals(0f, RulerMath.pxFromCm(5f, 0f), 0.001f)
        assertEquals(160f, RulerMath.dpiFromDensity(-1f), 0.001f)
    }

    @Test
    fun `calibra la regla con el ancho de una tarjeta de credito`() {
        val dpi = 320f
        val expectedPx = RulerMath.pxFromCm(RulerMath.CARD_WIDTH_CM, dpi)
        assertEquals(1f, RulerMath.calibrationScaleFromCard(expectedPx, dpi), 0.001f)
        assertEquals(1.1f, RulerMath.calibrationScaleFromCard(expectedPx * 1.1f, dpi), 0.001f)
        assertEquals(1f, RulerMath.calibrationScaleFromCard(0f, dpi), 0.001f)
        assertEquals(1f, RulerMath.calibrationScaleFromCard(expectedPx, 0f), 0.001f)
        assertEquals(2f, RulerMath.calibrationScaleFromCard(expectedPx * 10f, dpi), 0.001f)
        assertEquals(352f, RulerMath.calibratedDpi(320f, 1.1f), 0.01f)
        assertEquals(160f, RulerMath.calibratedDpi(-5f, 1f), 0.001f)
        assertEquals(320f, RulerMath.calibratedDpi(320f, Float.NaN), 0.001f)
    }

    @Test
    fun `el transportador lee de 0 a 180 grados`() {
        assertEquals(0f, RulerMath.protractorReading(100f, 100f, 0f, 100f), 0.01f)
        assertEquals(90f, RulerMath.protractorReading(100f, 100f, 100f, 0f), 0.01f)
        assertEquals(180f, RulerMath.protractorReading(100f, 100f, 200f, 100f), 0.01f)
        assertEquals(45f, RulerMath.protractorReading(100f, 100f, 0f, 0f), 0.01f)
        assertEquals(135f, RulerMath.protractorReading(100f, 100f, 200f, 0f), 0.01f)
        // Un toque por debajo se refleja encima.
        assertEquals(90f, RulerMath.protractorReading(100f, 100f, 100f, 200f), 0.01f)
        assertEquals(90f, RulerMath.protractorReading(100f, 100f, 100f, 100f), 0.01f)
        assertEquals(90f, RulerMath.protractorReading(Float.NaN, 0f, 0f, 0f), 0.01f)
    }

    @Test
    fun `redondea, formatea y limita la lectura`() {
        assertEquals(45f, RulerMath.snapDegrees(46.2f, 5f), 0.001f)
        assertEquals(0f, RulerMath.snapDegrees(-20f, 5f), 0.001f)
        assertEquals(90f, RulerMath.snapDegrees(90f, 0f), 0.001f)
        assertEquals("45,0°", RulerMath.formatDegrees(45f))
        assertEquals("2,5 cm", RulerMath.formatCm(160f, 160f))
        assertEquals("1,00 in", RulerMath.formatInches(254f, 254f))
        assertEquals("110 %", RulerMath.formatScalePercent(1.1f))
    }
}
