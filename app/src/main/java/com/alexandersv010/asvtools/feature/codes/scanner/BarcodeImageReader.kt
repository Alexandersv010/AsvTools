package com.alexandersv010.asvtools.feature.codes.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BarcodeFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lee un código de una imagen de la galería.
 *
 * Carga el bitmap muestreado (nunca la foto completa a resolución original) y
 * lo decodifica con ZXing en IO. El selector del sistema cede la URI, así que
 * no hace falta permiso de almacenamiento.
 */
internal object BarcodeImageReader {

    private const val MAX_LOAD_SIDE = 2048

    suspend fun read(
        context: Context,
        uri: Uri,
        formats: List<BarcodeFormat>,
    ): ZxingScan? = withContext(Dispatchers.IO) {
        val bitmap = loadSampledBitmap(context, uri) ?: return@withContext null
        try {
            ZxingDecoder.decodeBitmap(bitmap, formats)
        } finally {
            bitmap.recycle()
        }
    }

    /** Lee todos los códigos visibles en una imagen de la galería. */
    suspend fun readAll(
        context: Context,
        uri: Uri,
        formats: List<BarcodeFormat>,
    ): List<ZxingScan> = withContext(Dispatchers.IO) {
        val bitmap = loadSampledBitmap(context, uri) ?: return@withContext emptyList()
        try {
            ZxingDecoder.decodeBitmapMulti(bitmap, formats)
        } finally {
            bitmap.recycle()
        }
    }

    private fun loadSampledBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val resolver = context.contentResolver

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_LOAD_SIDE) {
                sampleSize *= 2
            }

            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }
}
