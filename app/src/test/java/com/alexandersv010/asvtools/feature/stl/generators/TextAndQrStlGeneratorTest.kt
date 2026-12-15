package com.alexandersv010.asvtools.feature.stl.generators

import com.alexandersv010.asvtools.feature.stl.MeshAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextStlGeneratorTest {

    /** Renderizador falso: devuelve una letra T de 5x5 píxeles. */
    private class FakeRenderer(
        private val image: GrayImage?,
    ) : TextMaskRenderer {
        var lastText: String? = null
        override fun render(text: String, fontFamily: String, heightPx: Int): GrayImage? {
            lastText = text
            return image
        }
    }

    private fun letterT(): GrayImage {
        val size = 7
        val alpha = FloatArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val inBar = y in 0..1 && x in 1..5
                val inStem = y in 2..6 && x in 3..4
                alpha[y * size + x] = if (inBar || inStem) 1f else 0f
            }
        }
        return GrayImage(size, size, FloatArray(size * size), alpha)
    }

    @Test
    fun `texto extruido sale cerrado con medidas conocidas`() {
        val renderer = FakeRenderer(letterT())
        val result = TextStlGenerator.generate(
            TextStlOptions(
                text = "T",
                fontFamily = "sans-serif",
                sizeMm = 10.0,
                extrusionMm = 3.0,
                centerXY = true,
                dropToBed = true,
            ),
            renderer,
        )
        assertFalse(result.empty)
        assertEquals("T", renderer.lastText)
        assertEquals(10.0, result.heightMm, 0.001)
        // La máscara de 7x7 se recorta a 5x7: la T ocupa 5/7 del alto.
        assertEquals(10.0 * 5.0 / 7.0, result.widthMm, 0.001)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.watertight)
        assertEquals(0, stats.degenerateTriangles)
        assertFalse(stats.invertedNormals)
        assertEquals((10.0 * 5.0 / 7.0).toFloat(), stats.bounds.sizeX, 0.01f)
        assertEquals(10f, stats.bounds.sizeY, 0.01f)
        assertEquals(3f, stats.bounds.sizeZ, 0.01f)
        assertEquals(0f, stats.bounds.minZ, 0.01f)
        assertEquals(0f, stats.bounds.centerX, 0.01f)
        assertEquals(0f, stats.bounds.centerY, 0.01f)
    }

    @Test
    fun `texto sin contenido o sin mascara queda vacio`() {
        val renderer = FakeRenderer(letterT())
        val blank = TextStlGenerator.generate(TextStlOptions(text = "   "), renderer)
        assertTrue(blank.empty)
        assertTrue(blank.mesh.isEmpty)
        val noMask = TextStlGenerator.generate(TextStlOptions(text = "Hola"), FakeRenderer(null))
        assertTrue(noMask.empty)
    }

    @Test
    fun `texto sin centrar coloca la esquina en el origen`() {
        val result = TextStlGenerator.generate(
            TextStlOptions(text = "T", sizeMm = 8.0, extrusionMm = 2.0, centerXY = false),
            FakeRenderer(letterT()),
        )
        val bounds = result.mesh.bounds()
        assertEquals(0f, bounds.minX, 0.01f)
        assertEquals(0f, bounds.minY, 0.01f)
        assertEquals(0f, bounds.minZ, 0.01f)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.watertight)
    }
}

class QrStlGeneratorTest {

    private class BlockRenderer : TextMaskRenderer {
        override fun render(text: String, fontFamily: String, heightPx: Int): GrayImage {
            val w = 24
            val h = 8
            val alpha = FloatArray(w * h) { index -> if ((index / w) in 2..5) 1f else 0f }
            return GrayImage(w, h, FloatArray(w * h), alpha)
        }
    }

    @Test
    fun `QR generado con ZXing se extruye cerrado y con medidas conocidas`() {
        val content = "https://example.com/asvtools"
        val info = QrStlGenerator.info(content)
        assertNotNull(info)
        val modules = info!!.modules
        assertTrue(modules > 21)
        assertEquals(modules * 0.5, info.recommendedMinMm, 0.0001)
        val size = info.recommendedMinMm * 1.2
        val result = QrStlGenerator.generate(
            QrStlInput(content = content, sizeMm = size, baseHeightMm = 1.2, reliefMm = 0.8, withPlate = false),
        )
        assertEquals(modules, result.modules)
        assertEquals(size, result.widthMm, 0.001)
        assertEquals(size, result.depthMm, 0.001)
        assertEquals(2.0, result.heightMm, 0.001)
        assertFalse(result.belowRecommended)
        assertTrue(result.mesh.triangleCount > 0)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.toString(), stats.watertight)
        assertEquals(0, stats.nonManifoldEdges)
        assertEquals(0, stats.inconsistentEdges)
        assertEquals(0, stats.degenerateTriangles)
        assertFalse(stats.invertedNormals)
        assertEquals(size.toFloat(), stats.bounds.sizeX, 0.01f)
        assertEquals(size.toFloat(), stats.bounds.sizeY, 0.01f)
        assertEquals(2f, stats.bounds.sizeZ, 0.01f)
        assertEquals(0f, stats.bounds.minZ, 0.01f)
        // El relieve de los módulos oscuros añade volumen sobre la placa base.
        val baseVolume = size * size * 1.2
        assertTrue(stats.volumeCm3 * 1000.0 > baseVolume)
    }

    @Test
    fun `QR avisa si el tamano es menor que el minimo recomendado`() {
        val info = QrStlGenerator.info("Hola mundo")!!
        val size = info.recommendedMinMm * 0.5
        val result = QrStlGenerator.generate(QrStlInput(content = "Hola mundo", sizeMm = size))
        assertTrue(result.belowRecommended)
        assertEquals(info.recommendedMinMm, result.recommendedMinMm, 0.0001)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.toString(), stats.watertight)
    }

    @Test
    fun `QR con placa y texto debajo sale cerrado y con texto`() {
        val input = QrStlInput(
            content = "https://asvtools.example",
            sizeMm = 40.0,
            baseHeightMm = 1.2,
            reliefMm = 0.8,
            withPlate = true,
            caption = "ASVTOOLS",
        )
        val result = QrStlGenerator.generate(input, BlockRenderer())
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.toString(), stats.watertight)
        assertEquals(0, stats.nonManifoldEdges)
        assertEquals(0, stats.inconsistentEdges)
        assertEquals(0, stats.degenerateTriangles)
        assertFalse(stats.invertedNormals)
        assertEquals(2f, stats.bounds.sizeZ, 0.01f)
        assertTrue(result.widthMm >= 40.0)
        assertTrue(result.depthMm > 40.0)
        // Un texto sin espacios ni QR vacío no puede fallar.
        assertFalse(result.mesh.isEmpty)
    }

    @Test
    fun `contenido vacio no tiene informacion de QR`() {
        assertNull(QrStlGenerator.info("   "))
    }
}
