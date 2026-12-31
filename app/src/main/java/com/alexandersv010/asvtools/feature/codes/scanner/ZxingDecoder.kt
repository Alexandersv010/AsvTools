package com.alexandersv010.asvtools.feature.codes.scanner

import android.graphics.Bitmap
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.multi.GenericMultipleBarcodeReader
import java.util.EnumMap
import kotlin.math.max
import kotlin.math.min

/** Una lectura de ZXing con su formato estable. */
internal data class ZxingScan(
    /** Nombre estable para Room y CSV (QR_CODE, EAN_13…). */
    val format: String,
    /** Texto crudo decodificado. */
    val text: String,
)

/**
 * Decodificador ZXing, Java puro y sin modelo que descargar.
 *
 * Dos rutas:
 * - cámara: plano Y de YUV_420_888 → rotación → recorte al recuadro guía con
 *   margen → reducción a 1280 px → [PlanarYUVLuminanceSource], sin TRY_HARDER.
 * - galería: bitmap → [RGBLuminanceSource], con TRY_HARDER y escala si hace
 *   falta.
 *
 * No toca Android salvo [Bitmap]; se ejecuta en el executor del analyzer o en
 * IO, nunca en el hilo principal.
 */
internal object ZxingDecoder {

    /** Lado mayor del fotograma que se analiza en vivo. */
    private const val MAX_LIVE_SIDE = 1280

    /** Lado mayor de una imagen de galería antes de decodificar. */
    private const val MAX_IMAGE_SIDE = 1600

    /** Recorte central: recuadro guía (70 %) más un margen (85 % del lado menor). */
    private const val ROI_FRACTION = 0.85f

    fun decodeImageProxy(
        image: ImageProxy,
        formats: List<BarcodeFormat>,
    ): ZxingScan? {
        val gray = image.toGray() ?: return null
        val rotated = gray.rotate(image.imageInfo.rotationDegrees)
        val cropped = rotated.cropCenterAndScale(ROI_FRACTION, MAX_LIVE_SIDE)
        return decodeLuminance(
            source = cropped.toLuminanceSource(),
            formats = formats,
            tryHarder = false,
        )
    }

