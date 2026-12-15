package com.alexandersv010.asvtools.feature.stl

import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMath
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de medidas, watertight, normales, degenerados y peso estimado. */
class MeshAnalysisTest {

    @Test
    fun `un cubo de 20 mm mide 8 cm3, 24 cm2 y es cerrado`() {
        val stats = MeshAnalysis.analyze(StlTestMeshes.cube(20f))

        assertEquals(12, stats.triangleCount)
        assertEquals(8, stats.vertexCount)
        assertEquals(20f, stats.bounds.sizeX, 1e-5f)
        assertEquals(20f, stats.bounds.sizeY, 1e-5f)
        assertEquals(20f, stats.bounds.sizeZ, 1e-5f)
        assertEquals(8.0, stats.volumeCm3, 1e-6)
        assertEquals(24.0, stats.surfaceAreaCm2, 1e-6)
        assertEquals(8000.0, stats.signedVolumeMm3, 1e-3)
        assertTrue(stats.watertight)
        assertEquals(0, stats.boundaryEdges)
        assertEquals(0, stats.nonManifoldEdges)
        assertEquals(0, stats.inconsistentEdges)
        assertEquals(0, stats.degenerateTriangles)
        assertFalse(stats.invertedNormals)
    }

    @Test
    fun `un cubo sin tapa tiene cuatro bordes abiertos`() {
        val stats = MeshAnalysis.analyze(StlTestMeshes.openCube(20f))

        assertEquals(10, stats.triangleCount)
        assertFalse(stats.watertight)
        assertEquals(4, stats.boundaryEdges)
        assertEquals(0, stats.nonManifoldEdges)
        assertEquals(0, stats.inconsistentEdges)
    }

    @Test
    fun `un cubo con normales invertidas da volumen negativo`() {
        val stats = MeshAnalysis.analyze(StlTestMeshes.invertedCube(20f))

        assertTrue(stats.watertight)
        assertTrue(stats.invertedNormals)
        assertEquals(-8000.0, stats.signedVolumeMm3, 1e-3)
        assertEquals(8.0, stats.volumeCm3, 1e-6)
    }

    @Test
    fun `cuenta triangulos degenerados`() {
        val cube = StlTestMeshes.cube(20f).positions
        val degenerate = floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 2f, 0f, 0f)
        val positions = FloatArray(cube.size + degenerate.size)
        cube.copyInto(positions, 0)
        degenerate.copyInto(positions, cube.size)

        val stats = MeshAnalysis.analyze(TriangleMesh(positions))

        assertEquals(13, stats.triangleCount)
        assertEquals(1, stats.degenerateTriangles)
    }

    @Test
    fun `suelda vertices duplicados y respeta la tolerancia`() {
        val positions = floatArrayOf(
            0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f,
            0.001f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f,
        )
        val mesh = TriangleMesh(positions)

        assertEquals(4, MeshAnalysis.analyze(mesh).vertexCount)
        assertEquals(3, MeshAnalysis.analyze(mesh, weldToleranceMm = 0.01f).vertexCount)
    }

    @Test
    fun `estima el peso con el material y el diametro del perfil`() {
        // 8 cm³ de PLA (1,24 g/cm³) = 9,92 g, igual con cualquier diámetro.
        val pla = MeshAnalysis.estimatedWeightGrams(8.0, FilamentMaterial.PLA, 1.75)
        assertEquals(9.92, pla, 1e-6)
        val pla285 = MeshAnalysis.estimatedWeightGrams(8.0, FilamentMaterial.PLA, 2.85)
        assertEquals(9.92, pla285, 1e-6)
        val petg = MeshAnalysis.estimatedWeightGrams(8.0, FilamentMaterial.PETG, 1.75)
        assertEquals(10.16, petg, 1e-6)
        assertEquals(0.0, MeshAnalysis.estimatedWeightGrams(0.0, FilamentMaterial.PLA, 1.75), 1e-9)

        // Reutiliza la fórmula de gramos del analizador de G-code.
        val lengthMm = 8.0 * 1000.0 / (Math.PI * 0.875 * 0.875)
        assertEquals(
            FilamentMath.grams(lengthMm, 1.75, FilamentMaterial.PLA.densityGCm3),
            pla,
            1e-9,
        )
        assertEquals(3.326, MeshAnalysis.filamentMeters(8.0, 1.75), 0.01)
    }
}
