package com.alexandersv010.asvtools.feature.codes.generator

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import java.util.EnumMap

/** El contenido no cabe en un QR con la corrección elegida. */
class QrTooLargeException(cause: Throwable? = null) : Exception(cause)

/**
 * Genera el PNG del QR con ZXing.
 *
 * Primero valida la capacidad con [Encoder] (fuente de la excepción si no
 * cabe) y luego renderiza con [QRCodeWriter]. El margen silencioso son 4
 * módulos, el mínimo que exige la especificación, y el bitmap sale con el
 * tamaño exacto pedido.
 */
object QrEncoder {

    /** Margen silencioso en módulos. */
    const val QUIET_ZONE_MODULES = 4

    fun bitmap(
        content: String,
        errorCorrection: QrErrorCorrection,
        sizePx: Int,
    ): Bitmap {
        val level = ErrorCorrectionLevel.valueOf(errorCorrection.name)
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
            put(EncodeHintType.ERROR_CORRECTION, level)
            put(EncodeHintType.MARGIN, QUIET_ZONE_MODULES)
        }

        // Capacidad: lanza WriterException si el contenido no cabe.
        try {
            Encoder.encode(content, level, hints)
        } catch (error: WriterException) {
            throw QrTooLargeException(error)
        }

        val matrix = try {
            QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        } catch (error: WriterException) {
            throw QrTooLargeException(error)
        }

        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                pixels[row + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }

        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }
}
