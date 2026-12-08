package com.alexandersv010.asvtools.feature.images.exif

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.alexandersv010.asvtools.feature.images.ImageIo
import com.alexandersv010.asvtools.feature.images.ImageTransforms
import com.alexandersv010.asvtools.feature.images.resize.ImageDimensions
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Genera una copia sin los metadatos elegidos.
 *
 * Si la orientación no es normal (o el original no es JPEG) los píxeles se
 * vuelven a codificar ya girados, para que la foto no salga tumbada al perder
 * el EXIF. Cuando no hace falta tocar los píxeles se copian los bytes tal cual
 * y solo se reescribe el bloque EXIF: no se pierde calidad.
 *
 * Con «quitar todo el EXIF» la copia se recodifica sin bloque EXIF alguno.
 */
@Singleton
class MetadataCleaner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val rewriter: ExifRewriter,
) {

    suspend fun clean(
        uri: Uri,
        fields: Set<ExifField>,
        removeAll: Boolean,
    ): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val exif = ImageIo.openExif(context, uri)
            val orientation = ImageIo.readOrientation(context, uri)
            val mimeType = context.contentResolver.getType(uri)

            val mustReencode = removeAll ||
                mimeType != JPEG_MIME_TYPE ||
                orientation != ExifInterface.ORIENTATION_NORMAL

            val encoded = if (mustReencode) {
                reencode(uri, orientation)
            } else {
                ImageIo.readAll(context, uri)
            } ?: return@runCatching null

            if (removeAll) return@runCatching encoded

            val kept = ExifTagPlan.copiedTags(fields, removeAll = false)
                .mapNotNull { tag -> exif?.getAttribute(tag)?.let { value -> tag to value } }
                .toMap()
            val removed = ExifTagPlan.removedTags(fields, removeAll = false)
            rewriter.rewrite(encoded, JPEG_EXTENSION, kept, removed)
        }.getOrNull()
    }

    /** Decodifica, gira y vuelve a comprimir en JPEG sin metadatos. */
    private fun reencode(uri: Uri, orientation: Int): ByteArray? {
        val bounds = ImageIo.readBounds(context, uri) ?: return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = fullSizeSample(bounds)
        }
        val decoded = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        }.getOrNull() ?: return null

        val rotated = ImageTransforms.rotate(decoded, orientation)
        return ImageIo.compress(rotated, Bitmap.CompressFormat.JPEG, JPEG_QUALITY)
    }

    /** Evita fotos gigantes que no caben en memoria: muestrea si hace falta. */
    private fun fullSizeSample(bounds: ImageDimensions): Int {
        var sample = 1
        while (bounds.pixelCount / (sample.toLong() * sample) > MAX_PIXELS) {
            sample *= 2
        }
        return sample
    }

    private companion object {
        const val JPEG_MIME_TYPE = "image/jpeg"
        const val JPEG_EXTENSION = "jpg"
        const val JPEG_QUALITY = 95
        const val MAX_PIXELS = 32_000_000L
    }
}
