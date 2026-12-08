package com.alexandersv010.asvtools.feature.images.resize

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import com.alexandersv010.asvtools.feature.images.ImageIo
import com.alexandersv010.asvtools.feature.images.ImageTransforms
import com.alexandersv010.asvtools.feature.images.RenderedImage
import com.alexandersv010.asvtools.feature.images.exif.ExifRewriter
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Redimensiona y comprime una imagen en memoria.
 *
 * La previsualización y el guardado usan exactamente el mismo proceso: el peso
 * que se enseña es el del archivo que se va a escribir. Por defecto la copia
 * se queda sin metadatos; si se piden conservar, se copian las etiquetas del
 * original salvo la orientación (los píxeles ya están girados).
 */
@Singleton
class ImageCompressor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val rewriter: ExifRewriter,
) {

    /** WebP sin pérdida solo existe desde Android 11 (API 30). */
    val supportsLosslessWebp: Boolean get() = Build.VERSION.SDK_INT >= LOSSLESS_WEBP_SDK

    /** Dimensiones finales que produciría una configuración. */
    fun targetDimensions(
        source: ImageDimensions,
        settings: CompressSettings,
    ): ImageDimensions = when (settings.mode) {
        SizeMode.PERCENT -> ResizeMath.scalePercent(source, settings.percent)
        SizeMode.MAX_WIDTH -> ResizeMath.fitMaxWidth(source, settings.maxWidth)
        SizeMode.FREE -> ResizeMath.freeSize(
            source = source,
            targetWidth = settings.targetWidth,
            targetHeight = settings.targetHeight,
            keepAspect = settings.keepAspect,
        )
    }

    /** Comprime en memoria y devuelve bytes, dimensiones y miniatura. */
    suspend fun render(uri: Uri, settings: CompressSettings): RenderedImage? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = ImageIo.readBounds(context, uri) ?: return@runCatching null
                val orientation = ImageIo.readOrientation(context, uri)
                val source = ResizeMath.applyOrientation(bounds, orientation)
                val target = targetDimensions(source, settings)

                // Si hay que girar 90°, se escala a las dimensiones previas al giro.
                val preRotation = if (orientation in 5..8) {
                    ImageDimensions(target.height, target.width)
                } else {
                    target
                }

                val decoded = decodeScaled(uri, bounds, preRotation)
                    ?: return@runCatching null
                val rotated = ImageTransforms.rotate(decoded, orientation)
                val format = bitmapFormat(settings.format)
                val quality = if (settings.format.isLossless) MAX_QUALITY else settings.quality
                val bytes = ImageIo.compress(rotated, format, quality)
                    ?: return@runCatching null

                RenderedImage(
                    bytes = bytes,
                    width = rotated.width,
                    height = rotated.height,
                    thumbnail = thumbnail(rotated),
                )
            }.getOrNull()
        }

    /**
     * Prepara el archivo definitivo: aplica el mismo proceso que la vista
     * previa y, si se pidió conservar metadatos, los copia al resultado.
     */
    suspend fun prepareForSave(uri: Uri, settings: CompressSettings): RenderedImage? {
        val rendered = render(uri, settings) ?: return null
        if (settings.stripMetadata) return rendered

        val exif = ImageIo.openExif(context, uri) ?: return rendered
        return withContext(Dispatchers.IO) {
            val kept = rewriter.readPreservableTags(exif)
            val bytes = rewriter.rewrite(
                bytes = rendered.bytes,
                extension = settings.format.extension,
                kept = kept,
                removed = emptySet(),
            )
            rendered.copy(bytes = bytes)
        }
    }

    /** Decodifica con muestreo y escala al tamaño exacto pedido. */
    private fun decodeScaled(
        uri: Uri,
        bounds: ImageDimensions,
        target: ImageDimensions,
    ): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inSampleSize = ImageTransforms.sampleSize(bounds, maxOf(target.width, target.height))
        }
        val decoded = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        }.getOrNull() ?: return null

        if (decoded.width == target.width && decoded.height == target.height) return decoded

        val scaled = runCatching {
            Bitmap.createScaledBitmap(decoded, target.width, target.height, true)
        }.getOrNull() ?: return decoded

        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    /** Miniatura para la vista previa, sin cargar la imagen completa dos veces. */
    private fun thumbnail(bitmap: Bitmap): Bitmap? = runCatching {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= THUMBNAIL_PX) {
            return@runCatching bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, false)
        }

        val factor = THUMBNAIL_PX.toFloat() / longest
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * factor).roundToInt().coerceAtLeast(1),
            (bitmap.height * factor).roundToInt().coerceAtLeast(1),
            true,
        )
    }.getOrNull()

    private fun bitmapFormat(format: OutputFormat): Bitmap.CompressFormat = when (format) {
        OutputFormat.JPEG -> Bitmap.CompressFormat.JPEG
        OutputFormat.WEBP_LOSSY -> if (Build.VERSION.SDK_INT >= LOSSLESS_WEBP_SDK) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

        OutputFormat.WEBP_LOSSLESS -> Bitmap.CompressFormat.WEBP_LOSSLESS
    }

    private companion object {
        const val LOSSLESS_WEBP_SDK = 30
        const val MAX_QUALITY = 100
        const val THUMBNAIL_PX = 560
    }
}
