package com.alexandersv010.asvtools.feature.images.poster

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Tamaño de hoja para el póster, en milímetros. */
enum class PosterPageSize(val widthMm: Double, val heightMm: Double) {
    A4(210.0, 297.0),
    LETTER(215.9, 279.4),
}

/** Cómo se elige la rejilla: filas y columnas libres, o escala en %. */
enum class PosterGridMode { GRID, SCALE }

data class PosterSettings(
    val pageSize: PosterPageSize = PosterPageSize.A4,
    val mode: PosterGridMode = PosterGridMode.GRID,
    val rows: Int = 2,
    val cols: Int = 2,
    val scalePercent: Double = 200.0,
    val overlapMm: Double = 5.0,
    val marginMm: Double = 8.0,
    val cutMarks: Boolean = true,
    val labels: Boolean = true,
)

/**
 * Una hoja del póster: fila y columna (base 0) y el trozo del póster que le
 * toca, en milímetros desde la esquina superior izquierda del póster entero.
 */
data class PosterTile(
    val row: Int,
    val col: Int,
    val index: Int,
    val posterLeftMm: Double,
    val posterTopMm: Double,
    val posterRightMm: Double,
    val posterBottomMm: Double,
) {
    val rowLabel: Int get() = row + 1
    val colLabel: Int get() = col + 1
}

/** Plano completo de hojas, en milímetros, listo para pintar o escribir el PDF. */
data class PosterPlan(
    val settings: PosterSettings,
    val pageWidthMm: Double,
    val pageHeightMm: Double,
    val marginMm: Double,
    val overlapMm: Double,
    val rows: Int,
    val cols: Int,
    val printableWidthMm: Double,
    val printableHeightMm: Double,
    val posterWidthMm: Double,
    val posterHeightMm: Double,
    val imageLeftMm: Double,
    val imageTopMm: Double,
    val imageWidthMm: Double,
    val imageHeightMm: Double,
    val tiles: List<PosterTile>,
) {
    val sheetCount: Int get() = tiles.size
}

/**
 * Matemática pura del póster en varias hojas.
 *
 * Sin Android para probarla en la JVM. Cada hoja usa el área imprimible
 * (página menos márgenes) como trozo del póster; las hojas vecinas comparten
 * el solape, así que el avance entre columnas es `ancho imprimible - solape`.
 * Las hojas se ordenan por filas y, dentro de cada fila, por columnas.
 */
object PosterMath {

    const val MAX_ROWS = 20
    const val MAX_COLS = 20
    const val MAX_MARGIN_MM = 30.0
    const val MAX_OVERLAP_MM = 30.0
    const val MIN_SCALE_PERCENT = 50.0
    const val MAX_SCALE_PERCENT = 1000.0
    const val MM_PER_INCH = 25.4
    const val POINTS_PER_INCH = 72.0

    fun mmToPoints(mm: Double): Double = mm / MM_PER_INCH * POINTS_PER_INCH

    fun pointsToMm(points: Double): Double = points / POINTS_PER_INCH * MM_PER_INCH

    /** El solape nunca puede pasar de la mitad del lado corto imprimible. */
    fun clampOverlap(requested: Double, printableWidthMm: Double, printableHeightMm: Double): Double {
        if (requested <= 0.0) return 0.0
        val limit = min(printableWidthMm, printableHeightMm) / 2.0
        return requested.coerceAtMost(max(limit, 0.0))
    }

    fun build(settings: PosterSettings, imageWidth: Int, imageHeight: Int): PosterPlan? {
        if (imageWidth <= 0 || imageHeight <= 0) return null
        val pageW = settings.pageSize.widthMm
        val pageH = settings.pageSize.heightMm
        val maxMargin = (min(pageW, pageH) / 2.0) - 5.0
        val margin = settings.marginMm.coerceIn(0.0, max(maxMargin, 0.0))
        val printableW = pageW - margin * 2.0
        val printableH = pageH - margin * 2.0
        if (printableW <= 1.0 || printableH <= 1.0) return null

        val overlap = clampOverlap(
            requested = settings.overlapMm.coerceIn(0.0, MAX_OVERLAP_MM),
            printableWidthMm = printableW,
            printableHeightMm = printableH,
        )
        val aspect = imageWidth.toDouble() / imageHeight.toDouble()

        val rows: Int
        val cols: Int
        val posterW: Double
        val posterH: Double
        var imageW: Double
        var imageH: Double

        when (settings.mode) {
            PosterGridMode.GRID -> {
                rows = settings.rows.coerceIn(1, MAX_ROWS)
                cols = settings.cols.coerceIn(1, MAX_COLS)
                posterW = cols * printableW - (cols - 1) * overlap
                posterH = rows * printableH - (rows - 1) * overlap
                if (posterW / posterH >= aspect) {
                    imageH = posterH
                    imageW = posterH * aspect
                } else {
                    imageW = posterW
                    imageH = posterW / aspect
                }
            }

            PosterGridMode.SCALE -> {
                val scale = settings.scalePercent
                    .coerceIn(MIN_SCALE_PERCENT, MAX_SCALE_PERCENT) / 100.0
                // Al 100 %, la imagen completa cabe en una hoja (área imprimible).
                val baseW: Double
                val baseH: Double
                if (printableW / printableH >= aspect) {
                    baseH = printableH
                    baseW = baseH * aspect
                } else {
                    baseW = printableW
                    baseH = baseW / aspect
                }
                imageW = baseW * scale
                imageH = baseH * scale
                val stepW = (printableW - overlap).coerceAtLeast(1.0)
                val stepH = (printableH - overlap).coerceAtLeast(1.0)
                cols = ceil((imageW - overlap) / stepW).toInt().coerceIn(1, MAX_COLS)
                rows = ceil((imageH - overlap) / stepH).toInt().coerceIn(1, MAX_ROWS)
                posterW = cols * printableW - (cols - 1) * overlap
                posterH = rows * printableH - (rows - 1) * overlap
            }
        }

        val imageLeft = (posterW - imageW) / 2.0
        val imageTop = (posterH - imageH) / 2.0
        val stepX = printableW - overlap
        val stepY = printableH - overlap
        val tiles = ArrayList<PosterTile>(rows * cols)
        var index = 0
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val left = col * stepX
                val top = row * stepY
                tiles += PosterTile(
                    row = row,
                    col = col,
                    index = index,
                    posterLeftMm = left,
                    posterTopMm = top,
                    posterRightMm = left + printableW,
                    posterBottomMm = top + printableH,
                )
                index += 1
            }
        }

        return PosterPlan(
            settings = settings,
            pageWidthMm = pageW,
            pageHeightMm = pageH,
            marginMm = margin,
            overlapMm = overlap,
            rows = rows,
            cols = cols,
            printableWidthMm = printableW,
            printableHeightMm = printableH,
            posterWidthMm = posterW,
            posterHeightMm = posterH,
            imageLeftMm = imageLeft,
            imageTopMm = imageTop,
            imageWidthMm = imageW,
            imageHeightMm = imageH,
            tiles = tiles,
        )
    }
}
