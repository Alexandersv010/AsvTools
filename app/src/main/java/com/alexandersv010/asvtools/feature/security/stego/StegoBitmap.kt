package com.alexandersv010.asvtools.feature.security.stego

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.alexandersv010.asvtools.feature.images.ImageIo
import com.alexandersv010.asvtools.feature.images.ImageTransforms

/**
 * Puente entre Android y [StegoCodec].
 *
 * Decodifica la imagen elegida como ARGB_8888, lee sus píxeles, escribe el PNG
 * resultante en memoria y nunca modifica el archivo original. El formato de
 * salida es siempre PNG sin pérdida para que los bits ocultos sobrevivan.
 */
internal object StegoBitmap {

    /** Límite de píxeles para no agotar la memoria en fotos enormes. */
    const val MAX_PIXELS = 16_000_000L

    data class LoadedImage(
        val pixels: IntArray,
        val width: Int,
        val height: Int,
    )

    sealed interface LoadResult {
        data class Success(val image: LoadedImage) : LoadResult
        data object TooLarge : LoadResult
        data object Failed : LoadResult
    }

    fun load(context: Context, uri: Uri): LoadResult {
        val bytes = ImageIo.readAll(context, uri) ?: return LoadResult.Failed
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inSampleSize = 1
        }
        val decoded = runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        }.getOrNull() ?: return LoadResult.Failed

        if (decoded.width.toLong() * decoded.height.toLong() > MAX_PIXELS) {
            decoded.recycle()
            return LoadResult.TooLarge
        }

        val orientation = ImageIo.readOrientation(context, uri)
        val oriented = runCatching { ImageTransforms.rotate(decoded, orientation) }
            .getOrDefault(decoded)

        val pixels = IntArray(oriented.width * oriented.height)
        oriented.getPixels(pixels, 0, oriented.width, 0, 0, oriented.width, oriented.height)
        val result = LoadedImage(pixels = pixels, width = oriented.width, height = oriented.height)
        if (!oriented.isRecycled) oriented.recycle()
        return LoadResult.Success(result)
    }

    fun toBitmap(pixels: IntArray, width: Int, height: Int): Bitmap =
        Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)

    fun compressPng(bitmap: Bitmap): ByteArray? =
        ImageIo.compress(bitmap, Bitmap.CompressFormat.PNG, 100)
}
