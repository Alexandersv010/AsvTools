package com.alexandersv010.asvtools.feature.stl

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Pruebas del lector y escritor 3MF (ZIP + XML) con unidades y piezas. */
class ThreeMfCodecTest {

    private fun assertMeshError(expected: MeshError, block: () -> Unit) {
        try {
            block()
            fail("Se esperaba MeshException($expected)")
        } catch (e: MeshException) {
            assertEquals(expected, e.error)
        }
    }

    private fun zipOf(entries: Map<String, String>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, text) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    private val interleavedContentTypes = """<?xml version="1.0" encoding="UTF-8"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="model" ContentType="application/vnd.ms-package.3dmanufacturing-3dmodel+xml"/>
</Types>"""

    private val interleavedRels = """<?xml version="1.0" encoding="UTF-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Target="/3D/3dmodel.model" Id="rel0" Type="http://schemas.microsoft.com/3dmanufacturing/2013/01/3dmodel"/>
</Relationships>"""

    private fun cubeModelXml(
        unit: String = "millimeter",
        objectName: String = "Cubo",
        translate: String? = null,
    ): String {
        val vertices = listOf(
            Triple(0, 0, 0), Triple(1, 0, 0), Triple(1, 1, 0), Triple(0, 1, 0),
            Triple(0, 0, 1), Triple(1, 0, 1), Triple(1, 1, 1), Triple(0, 1, 1),
        )
        val faces = listOf(
            Triple(1, 2, 6), Triple(1, 6, 5), Triple(0, 7, 3), Triple(0, 4, 7),
            Triple(3, 6, 2), Triple(3, 7, 6), Triple(0, 1, 5), Triple(0, 5, 4),
            Triple(4, 5, 6), Triple(4, 6, 7), Triple(0, 3, 2), Triple(0, 2, 1),
        )
        val vertexXml = vertices.joinToString("") { (x, y, z) ->
            "<vertex x=\"$x\" y=\"$y\" z=\"$z\"/>"
        }
        val triangleXml = faces.joinToString("") { (a, b, c) ->
            "<triangle v1=\"$a\" v2=\"$b\" v3=\"$c\"/>"
        }
        val transform = translate?.let { " transform=\"$it\"" } ?: ""
        return """<?xml version="1.0" encoding="UTF-8"?>
<model unit="$unit" xmlns="http://schemas.microsoft.com/3dmanufacturing/core/2015/02">
  <resources>
    <object id="1" type="model" name="$objectName">
      <mesh>
        <vertices>$vertexXml</vertices>
        <triangles>$triangleXml</triangles>
      </mesh>
    </object>
  </resources>
  <build><item objectid="1"$transform/></build>
</model>"""
    }

