package com.alexandersv010.asvtools.feature.stl.generators

import com.alexandersv010.asvtools.feature.stl.MeshAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageStlGeneratorTest {

    private fun uniform(width: Int, height: Int, gray: Float, alpha: Float = 1f): GrayImage =
        GrayImage(width, height, FloatArray(width * height) { gray }, FloatArray(width * height) { alpha })

    @Test
    fun `litofania sale cerrada sin degenerados y con las medidas pedidas`() {
        val w = 6
        val h = 4
        val gray = FloatArray(w * h) { index -> (index % w) / (w - 1f) }
        val image = GrayImage(w, h, gray)
        val result = ImageStlGenerator.lithophany(
            image,
            ImageStlGenerator.LithophanyOptions(
                widthMm = 30.0,
                baseMm = 0.8,
                maxHeightMm = 3.2,
                inverted = false,
                smoothLevels = 0,
                contrast = 1.0,
            ),
        )
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.watertight)
        assertEquals(0, stats.nonManifoldEdges)
        assertEquals(0, stats.inconsistentEdges)
        assertEquals(0, stats.degenerateTriangles)
        assertFalse(stats.invertedNormals)
        assertTrue(stats.volumeCm3 > 0.0)
        assertEquals(30f, stats.bounds.sizeX, 0.01f)
        assertEquals(20f, stats.bounds.sizeY, 0.01f)
        assertEquals(4.0f, stats.bounds.sizeZ, 0.01f)
        assertEquals(0f, stats.bounds.minZ, 0.01f)
        assertFalse(result.limited)
    }

    @Test
    fun `litofania invierte la altura de los grises`() {
        val dark = GrayImage(2, 2, FloatArray(4) { 0.2f })
        val bright = GrayImage(2, 2, FloatArray(4) { 0.8f })
        val normalDark = ImageStlGenerator.lithophany(
            dark,
            ImageStlGenerator.LithophanyOptions(widthMm = 20.0, baseMm = 0.6, maxHeightMm = 2.0),
        )
        val invertedDark = ImageStlGenerator.lithophany(
            dark,
            ImageStlGenerator.LithophanyOptions(widthMm = 20.0, baseMm = 0.6, maxHeightMm = 2.0, inverted = true),
        )
        // Sin invertir, lo oscuro es más grueso; invertido, es más fino.
        assertTrue(normalDark.mesh.bounds().sizeZ > invertedDark.mesh.bounds().sizeZ)
        assertEquals(0.6f + 0.8f * 2.0f, normalDark.mesh.bounds().sizeZ, 0.01f)
        assertEquals(0.6f + 0.2f * 2.0f, invertedDark.mesh.bounds().sizeZ, 0.01f)
        val normalBright = ImageStlGenerator.lithophany(
            bright,
            ImageStlGenerator.LithophanyOptions(widthMm = 20.0, baseMm = 0.6, maxHeightMm = 2.0),
        )
        val invertedBright = ImageStlGenerator.lithophany(
            bright,
            ImageStlGenerator.LithophanyOptions(widthMm = 20.0, baseMm = 0.6, maxHeightMm = 2.0, inverted = true),
        )
        assertTrue(invertedBright.mesh.bounds().sizeZ > normalBright.mesh.bounds().sizeZ)
        // Invertir un gris claro da el mismo grosor que el gris oscuro sin invertir.
        assertEquals(normalDark.mesh.bounds().sizeZ, invertedBright.mesh.bounds().sizeZ, 0.01f)
        assertEquals(invertedDark.mesh.bounds().sizeZ, normalBright.mesh.bounds().sizeZ, 0.01f)
    }

    @Test
    fun `litofania con suavizado y contraste sigue siendo cerrada`() {
        val w = 5
        val h = 5
        val gray = FloatArray(w * h) { index -> if (index == 12) 1f else 0.1f }
        val image = GrayImage(w, h, gray)
        val sharp = ImageStlGenerator.lithophany(
            image,
            ImageStlGenerator.LithophanyOptions(widthMm = 25.0, baseMm = 0.8, maxHeightMm = 2.4, contrast = 2.0),
        )
        val soft = ImageStlGenerator.lithophany(
            image,
            ImageStlGenerator.LithophanyOptions(
                widthMm = 25.0,
                baseMm = 0.8,
                maxHeightMm = 2.4,
                smoothLevels = 2,
                contrast = 0.5,
            ),
        )
        val stats = MeshAnalysis.analyze(soft.mesh)
        assertTrue(stats.watertight)
        assertEquals(0, stats.degenerateTriangles)
        // El suavizado baja el pico central.
        assertTrue(soft.mesh.bounds().sizeZ < sharp.mesh.bounds().sizeZ)
    }

    @Test
    fun `litofania limita los triangulos y lo avisa`() {
        val image = GrayImage(24, 24, FloatArray(24 * 24) { 0.5f })
        val result = ImageStlGenerator.lithophany(
            image,
            ImageStlGenerator.LithophanyOptions(widthMm = 24.0, maxTriangles = 600),
        )
        assertTrue(result.limited)
        assertTrue(result.mesh.triangleCount <= 600)
        assertTrue(result.effectiveStep > 1)
    }

    @Test
    fun `heightmap con marcha de cubos sale cerrado y sin degenerados`() {
        val w = 4
        val h = 4
        val gray = FloatArray(w * h) { index ->
            when (index) {
                0, 1, 4 -> 1f
                5 -> 0.8f
                10 -> 0.35f
                else -> 0.15f
            }
        }
        val image = GrayImage(w, h, gray)
        val result = ImageStlGenerator.heightmap(
            image,
            ImageStlGenerator.HeightmapOptions(
                widthMm = 20.0,
                baseMm = 1.0,
                maxHeightMm = 2.0,
                pixelStep = 1,
            ),
        )
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.watertight)
        assertEquals(0, stats.nonManifoldEdges)
        assertEquals(0, stats.inconsistentEdges)
        assertEquals(0, stats.degenerateTriangles)
        assertFalse(stats.invertedNormals)
        assertTrue(stats.volumeCm3 > 0.0)
        assertEquals(20f, stats.bounds.sizeX, 0.05f)
        assertEquals(20f, stats.bounds.sizeY, 0.05f)
        assertEquals(0f, stats.bounds.minZ, 0.05f)
        assertEquals(3.0f, stats.bounds.maxZ, 0.05f)
        assertFalse(result.limited)
    }

    @Test
    fun `heightmap respeta el paso de pixeles y el aspecto`() {
        val image = GrayImage(8, 4, FloatArray(32) { index -> (index % 8) / 7f })
        val result = ImageStlGenerator.heightmap(
            image,
            ImageStlGenerator.HeightmapOptions(widthMm = 16.0, baseMm = 1.0, maxHeightMm = 1.0, pixelStep = 2),
        )
        assertEquals(2, result.effectiveStep)
        assertEquals(16.0, result.widthMm, 0.001)
        assertEquals(8.0, result.heightMm, 0.001)
        val bounds = result.mesh.bounds()
        assertEquals(16f, bounds.sizeX, 0.1f)
        assertEquals(8f, bounds.sizeY, 0.1f)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.watertight)
        assertEquals(0, stats.degenerateTriangles)
    }

    @Test
    fun `heightmap reduce la rejilla si supera el limite de triangulos`() {
        val image = GrayImage(10, 10, FloatArray(100) { index -> (index % 10) / 9f })
        val result = ImageStlGenerator.heightmap(
            image,
            ImageStlGenerator.HeightmapOptions(widthMm = 10.0, baseMm = 1.0, maxHeightMm = 1.0, pixelStep = 1, maxTriangles = 300),
        )
        assertTrue(result.limited)
        assertTrue(result.mesh.triangleCount <= 300)
        assertTrue(result.effectiveStep > 1)
    }

    @Test
    fun `silueta con alfa solo extruye las zonas opacas`() {
        val w = 4
        val h = 4
        val gray = FloatArray(w * h) { 0.2f }
        val alpha = FloatArray(w * h) { index -> if (index % w < 2) 1f else 0f }
        val image = GrayImage(w, h, gray, alpha)
        assertTrue(image.hasAlpha)
        val result = ImageStlGenerator.silhouette(
            image,
            ImageStlGenerator.SilhouetteOptions(widthMm = 10.0, heightMm = 10.0, thicknessMm = 2.0, useAlpha = true),
        )
        assertTrue(result.hasMask)
        assertFalse(result.alphaMissing)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.watertight)
        assertEquals(0, stats.degenerateTriangles)
        assertFalse(stats.invertedNormals)
        // Solo se extruye la mitad opaca: 5 x 10 x 2 mm.
        assertEquals(5f, stats.bounds.sizeX, 0.01f)
        assertEquals(10f, stats.bounds.sizeY, 0.01f)
        assertEquals(2f, stats.bounds.sizeZ, 0.01f)
        assertEquals(0f, stats.bounds.minZ, 0.01f)
        // Mitad de la placa: 5 x 10 x 2 = 100 mm³ = 0.1 cm³.
        assertEquals(0.1, stats.volumeCm3, 0.005)
        assertEquals(1, result.effectiveStep)
    }

    @Test
    fun `silueta avisa si no hay alfa y usa el brillo`() {
        val w = 4
        val h = 2
        val gray = FloatArray(w * h) { index -> if (index % w >= 2) 0.9f else 0.1f }
        val image = uniform(w, h, 0.5f).let { GrayImage(w, h, gray) }
        assertFalse(image.hasAlpha)
        val result = ImageStlGenerator.silhouette(
            image,
            ImageStlGenerator.SilhouetteOptions(widthMm = 20.0, heightMm = 10.0, thicknessMm = 3.0, useAlpha = true, threshold = 0.5f),
        )
        assertTrue(result.alphaMissing)
        assertTrue(result.hasMask)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.watertight)
        // Solo la mitad derecha clara: 10 x 10 x 3 = 300 mm³ = 0.3 cm³.
        assertEquals(0.3, stats.volumeCm3, 0.01)
    }

    @Test
    fun `silueta por umbral de brillo extrusiona lo claro`() {
        val w = 5
        val h = 3
        val gray = FloatArray(w * h) { index ->
            val x = index % w
            when {
                x < 2 -> 0.2f
                x == 2 -> 0.5f
                else -> 0.8f
            }
        }
        val image = GrayImage(w, h, gray)
        val result = ImageStlGenerator.silhouette(
            image,
            ImageStlGenerator.SilhouetteOptions(
                widthMm = 10.0,
                heightMm = 6.0,
                thicknessMm = 1.5,
                useAlpha = false,
                threshold = 0.7f,
            ),
        )
        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.watertight)
        assertEquals(0, stats.degenerateTriangles)
        // Solo las dos últimas columnas claras: 4 x 6 x 1,5 mm.
        assertEquals(4f, stats.bounds.sizeX, 0.01f)
        assertEquals(6f, stats.bounds.sizeY, 0.01f)
        assertEquals(1.5f, stats.bounds.sizeZ, 0.01f)
        // Dos columnas de cinco (x=3 y x=4): 4/10 de la base.
        assertEquals(10.0 * 6.0 * 1.5 * 0.4 / 1000.0, stats.volumeCm3, 0.005)
    }

    @Test
    fun `silueta sin zonas que extruir devuelve malla vacia`() {
        val image = GrayImage(3, 3, FloatArray(9) { 0.1f }, FloatArray(9) { 0f })
        val result = ImageStlGenerator.silhouette(
            image,
            ImageStlGenerator.SilhouetteOptions(useAlpha = true),
        )
        assertFalse(result.hasMask)
        assertTrue(result.mesh.isEmpty)
    }

    @Test
    fun `silueta limita los triangulos con aviso`() {
        val image = GrayImage(12, 12, FloatArray(144) { 1f })
        val result = ImageStlGenerator.silhouette(
            image,
            ImageStlGenerator.SilhouetteOptions(widthMm = 12.0, heightMm = 12.0, thicknessMm = 2.0, useAlpha = false, threshold = 0.5f, maxTriangles = 500),
        )
        assertTrue(result.limited)
        assertTrue(result.mesh.triangleCount <= 500)
        assertTrue(result.effectiveStep > 1)
    }
}
