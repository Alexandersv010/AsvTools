package com.alexandersv010.asvtools.feature.stl.generators

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import kotlin.math.ceil
import kotlin.math.max

/**
 * Dibuja el texto con la fuente del sistema Android en un mapa de bits
 * transparente. Es la única parte del generador de texto que depende de Android.
 */
class AndroidTextMaskRenderer : TextMaskRenderer {

    override fun render(text: String, fontFamily: String, heightPx: Int): GrayImage? {
        if (text.isEmpty()) return null
        val target = heightPx.coerceIn(24, 512)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = runCatching { Typeface.create(fontFamily, Typeface.NORMAL) }.getOrDefault(Typeface.DEFAULT)
            textSize = target.toFloat() * 1.35f
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        val metrics = paint.fontMetrics
        val width = ceil(paint.measureText(text)).toInt().coerceAtLeast(1)
        val height = ceil(metrics.descent - metrics.ascent).toInt().coerceAtLeast(1)
        val padding = max(2, target / 16)
        val bitmapWidth = width + padding * 2
        val bitmapHeight = height + padding * 2
        val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)
        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        val baseline = padding - metrics.ascent
        canvas.drawText(text, padding.toFloat(), baseline, paint)
        val pixels = IntArray(bitmapWidth * bitmapHeight)
        bitmap.getPixels(pixels, 0, bitmapWidth, 0, 0, bitmapWidth, bitmapHeight)
        bitmap.recycle()
        val image = GrayImage.fromArgb(bitmapWidth, bitmapHeight, pixels)
        val cropped = ImageStlGenerator.cropMask(image, alphaThreshold = 0.06f)
        return if (cropped.hasAlpha) cropped else null
    }
}
