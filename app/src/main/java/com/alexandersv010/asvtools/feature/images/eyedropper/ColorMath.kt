package com.alexandersv010.asvtools.feature.images.eyedropper

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Color RGB con canales 0..255. */
data class RgbColor(val r: Int, val g: Int, val b: Int) {
    val hex: String get() = ColorMath.toHex(r, g, b)
    val hsl: HslColor get() = ColorMath.rgbToHsl(r, g, b)
}

/** Color HSL: tono 0..360, saturación y luminosidad 0..100. */
data class HslColor(val h: Float, val s: Float, val l: Float)

/** Conversión y formato de color, sin Android para poder probarla en JVM. */
object ColorMath {

    fun clampChannel(value: Int): Int = value.coerceIn(0, 255)

    fun toHex(r: Int, g: Int, b: Int): String =
        String.format(Locale.ROOT, "#%02X%02X%02X", clampChannel(r), clampChannel(g), clampChannel(b))

    /** Lee `#RRGGBB` (o `RRGGBB`); null si no tiene seis dígitos hexadecimales. */
    fun fromHex(hex: String): RgbColor? {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6 || !clean.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
        val value = clean.toIntOrNull(16) ?: return null
        return RgbColor(
            r = (value shr 16) and 0xFF,
            g = (value shr 8) and 0xFF,
            b = value and 0xFF,
        )
    }

    fun rgbToHsl(r: Int, g: Int, b: Int): HslColor {
        val red = clampChannel(r) / 255f
        val green = clampChannel(g) / 255f
        val blue = clampChannel(b) / 255f
        val maxValue = max(red, max(green, blue))
        val minValue = min(red, min(green, blue))
        val delta = maxValue - minValue
        val lightness = (maxValue + minValue) / 2f
        val saturation = if (delta == 0f) 0f else delta / (1f - abs(2f * lightness - 1f))
        val hue = when {
            delta == 0f -> 0f
            maxValue == red -> 60f * (((green - blue) / delta) % 6f)
            maxValue == green -> 60f * (((blue - red) / delta) + 2f)
            else -> 60f * (((red - green) / delta) + 4f)
        }
        val normalizedHue = if (hue < 0f) hue + 360f else hue
        return HslColor(
            h = normalizedHue.coerceIn(0f, 360f),
            s = (saturation.coerceIn(0f, 1f) * 100f),
            l = (lightness.coerceIn(0f, 1f) * 100f),
        )
    }

    fun hslToRgb(h: Float, s: Float, l: Float): RgbColor {
        val hue = if (h.isFinite()) ((h % 360f) + 360f) % 360f else 0f
        val saturation = (if (s.isFinite()) s else 0f).coerceIn(0f, 100f) / 100f
        val lightness = (if (l.isFinite()) l else 0f).coerceIn(0f, 100f) / 100f
        val chroma = (1f - abs(2f * lightness - 1f)) * saturation
        val segment = hue / 60f
        val x = chroma * (1f - abs(segment % 2f - 1f))
        val (r1, g1, b1) = when (segment.toInt()) {
            0 -> Triple(chroma, x, 0f)
            1 -> Triple(x, chroma, 0f)
            2 -> Triple(0f, chroma, x)
            3 -> Triple(0f, x, chroma)
            4 -> Triple(x, 0f, chroma)
            else -> Triple(chroma, 0f, x)
        }
        val m = lightness - chroma / 2f
        return RgbColor(
            r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255),
            g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255),
            b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255),
        )
    }

    fun formatRgb(r: Int, g: Int, b: Int): String =
        "rgb(${clampChannel(r)}, ${clampChannel(g)}, ${clampChannel(b)})"

    fun formatHsl(hsl: HslColor): String {
        val h = hsl.h.roundToInt().coerceIn(0, 360)
        val s = hsl.s.roundToInt().coerceIn(0, 100)
        val l = hsl.l.roundToInt().coerceIn(0, 100)
        return "hsl($h, $s%, $l%)"
    }

    /** Convierte un píxel YUV 4:2:0 (BT.601) a RGB. */
    fun yuvToRgb(y: Int, u: Int, v: Int): RgbColor {
        val luma = clampChannel(y)
        val cb = clampChannel(u) - 128
        val cr = clampChannel(v) - 128
        val r = luma + 1.402f * cr
        val g = luma - 0.344136f * cb - 0.714136f * cr
        val b = luma + 1.772f * cb
        return RgbColor(
            r = r.roundToInt().coerceIn(0, 255),
            g = g.roundToInt().coerceIn(0, 255),
            b = b.roundToInt().coerceIn(0, 255),
        )
    }

    /**
     * Media de los píxeles ARGB en un cuadrado de radio [radius] alrededor del
     * centro de una imagen de [width] × [height]. Null si los datos no cuadran.
     */
    fun centerAverageColor(pixels: IntArray, width: Int, height: Int, radius: Int = 2): RgbColor? {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return null
        val centerX = width / 2
        val centerY = height / 2
        val safeRadius = radius.coerceIn(0, 16)
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0L
        for (y in (centerY - safeRadius).coerceAtLeast(0)..(centerY + safeRadius).coerceAtMost(height - 1)) {
            for (x in (centerX - safeRadius).coerceAtLeast(0)..(centerX + safeRadius).coerceAtMost(width - 1)) {
                val pixel = pixels[y * width + x]
                sumR += (pixel shr 16) and 0xFF
                sumG += (pixel shr 8) and 0xFF
                sumB += pixel and 0xFF
                count += 1
            }
        }
        if (count == 0L) return null
        return RgbColor(
            r = (sumR / count).toInt().coerceIn(0, 255),
            g = (sumG / count).toInt().coerceIn(0, 255),
            b = (sumB / count).toInt().coerceIn(0, 255),
        )
    }
}
