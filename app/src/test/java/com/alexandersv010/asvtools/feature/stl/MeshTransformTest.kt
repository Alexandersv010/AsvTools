package com.alexandersv010.asvtools.feature.stl

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de escalado, rotación, colocación en cama y centrado. */
class MeshTransformTest {

    @Test
    fun `escala uniforme y por ejes`() {
        val cube = StlTestMeshes.cube(20f)

        val doubled = MeshTransform.scale(cube, 2.0, 2.0, 2.0)
        assertEquals(40f, doubled.bounds().sizeX, 1e-4f)
        assertEquals(40f, doubled.bounds().sizeY, 1e-4f)
        assertEquals(40f, doubled.bounds().sizeZ, 1e-4f)
        assertEquals(64.0, MeshAnalysis.analyze(doubled).volumeCm3, 1e-4)

        val aniso = MeshTransform.scale(cube, 2.0, 1.0, 0.5)
        assertEquals(40f, aniso.bounds().sizeX, 1e-4f)
        assertEquals(20f, aniso.bounds().sizeY, 1e-4f)
        assertEquals(10f, aniso.bounds().sizeZ, 1e-4f)
        assertEquals(8.0, MeshAnalysis.analyze(aniso).volumeCm3, 1e-4)
    }

    @Test
    fun `gira 90 grados en cada eje`() {
        val box = StlTestMeshes.box(20f, 10f, 5f)

        val rotZ = MeshTransform.rotate(box, 0.0, 0.0, 90.0).bounds()
        assertEquals(10f, rotZ.sizeX, 1e-3f)
        assertEquals(20f, rotZ.sizeY, 1e-3f)
        assertEquals(5f, rotZ.sizeZ, 1e-3f)

        val rotX = MeshTransform.rotate(box, 90.0, 0.0, 0.0).bounds()
        assertEquals(20f, rotX.sizeX, 1e-3f)
        assertEquals(5f, rotX.sizeY, 1e-3f)
        assertEquals(10f, rotX.sizeZ, 1e-3f)

        val rotY = MeshTransform.rotate(box, 0.0, 90.0, 0.0).bounds()
        assertEquals(5f, rotY.sizeX, 1e-3f)
        assertEquals(10f, rotY.sizeY, 1e-3f)
        assertEquals(20f, rotY.sizeZ, 1e-3f)
    }

    @Test
    fun `la rotacion conserva el volumen y las normales hacia fuera`() {
        val cube = StlTestMeshes.cube(20f)
        val rotated = MeshTransform.rotate(cube, 25.0, 35.0, 45.0)

        val stats = MeshAnalysis.analyze(rotated)
        assertEquals(8.0, stats.volumeCm3, 1e-3)
        assertTrue(stats.watertight)
        assertTrue(!stats.invertedNormals)
    }

    @Test
    fun `coloca sobre la cama y centra en XY sin cambiar el tamano`() {
        val moved = MeshTransform.translate(StlTestMeshes.cube(20f), 15.0, -7.0, 5.0)

        val dropped = MeshTransform.dropToBed(moved)
        val droppedBounds = dropped.bounds()
        assertEquals(0f, droppedBounds.minZ, 1e-4f)
        assertEquals(20f, droppedBounds.sizeZ, 1e-4f)

        val centered = MeshTransform.centerXY(moved)
        val centeredBounds = centered.bounds()
        assertEquals(0f, centeredBounds.minX + centeredBounds.maxX, 1e-4f)
        assertEquals(0f, centeredBounds.minY + centeredBounds.maxY, 1e-4f)
        assertEquals(20f, centeredBounds.sizeX, 1e-4f)
        assertEquals(-5f, centeredBounds.minZ, 1e-4f)
    }

    @Test
    fun `aplica escala, giro, cama y centrado juntos`() {
        val cube = StlTestMeshes.cube(20f)

        val result = MeshTransform.apply(
            mesh = cube,
            factorX = 2.0,
            factorY = 2.0,
            factorZ = 2.0,
            rotateX = 0.0,
            rotateY = 0.0,
            rotateZ = 90.0,
            dropToBed = true,
            centerXY = true,
        )
        val bounds = result.bounds()

        assertEquals(40f, bounds.sizeX, 1e-3f)
        assertEquals(40f, bounds.sizeY, 1e-3f)
        assertEquals(40f, bounds.sizeZ, 1e-3f)
        assertEquals(0f, bounds.minZ, 1e-4f)
        assertTrue(abs(bounds.minX + bounds.maxX) < 1e-3f)
        assertTrue(abs(bounds.minY + bounds.maxY) < 1e-3f)
        assertEquals(64.0, MeshAnalysis.analyze(result).volumeCm3, 1e-3)
    }
}
