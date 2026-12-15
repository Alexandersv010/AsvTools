package com.alexandersv010.asvtools.feature.stl.generators

import com.alexandersv010.asvtools.feature.stl.MeshTransform
import com.alexandersv010.asvtools.feature.stl.TriangleMesh

/** Dibuja texto en una máscara de grises/alfa. En la app usa la fuente del sistema. */
interface TextMaskRenderer {
    /**
     * Dibuja una sola línea de texto con la altura aproximada `heightPx` y
     * devuelve la máscara; null si no se pudo dibujar nada.
     */
    fun render(text: String, fontFamily: String, heightPx: Int): GrayImage?
}

data class TextStlOptions(
    val text: String = "",
    val fontFamily: String = "sans-serif",
    val sizeMm: Double = 20.0,
    val extrusionMm: Double = 4.0,
    val centerXY: Boolean = true,
    val dropToBed: Boolean = true,
    val maxTriangles: Int = ImageStlGenerator.DEFAULT_MAX_TRIANGLES,
)

data class TextStlResult(
    val mesh: TriangleMesh,
    val widthMm: Double,
    val heightMm: Double,
    val thicknessMm: Double,
    val limited: Boolean,
    val empty: Boolean,
)

/** Extruye texto a partir de su máscara, reutilizando el generador de siluetas. */
object TextStlGenerator {

    fun generate(
        options: TextStlOptions,
        renderer: TextMaskRenderer,
        onProgress: (Float) -> Unit = {},
        shouldCancel: () -> Boolean = { false },
    ): TextStlResult {
        val clean = options.text.trim()
        val emptyMesh = TriangleMesh(FloatArray(0))
        if (clean.isEmpty() || options.sizeMm <= 0.0 || options.extrusionMm <= 0.0) {
            return TextStlResult(emptyMesh, 0.0, 0.0, 0.0, limited = false, empty = true)
        }
        val raw = renderer.render(clean, options.fontFamily, 128) ?: return TextStlResult(
            emptyMesh, 0.0, 0.0, 0.0, limited = false, empty = true,
        )
        if (shouldCancel()) throw GenerationCancelledException()
        val mask = ImageStlGenerator.cropMask(raw)
        if (mask.height <= 0 || mask.width <= 0) {
            return TextStlResult(emptyMesh, 0.0, 0.0, 0.0, limited = false, empty = true)
        }
        val heightMm = options.sizeMm
        val widthMm = heightMm * mask.width.toDouble() / mask.height.toDouble()
        val result = ImageStlGenerator.silhouette(
            image = mask,
            options = ImageStlGenerator.SilhouetteOptions(
                widthMm = widthMm,
                heightMm = heightMm,
                thicknessMm = options.extrusionMm,
                useAlpha = mask.hasAlpha,
                threshold = 0.5f,
                maxTriangles = options.maxTriangles,
            ),
            onProgress = onProgress,
            shouldCancel = shouldCancel,
        )
        var mesh = result.mesh
        if (!mesh.isEmpty) {
            val bounds = mesh.bounds()
            mesh = if (options.centerXY) {
                MeshTransform.centerXY(mesh)
            } else {
                MeshTransform.translate(mesh, -bounds.minX.toDouble(), -bounds.minY.toDouble(), 0.0)
            }
            if (options.dropToBed) mesh = MeshTransform.dropToBed(mesh)
        }
        return TextStlResult(
            mesh = mesh,
            widthMm = widthMm,
            heightMm = heightMm,
            thicknessMm = options.extrusionMm,
            limited = result.limited,
            empty = !result.hasMask || mesh.isEmpty,
        )
    }

    /** Familias de fuente del sistema que ofrece la pantalla. */
    val systemFonts: List<String> = listOf(
        "sans-serif",
        "sans-serif-condensed",
        "serif",
        "monospace",
        "sans-serif-medium",
    )
}
