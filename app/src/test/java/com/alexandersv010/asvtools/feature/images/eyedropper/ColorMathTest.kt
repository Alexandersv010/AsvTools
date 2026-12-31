package com.alexandersv010.asvtools.feature.images.eyedropper

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Conversiones de color HEX, RGB y HSL, y lectura del píxel central. */
class ColorMathTest {

    @Test
    fun `convierte RGB a HEX y vuelve`() {
        assertEquals("#FF8000", ColorMath.toHex(255, 128, 0))
        assertEquals("#0000FF", ColorMath.toHex(-10, 0, 300))
        val parsed = ColorMath.fromHex("  #ff8000 ")
        assertEquals(RgbColor(255, 128, 0), parsed)
        assertEquals(RgbColor(0x12, 0xAB, 0xCD), ColorMath.fromHex("12ABCD"))
        assertNull(ColorMath.fromHex("#12345"))
        assertNull(ColorMath.fromHex("#GGGGGG"))
        assertNull(ColorMath.fromHex(""))
    }

    @Test
    fun `convierte RGB a HSL con colores conocidos`() {
        val red = ColorMath.rgbToHsl(255, 0, 0)
        assertEquals(0f, red.h, 0.01f)
        assertEquals(100f, red.s, 0.01f)
        assertEquals(50f, red.l, 0.01f)

        val blue = ColorMath.rgbToHsl(0, 0, 255)
        assertEquals(240f, blue.h, 0.01f)
        assertEquals(100f, blue.s, 0.01f)
        assertEquals(50f, blue.l, 0.01f)

        val gray = ColorMath.rgbToHsl(128, 128, 128)
        assertEquals(0f, gray.s, 0.01f)

        val white = ColorMath.rgbToHsl(255, 255, 255)
        assertEquals(100f, white.l, 0.01f)
    }

    @Test
    fun `convierte HSL a RGB y conserva el color en ida y vuelta`() {
        assertEquals(RgbColor(0, 255, 0), ColorMath.hslToRgb(120f, 100f, 50f))
        assertEquals(RgbColor(255, 255, 255), ColorMath.hslToRgb(0f, 0f, 100f))
        assertEquals(RgbColor(0, 0, 0), ColorMath.hslToRgb(0f, 0f, 0f))

        val original = RgbColor(37, 142, 209)
        val hsl = original.hsl
        val roundTrip = ColorMath.hslToRgb(hsl.h, hsl.s, hsl.l)
        assertTrue(abs(roundTrip.r - original.r) <= 1)
        assertTrue(abs(roundTrip.g - original.g) <= 1)
        assertTrue(abs(roundTrip.b - original.b) <= 1)
    }

    @Test
    fun `formatea RGB y HSL`() {
        assertEquals("rgb(255, 128, 0)", ColorMath.formatRgb(255, 128, 0))
        assertEquals("rgb(0, 0, 255)", ColorMath.formatRgb(-3, 0, 999))
        assertEquals("hsl(210, 50%, 40%)", ColorMath.formatHsl(HslColor(210.2f, 50.4f, 40f)))
        assertEquals("hsl(0, 0%, 0%)", ColorMath.formatHsl(HslColor(0f, -5f, 0f)))
    }

    @Test
    fun `convierte YUV a RGB`() {
        val gray = ColorMath.yuvToRgb(128, 128, 128)
        assertTrue(abs(gray.r - 128) <= 1)
        assertTrue(abs(gray.g - 128) <= 1)
        assertTrue(abs(gray.b - 128) <= 1)
        val red = ColorMath.yuvToRgb(76, 85, 255)
        assertTrue(red.r > 240)
        assertTrue(red.g < 20)
        assertTrue(red.b < 20)
    }

    @Test
    fun `saca la media del centro de la imagen`() {
        val width = 5
        val height = 5
        val pixels = IntArray(width * height) { 0xFF102030.toInt() }
        val centerIndex = 2 * width + 2
        pixels[centerIndex] = 0xFF0000FF.toInt()
        assertEquals(
            RgbColor(0, 0, 255),
            ColorMath.centerAverageColor(pixels, width, height, radius = 0),
        )
        val average = ColorMath.centerAverageColor(pixels, width, height, radius = 1)
        assertNotNull(average)
        // 8 píxeles de fondo y 1 azul en el centro.
        assertEquals(((8 * 0x10 + 0) / 9), average!!.r)
        assertEquals(((8 * 0x20 + 0) / 9), average.g)
        assertEquals(((8 * 0x30 + 255) / 9), average.b)
        assertNull(ColorMath.centerAverageColor(IntArray(3), width, height))
        assertNull(ColorMath.centerAverageColor(IntArray(0), 0, height))
    }
}
