package com.alexandersv010.asvtools.feature.stl.generators

import com.alexandersv010.asvtools.feature.stl.TriangleMesh
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Imagen en grises (0 negro, 1 blanco) con su canal alfa (0..1). */
class GrayImage(
    val width: Int,
    val height: Int,
    val gray: FloatArray,
    val alpha: FloatArray = FloatArray(width * height) { 1f },
) {
    init {
        require(width > 0 && height > 0) { "Imagen vacía" }
        require(gray.size == width * height) { "Grises con tamaño incorrecto" }
        require(alpha.size == width * height) { "Alfa con tamaño incorrecto" }
    }

    /** Hay transparencia real si algún píxel tiene alfa claramente menor que 1. */
    val hasAlpha: Boolean by lazy {
        alpha.any { value -> value < 0.995f }
    }

    companion object {
        fun fromArgb(width: Int, height: Int, pixels: IntArray): GrayImage {
            require(pixels.size == width * height) { "Píxeles con tamaño incorrecto" }
            val gray = FloatArray(width * height)
            val alpha = FloatArray(width * height)
            for (index in pixels.indices) {
                val argb = pixels[index]
                val a = (argb ushr 24) and 0xFF
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF
                gray[index] = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                alpha[index] = a / 255f
            }
            return GrayImage(width, height, gray, alpha)
        }
    }
}

data class ImageMeshResult(
    val mesh: TriangleMesh,
    val widthMm: Double,
    val heightMm: Double,
    val limited: Boolean,
    val alphaMissing: Boolean = false,
    val effectiveStep: Int = 1,
    val hasMask: Boolean = true,
)

/**
 * Generadores de STL a partir de una imagen: litofanía, heightmap con marcha
 * de cubos propia y silueta/logo. Todo el cálculo es JVM puro; la app solo
 * decodifica el mapa de bits a [GrayImage].
 */
object ImageStlGenerator {

    const val DEFAULT_MAX_TRIANGLES = 200_000
    private const val MAX_GRID_LITHOPHANY = 140
    private const val MAX_GRID_HEIGHTMAP = 80
    private const val MAX_GRID_SILHOUETTE = 160

    data class LithophanyOptions(
        val widthMm: Double = 100.0,
        val baseMm: Double = 0.8,
        val maxHeightMm: Double = 3.2,
        val inverted: Boolean = false,
        val smoothLevels: Int = 0,
        val contrast: Double = 1.0,
        val maxTriangles: Int = DEFAULT_MAX_TRIANGLES,
    )

    data class HeightmapOptions(
        val widthMm: Double = 100.0,
        val baseMm: Double = 1.0,
        val maxHeightMm: Double = 5.0,
        val pixelStep: Int = 2,
        val maxTriangles: Int = DEFAULT_MAX_TRIANGLES,
    )

    data class SilhouetteOptions(
        val widthMm: Double = 80.0,
        val heightMm: Double = 80.0,
        val thicknessMm: Double = 2.0,
        val useAlpha: Boolean = true,
        val threshold: Float = 0.5f,
        val maxTriangles: Int = DEFAULT_MAX_TRIANGLES,
    )

    private class Sampled(
        val width: Int,
        val height: Int,
        val gray: FloatArray,
        val alpha: FloatArray,
    )

    private fun sampleImage(image: GrayImage, step: Int): Sampled {
        val safeStep = step.coerceAtLeast(1)
        if (safeStep == 1) {
            return Sampled(image.width, image.height, image.gray.copyOf(), image.alpha.copyOf())
        }
        val outW = (image.width + safeStep - 1) / safeStep
        val outH = (image.height + safeStep - 1) / safeStep
        val gray = FloatArray(outW * outH)
        val alpha = FloatArray(outW * outH)
        for (oy in 0 until outH) {
            val y0 = oy * safeStep
            val y1 = min(image.height, y0 + safeStep)
            for (ox in 0 until outW) {
                val x0 = ox * safeStep
                val x1 = min(image.width, x0 + safeStep)
                var sumGray = 0f
                var sumAlpha = 0f
                var count = 0
                for (y in y0 until y1) {
                    val row = y * image.width
                    for (x in x0 until x1) {
                        sumGray += image.gray[row + x]
                        sumAlpha += image.alpha[row + x]
                        count++
                    }
                }
                val index = oy * outW + ox
                if (count > 0) {
                    gray[index] = sumGray / count
                    alpha[index] = sumAlpha / count
                }
            }
        }
        return Sampled(outW, outH, gray, alpha)
    }

