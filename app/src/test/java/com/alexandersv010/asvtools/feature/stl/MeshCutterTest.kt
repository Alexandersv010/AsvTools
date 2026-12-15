package com.alexandersv010.asvtools.feature.stl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del corte por planos X, Y y Z, con y sin tapón. */
class MeshCutterTest {

    @Test
    fun `corta un cubo por X, Y y Z en dos mitades cerradas`() {
        val cube = StlTestMeshes.cube(20f)

        CutAxis.entries.forEach { axis ->
            val result = MeshCutter.cut(cube, axis, 0.0, cap = true)

            assertNotNull("Falta mitad negativa en $axis", result.negative)
            assertNotNull("Falta mitad positiva en $axis", result.positive)
            val negative = MeshAnalysis.analyze(result.negative!!)
            val positive = MeshAnalysis.analyze(result.positive!!)
            assertTrue("Mitad negativa abierta en $axis", negative.watertight)
            assertTrue("Mitad positiva abierta en $axis", positive.watertight)
            assertFalse("Normales invertidas en $axis", negative.invertedNormals)
            assertFalse("Normales invertidas en $axis", positive.invertedNormals)
            assertEquals(4.0, negative.volumeCm3, 0.02)
            assertEquals(4.0, positive.volumeCm3, 0.02)
        }
    }

    @Test
    fun `el corte en X coloca cada mitad en su lado del plano`() {
        val cube = StlTestMeshes.cube(20f)

        val result = MeshCutter.cut(cube, CutAxis.X, 0.0, cap = true)

        val negative = result.negative!!.bounds()
        val positive = result.positive!!.bounds()
        assertEquals(10f, negative.sizeX, 1e-3f)
        assertEquals(0f, negative.maxX, 1e-3f)
        assertEquals(10f, positive.sizeX, 1e-3f)
        assertEquals(0f, positive.minX, 1e-3f)
        assertEquals(20f, negative.sizeY, 1e-3f)
        assertEquals(20f, negative.sizeZ, 1e-3f)
    }

    @Test
    fun `sin tapon la cara del corte queda abierta`() {
        val cube = StlTestMeshes.cube(20f)

        val result = MeshCutter.cut(cube, CutAxis.X, 0.0, cap = false)

        val negative = MeshAnalysis.analyze(result.negative!!)
        val positive = MeshAnalysis.analyze(result.positive!!)
        assertFalse(negative.watertight)
        assertFalse(positive.watertight)
        // La cara del corte queda abierta; sus aristas pueden estar partidas por las diagonales.
        assertTrue(negative.boundaryEdges > 0)
        assertTrue(positive.boundaryEdges > 0)
    }

    @Test
    fun `el corte descentrado reparte el volumen`() {
        val cube = StlTestMeshes.cube(20f)

        val result = MeshCutter.cut(cube, CutAxis.X, 5.0, cap = true)

        val negative = MeshAnalysis.analyze(result.negative!!)
        val positive = MeshAnalysis.analyze(result.positive!!)
        // De -10 a 5 son 15 mm de ancho: 15 * 20 * 20 = 6000 mm³ = 6 cm³.
        assertEquals(6.0, negative.volumeCm3, 0.02)
        assertEquals(2.0, positive.volumeCm3, 0.02)
        assertTrue(negative.watertight)
        assertTrue(positive.watertight)
        assertEquals(8.0, negative.volumeCm3 + positive.volumeCm3, 0.02)
    }

    @Test
    fun `el corte en Z y en Y tambien reparte el volumen`() {
        val cube = StlTestMeshes.cube(20f)

        val zCut = MeshCutter.cut(cube, CutAxis.Z, 0.0, cap = true)
        assertEquals(4.0, MeshAnalysis.analyze(zCut.negative!!).volumeCm3, 0.02)
        assertEquals(4.0, MeshAnalysis.analyze(zCut.positive!!).volumeCm3, 0.02)
        assertEquals(10f, zCut.negative!!.bounds().sizeZ, 1e-3f)

        val yCut = MeshCutter.cut(cube, CutAxis.Y, 0.0, cap = true)
        assertEquals(4.0, MeshAnalysis.analyze(yCut.negative!!).volumeCm3, 0.02)
        assertEquals(4.0, MeshAnalysis.analyze(yCut.positive!!).volumeCm3, 0.02)
        assertEquals(10f, yCut.positive!!.bounds().sizeY, 1e-3f)
    }

    @Test
    fun `un plano fuera del modelo deja una mitad vacia`() {
        val cube = StlTestMeshes.cube(20f)

        val result = MeshCutter.cut(cube, CutAxis.X, 50.0, cap = true)

        assertNotNull(result.negative)
        assertNull(result.positive)
        assertEquals(12, result.negative!!.triangleCount)
        assertEquals(8.0, MeshAnalysis.analyze(result.negative!!).volumeCm3, 0.02)
    }
}
