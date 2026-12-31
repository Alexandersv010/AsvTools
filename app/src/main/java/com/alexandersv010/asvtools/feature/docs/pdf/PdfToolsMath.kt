package com.alexandersv010.asvtools.feature.docs.pdf

import kotlin.math.roundToInt

/** Modos de la herramienta de PDF. */
enum class PdfToolMode { MERGE, SPLIT, COMPRESS, TO_JPG }

/** Calidad de salida: puntos por pulgada al volver a dibujar las páginas. */
enum class PdfOutputQuality(val dpi: Int) {
    LOW(100),
    MEDIUM(150),
    HIGH(200),
}

/** Rango de páginas inclusivo, en base 1. */
data class PageRange(val start: Int, val end: Int) {
    val pageCount: Int get() = end - start + 1

    fun pages(): List<Int> = (start..end).toList()
}

/** Página de un archivo dentro de la lista ordenada de una unión. */
data class PageRef(val fileIndex: Int, val pageIndex: Int)

enum class RangeError { EMPTY, BAD_TOKEN, OUT_OF_RANGE, REVERSED, TOO_MANY }

sealed interface RangeParseResult {
    data class Valid(val ranges: List<PageRange>) : RangeParseResult
    data class Invalid(val error: RangeError) : RangeParseResult
}

/** Medidas en píxeles para dibujar una página PDF a cierta resolución. */
data class RenderSize(val widthPx: Int, val heightPx: Int, val dpiUsed: Double)

/**
 * Matemática pura de las utilidades de PDF.
 *
 * Rangos de páginas (`1-3, 5, 7-9`), división por páginas, orden de archivos y
 * páginas al unir, nombres de salida y tamaño de mapa de bits según la
 * resolución. Sin Android para poder probarla en la JVM.
 */
object PdfToolsMath {

    const val MAX_RANGES = 300
    const val MAX_RENDER_PX = 3_600

    fun parseRanges(input: String, pageCount: Int): RangeParseResult {
        val clean = input.trim()
        if (clean.isEmpty()) return RangeParseResult.Invalid(RangeError.EMPTY)
        if (pageCount <= 0) return RangeParseResult.Invalid(RangeError.OUT_OF_RANGE)

        val tokens = clean.split(',').map { token -> token.trim() }
        if (tokens.any { token -> token.isEmpty() }) {
            return RangeParseResult.Invalid(RangeError.BAD_TOKEN)
        }
        if (tokens.size > MAX_RANGES) {
            return RangeParseResult.Invalid(RangeError.TOO_MANY)
        }
        val ranges = ArrayList<PageRange>(tokens.size)
        tokens.forEach { token ->
            val single = SINGLE_PAGE.matchEntire(token)?.groupValues?.get(1)?.toIntOrNull()
            if (single != null) {
                if (single !in 1..pageCount) {
                    return RangeParseResult.Invalid(RangeError.OUT_OF_RANGE)
                }
                ranges += PageRange(single, single)
                return@forEach
            }
            val match = RANGE_PATTERN.matchEntire(token)
                ?: return RangeParseResult.Invalid(RangeError.BAD_TOKEN)
            val start = match.groupValues[1].toIntOrNull()
            val end = match.groupValues[2].toIntOrNull()
            if (start == null || end == null) {
                return RangeParseResult.Invalid(RangeError.BAD_TOKEN)
            }
            if (start < 1 || end < 1 || start > pageCount || end > pageCount) {
                return RangeParseResult.Invalid(RangeError.OUT_OF_RANGE)
            }
            if (start > end) return RangeParseResult.Invalid(RangeError.REVERSED)
            ranges += PageRange(start, end)
        }
        return RangeParseResult.Valid(ranges)
    }

    /** Una página por archivo, en orden. */
    fun splitByPages(pageCount: Int): List<PageRange> =
        if (pageCount <= 0) emptyList() else (1..pageCount).map { page -> PageRange(page, page) }

    /** Páginas en orden de lectura de los rangos. */
    fun expandPages(ranges: List<PageRange>): List<Int> =
        ranges.flatMap { range -> range.pages() }

