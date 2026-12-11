package com.alexandersv010.asvtools.feature.docs.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.InputStream
import kotlin.math.max

/**
 * Decodifica, endereza y recorta las fotos del escáner.
 *
 * La perspectiva se aplica con [Matrix.setPolyToPoly] sobre el lienzo: la
 * misma homografía que comprueba `QuadMap` en las pruebas, pero en la GPU del
 * móvil. El gris y el contraste van en un [ColorMatrixColorFilter], así que no
 * se recorre ningún píxel a mano.
 */
object DocImageProcessor {

    /** Decodifica una foto reduciéndola a [maxWidth] px de ancho. */
    fun decode(context: Context, uri: Uri, maxWidth: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidth) sample *= 2

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: return@runCatching null

        val rotated = rotateByExif(context, uri, decoded)
        val scaled = if (rotated.width > maxWidth) {
            val height = max(1, rotated.height * maxWidth / rotated.width)
            Bitmap.createScaledBitmap(rotated, maxWidth, height, true).also { scaled ->
                if (scaled !== rotated) rotated.recycle()
            }
        } else {
            rotated
        }
        scaled
    }.getOrNull()

    /** Gira el bitmap según la orientación EXIF de la foto. */
    fun rotateByExif(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val degrees = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).rotationDegrees
            }
        }.getOrNull() ?: 0
        return rotate(bitmap, degrees)
    }

    /** Gira un bitmap [degrees] grados; si es 0 devuelve el mismo objeto. */
    fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees % 360 == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    /** Lee una imagen de un stream (pruebas y utilidades). */
    fun decodeStream(stream: InputStream): Bitmap? =
        runCatching { BitmapFactory.decodeStream(stream) }.getOrNull()

    /**
     * Recorta el cuadrilátero y lo endereza en un bitmap nuevo.
     *
     * [corners] van normalizadas sobre [source]. El tamaño de salida conserva
     * la proporción del papel y usa [targetWidth] como ancho.
     */
    fun warp(
        source: Bitmap,
        corners: List<DocCorner>,
        targetWidth: Int,
        grayscale: Boolean,
        contrast: Float,
    ): Bitmap {
        val quad = orderCorners(corners)
        val size = warpOutputSize(quad, source.width, source.height, targetWidth)
        val width = size.width
        val height = size.height

        val sourcePoints = FloatArray(8)
        quad.forEachIndexed { index, corner ->
            sourcePoints[index * 2] = corner.x * source.width
            sourcePoints[index * 2 + 1] = corner.y * source.height
        }
        val destinationPoints = floatArrayOf(
            0f, 0f,
            width.toFloat(), 0f,
            width.toFloat(), height.toFloat(),
            0f, height.toFloat(),
        )

        val matrix = Matrix()
        if (!matrix.setPolyToPoly(sourcePoints, 0, destinationPoints, 0, 4)) {
            matrix.reset()
            matrix.setRectToRect(
                android.graphics.RectF(0f, 0f, source.width.toFloat(), source.height.toFloat()),
                android.graphics.RectF(0f, 0f, width.toFloat(), height.toFloat()),
                Matrix.ScaleToFit.FILL,
            )
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            if (grayscale || contrast != 1f) {
                colorFilter = ColorMatrixColorFilter(documentColorMatrix(grayscale, contrast))
            }
        }

        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(source, matrix, paint)
        return output
    }

    /** Matriz de color: gris opcional y contraste alrededor de 128. */
    fun documentColorMatrix(grayscale: Boolean, contrast: Float): ColorMatrix {
        val matrix = ColorMatrix()
        if (grayscale) matrix.setSaturation(0f)

        val safe = contrast.coerceIn(0.2f, 3f)
        if (safe != 1f) {
            val translate = 128f * (1f - safe)
            matrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        safe, 0f, 0f, 0f, translate,
                        0f, safe, 0f, 0f, translate,
                        0f, 0f, safe, 0f, translate,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }
        return matrix
    }

    /** Miniatura cuadrada de la primera página, sin deformar. */
    fun thumbnail(source: Bitmap, maxSize: Int = 240): Bitmap {
        val scale = minOf(
            maxSize.toFloat() / source.width.coerceAtLeast(1),
            maxSize.toFloat() / source.height.coerceAtLeast(1),
            1f,
        )
        val width = (source.width * scale).toInt().coerceAtLeast(1)
        val height = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, width, height, true)
    }
}
