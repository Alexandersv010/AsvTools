package com.alexandersv010.asvtools.feature.images.resize

import kotlin.math.roundToInt

/** Ancho y alto en píxeles. */
data class ImageDimensions(val width: Int, val height: Int) {
    /** Total de píxeles, para decidir si hay que muestrear al decodificar. */
    val pixelCount: Long get() = width.toLong() * height.toLong()
}

/**
 * Cálculo de las dimensiones finales de una copia.
 *
 * Todo es aritmética pura: la pantalla y el compresor usan exactamente las
 * mismas cuentas, y las pruebas JVM comprueban proporciones y redondeos.
 */
object ResizeMath {

    /** Porcentaje del tamaño original (25, 50, 75…), entre 1 y 100. */
    fun scalePercent(source: ImageDimensions, percent: Int): ImageDimensions {
        val factor = percent.coerceIn(1, 100)
        return ImageDimensions(
            width = (source.width * factor / 100.0).roundToInt().coerceAtLeast(1),
            height = (source.height * factor / 100.0).roundToInt().coerceAtLeast(1),
        )
    }

    /** Ancho máximo manteniendo la proporción; nunca amplía la imagen. */
    fun fitMaxWidth(source: ImageDimensions, maxWidth: Int): ImageDimensions {
        val limit = maxWidth.coerceAtLeast(1)
        if (source.width <= limit) return source
        return ImageDimensions(
            width = limit,
            height = (source.height.toDouble() * limit / source.width).roundToInt().coerceAtLeast(1),
        )
    }

    /**
     * Alto y ancho libres.
     *
     * Con la proporción bloqueada manda el ancho y el alto se calcula; sin
     * bloqueo se respetan los dos valores escritos. Nunca baja de 1 píxel.
     */
    fun freeSize(
        source: ImageDimensions,
        targetWidth: Int,
        targetHeight: Int,
        keepAspect: Boolean,
    ): ImageDimensions {
        val width = targetWidth.coerceAtLeast(1)
        if (!keepAspect) return ImageDimensions(width, targetHeight.coerceAtLeast(1))

        val height = if (source.width <= 0) {
            targetHeight.coerceAtLeast(1)
        } else {
            (source.height.toDouble() * width / source.width).roundToInt().coerceAtLeast(1)
        }
        return ImageDimensions(width, height)
    }

    /** Alto que corresponde a un ancho con la proporción del original. */
    fun heightForWidth(source: ImageDimensions, width: Int): Int {
        val safeWidth = width.coerceAtLeast(1)
        if (source.width <= 0) return safeWidth
        return (source.height.toDouble() * safeWidth / source.width).roundToInt().coerceAtLeast(1)
    }

    /**
     * Dimensiones visibles según la orientación EXIF (1–8).
     *
     * Las orientaciones 5–8 giran 90°, así que ancho y alto se intercambian.
     */
    fun applyOrientation(source: ImageDimensions, orientation: Int): ImageDimensions =
        if (orientation in 5..8) ImageDimensions(source.height, source.width) else source
}
