package com.alexandersv010.asvtools.feature.stl.generators

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns

data class LoadedGrayImage(
    val name: String,
    val image: GrayImage,
)

/**
 * Decodifica una imagen del móvil a [GrayImage] sin cargar fotos enormes en
 * memoria: primero lee el tamaño y luego muestrea con inSampleSize.
 */
object AndroidImageLoader {

    private const val MAX_DECODE_SIDE = 1024

    fun load(context: Context, uri: Uri): LoadedGrayImage? {
        val name = resolveName(context, uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
        } catch (_: Exception) {
            return null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > MAX_DECODE_SIDE || bounds.outHeight / sample > MAX_DECODE_SIDE) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
        }
        val bitmap = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } catch (_: Exception) {
            null
        } ?: return null
        return try {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            LoadedGrayImage(name, GrayImage.fromArgb(width, height, pixels))
        } catch (_: Exception) {
            null
        } finally {
            bitmap.recycle()
        }
    }

    private fun resolveName(context: Context, uri: Uri): String {
        var name: String? = null
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0 && !cursor.isNull(index)) name = cursor.getString(index)
                }
            }
        }
        return name ?: uri.lastPathSegment?.substringAfterLast('/') ?: "imagen"
    }
}
