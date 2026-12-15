package com.alexandersv010.asvtools.feature.stl.generators

import com.alexandersv010.asvtools.feature.stl.TriangleMesh
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import java.util.EnumMap
import kotlin.math.max
import kotlin.math.roundToInt

data class QrStlInput(
    val content: String = "",
    val sizeMm: Double = 40.0,
    val baseHeightMm: Double = 1.2,
    val reliefMm: Double = 0.8,
    val withPlate: Boolean = false,
    val caption: String = "",
    val fontFamily: String = "sans-serif",
    val maxTriangles: Int = 300_000,
)

data class QrInfo(
    val modules: Int,
    val recommendedMinMm: Double,
)

data class QrStlResult(
    val mesh: TriangleMesh,
    val widthMm: Double,
    val depthMm: Double,
    val heightMm: Double,
    val modules: Int,
    val recommendedMinMm: Double,
    val belowRecommended: Boolean,
    val limited: Boolean = false,
)

/**
 * Genera un QR con ZXing y lo extruye como relieve sobre una placa. Opcionalmente
 * añade una placa más grande con un texto debajo. Todo es JVM puro salvo el
 * renderizado del texto, que llega a través de [TextMaskRenderer].
 */
object QrStlGenerator {

    const val MIN_MODULE_MM = 0.5
    private const val QUIET_ZONE_MODULES = 4

