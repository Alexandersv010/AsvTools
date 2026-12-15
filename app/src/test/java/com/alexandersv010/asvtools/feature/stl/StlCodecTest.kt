package com.alexandersv010.asvtools.feature.stl

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Pruebas del lector y escritor STL binario y ASCII. */
class StlCodecTest {

    private fun assertMeshError(expected: MeshError, block: () -> Unit) {
        try {
            block()
            fail("Se esperaba MeshException($expected)")
        } catch (e: MeshException) {
            assertEquals(expected, e.error)
        }
    }

    @Test
    fun `ida y vuelta STL binario conserva triangulos, medidas y volumen`() {
        val cube = StlTestMeshes.cube(20f)
        val data = StlTestMeshes.bytes { output -> StlCodec.writeBinary(cube, output) }
        val progress = mutableListOf<Float>()

        val result = StlCodec.read(
            input = ByteArrayInputStream(data),
            sizeBytes = data.size.toLong(),
            onProgress = { value -> progress += value },
        )

        assertTrue(result.binary)
        assertEquals(12, result.mesh.triangleCount)
        val bounds = result.mesh.bounds()
        assertEquals(20f, bounds.sizeX, 1e-4f)
        assertEquals(20f, bounds.sizeY, 1e-4f)
        assertEquals(20f, bounds.sizeZ, 1e-4f)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertEquals(8.0, stats.volumeCm3, 1e-6)
        assertTrue(stats.watertight)
        assertEquals(1f, progress.last(), 0f)
    }

    @Test
    fun `ida y vuelta STL ASCII conserva la orientacion y los triangulos`() {
        val cube = StlTestMeshes.cube(20f)
        val data = StlTestMeshes.bytes { output -> StlCodec.writeAscii(cube, output) }
        val text = String(data, Charsets.US_ASCII)

        assertTrue(text.startsWith("solid "))
        assertTrue(text.contains("endsolid"))
        val result = StlCodec.read(ByteArrayInputStream(data), data.size.toLong())

        assertFalse(result.binary)
        assertEquals(12, result.mesh.triangleCount)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertEquals(8.0, stats.volumeCm3, 1e-4)
        assertTrue(stats.watertight)
        assertFalse(stats.invertedNormals)
        assertEquals(20f, result.mesh.bounds().sizeX, 1e-4f)
    }

    @Test
    fun `lee un STL ASCII escrito a mano`() {
        val gcode = """
            solid prueba
              facet normal 0 0 1
                outer loop
                  vertex 0 0 0
                  vertex 10 0 0
                  vertex 10 10 0
                endloop
              endfacet
            endsolid prueba
        """.trimIndent()

        val result = StlCodec.read(ByteArrayInputStream(gcode.toByteArray()))

        assertFalse(result.binary)
        assertEquals(1, result.mesh.triangleCount)
        val bounds = result.mesh.bounds()
        assertEquals(10f, bounds.sizeX, 1e-6f)
        assertEquals(10f, bounds.sizeY, 1e-6f)
        assertEquals(0f, bounds.sizeZ, 1e-6f)
    }

    @Test
    fun `un STL binario recortado da archivo danado`() {
        val data = StlTestMeshes.bytes { output -> StlCodec.writeBinary(StlTestMeshes.cube(), output) }
        val truncated = data.copyOf(data.size - 15)

        assertMeshError(MeshError.CORRUPTED) {
            StlCodec.read(ByteArrayInputStream(truncated), truncated.size.toLong())
        }
    }

    @Test
    fun `un STL ASCII mal formado da archivo danado`() {
        val missingEnd = """
            solid roto
              facet normal 0 0 1
                outer loop
                  vertex 0 0 0
                  vertex 10 0 0
                  vertex 10 10 0
        """.trimIndent()
        assertMeshError(MeshError.CORRUPTED) {
            StlCodec.read(ByteArrayInputStream(missingEnd.toByteArray()))
        }

        val badNumber = """
            solid roto
              facet normal 0 0 1
                outer loop
                  vertex 0 0 0
                  vertex abc 0 0
                  vertex 10 10 0
                endloop
              endfacet
            endsolid roto
        """.trimIndent()
        assertMeshError(MeshError.CORRUPTED) {
            StlCodec.read(ByteArrayInputStream(badNumber.toByteArray()))
        }

        val noFacets = "solid vacio\nendsolid vacio\n"
        assertMeshError(MeshError.CORRUPTED) {
            StlCodec.read(ByteArrayInputStream(noFacets.toByteArray()))
        }

        val missingVertex = """
            solid roto
              facet normal 0 0 1
                outer loop
                  vertex 0 0 0
                  vertex 10 0 0
                endloop
              endfacet
            endsolid roto
        """.trimIndent()
        assertMeshError(MeshError.CORRUPTED) {
            StlCodec.read(ByteArrayInputStream(missingVertex.toByteArray()))
        }
    }

    @Test
    fun `un archivo que no es un modelo o esta vacio no parece STL`() {
        assertMeshError(MeshError.NOT_MODEL) {
            StlCodec.read(ByteArrayInputStream("hola mundo, esto es texto".toByteArray()))
        }
        assertMeshError(MeshError.NOT_MODEL) {
            StlCodec.read(ByteArrayInputStream(ByteArray(0)))
        }
        // Cabecera binaria sin triangulos creible: no es un modelo.
        val garbage = ByteArray(90) { index -> (index % 200).toByte() }
        assertMeshError(MeshError.NOT_MODEL) {
            StlCodec.read(ByteArrayInputStream(garbage), garbage.size.toLong())
        }
    }
}
