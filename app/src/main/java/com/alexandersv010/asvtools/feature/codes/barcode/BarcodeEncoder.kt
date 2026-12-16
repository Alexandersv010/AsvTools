package com.alexandersv010.asvtools.feature.codes.barcode

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import java.util.EnumMap

/** El contenido no cabe o el formato no se puede codificar. */
class BarcodeEncodeException(cause: Throwable? = null) : Exception(cause)

/**
 * Genera el PNG de un código de barras con ZXing.
 *
 * El fondo siempre es blanco y las barras negras para que cualquier lector lo
 * entienda, también en tema oscuro. Si se pasa un texto de pie, se dibuja
 * debajo centrado con margen suficiente.
 */
object BarcodeEncoder {

    /** Margen silencioso en módulos (ZXing lo aplica alrededor del código). */
    const val QUIET_ZONE_MODULES = 12

    fun bitmap(
        content: String,
        type: BarcodeType,
        widthPx: Int,
        caption: String? = null,
    ): Bitmap {
        val width = widthPx.coerceIn(256, 4096)
        val barsHeight = (width * 0.34f).toInt().coerceAtLeast(96)
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
            put(EncodeHintType.MARGIN, QUIET_ZONE_MODULES)
        }

        val matrix = try {
            MultiFormatWriter().encode(content, zxingFormat(type), width, barsHeight, hints)
        } catch (error: Exception) {
            throw BarcodeEncodeException(error)
        }

        val matrixWidth = matrix.width
        val matrixHeight = matrix.height
        val bars = Bitmap.createBitmap(matrixWidth, matrixHeight, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(matrixWidth * matrixHeight)
        for (y in 0 until matrixHeight) {
            val row = y * matrixWidth
            for (x in 0 until matrixWidth) {
                pixels[row + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        bars.setPixels(pixels, 0, matrixWidth, 0, 0, matrixWidth, matrixHeight)

        val text = caption?.trim().orEmpty()
        if (text.isEmpty()) return bars

        val paint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
            textSize = (matrixWidth * 0.055f).coerceAtLeast(20f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val maxTextWidth = (matrixWidth - 24).coerceAtLeast(1)
        val measured = paint.measureText(text)
        if (measured > maxTextWidth) {
            paint.textSize = (paint.textSize * maxTextWidth / measured).coerceAtLeast(10f)
        }
        val textSize = paint.textSize
        val padding = (textSize * 0.6f).toInt().coerceAtLeast(10)
        val captionHeight = (textSize * 2.0f).toInt().coerceAtLeast(32)
        val result = Bitmap.createBitmap(
            matrixWidth,
            matrixHeight + captionHeight,
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(bars, 0f, 0f, null)
        bars.recycle()

        val baseline = matrixHeight + padding + textSize
        canvas.drawText(text, matrixWidth / 2f, baseline, paint)
        return result
    }

    private fun zxingFormat(type: BarcodeType): BarcodeFormat = when (type) {
        BarcodeType.CODE_128 -> BarcodeFormat.CODE_128
        BarcodeType.CODE_39 -> BarcodeFormat.CODE_39
        BarcodeType.EAN_13 -> BarcodeFormat.EAN_13
        BarcodeType.EAN_8 -> BarcodeFormat.EAN_8
        BarcodeType.ITF -> BarcodeFormat.ITF
    }
}
