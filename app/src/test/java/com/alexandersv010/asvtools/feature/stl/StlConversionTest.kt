package com.alexandersv010.asvtools.feature.stl

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de conversión STL binario ↔ ASCII, STL ↔ 3MF y STL → OBJ. */
class StlConversionTest {

    @Test
    fun `STL binario a 3MF y de vuelta a STL binario`() {
        val original = StlTestMeshes.cube(20f)
        val binary = StlTestMeshes.bytes { out -> StlCodec.writeBinary(original, out) }
        val stl = StlCodec.read(ByteArrayInputStream(binary), binary.size.toLong()).mesh

        val threeMf = StlTestMeshes.bytes { out -> ThreeMfCodec.write(stl, out, "caja") }
        val model = ThreeMfCodec.read(ByteArrayInputStream(threeMf))

        val backToBinary = StlTestMeshes.bytes { out -> StlCodec.writeBinary(model.mesh, out) }
        val result = StlCodec.read(ByteArrayInputStream(backToBinary), backToBinary.size.toLong())

        assertTrue(result.binary)
        assertEquals(12, result.mesh.triangleCount)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertEquals(8.0, stats.volumeCm3, 1e-4)
        assertTrue(stats.watertight)
        assertFalse(stats.invertedNormals)
        assertEquals(20f, stats.bounds.sizeX, 1e-4f)
    }

    @Test
    fun `STL binario a ASCII conserva volumen y orientacion`() {
        val original = StlTestMeshes.cube(20f)
        val binary = StlTestMeshes.bytes { out -> StlCodec.writeBinary(original, out) }
        val stl = StlCodec.read(ByteArrayInputStream(binary), binary.size.toLong()).mesh

        val ascii = StlTestMeshes.bytes { out -> StlCodec.writeAscii(stl, out) }
        val result = StlCodec.read(ByteArrayInputStream(ascii), ascii.size.toLong())

        assertFalse(result.binary)
        assertEquals(12, result.mesh.triangleCount)
        val stats = MeshAnalysis.analyze(result.mesh)
        assertEquals(8.0, stats.volumeCm3, 1e-4)
        assertEquals(8000.0, stats.signedVolumeMm3, 1.0)
        assertTrue(stats.watertight)
    }

    @Test
    fun `STL a OBJ escribe vertices y caras triangulares en milimetros`() {
        val cube = StlTestMeshes.cube(20f)
        val obj = String(StlTestMeshes.bytes { out -> ObjWriter.write(cube, out) }, Charsets.UTF_8)
        val lines = obj.lines().filter { line -> line.isNotBlank() }

        assertTrue(obj.contains("# unidad: milimetros"))
        val vertexLines = lines.filter { line -> line.startsWith("v ") }
        val faceLines = lines.filter { line -> line.startsWith("f ") }
        assertEquals(36, vertexLines.size)
        assertEquals(12, faceLines.size)
        assertTrue(faceLines.last() == "f 34 35 36")

        // Reconstruir la malla desde el OBJ y comprobar que se conserva.
        val coordinates = FloatArray(36 * 3)
        vertexLines.forEachIndexed { index, line ->
            val parts = line.split(Regex("\\s+"))
            assertEquals(4, parts.size)
            coordinates[index * 3] = parts[1].toFloat()
            coordinates[index * 3 + 1] = parts[2].toFloat()
            coordinates[index * 3 + 2] = parts[3].toFloat()
        }
        val stats = MeshAnalysis.analyze(TriangleMesh(coordinates))
        assertEquals(8.0, stats.volumeCm3, 1e-4)
        assertTrue(stats.watertight)
        assertFalse(stats.invertedNormals)
        assertEquals(20f, stats.bounds.sizeX, 1e-4f)
    }

    @Test
    fun `un 3MF en pulgadas pasado a STL conserva la escala en milimetros`() {
        val contentTypes = """<?xml version="1.0" encoding="UTF-8"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="model" ContentType="application/vnd.ms-package.3dmanufacturing-3dmodel+xml"/>
</Types>"""
        val rels = """<?xml version="1.0" encoding="UTF-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Target="/3D/3dmodel.model" Id="rel0" Type="http://schemas.microsoft.com/3dmanufacturing/2013/01/3dmodel"/>
</Relationships>"""
        val model = """<?xml version="1.0" encoding="UTF-8"?>
<model unit="inch" xmlns="http://schemas.microsoft.com/3dmanufacturing/core/2015/02">
  <resources><object id="1" type="model"><mesh>
    <vertices>
      <vertex x="0" y="0" z="0"/><vertex x="1" y="0" z="0"/>
      <vertex x="1" y="1" z="0"/><vertex x="0" y="1" z="0"/>
      <vertex x="0" y="0" z="1"/><vertex x="1" y="0" z="1"/>
      <vertex x="1" y="1" z="1"/><vertex x="0" y="1" z="1"/>
    </vertices>
    <triangles>
      <triangle v1="1" v2="2" v3="6"/><triangle v1="1" v2="6" v3="5"/>
      <triangle v1="0" v2="7" v3="3"/><triangle v1="0" v2="4" v3="7"/>
      <triangle v1="3" v2="6" v3="2"/><triangle v1="3" v2="7" v3="6"/>
      <triangle v1="0" v2="1" v3="5"/><triangle v1="0" v2="5" v3="4"/>
      <triangle v1="4" v2="5" v3="6"/><triangle v1="4" v2="6" v3="7"/>
      <triangle v1="0" v2="3" v3="2"/><triangle v1="0" v2="2" v3="1"/>
    </triangles>
  </mesh></object></resources>
  <build><item objectid="1"/></build>
</model>"""
        val data = StlTestMeshes.bytes { output ->
            java.util.zip.ZipOutputStream(output).use { zip ->
                mapOf(
                    "[Content_Types].xml" to contentTypes,
                    "_rels/.rels" to rels,
                    "3D/3dmodel.model" to model,
                ).forEach { (name, text) ->
                    zip.putNextEntry(java.util.zip.ZipEntry(name))
                    zip.write(text.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
            }
        }
        val parsed = ThreeMfCodec.read(ByteArrayInputStream(data))
        val stlBytes = StlTestMeshes.bytes { out -> StlCodec.writeBinary(parsed.mesh, out) }
        val stl = StlCodec.read(ByteArrayInputStream(stlBytes), stlBytes.size.toLong())

        val bounds = stl.mesh.bounds()
        assertEquals(25.4f, bounds.sizeX, 0.01f)
        assertEquals(25.4f, bounds.sizeY, 0.01f)
        assertEquals(25.4f, bounds.sizeZ, 0.01f)
    }
}