    private fun boxBlur(gray: FloatArray, width: Int, height: Int): FloatArray {
        val out = FloatArray(gray.size)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var sum = 0f
                var count = 0
                for (dy in -1..1) {
                    val yy = (y + dy).coerceIn(0, height - 1)
                    for (dx in -1..1) {
                        val xx = (x + dx).coerceIn(0, width - 1)
                        sum += gray[yy * width + xx]
                        count++
                    }
                }
                out[y * width + x] = sum / count
            }
        }
        return out
    }

    // --- Litofanía ---

    fun lithophany(
        image: GrayImage,
        options: LithophanyOptions,
        onProgress: (Float) -> Unit = {},
        shouldCancel: () -> Boolean = { false },
    ): ImageMeshResult {
        require(options.widthMm > 0.0 && options.baseMm > 0.0 && options.maxHeightMm > 0.0) { "Medidas no válidas" }
        require(options.maxTriangles >= 8) { "Límite de triángulos demasiado bajo" }
        val maxDim = max(image.width, image.height)
        var step = ((maxDim + MAX_GRID_LITHOPHANY - 1) / MAX_GRID_LITHOPHANY).coerceAtLeast(1)
        var limited = false
        var outW: Int
        var outH: Int
        while (true) {
            if (shouldCancel()) throw GenerationCancelledException()
            outW = (image.width + step - 1) / step
            outH = (image.height + step - 1) / step
            val estimated = 4L * outW * outH + 4L * (outW + outH)
            if (estimated <= options.maxTriangles || step >= maxDim) break
            step++
            limited = true
        }
        val sampled = sampleImage(image, step)
        if (shouldCancel()) throw GenerationCancelledException()
        onProgress(0.08f)

        val smooth = options.smoothLevels.coerceIn(0, 4)
        var gray = sampled.gray
        if (smooth > 0) {
            repeat(smooth) { gray = boxBlur(gray, outW, outH) }
        }
        val contrast = options.contrast.coerceIn(0.1, 4.0).toFloat()
        val pixelHeights = FloatArray(outW * outH)
        for (index in gray.indices) {
            val adjusted = ((gray[index] - 0.5f) * contrast + 0.5f).coerceIn(0f, 1f)
            val value = if (options.inverted) adjusted else 1f - adjusted
            pixelHeights[index] = (options.baseMm + value * options.maxHeightMm).toFloat()
        }
        onProgress(0.18f)
        if (shouldCancel()) throw GenerationCancelledException()

        // Altura por vértice: media de las celdas que tocan el vértice.
        val nodesW = outW + 1
        val nodesH = outH + 1
        val nodeHeights = FloatArray(nodesW * nodesH)
        for (ix in 0 until nodesW) {
            for (iy in 0 until nodesH) {
                var sum = 0f
                var count = 0
                for (cx in (ix - 1)..ix) {
                    if (cx < 0 || cx >= outW) continue
                    for (cy in (iy - 1)..iy) {
                        if (cy < 0 || cy >= outH) continue
                        sum += pixelHeights[cy * outW + cx]
                        count++
                    }
                }
                nodeHeights[ix * nodesH + iy] = if (count > 0) sum / count else options.baseMm.toFloat()
            }
            if (shouldCancel()) throw GenerationCancelledException()
            onProgress(0.18f + 0.12f * (ix + 1) / nodesW)
        }
        val depthMm = options.widthMm * outH.toDouble() / outW.toDouble()
        val mesh = MeshBuilders.heightFieldSolid(outW, outH, options.widthMm, depthMm, nodeHeights)
        onProgress(1f)
        return ImageMeshResult(
            mesh = mesh,
            widthMm = options.widthMm,
            heightMm = depthMm,
            limited = limited,
            effectiveStep = step,
        )
    }

    // --- Heightmap con marcha de cubos ---

    fun heightmap(
        image: GrayImage,
        options: HeightmapOptions,
        onProgress: (Float) -> Unit = {},
        shouldCancel: () -> Boolean = { false },
    ): ImageMeshResult {
        require(options.widthMm > 0.0 && options.baseMm > 0.0 && options.maxHeightMm > 0.0) { "Medidas no válidas" }
        require(options.pixelStep >= 1) { "Paso de píxeles no válido" }
        require(options.maxTriangles >= 64) { "Límite de triángulos demasiado bajo" }
        val maxDim = max(image.width, image.height)
        var step = max(options.pixelStep, ((maxDim + MAX_GRID_HEIGHTMAP - 1) / MAX_GRID_HEIGHTMAP).coerceAtLeast(1))
        var limited = false
        var attempts = 0
        while (true) {
            if (shouldCancel()) throw GenerationCancelledException()
            val sampled = sampleImage(image, step)
            val depthMm = options.widthMm * sampled.height.toDouble() / sampled.width.toDouble()
            val rawMesh = buildHeightmapMesh(sampled, options.widthMm, depthMm, options.baseMm, options.maxHeightMm, onProgress, shouldCancel)
            val mesh = normalizeFootprint(rawMesh, options.widthMm, depthMm)
            val fits = mesh.triangleCount <= options.maxTriangles
            if (fits || (sampled.width <= 1 && sampled.height <= 1) || attempts >= 8) {
                if (!fits) limited = true
                onProgress(1f)
                return ImageMeshResult(
                    mesh = mesh,
                    widthMm = options.widthMm,
                    heightMm = depthMm,
                    limited = limited,
                    effectiveStep = step,
                )
            }
            step = max(step + 1, (step * 1.3).toInt())
            limited = true
            attempts++
        }
    }

    private fun buildHeightmapMesh(
        sampled: Sampled,
        widthMm: Double,
        depthMm: Double,
        baseMm: Double,
        maxHeightMm: Double,
        onProgress: (Float) -> Unit,
        shouldCancel: () -> Boolean,
    ): TriangleMesh {
        val outW = sampled.width
        val outH = sampled.height
        val nx = outW + 2
        val ny = outH + 2
        val dz = baseMm / 2.0
        val maxTotal = baseMm + maxHeightMm
        val jMax = floor(maxTotal / dz + 0.5).toInt() + 2
        val nz = jMax + 1
        val inside = FloatArray(nx * ny)
        for (iy in 1..outH) {
            val row = iy - 1
            for (ix in 1..outW) {
                val gray = sampled.gray[row * outW + (ix - 1)]
                inside[ix * ny + iy] = (baseMm + gray * maxHeightMm).toFloat()
            }
        }
        if (shouldCancel()) throw GenerationCancelledException()
        onProgress(0.05f)
        val values = FloatArray(nx * ny * nz)
        for (ix in 0 until nx) {
            for (iy in 0 until ny) {
                val isInside = ix in 1..outW && iy in 1..outH
                val h: Double
                if (isInside) {
                    h = inside[ix * ny + iy].toDouble()
                } else {
                    // Nodo del borde: espeja el campo del píxel vecino para que
                    // la pared caiga justo en el borde de la imagen.
                    val px = (ix - 1).coerceIn(0, outW - 1)
                    val py = (iy - 1).coerceIn(0, outH - 1)
                    h = inside[(px + 1) * ny + (py + 1)].toDouble()
                }
                val baseIndex = (ix * ny + iy) * nz
                for (j in 0 until nz) {
                    val z = (j - 0.5) * dz
                    val insideValue = min(h - z, z).toFloat()
                    var g = if (isInside) {
                        // Evita ceros exactos en los nodos, que producirían triángulos nulos.
                        if (insideValue > -1e-4f && insideValue < 1e-4f) 1e-4f else insideValue
                    } else {
                        val negative = if (insideValue > 0f) -insideValue else insideValue
                        if (negative > -1e-4f) -1e-4f else negative
                    }
                    if (!g.isFinite()) g = -1e-4f
                    values[baseIndex + j] = g
                }
            }
            if (shouldCancel()) throw GenerationCancelledException()
            onProgress(0.05f + 0.15f * (ix + 1) / nx)
        }
        val dx = widthMm / outW
        val dy = depthMm / outH
        val x0 = -widthMm / 2.0 - 0.5 * dx
        val y0 = -depthMm / 2.0 - 0.5 * dy
        val z0 = -0.5 * dz
        val mesh = HeightMapMarchingCubes.extract(
            nx = nx,
            ny = ny,
            nz = nz,
            x0 = x0,
            y0 = y0,
            z0 = z0,
            dx = dx,
            dy = dy,
            dz = dz,
            values = values,
            onProgress = { progress -> onProgress(0.2f + 0.8f * progress) },
            shouldCancel = shouldCancel,
        )
        return MeshBuilders.ensureOutward(mesh)
    }

    /** Ajusta X/Y a las medidas pedidas: la marcha de cubos puede sobresalir unas centésimas. */
    private fun normalizeFootprint(mesh: TriangleMesh, widthMm: Double, depthMm: Double): TriangleMesh {
        if (mesh.isEmpty) return mesh
        val bounds = mesh.bounds()
        if (bounds.sizeX <= 1e-6f || bounds.sizeY <= 1e-6f) return mesh
        val factorX = widthMm.toFloat() / bounds.sizeX
        val factorY = depthMm.toFloat() / bounds.sizeY
        if (kotlin.math.abs(factorX - 1f) < 1e-5f && kotlin.math.abs(factorY - 1f) < 1e-5f) return mesh
        val source = mesh.positions
        val output = FloatArray(source.size)
        var index = 0
        while (index < source.size) {
            output[index] = source[index] * factorX
            output[index + 1] = source[index + 1] * factorY
            output[index + 2] = source[index + 2]
            index += 3
        }
        return TriangleMesh(output)
    }

    // --- Silueta / logo ---

    fun silhouette(
        image: GrayImage,
        options: SilhouetteOptions,
        onProgress: (Float) -> Unit = {},
        shouldCancel: () -> Boolean = { false },
    ): ImageMeshResult {
        require(options.widthMm > 0.0 && options.heightMm > 0.0 && options.thicknessMm > 0.0) { "Medidas no válidas" }
        require(options.maxTriangles >= 8) { "Límite de triángulos demasiado bajo" }
        val alphaMissing = options.useAlpha && !image.hasAlpha
        val useAlphaMask = options.useAlpha && image.hasAlpha
        val threshold = options.threshold.coerceIn(0f, 1f)
        val maxDim = max(image.width, image.height)
        var step = ((maxDim + MAX_GRID_SILHOUETTE - 1) / MAX_GRID_SILHOUETTE).coerceAtLeast(1)
        var limited = false
        onProgress(0.05f)
        while (true) {
            if (shouldCancel()) throw GenerationCancelledException()
            val sampled = sampleImage(image, step)
            val outW = sampled.width
            val outH = sampled.height
            val heights = FloatArray(outW * outH)
            var hasMask = false
            for (py in 0 until outH) {
                for (px in 0 until outW) {
                    val index = py * outW + px
                    val filled = if (useAlphaMask) {
                        sampled.alpha[index] >= 0.5f
                    } else {
                        sampled.gray[index] >= threshold
                    }
                    if (filled) {
                        heights[px * outH + py] = options.thicknessMm.toFloat()
                        hasMask = true
                    }
                }
                if (shouldCancel()) throw GenerationCancelledException()
            }
            if (hasMask) {
                val xs = DoubleArray(outW + 1) { index -> -options.widthMm / 2.0 + options.widthMm * index / outW }
                val ys = DoubleArray(outH + 1) { index -> -options.heightMm / 2.0 + options.heightMm * index / outH }
                val mesh = MeshBuilders.steppedSolid(xs, ys, heights)
                if (mesh.triangleCount <= options.maxTriangles || (outW <= 1 && outH <= 1) || step >= maxDim) {
                    if (mesh.triangleCount > options.maxTriangles) limited = true
                    onProgress(1f)
                    return ImageMeshResult(
                        mesh = mesh,
                        widthMm = options.widthMm,
                        heightMm = options.heightMm,
                        limited = limited,
                        alphaMissing = alphaMissing,
                        effectiveStep = step,
                        hasMask = true,
                    )
                }
                step++
                limited = true
                onProgress((step.toFloat() / (maxDim + 1)).coerceIn(0.05f, 0.9f))
            } else {
                onProgress(1f)
                return ImageMeshResult(
                    mesh = TriangleMesh(FloatArray(0)),
                    widthMm = options.widthMm,
                    heightMm = options.heightMm,
                    limited = limited,
                    alphaMissing = alphaMissing,
                    effectiveStep = step,
                    hasMask = false,
                )
            }
        }
    }

    /** Quita filas y columnas transparentes u oscuras de los bordes (texto). */
    internal fun cropMask(
        image: GrayImage,
        alphaThreshold: Float = 0.08f,
        grayThreshold: Float = 0.15f,
        useAlpha: Boolean = image.hasAlpha,
    ): GrayImage {
        var minX = image.width
        var minY = image.height
        var maxX = -1
        var maxY = -1
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                val index = y * image.width + x
                val solid = if (useAlpha) image.alpha[index] > alphaThreshold else image.gray[index] > grayThreshold
                if (solid) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) return image
        val outW = maxX - minX + 1
        val outH = maxY - minY + 1
        if (outW == image.width && outH == image.height) return image
        val gray = FloatArray(outW * outH)
        val alpha = FloatArray(outW * outH)
        for (y in 0 until outH) {
            val src = (y + minY) * image.width + minX
            val dst = y * outW
            System.arraycopy(image.gray, src, gray, dst, outW)
            System.arraycopy(image.alpha, src, alpha, dst, outW)
        }
        return GrayImage(outW, outH, gray, alpha)
    }

    /** Ayuda de diagnóstico para comprobar si un píxel es claro. */
    internal fun luminanceAt(image: GrayImage, x: Int, y: Int): Float = image.gray[y * image.width + x]

    internal fun absDiff(a: Float, b: Float): Float = abs(a - b)
}
