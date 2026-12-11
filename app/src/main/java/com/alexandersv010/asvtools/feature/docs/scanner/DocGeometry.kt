package com.alexandersv010.asvtools.feature.docs.scanner

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Geometría del escáner de documentos.
 *
 * Las esquinas se guardan normalizadas (0..1) sobre la imagen original, así la
 * vista previa y el recorte a resolución completa usan los mismos números.
 * Todo es lógica pura: no toca Android ni Bitmap.
 */

/** Punto de una esquina, normalizado o en píxeles según el contexto. */
data class DocCorner(val x: Float, val y: Float)

/** Tamaño de salida en píxeles. */
data class DocSize(val width: Int, val height: Int)

/** Orden fijo de las cuatro esquinas: arriba-izquierda, arriba-derecha, abajo-derecha, abajo-izquierda. */
val DEFAULT_CORNER_INSET = 0.03f

/** Esquinas por defecto, con un pequeño margen interior. */
fun defaultCorners(inset: Float = DEFAULT_CORNER_INSET): List<DocCorner> {
    val safe = inset.coerceIn(0f, 0.45f)
    val low = safe
    val high = 1f - safe
    return listOf(
        DocCorner(low, low),
        DocCorner(high, low),
        DocCorner(high, high),
        DocCorner(low, high),
    )
}

/**
 * Ordena cuatro puntos como TL, TR, BR, BL.
 *
 * Gira alrededor del centro y empieza por el punto más arriba a la izquierda
 * (menor x + y). Funciona con el cuadrilátero girado o inclinado.
 */
fun orderCorners(points: List<DocCorner>): List<DocCorner> {
    if (points.size != 4) return defaultCorners()
    val centerX = points.sumOf { point -> point.x.toDouble() }.toFloat() / 4f
    val centerY = points.sumOf { point -> point.y.toDouble() }.toFloat() / 4f
    val sorted = points.sortedBy { point ->
        atan2((point.y - centerY).toDouble(), (point.x - centerX).toDouble())
    }
    val start = sorted.indices.minByOrNull { index -> sorted[index].x + sorted[index].y } ?: 0
    return List(4) { offset -> sorted[(start + offset) % 4] }
}

/** Mantiene una esquina dentro de la imagen. */
fun clampCorner(corner: DocCorner): DocCorner = DocCorner(
    x = corner.x.coerceIn(0f, 1f),
    y = corner.y.coerceIn(0f, 1f),
)

/** Área del cuadrilátero con la fórmula del cordón. */
fun quadArea(corners: List<DocCorner>): Float {
    if (corners.size != 4) return 0f
    var sum = 0f
    for (index in corners.indices) {
        val current = corners[index]
        val next = corners[(index + 1) % 4]
        sum += current.x * next.y - next.x * current.y
    }
    return abs(sum) / 2f
}

/** True si los cuatro puntos forman un cuadrilátero convexo. */
fun isConvex(corners: List<DocCorner>): Boolean {
    if (corners.size != 4) return false
    var positive = false
    var negative = false
    for (index in corners.indices) {
        val a = corners[index]
        val b = corners[(index + 1) % 4]
        val c = corners[(index + 2) % 4]
        val cross = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
        if (cross > 0.00001f) positive = true
        if (cross < -0.00001f) negative = true
    }
    return !(positive && negative)
}

/** Distancia entre dos esquinas. */
fun distance(a: DocCorner, b: DocCorner): Float = hypot(a.x - b.x, a.y - b.y)

/** Esquina más cercana a un toque, o null si está fuera del radio. */
fun detectCropHandle(
    touch: DocCorner,
    corners: List<DocCorner>,
    radius: Float,
): Int? {
    if (corners.size != 4) return null
    var bestIndex: Int? = null
    var bestDistance = radius
    corners.forEachIndexed { index, corner ->
        val current = distance(touch, corner)
        if (current <= bestDistance) {
            bestDistance = current
            bestIndex = index
        }
    }
    return bestIndex
}

/**
 * Homografía del cuadrado unidad al cuadrilátero (Heckbert).
 *
 * Permite comprobar el mapeo en pruebas sin Android. El render real usa
 * `Matrix.setPolyToPoly`, que aplica la misma perspectiva a la GPU.
 */