    fun decodeBitmap(
        bitmap: Bitmap,
        formats: List<BarcodeFormat>,
    ): ZxingScan? {
        if (bitmap.width <= 0 || bitmap.height <= 0) return null

        val longestSide = max(bitmap.width, bitmap.height)
        val scaled = if (longestSide > MAX_IMAGE_SIDE) {
            val ratio = MAX_IMAGE_SIDE.toFloat() / longestSide
            val width = max(1, (bitmap.width * ratio).toInt())
            val height = max(1, (bitmap.height * ratio).toInt())
            Bitmap.createScaledBitmap(bitmap, width, height, true)
        } else {
            bitmap
        }

        return try {
            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            decodeLuminance(
                source = RGBLuminanceSource(scaled.width, scaled.height, pixels),
                formats = formats,
                tryHarder = true,
            )
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    /** Decodifica todos los códigos visibles en una imagen de galería. */
    fun decodeBitmapMulti(
        bitmap: Bitmap,
        formats: List<BarcodeFormat>,
    ): List<ZxingScan> {
        if (bitmap.width <= 0 || bitmap.height <= 0) return emptyList()

        val longestSide = max(bitmap.width, bitmap.height)
        val scaled = if (longestSide > MAX_IMAGE_SIDE) {
            val ratio = MAX_IMAGE_SIDE.toFloat() / longestSide
            val width = max(1, (bitmap.width * ratio).toInt())
            val height = max(1, (bitmap.height * ratio).toInt())
            Bitmap.createScaledBitmap(bitmap, width, height, true)
        } else {
            bitmap
        }

        return try {
            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            decodeLuminanceMulti(
                source = RGBLuminanceSource(scaled.width, scaled.height, pixels),
                formats = formats,
                tryHarder = true,
            )
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    /** Decodifica todos los códigos visibles en un fotograma de cámara. */
    fun decodeImageProxyMulti(
        image: ImageProxy,
        formats: List<BarcodeFormat>,
    ): List<ZxingScan> {
        val gray = image.toGray() ?: return emptyList()
        val rotated = gray.rotate(image.imageInfo.rotationDegrees)
        val scaled = rotated.scaleToMaxSide(MAX_LIVE_SIDE)
        return decodeLuminanceMulti(
            source = scaled.toLuminanceSource(),
            formats = formats,
            tryHarder = false,
        )
    }

    private fun decodeLuminanceMulti(
        source: LuminanceSource,
        formats: List<BarcodeFormat>,
        tryHarder: Boolean,
    ): List<ZxingScan> {
        val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
            put(DecodeHintType.POSSIBLE_FORMATS, formats)
            if (tryHarder) put(DecodeHintType.TRY_HARDER, true)
        }
        val reader = MultiFormatReader()
        val multi = GenericMultipleBarcodeReader(reader)
        return try {
            reader.setHints(hints)
            val binarizer = if (tryHarder) {
                HybridBinarizer(source)
            } else {
                GlobalHistogramBinarizer(source)
            }
            multi.decodeMultiple(BinaryBitmap(binarizer))
                .mapNotNull { result ->
                    val text = result.text
                    if (text.isNullOrBlank()) {
                        null
                    } else {
                        ZxingScan(
                            format = BarcodeFormats.nameOf(result.barcodeFormat),
                            text = text,
                        )
                    }
                }
                .distinctBy { scan -> scan.text }
        } catch (_: Exception) {
            emptyList()
        } finally {
            reader.reset()
        }
    }

    private fun decodeLuminance(
        source: LuminanceSource,
        formats: List<BarcodeFormat>,
        tryHarder: Boolean,
    ): ZxingScan? {
        val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
            put(DecodeHintType.POSSIBLE_FORMATS, formats)
            if (tryHarder) put(DecodeHintType.TRY_HARDER, true)
        }

        val reader = MultiFormatReader()
        return try {
            reader.setHints(hints)
            // En vivo el histograma global es más barato; en galería el híbrido
            // aguanta mejor fotos con sombras.
            val binarizer = if (tryHarder) {
                HybridBinarizer(source)
            } else {
                GlobalHistogramBinarizer(source)
            }
            val result = reader.decodeWithState(BinaryBitmap(binarizer))
            val text = result.text
            if (text.isNullOrBlank()) null else ZxingScan(
                format = BarcodeFormats.nameOf(result.barcodeFormat),
                text = text,
            )
        } catch (_: Exception) {
            // NotFound/Checksum/Format y cualquier fallo de un fotograma: se
            // ignora y el analyzer sigue con el siguiente.
            null
        } finally {
            reader.reset()
        }
    }

    // --- Plano Y y transformaciones -----------------------------------------

    /** Imagen en escala de grises, una fila compacta de [width] bytes. */
    private class GrayImage(
        val data: ByteArray,
        val width: Int,
        val height: Int,
    )

    private fun ImageProxy.toGray(): GrayImage? {
        val plane = planes.firstOrNull() ?: return null
        if (width <= 0 || height <= 0 || plane.rowStride <= 0) return null

        val buffer = plane.buffer
        buffer.rewind()

        val data = ByteArray(width * height)
        val row = ByteArray(plane.rowStride)

        for (y in 0 until height) {
            if (buffer.remaining() <= 0) break
            val length = min(plane.rowStride, buffer.remaining())
            buffer.get(row, 0, length)

            var sourceIndex = 0
            val rowStart = y * width
            for (x in 0 until width) {
                if (sourceIndex >= length) break
                data[rowStart + x] = row[sourceIndex]
                sourceIndex += plane.pixelStride
            }
        }
        return GrayImage(data, width, height)
    }

    private fun GrayImage.rotate(degrees: Int): GrayImage {
        val normalized = ((degrees % 360) + 360) % 360
        if (normalized == 0) return this

        val outWidth = if (normalized == 90 || normalized == 270) height else width
        val outHeight = if (normalized == 90 || normalized == 270) width else height
        val output = ByteArray(outWidth * outHeight)

        for (y in 0 until outHeight) {
            for (x in 0 until outWidth) {
                val sourceX: Int
                val sourceY: Int
                when (normalized) {
                    90 -> {
                        sourceX = y
                        sourceY = height - 1 - x
                    }

                    180 -> {
                        sourceX = width - 1 - x
                        sourceY = height - 1 - y
                    }

                    else -> {
                        sourceX = width - 1 - y
                        sourceY = x
                    }
                }
                output[y * outWidth + x] = data[sourceY * width + sourceX]
            }
        }
        return GrayImage(output, outWidth, outHeight)
    }

    /**
     * Recorta un cuadrado central ([fraction] del lado menor) y lo reduce a
     * [maxSide] como mucho. Un solo paso, sin bitmaps intermedios.
     */
    private fun GrayImage.cropCenterAndScale(fraction: Float, maxSide: Int): GrayImage {
        val side = min(width, height).let { minSide ->
            (minSide * fraction).toInt().coerceIn(1, minSide)
        }
        val left = (width - side) / 2
        val top = (height - side) / 2
        val outSide = min(side, maxSide)
        val scale = side.toFloat() / outSide
        val output = ByteArray(outSide * outSide)

        for (y in 0 until outSide) {
            val sourceY = top + (y * scale).toInt().coerceAtMost(side - 1)
            val sourceRow = sourceY * width
            val outRow = y * outSide
            for (x in 0 until outSide) {
                val sourceX = left + (x * scale).toInt().coerceAtMost(side - 1)
                output[outRow + x] = data[sourceRow + sourceX]
            }
        }
        return GrayImage(output, outSide, outSide)
    }

    /** Reduce la imagen para que el lado mayor no supere [maxSide]. */
    private fun GrayImage.scaleToMaxSide(maxSide: Int): GrayImage {
        val longest = max(width, height)
        if (longest <= maxSide) return this
        val ratio = maxSide.toFloat() / longest
        val outWidth = max(1, (width * ratio).toInt())
        val outHeight = max(1, (height * ratio).toInt())
        val output = ByteArray(outWidth * outHeight)
        for (y in 0 until outHeight) {
            val sourceY = ((y * height) / outHeight).coerceAtMost(height - 1)
            val sourceRow = sourceY * width
            val outRow = y * outWidth
            for (x in 0 until outWidth) {
                val sourceX = ((x * width) / outWidth).coerceAtMost(width - 1)
                output[outRow + x] = data[sourceRow + sourceX]
            }
        }
        return GrayImage(output, outWidth, outHeight)
    }

    private fun GrayImage.toLuminanceSource(): LuminanceSource =
        PlanarYUVLuminanceSource(
            data,
            width,
            height,
            0,
            0,
            width,
            height,
            false,
        )
}