    /**
     * Orden de páginas al unir: primero los archivos en el orden indicado y,
     * dentro de cada uno, sus páginas en orden.
     */
    fun mergeOrder(filePageCounts: List<Int>, order: List<Int>? = null): List<PageRef> {
        val validOrder = (order ?: filePageCounts.indices.toList())
            .filter { index -> index in filePageCounts.indices }
            .distinct()
        val refs = ArrayList<PageRef>()
        validOrder.forEach { fileIndex ->
            val count = filePageCounts[fileIndex].coerceAtLeast(0)
            for (page in 0 until count) {
                refs += PageRef(fileIndex = fileIndex, pageIndex = page)
            }
        }
        return refs
    }

    /** Mueve un elemento; si el destino no existe, devuelve la lista igual. */
    fun <T> move(items: List<T>, from: Int, to: Int): List<T> {
        if (from !in items.indices || to !in items.indices || from == to) return items
        val copy = items.toMutableList()
        val item = copy.removeAt(from)
        copy.add(to, item)
        return copy
    }

    fun <T> removeAt(items: List<T>, index: Int): List<T> =
        if (index !in items.indices) items else items.toMutableList().apply { removeAt(index) }

    private val SINGLE_PAGE = Regex("(\\d{1,6})")
    private val RANGE_PATTERN = Regex("(\\d{1,6})\\s*-\\s*(\\d{1,6})")

    /** Nombre de un archivo por rango: `base_p1.pdf`, `base_p1-3.pdf`. */
    fun splitFileName(baseName: String, range: PageRange, index: Int): String {
        val base = sanitizeBaseName(baseName)
        val suffix = if (range.start == range.end) {
            "p${range.start}"
        } else {
            "p${range.start}-${range.end}"
        }
        return "${base}_${suffix}_${index + 1}.pdf"
    }

    fun splitFileNames(baseName: String, ranges: List<PageRange>): List<String> =
        ranges.mapIndexed { index, range -> splitFileName(baseName, range, index) }

    /** Nombres numerados para los JPG: `base_01.jpg`, `base_02.jpg`… */
    fun jpgFileNames(baseName: String, pages: List<Int>): List<String> {
        val base = sanitizeBaseName(baseName)
        if (pages.isEmpty()) return emptyList()
        val width = pages.maxOf { page -> page.toString().length }.coerceAtLeast(2)
        return pages.map { page ->
            "${base}_${page.toString().padStart(width, '0')}.jpg"
        }
    }

    /** Limpia un nombre base para usarlo en archivos de salida. */
    fun sanitizeBaseName(raw: String): String {
        val cleaned = raw.substringBeforeLast('.')
            .replace(Regex("[/\\\\:*?\"<>|\\u0000-\\u001F]"), " ")
            .replace(Regex("\\s+"), "_")
            .trim('_', '.', ' ')
            .take(48)
        return cleaned.ifBlank { "documento" }
    }

    /**
     * Píxeles de una página a cierta resolución, sin pasar de [maxPx] por el
     * lado más largo para no llenar la memoria.
     */
    fun renderSize(
        pageWidthPt: Int,
        pageHeightPt: Int,
        dpi: Int,
        maxPx: Int = MAX_RENDER_PX,
    ): RenderSize {
        val widthPt = pageWidthPt.coerceAtLeast(1)
        val heightPt = pageHeightPt.coerceAtLeast(1)
        val targetDpi = dpi.coerceAtLeast(36).toDouble()
        val longestPt = maxOf(widthPt, heightPt).toDouble()
        val maxDpi = maxPx.toDouble() * 72.0 / longestPt
        val dpiUsed = minOf(targetDpi, maxDpi).coerceAtLeast(36.0)
        val widthPx = (widthPt * dpiUsed / 72.0).roundToInt().coerceAtLeast(1)
        val heightPx = (heightPt * dpiUsed / 72.0).roundToInt().coerceAtLeast(1)
        return RenderSize(widthPx = widthPx, heightPx = heightPx, dpiUsed = dpiUsed)
    }
}