class QuadMap(
    private val a: Float,
    private val b: Float,
    private val c: Float,
    private val d: Float,
    private val e: Float,
    private val f: Float,
    private val g: Float,
    private val h: Float,
) {

    /** Punto del cuadrilátero para (u, v) en 0..1. */
    fun map(u: Float, v: Float): DocCorner {
        val denominator = g * u + h * v + 1f
        if (abs(denominator) < 0.000001f) return DocCorner(c, f)
        return DocCorner(
            x = (a * u + b * v + c) / denominator,
            y = (d * u + e * v + f) / denominator,
        )
    }

    companion object {
        /** Construye la homografía para TL, TR, BR, BL. */
        fun fromCorners(corners: List<DocCorner>): QuadMap {
            val quad = if (corners.size == 4) corners else defaultCorners()
            val p0 = quad[0]
            val p1 = quad[1]
            val p2 = quad[2]
            val p3 = quad[3]

            val dx1 = p1.x - p2.x
            val dx2 = p3.x - p2.x
            val dx3 = p0.x - p1.x + p2.x - p3.x
            val dy1 = p1.y - p2.y
            val dy2 = p3.y - p2.y
            val dy3 = p0.y - p1.y + p2.y - p3.y

            if (abs(dx3) < 0.000001f && abs(dy3) < 0.000001f) {
                return QuadMap(
                    a = p1.x - p0.x,
                    b = p3.x - p0.x,
                    c = p0.x,
                    d = p1.y - p0.y,
                    e = p3.y - p0.y,
                    f = p0.y,
                    g = 0f,
                    h = 0f,
                )
            }

            val denominator = dx1 * dy2 - dx2 * dy1
            if (abs(denominator) < 0.000001f) return fromCorners(defaultCorners())

            val g = (dx3 * dy2 - dx2 * dy3) / denominator
            val h = (dx1 * dy3 - dx3 * dy1) / denominator
            return QuadMap(
                a = p1.x - p0.x + g * p1.x,
                b = p3.x - p0.x + h * p3.x,
                c = p0.x,
                d = p1.y - p0.y + g * p1.y,
                e = p3.y - p0.y + h * p3.y,
                f = p0.y,
                g = g,
                h = h,
            )
        }
    }
}

/**
 * Tamaño de salida del recorte, conservando la proporción del cuadrilátero.
 * [targetWidth] es la resolución elegida (1240, 1653 o 2480 px).
 */
fun warpOutputSize(
    corners: List<DocCorner>,
    sourceWidth: Int,
    sourceHeight: Int,
    targetWidth: Int,
): DocSize {
    val quad = orderCorners(corners)
    val top = distance(quad[0], quad[1]) * sourceWidth
    val bottom = distance(quad[3], quad[2]) * sourceWidth
    val left = distance(quad[0], quad[3]) * sourceHeight
    val right = distance(quad[1], quad[2]) * sourceHeight
    val averageWidth = (top + bottom) / 2f
    val averageHeight = (left + right) / 2f

    val safeTarget = targetWidth.coerceIn(MIN_OUTPUT_WIDTH, MAX_OUTPUT_WIDTH)
    if (averageWidth <= 0.5f || averageHeight <= 0.5f) {
        return DocSize(safeTarget, safeTarget)
    }
    val ratio = (averageHeight / averageWidth).coerceIn(0.2f, 3.0f)
    return DocSize(
        width = safeTarget,
        height = (safeTarget * ratio).toInt().coerceIn(MIN_OUTPUT_HEIGHT, MAX_OUTPUT_HEIGHT),
    )
}

/** Ancho y alto de salida permitidos. */
const val MIN_OUTPUT_WIDTH = 320
const val MIN_OUTPUT_HEIGHT = 320
const val MAX_OUTPUT_WIDTH = 4_000
const val MAX_OUTPUT_HEIGHT = 8_000

/** Altura de una página A4 (210 × 297 mm) para un ancho dado. */
fun a4Height(widthPx: Int): Int = (widthPx * 297.0 / 210.0).toInt().coerceAtLeast(1)

/** Rectángulo donde cabe la imagen dentro de la página, sin deformarla. */
data class FitRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** Ajusta la imagen a la página A4 conservando su proporción y centrada. */
fun fitRectToA4(sourceWidth: Int, sourceHeight: Int, pageWidth: Int, pageHeight: Int): FitRect {
    if (sourceWidth <= 0 || sourceHeight <= 0 || pageWidth <= 0 || pageHeight <= 0) {
        return FitRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat())
    }
    val scale = min(
        pageWidth.toFloat() / sourceWidth,
        pageHeight.toFloat() / sourceHeight,
    )
    val drawWidth = sourceWidth * scale
    val drawHeight = sourceHeight * scale
    val left = (pageWidth - drawWidth) / 2f
    val top = (pageHeight - drawHeight) / 2f
    return FitRect(left, top, left + drawWidth, top + drawHeight)
}

/** Escala proporcional de un tamaño de edición al tamaño real u otro destino. */
fun scaleCorner(corner: DocCorner, width: Int, height: Int): DocCorner = DocCorner(
    x = corner.x * width,
    y = corner.y * height,
)

/** Reduce [maxWidth] sin pasar del tamaño original ni de 1 píxel. */
fun sampleWidth(originalWidth: Int, maxWidth: Int): Int =
    max(1, min(originalWidth, maxWidth))
