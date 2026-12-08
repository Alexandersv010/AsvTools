package com.alexandersv010.asvtools.feature.images

import android.graphics.Bitmap
import android.graphics.Matrix
import com.alexandersv010.asvtools.feature.images.resize.ImageDimensions

/**
 * Giros y muestreos de píxeles.
 *
 * La orientación EXIF deja de ser una etiqueta y se aplica a los píxeles antes
 * de guardar: así la copia se ve derecha aunque no lleve metadatos.
 */
internal object ImageTransforms {

    /** Muestreo potencia de dos para no decodificar mucho más de lo necesario. */
    fun sampleSize(source: ImageDimensions, maxPx: Int): Int {
        if (maxPx <= 0) return 1
        var sample = 1
        val longest = maxOf(source.width, source.height)
        while (longest / (sample * 2) >= maxPx) {
            sample *= 2
        }
        return sample
    }

    /** Aplica la orientación EXIF a los píxeles. */
    fun rotate(source: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            2 -> matrix.setScale(-1f, 1f)
            3 -> matrix.setRotate(180f)
            4 -> matrix.setScale(1f, -1f)
            5 -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            6 -> matrix.setRotate(90f)
            7 -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            8 -> matrix.setRotate(-90f)
            else -> return source
        }

        val rotated = runCatching {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        }.getOrNull() ?: return source

        if (rotated !== source) source.recycle()
        return rotated
    }
}