    private fun encodeMatrix(content: String): com.google.zxing.common.BitMatrix {
        val level = ErrorCorrectionLevel.M
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
            put(EncodeHintType.ERROR_CORRECTION, level)
            put(EncodeHintType.MARGIN, QUIET_ZONE_MODULES)
        }
        Encoder.encode(content, level, hints)
        return QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 1, 1, hints)
    }

    /** Tamaño mínimo recomendado para imprimir y escanear (módulo ≥ 0,5 mm). */
    fun info(content: String): QrInfo? {
        if (content.isBlank()) return null
        val matrix = try {
            encodeMatrix(content)
        } catch (_: WriterException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        val modules = matrix.width
        return QrInfo(modules = modules, recommendedMinMm = modules * MIN_MODULE_MM)
    }

    fun generate(
        input: QrStlInput,
        renderer: TextMaskRenderer? = null,
        onProgress: (Float) -> Unit = {},
        shouldCancel: () -> Boolean = { false },
    ): QrStlResult {
        require(input.content.isNotBlank()) { "Contenido vacío" }
        require(input.sizeMm > 0.0 && input.baseHeightMm > 0.0 && input.reliefMm > 0.0) { "Medidas no válidas" }
        val matrix = encodeMatrix(input.content)
        val modules = matrix.width
        val recommendedMinMm = modules * MIN_MODULE_MM
        val belowRecommended = input.sizeMm < recommendedMinMm - 1e-6
        if (shouldCancel()) throw GenerationCancelledException()
        onProgress(0.15f)

        val baseHeight = input.baseHeightMm.toFloat()
        val relief = input.reliefMm.toFloat()
        val sub = 3
        val qrCells = modules * sub
        val hasCaptionRequest = input.caption.isNotBlank() || input.withPlate
        val captionImage = if (input.caption.isNotBlank()) {
            renderer?.render(input.caption.trim(), input.fontFamily, 128)?.let { mask ->
                ImageStlGenerator.cropMask(mask)
            }
        } else {
            null
        }
        if (shouldCancel()) throw GenerationCancelledException()
        val hasCaption = captionImage != null
        var capH = 0
        var capW = 0
        if (hasCaption && captionImage != null) {
            val aspect = captionImage.width.toDouble() / captionImage.height.toDouble()
            capH = max(4, (qrCells / 7.0).roundToInt())
            capW = (capH * aspect).roundToInt().coerceAtLeast(1)
            if (capW > qrCells) {
                capW = qrCells
                capH = max(4, (capW / aspect).roundToInt())
            }
        }
        val padCells = if (hasCaptionRequest) sub * 2 else 0
        val gapCells = if (hasCaption) sub * 2 else 0
        val qrStartRow = padCells + capH + gapCells
        val plateCols = qrCells + 2 * padCells
        val plateRows = qrStartRow + qrCells + padCells
        val cell = input.sizeMm / qrCells
        val heights = FloatArray(plateCols * plateRows) { baseHeight }
        val qrLeft = padCells
        for (localRow in 0 until qrCells) {
            val my = modules - 1 - localRow / sub
            for (cx in 0 until qrCells) {
                val mx = cx / sub
                if (matrix.get(mx, my)) {
                    val gx = qrLeft + cx
                    val gy = qrStartRow + localRow
                    heights[gx * plateRows + gy] = baseHeight + relief
                }
            }
            if (shouldCancel()) throw GenerationCancelledException()
            onProgress(0.15f + 0.25f * (localRow + 1) / qrCells)
        }
        if (hasCaption && captionImage != null) {
            val offsetX = (plateCols - capW) / 2
            for (cy in 0 until capH) {
                for (cx in 0 until capW) {
                    if (maskCell(captionImage, cx, capW, cy, capH)) {
                        val gx = offsetX + cx
                        val gy = padCells + cy
                        heights[gx * plateRows + gy] = baseHeight + relief
                    }
                }
            }
        }
        // Dos módulos en relieve que solo se tocan en diagonal dejan una arista
        // no manifold; se une su esquina con una celda pequeña del subgrid.
        resolveAlternatingHeights(heights, plateCols, plateRows, baseHeight, baseHeight + relief)
        if (shouldCancel()) throw GenerationCancelledException()
        onProgress(0.7f)
        val widthMm = plateCols * cell
        val depthMm = plateRows * cell
        val xs = DoubleArray(plateCols + 1) { index -> -widthMm / 2.0 + index * cell }
        val ys = DoubleArray(plateRows + 1) { index -> -depthMm / 2.0 + index * cell }
        val mesh = MeshBuilders.steppedSolid(xs, ys, heights)
        onProgress(1f)
        return QrStlResult(
            mesh = mesh,
            widthMm = widthMm,
            depthMm = depthMm,
            heightMm = input.baseHeightMm + input.reliefMm,
            modules = modules,
            recommendedMinMm = recommendedMinMm,
            belowRecommended = belowRecommended,
            limited = mesh.triangleCount > input.maxTriangles,
        )
    }

    /**
     * Evita aristas no manifold en vértices donde las alturas alternan en
     * damero (dos celdas altas en diagonal). Se eleva una de las celdas bajas
     * de la esquina; en el subgrid del QR es una fracción mínima del módulo.
     */
    private fun resolveAlternatingHeights(
        heights: FloatArray,
        cols: Int,
        rows: Int,
        low: Float,
        high: Float,
    ) {
        fun at(ix: Int, iy: Int): Float = heights[ix * rows + iy]
        fun isLow(value: Float) = kotlin.math.abs(value - low) < 1e-4f
        fun isHigh(value: Float) = kotlin.math.abs(value - high) < 1e-4f
        repeat(16) {
            var changed = false
            for (vx in 1 until cols) {
                for (vy in 1 until rows) {
                    val sw = at(vx - 1, vy - 1)
                    val se = at(vx, vy - 1)
                    val nw = at(vx - 1, vy)
                    val ne = at(vx, vy)
                    val first = isHigh(sw) && isHigh(ne) && isLow(se) && isLow(nw)
                    val second = isHigh(se) && isHigh(nw) && isLow(sw) && isLow(ne)
                    if (first) {
                        heights[vx * rows + (vy - 1)] = high
                        changed = true
                    } else if (second) {
                        heights[(vx - 1) * rows + (vy - 1)] = high
                        changed = true
                    }
                }
            }
            if (!changed) return
        }
    }

    /** Decide si una celda del texto tiene tinta (media de alfa del bloque). */
    private fun maskCell(mask: GrayImage, cellX: Int, cellsW: Int, cellY: Int, cellsH: Int): Boolean {
        // cellY=0 es la fila inferior de la placa; el mapa de bits crece hacia abajo.
        val fromTop = cellsH - 1 - cellY
        val x0 = cellX * mask.width / cellsW
        val x1 = max(x0 + 1, (cellX + 1) * mask.width / cellsW).coerceAtMost(mask.width)
        val y0 = fromTop * mask.height / cellsH
        val y1 = max(y0 + 1, (fromTop + 1) * mask.height / cellsH).coerceAtMost(mask.height)
        var sum = 0f
        var count = 0
        for (y in y0 until y1) {
            for (x in x0 until x1) {
                val index = y * mask.width + x
                sum += if (mask.hasAlpha) mask.alpha[index] else mask.gray[index]
                count++
            }
        }
        return count > 0 && sum / count >= 0.35f
    }
}