    @Test
    fun `ida y vuelta 3MF con un cubo conserva el modelo`() {
        val cube = StlTestMeshes.cube(20f)
        val data = StlTestMeshes.bytes { output -> ThreeMfCodec.write(cube, output, "Caja <A&B>") }

        val entryNames = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(data)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entryNames += entry.name
            }
        }
        assertTrue(entryNames.contains("[Content_Types].xml"))
        assertTrue(entryNames.contains("_rels/.rels"))
        assertTrue(entryNames.contains("3D/3dmodel.model"))

        val model = ThreeMfCodec.read(ByteArrayInputStream(data))

        assertEquals("millimeter", model.unit)
        assertEquals(1, model.parts.size)
        assertEquals(12, model.mesh.triangleCount)
        val stats = MeshAnalysis.analyze(model.mesh)
        assertEquals(8.0, stats.volumeCm3, 1e-4)
        assertTrue(stats.watertight)
        assertEquals(20f, stats.bounds.sizeX, 1e-4f)
    }

    @Test
    fun `lee un 3MF en pulgadas y lo pasa a milimetros`() {
        val data = zipOf(
            mapOf(
                "[Content_Types].xml" to interleavedContentTypes,
                "_rels/.rels" to interleavedRels,
                "3D/3dmodel.model" to cubeModelXml(unit = "inch"),
            ),
        )

        val model = ThreeMfCodec.read(ByteArrayInputStream(data))

        assertEquals("inch", model.unit)
        val bounds = model.mesh.bounds()
        assertEquals(25.4f, bounds.sizeX, 0.01f)
        assertEquals(25.4f, bounds.sizeY, 0.01f)
        assertEquals(25.4f, bounds.sizeZ, 0.01f)
        assertEquals(16.387, MeshAnalysis.analyze(model.mesh).volumeCm3, 0.01)
    }

    @Test
    fun `lee un 3MF en centimetros con transformacion de traslacion`() {
        val data = zipOf(
            mapOf(
                "[Content_Types].xml" to interleavedContentTypes,
                "_rels/.rels" to interleavedRels,
                "3D/3dmodel.model" to cubeModelXml(
                    unit = "centimeter",
                    translate = "1 0 0 0 1 0 0 0 1 20 5 0",
                ),
            ),
        )

        val model = ThreeMfCodec.read(ByteArrayInputStream(data))

        val bounds = model.mesh.bounds()
        // 1 cm de lado y traslación (20, 5, 0) cm pasan a mm.
        assertEquals(10f, bounds.sizeX, 0.01f)
        assertEquals(200f, bounds.minX, 0.01f)
        assertEquals(50f, bounds.minY, 0.01f)
    }

    @Test
    fun `lee un 3MF con varias piezas`() {
        val vertices = listOf(
            Triple(0, 0, 0), Triple(1, 0, 0), Triple(1, 1, 0), Triple(0, 1, 0),
            Triple(0, 0, 1), Triple(1, 0, 1), Triple(1, 1, 1), Triple(0, 1, 1),
        )
        val faces = listOf(
            Triple(1, 2, 6), Triple(1, 6, 5), Triple(0, 7, 3), Triple(0, 4, 7),
            Triple(3, 6, 2), Triple(3, 7, 6), Triple(0, 1, 5), Triple(0, 5, 4),
            Triple(4, 5, 6), Triple(4, 6, 7), Triple(0, 3, 2), Triple(0, 2, 1),
        )
        val vertexXml = vertices.joinToString("") { (x, y, z) ->
            "<vertex x=\"${x * 10}\" y=\"${y * 10}\" z=\"${z * 10}\"/>"
        }
        val triangleXml = faces.joinToString("") { (a, b, c) ->
            "<triangle v1=\"$a\" v2=\"$b\" v3=\"$c\"/>"
        }
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
<model unit="millimeter" xmlns="http://schemas.microsoft.com/3dmanufacturing/core/2015/02">
  <resources>
    <object id="1" type="model" name="PiezaA"><mesh><vertices>$vertexXml</vertices><triangles>$triangleXml</triangles></mesh></object>
    <object id="2" type="model" name="PiezaB"><mesh><vertices>$vertexXml</vertices><triangles>$triangleXml</triangles></mesh></object>
  </resources>
  <build>
    <item objectid="1"/>
    <item objectid="2" transform="1 0 0 0 1 0 0 0 1 20 0 0"/>
  </build>
</model>"""
        val data = zipOf(
            mapOf(
                "[Content_Types].xml" to interleavedContentTypes,
                "_rels/.rels" to interleavedRels,
                "3D/3dmodel.model" to xml,
            ),
        )

        val model = ThreeMfCodec.read(ByteArrayInputStream(data))

        assertEquals(2, model.parts.size)
        assertEquals("PiezaA", model.parts[0].name)
        assertEquals("PiezaB", model.parts[1].name)
        assertEquals(24, model.mesh.triangleCount)
        val bounds = model.mesh.bounds()
        assertEquals(30f, bounds.sizeX, 0.01f)
        assertEquals(30f, bounds.maxX, 0.01f)
    }

    @Test
    fun `errores claros con archivos danados o que no son 3MF`() {
        assertMeshError(MeshError.NOT_MODEL) {
            ThreeMfCodec.read(ByteArrayInputStream("no es un zip".toByteArray()))
        }
        val withoutModel = zipOf(mapOf("[Content_Types].xml" to interleavedContentTypes))
        assertMeshError(MeshError.NOT_MODEL) {
            ThreeMfCodec.read(ByteArrayInputStream(withoutModel))
        }
        val brokenXml = zipOf(
            mapOf(
                "[Content_Types].xml" to interleavedContentTypes,
                "_rels/.rels" to interleavedRels,
                "3D/3dmodel.model" to "<model unit=\"millimeter\"><resources>",
            ),
        )
        assertMeshError(MeshError.CORRUPTED) {
            ThreeMfCodec.read(ByteArrayInputStream(brokenXml))
        }
        val unknownUnit = zipOf(
            mapOf(
                "[Content_Types].xml" to interleavedContentTypes,
                "_rels/.rels" to interleavedRels,
                "3D/3dmodel.model" to cubeModelXml(unit = "codo"),
            ),
        )
        assertMeshError(MeshError.CORRUPTED) {
            ThreeMfCodec.read(ByteArrayInputStream(unknownUnit))
        }
    }

    @Test
    fun `el 3MF escrito es un zip con content types y relaciones validas`() {
        val data = StlTestMeshes.bytes { output ->
            ThreeMfCodec.write(StlTestMeshes.cube(10f), output, "Prueba")
        }
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(data)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = String(zip.readBytes(), Charsets.UTF_8)
            }
        }

        assertNotNull(entries["[Content_Types].xml"])
        assertTrue(entries.getValue("[Content_Types].xml").contains("3dmanufacturing-3dmodel+xml"))
        assertTrue(entries.getValue("_rels/.rels").contains("3dmodel"))
        val modelXml = entries.getValue("3D/3dmodel.model")
        assertTrue(modelXml.contains("unit=\"millimeter\""))
        assertTrue(modelXml.contains("<build>"))
    }
}
