package com.alexandersv010.asvtools.feature.images.pdf

import com.alexandersv010.asvtools.core.ui.components.FreeValueRules
import kotlin.math.roundToInt

/** Tamaño de página del PDF en puntos (72 por pulgada). */
enum class PdfPageFormat(val widthPt: Int, val heightPt: Int) {
    A4(595, 842),
    LETTER(612, 792),
}

/** Tamaño de página libre, ya convertido a puntos. */
data class PdfPageSize(val widthPt: Int, val heightPt: Int)

/** Cómo se coloca la imagen en la página. */
enum class PdfImageFit {
    /** Encaja entera, con márgenes si hace falta. */
    FIT,

    /** Rellena la página recortando por el centro lo que sobra. */
    FILL,
}

/** Calidad de salida: limita el lado mayor que se decodifica. */
enum class PdfImageQuality(val maxSidePx: Int) {
    LOW(1200),
    MEDIUM(1800),
    HIGH(2600),
}

/** Rectángulo en píxeles o puntos, sin depender de Android. */
data class PdfRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/** Cuentas de colocación y orden de las páginas. Comprobable en JVM. */
object ImagesToPdfMath {

    const val MAX_PAGES = 50
    const val PAGE_MARGIN_PT = 18f
    const val MIN_PAGE_MM = 10.0
    const val MAX_PAGE_MM = 2_000.0

    /** Pasa milímetros a puntos del PDF (72 por pulgada). */
    fun mmToPt(mm: Double): Int = (mm * 72.0 / 25.4).roundToInt().coerceAtLeast(1)

    /** Lee ancho y alto en mm (10 a 2000); null si falta alguno o no vale. */
    fun customPageSize(widthMmText: String, heightMmText: String): PdfPageSize? {
        val widthMm = FreeValueRules.parseDecimal(widthMmText, MIN_PAGE_MM, MAX_PAGE_MM)
            ?: return null
        val heightMm = FreeValueRules.parseDecimal(heightMmText, MIN_PAGE_MM, MAX_PAGE_MM)
            ?: return null
        return PdfPageSize(mmToPt(widthMm), mmToPt(heightMm))
    }

    /** Cuántas imágenes nuevas caben todavía (tope de páginas). */
    fun acceptedCount(currentCount: Int, incomingCount: Int, maxPages: Int = MAX_PAGES): Int =
        (maxPages - currentCount).coerceAtLeast(0).coerceAtMost(incomingCount)

    /** Rectángulo donde se dibuja la imagen en modo «encajar», centrada. */
    fun fitRect(
        imageWidth: Int,
        imageHeight: Int,
        pageWidth: Float,
        pageHeight: Float,
        margin: Float = PAGE_MARGIN_PT,
    ): PdfRect {
        if (imageWidth <= 0 || imageHeight <= 0) {
            return PdfRect(margin, margin, pageWidth - margin, pageHeight - margin)
        }
        val availableWidth = (pageWidth - margin * 2f).coerceAtLeast(1f)
        val availableHeight = (pageHeight - margin * 2f).coerceAtLeast(1f)
        val scale = minOf(availableWidth / imageWidth, availableHeight / imageHeight)
        val width = imageWidth * scale
        val height = imageHeight * scale
        val left = (pageWidth - width) / 2f
        val top = (pageHeight - height) / 2f
        return PdfRect(left, top, left + width, top + height)
    }

    /** Recorte central de la imagen para llenar la página sin deformarla. */
    fun fillSourceRect(
        imageWidth: Int,
        imageHeight: Int,
        pageWidth: Float,
        pageHeight: Float,
    ): PdfRect {
        if (imageWidth <= 0 || imageHeight <= 0) {
            return PdfRect(0f, 0f, 1f, 1f)
        }
        val imageAspect = imageWidth.toFloat() / imageHeight.toFloat()
        val pageAspect = pageWidth / pageHeight
        return if (imageAspect > pageAspect) {
            val cropWidth = imageHeight * pageAspect
            val left = (imageWidth - cropWidth) / 2f
            PdfRect(left, 0f, left + cropWidth, imageHeight.toFloat())
        } else {
            val cropHeight = imageWidth / pageAspect
            val top = (imageHeight - cropHeight) / 2f
            PdfRect(0f, top, imageWidth.toFloat(), top + cropHeight)
        }
    }

    /** Mueve un elemento de una posición a otra, sin salirse de la lista. */
    fun <T> move(items: List<T>, from: Int, to: Int): List<T> {
        if (from !in items.indices || to !in items.indices || from == to) return items
        val copy = items.toMutableList()
        val item = copy.removeAt(from)
        copy.add(to, item)
        return copy
    }
}
