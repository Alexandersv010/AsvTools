package com.alexandersv010.asvtools.feature.docs.scanner

import kotlin.math.max
import kotlin.math.min

/**
 * Detección local y sencilla de las esquinas del papel.
 *
 * No usa modelos, OpenCV ni red: recibe una imagen de grises ya reducida
 * (por ejemplo 240 px de ancho) y busca la zona clara más grande con un
 * umbral de brillo. Devuelve el rectángulo que la envuelve y una confianza
 * entre 0 y 1. Si la confianza es baja, la pantalla ofrece las esquinas por
 * defecto y el usuario puede moverlas.
 */

/** Resultado de la detección: cuatro esquinas normalizadas y su confianza. */
data class CornerDetection(
    val corners: List<DocCorner>,
    val confidence: Float,
)

/** Umbral de brillo por defecto sobre una escala de 0 a 255. */
const val DEFAULT_BRIGHTNESS_THRESHOLD = 190

/** Confianza mínima para aceptar la detección automática. */
const val MIN_DETECTION_CONFIDENCE = 0.25f

/**
 * Busca el mayor cuadrilátero claro.
 *
 * Recorre las filas y guarda el primer y el último píxel claro de cada una.
 * Solo cuenta filas con una parte razonable de píxeles claros, así una línea
 * suelta no engaña al detector.
 */
fun detectDocumentCorners(
    luminance: IntArray,
    width: Int,
    height: Int,
    threshold: Int = DEFAULT_BRIGHTNESS_THRESHOLD,
): CornerDetection {
    if (width <= 2 || height <= 2 || luminance.size < width * height) {
        return CornerDetection(defaultCorners(), 0f)
    }

    val minimumPerRow = max(2, width / 8)
    var top = -1
    var bottom = -1
    var left = width
    var right = -1
    var brightRows = 0
    var brightPixels = 0L

    for (y in 0 until height) {
        var rowLeft = -1
        var rowRight = -1
        var rowCount = 0
        for (x in 0 until width) {
            if (luminance[y * width + x] >= threshold) {
                rowCount++
                if (rowLeft < 0) rowLeft = x
                rowRight = x
            }
        }
        if (rowCount >= minimumPerRow && rowLeft >= 0) {
            brightRows++
            brightPixels += rowCount
            if (top < 0) top = y
            bottom = y
            left = min(left, rowLeft)
            right = max(right, rowRight)
        }
    }

    if (brightRows < height / 10 || right <= left || bottom <= top) {
        return CornerDetection(defaultCorners(), 0.0f)
    }

    val quadWidth = (right - left + 1).toFloat()
    val quadHeight = (bottom - top + 1).toFloat()
    val fill = (brightPixels / (quadWidth * quadHeight)).coerceIn(0f, 1f)

    // Un papel que llena todo el encuadre no da información de bordes.
    val fillsFrame = left <= 0 && top <= 0 && right >= width - 1 && bottom >= height - 1
    if (fillsFrame) {
        return CornerDetection(defaultCorners(), 0.2f)
    }

    val corners = listOf(
        DocCorner(left / width.toFloat(), top / height.toFloat()),
        DocCorner((right + 1) / width.toFloat(), top / height.toFloat()),
        DocCorner((right + 1) / width.toFloat(), (bottom + 1) / height.toFloat()),
        DocCorner(left / width.toFloat(), (bottom + 1) / height.toFloat()),
    )
    val confidence = (fill * 0.9f + (1f - (quadWidth / width)) * 0.1f).coerceIn(0f, 1f)
    return CornerDetection(orderCorners(corners), confidence)
}

/** Brillo de un color ARGB con los coeficientes habituales. */
fun luminanceOf(argb: Int): Int {
    val red = (argb shr 16) and 0xFF
    val green = (argb shr 8) and 0xFF
    val blue = argb and 0xFF
    return (299 * red + 587 * green + 114 * blue) / 1_000
}

/** Tabla de 256 valores para un contraste dado (1 = sin cambio). */
fun contrastLut(contrast: Float): IntArray {
    val safe = contrast.coerceIn(0.2f, 3f)
    return IntArray(256) { value ->
        (((value - 128) * safe) + 128).toInt().coerceIn(0, 255)
    }
}
