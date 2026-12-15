package com.alexandersv010.asvtools.feature.stl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de reparación: soldadura, agujeros, degenerados, duplicados y normales. */
class MeshRepairTest {

    @Test
    fun `tapa el agujero de un cubo abierto y lo deja cerrado`() {
        val open = StlTestMeshes.openCube(20f)

        val result = MeshRepair.repair(open)

        val report = result.report
        assertEquals(10, report.trianglesBefore)
        assertEquals(14, report.trianglesAfter)
        assertEquals(1, report.filledHoles)
        assertEquals(4, report.addedCapTriangles)
        assertEquals(4, report.boundaryEdgesBefore)
        assertEquals(0, report.boundaryEdgesAfter)
        assertTrue(report.watertightAfter)
        assertFalse(report.flippedNormals)

        val stats = MeshAnalysis.analyze(result.mesh)
        assertTrue(stats.watertight)
        assertFalse(stats.invertedNormals)
        assertEquals(8.0, stats.volumeCm3, 0.01)
    }

    @Test
    fun `pone las normales hacia fuera si el cubo esta invertido`() {
        val inverted = StlTestMeshes.invertedCube(20f)

        val result = MeshRepair.repair(inverted)

        assertTrue(result.report.flippedNormals)
        assertTrue(result.report.watertightAfter)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertFalse(stats.invertedNormals)
        assertEquals(8.0, stats.volumeCm3, 1e-4)
        assertEquals(8000.0, stats.signedVolumeMm3, 1.0)
    }

    @Test
    fun `quita triangulos degenerados y repetidos`() {
        val cube = StlTestMeshes.cube(20f).positions
        val duplicate = cube.copyOfRange(0, 9)
        val degenerate = floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        val positions = FloatArray(cube.size + 9 + 9)
        cube.copyInto(positions, 0)
        duplicate.copyInto(positions, cube.size)
        degenerate.copyInto(positions, cube.size + 9)

        val result = MeshRepair.repair(TriangleMesh(positions))

        assertEquals(14, result.report.trianglesBefore)
        assertEquals(12, result.report.trianglesAfter)
        assertEquals(1, result.report.removedDuplicates)
        assertEquals(1, result.report.removedDegenerate)
        assertTrue(result.report.watertightAfter)
        assertEquals(8.0, MeshAnalysis.analyze(result.mesh).volumeCm3, 1e-4)
    }

    @Test
    fun `suelda vertices cercanos con la tolerancia indicada`() {
        val positions = floatArrayOf(
            0f, 0f, 0f, 10f, 0f, 0f, 10f, 10f, 0f,
            0.002f, 0f, 0f, 10f, 10f, 0f, 0f, 10f, 0f,
        )
        val mesh = TriangleMesh(positions)

        val result = MeshRepair.repair(
            mesh,
            RepairOptions(
                weldToleranceMm = 0.01f,
                fillHoles = false,
                fixNormals = false,
            ),
        )

        assertEquals(1, result.report.weldedVerticesRemoved)
        assertEquals(5, result.report.verticesBefore)
        assertEquals(4, result.report.verticesAfter)
        assertEquals(2, result.report.trianglesAfter)

        val withoutWeld = MeshRepair.repair(
            mesh,
            RepairOptions(
                weldToleranceMm = 0.0001f,
                fillHoles = false,
                fixNormals = false,
            ),
        )
        assertEquals(0, withoutWeld.report.weldedVerticesRemoved)
    }

    @Test
    fun `informa de lo que queda si el hueco no se puede cerrar`() {
        // Dos triangulos sueltos con bordes abiertos que no forman un cubo.
        val open = StlTestMeshes.openCube(20f)
        val result = MeshRepair.repair(
            open,
            RepairOptions(fillHoles = false, fixNormals = false),
        )

        assertFalse(result.report.watertightAfter)
        assertEquals(4, result.report.boundaryEdgesAfter)
        assertEquals(0, result.report.filledHoles)
    }
}
