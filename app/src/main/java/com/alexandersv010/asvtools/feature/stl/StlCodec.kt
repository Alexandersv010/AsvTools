package com.alexandersv010.asvtools.feature.stl

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.sqrt
import org.w3c.dom.Element
import org.w3c.dom.Node

/** Lectura y escritura de STL (binario y ASCII) en streaming. */
object StlCodec {

    data class StlReadResult(val mesh: TriangleMesh, val binary: Boolean)

    private const val MAX_TRIANGLES = 5_000_000
    private const val PROBE_BYTES = 2048

    fun read(
        input: InputStream,
        sizeBytes: Long? = null,
        onProgress: (Float) -> Unit = {},
    ): StlReadResult {
        val stream = if (input is BufferedInputStream) input else BufferedInputStream(input, 64 * 1024)
        stream.mark(PROBE_BYTES)
        val probe = ByteArray(PROBE_BYTES)
        var read = 0
        while (read < probe.size) {
            val count = stream.read(probe, read, probe.size - read)
            if (count < 0) break
            read += count
        }
        stream.reset()
        if (read == 0) throw MeshException(MeshError.NOT_MODEL)

        val text = String(probe, 0, read, Charsets.ISO_8859_1)
            .trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        val lower = text.lowercase(Locale.ROOT)
        val looksSolid = lower.startsWith("solid")
        val looksAscii = looksSolid &&
            (lower.contains("facet") || lower.contains("endsolid") || lower.contains("outer loop"))
        return if (looksAscii) {
            readAscii(stream, onProgress)
        } else {
            readBinary(stream, sizeBytes, looksSolid, onProgress)
        }
    }

    private fun readBinary(
        stream: BufferedInputStream,
        sizeBytes: Long?,
        looksLikeAscii: Boolean,
        onProgress: (Float) -> Unit,
    ): StlReadResult {
        val header = ByteArray(84)
        try {
            readFully(stream, header, 0, 84)
        } catch (e: IOException) {
            if (looksLikeAscii) throw MeshException(MeshError.CORRUPTED, e)
            throw MeshException(MeshError.NOT_MODEL, e)
        }
        val count = (header[80].toLong() and 0xFFL) or
            ((header[81].toLong() and 0xFFL) shl 8) or
            ((header[82].toLong() and 0xFFL) shl 16) or
            ((header[83].toLong() and 0xFFL) shl 24)
        if (count <= 0L || count > MAX_TRIANGLES) {
            if (looksLikeAscii) throw MeshException(MeshError.CORRUPTED)
            throw MeshException(MeshError.NOT_MODEL)
        }
        if (sizeBytes != null && sizeBytes > 0L && 84L + count * 50L > sizeBytes) {
            throw MeshException(MeshError.CORRUPTED)
        }
        val total = count.toInt()
        val positions = FloatArray(total * 9)
        val bufferBytes = ByteArray(50)
        val buffer = ByteBuffer.wrap(bufferBytes).order(ByteOrder.LITTLE_ENDIAN)
        var lastPercent = -1
        for (triangle in 0 until total) {
            val bytesRead = try {
                readFully(stream, bufferBytes, 0, 50)
            } catch (e: IOException) {
                throw MeshException(MeshError.CORRUPTED, e)
            }
            if (bytesRead != 50) throw MeshException(MeshError.CORRUPTED)
            buffer.position(12)
            val base = triangle * 9
            for (valueIndex in 0 until 9) {
                val value = buffer.getFloat()
                if (!value.isFinite()) throw MeshException(MeshError.CORRUPTED)
                positions[base + valueIndex] = value
            }
            if (triangle % 1024 == 0 || triangle == total - 1) {
                val percent = (((triangle + 1).toLong() * 100L) / total).toInt()
                if (percent != lastPercent) {
                    lastPercent = percent
                    onProgress(percent / 100f)
                }
            }
        }
        return StlReadResult(TriangleMesh(positions), binary = true)
    }

    private fun readFully(stream: InputStream, buffer: ByteArray, offset: Int, length: Int): Int {
        var done = 0
        while (done < length) {
            val count = stream.read(buffer, offset + done, length - done)
            if (count < 0) return done
            done += count
        }
        return done
    }

    private fun readAscii(stream: InputStream, onProgress: (Float) -> Unit): StlReadResult {
        val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 64 * 1024)
        val output = FloatList(4096)
        val facet = FloatArray(9)
        var sawSolid = false
        var sawFacet = false
        var state = 0
        var verticesInFacet = 0
        var sawEndSolid = false
        try {
            scan@ while (true) {
                val raw = reader.readLine() ?: break
                val line = raw.trim()
                if (line.isEmpty()) continue
                val first = line.substringBefore(' ').substringBefore('\t').lowercase(Locale.ROOT)
                when (state) {
                    0 -> {
                        if (first == "solid") {
                            sawSolid = true
                            state = 1
                        } else {
                            throw MeshException(MeshError.NOT_MODEL)
                        }
                    }

                    1 -> when (first) {
                        "facet" -> {
                            state = 2
                            verticesInFacet = 0
                        }

                        "endsolid" -> {
                            sawEndSolid = true
                            break@scan
                        }

                        else -> throw MeshException(MeshError.CORRUPTED)
                    }

                    2 -> {
                        if (first == "outer") {
                            val tokens = line.split(Regex("\\s+"))
                            state = if (tokens.size >= 2 && tokens[1].equals("loop", ignoreCase = true)) 4 else 3
                        } else {
                            throw MeshException(MeshError.CORRUPTED)
                        }
                    }

                    3 -> if (first == "loop") state = 4 else throw MeshException(MeshError.CORRUPTED)
                    4 -> {
                        if (first != "vertex") throw MeshException(MeshError.CORRUPTED)
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size < 4) throw MeshException(MeshError.CORRUPTED)
                        val x = parts[1].toFloatOrNull()
                        val y = parts[2].toFloatOrNull()
                        val z = parts[3].toFloatOrNull()
                        if (x == null || y == null || z == null || !x.isFinite() || !y.isFinite() || !z.isFinite()) {
                            throw MeshException(MeshError.CORRUPTED)
                        }
                        val base = verticesInFacet * 3
                        facet[base] = x
                        facet[base + 1] = y
                        facet[base + 2] = z
                        verticesInFacet++
                        if (verticesInFacet == 3) state = 5
                    }

                    5 -> if (first == "endloop") state = 6 else throw MeshException(MeshError.CORRUPTED)
                    6 -> {
                        if (first != "endfacet") throw MeshException(MeshError.CORRUPTED)
                        output.add(facet[0], facet[1], facet[2])
                        output.add(facet[3], facet[4], facet[5])
                        output.add(facet[6], facet[7], facet[8])
                        sawFacet = true
                        state = 1
                    }
                }
            }
        } catch (e: IOException) {
            throw MeshException(MeshError.UNREADABLE, e)
        }
        if (!sawSolid) throw MeshException(MeshError.NOT_MODEL)
        val complete = sawEndSolid || (state == 1 && sawFacet)
        if (!complete || !sawFacet || output.size < 9) {
            throw MeshException(MeshError.CORRUPTED)
        }
        onProgress(1f)
        return StlReadResult(TriangleMesh(output.toArray()), binary = false)
    }

    fun writeBinary(mesh: TriangleMesh, output: OutputStream) {
        val stream = BufferedOutputStream(output, 64 * 1024)
        val header = ByteArray(80)
        "AsvTools STL binario".toByteArray(Charsets.US_ASCII).copyInto(header)
        stream.write(header)
        val count = mesh.triangleCount
        val countBytes = ByteArray(4)
        ByteBuffer.wrap(countBytes).order(ByteOrder.LITTLE_ENDIAN).putInt(count)
        stream.write(countBytes)
        val buffer = ByteBuffer.allocate(50).order(ByteOrder.LITTLE_ENDIAN)
        val positions = mesh.positions
        for (triangle in 0 until count) {
            val base = triangle * 9
            val ax = positions[base]
            val ay = positions[base + 1]
            val az = positions[base + 2]
            val bx = positions[base + 3]
            val by = positions[base + 4]
            val bz = positions[base + 5]
            val cx = positions[base + 6]
            val cy = positions[base + 7]
            val cz = positions[base + 8]
            val normal = normal(ax, ay, az, bx, by, bz, cx, cy, cz)
            buffer.clear()
            buffer.putFloat(normal[0]).putFloat(normal[1]).putFloat(normal[2])
            buffer.putFloat(ax).putFloat(ay).putFloat(az)
            buffer.putFloat(bx).putFloat(by).putFloat(bz)
            buffer.putFloat(cx).putFloat(cy).putFloat(cz)
            buffer.putShort(0)
            stream.write(buffer.array(), 0, 50)
        }
        stream.flush()
    }

    fun writeAscii(mesh: TriangleMesh, output: OutputStream) {
        val writer = BufferedWriter(OutputStreamWriter(BufferedOutputStream(output, 64 * 1024), Charsets.US_ASCII), 64 * 1024)
        writer.write("solid asvtools\n")
        val positions = mesh.positions
        val count = mesh.triangleCount
        for (triangle in 0 until count) {
            val base = triangle * 9
            val ax = positions[base]
            val ay = positions[base + 1]
            val az = positions[base + 2]
            val bx = positions[base + 3]
            val by = positions[base + 4]
            val bz = positions[base + 5]
            val cx = positions[base + 6]
            val cy = positions[base + 7]
            val cz = positions[base + 8]
            val normal = normal(ax, ay, az, bx, by, bz, cx, cy, cz)
            writer.write(
                String.format(
                    Locale.US,
                    "  facet normal %.6f %.6f %.6f\n    outer loop\n" +
                        "      vertex %.6f %.6f %.6f\n" +
                        "      vertex %.6f %.6f %.6f\n" +
                        "      vertex %.6f %.6f %.6f\n" +
                        "    endloop\n  endfacet\n",
                    normal[0], normal[1], normal[2],
                    ax, ay, az, bx, by, bz, cx, cy, cz,
                ),
            )
        }
        writer.write("endsolid asvtools\n")
        writer.flush()
    }

    fun normal(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
    ): FloatArray {
        val ux = (bx - ax).toDouble()
        val uy = (by - ay).toDouble()
        val uz = (bz - az).toDouble()
        val vx = (cx - ax).toDouble()
        val vy = (cy - ay).toDouble()
        val vz = (cz - az).toDouble()
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val length = sqrt(nx * nx + ny * ny + nz * nz)
        if (length > 1e-12) {
            nx /= length
            ny /= length
            nz /= length
        }
        return floatArrayOf(nx.toFloat(), ny.toFloat(), nz.toFloat())
    }
}

/** Modelo leído de un 3MF: unidad original y piezas (objetos de la escena). */
data class ThreeMfModel(
    val unit: String,
    val parts: List<MeshPart>,
    val mesh: TriangleMesh,
)

/**
 * Lectura y escritura de 3MF sin dependencias: un ZIP con [Content_Types].xml,
 * `_rels/.rels` y `3D/3dmodel.model`. Se leen unidades y transformaciones.
 */
object ThreeMfCodec {

    private const val MODEL_RELATION = "http://schemas.microsoft.com/3dmanufacturing/2013/01/3dmodel"
    private const val CONTENT_TYPES = """<?xml version="1.0" encoding="UTF-8"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="model" ContentType="application/vnd.ms-package.3dmanufacturing-3dmodel+xml"/>
</Types>
"""
    private const val RELS = """<?xml version="1.0" encoding="UTF-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Target="/3D/3dmodel.model" Id="rel0" Type="$MODEL_RELATION"/>
</Relationships>
"""

    private data class Matrix(val values: DoubleArray) {
        fun transform(x: Double, y: Double, z: Double): DoubleArray {
            val m = values
            return doubleArrayOf(
                x * m[0] + y * m[3] + z * m[6] + m[9],
                x * m[1] + y * m[4] + z * m[7] + m[10],
                x * m[2] + y * m[5] + z * m[8] + m[11],
            )
        }
    }

    private val identity = Matrix(doubleArrayOf(1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0))

    fun read(input: InputStream): ThreeMfModel {
        val entries = mutableMapOf<String, ByteArray>()
        try {
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val lower = entry.name.lowercase(Locale.ROOT)
                    if (lower.endsWith(".model") || lower.endsWith(".rels") || lower.endsWith(".xml")) {
                        entries[entry.name] = zip.readBytes()
                    }
                }
            }
        } catch (e: Exception) {
            throw MeshException(MeshError.CORRUPTED, e)
        }
        if (entries.isEmpty()) throw MeshException(MeshError.NOT_MODEL)

        val modelPath = resolveModelPath(entries)
        val modelBytes = entries.entries.firstOrNull { entry ->
            entry.key.equals(modelPath, ignoreCase = true) ||
                entry.key.trimStart('/').equals(modelPath.trimStart('/'), ignoreCase = true)
        }?.value ?: entries.entries.firstOrNull { entry ->
            entry.key.lowercase(Locale.ROOT).endsWith(".model")
        }?.value ?: throw MeshException(MeshError.NOT_MODEL)

        val document = parseXml(modelBytes)
        val root = document.documentElement ?: throw MeshException(MeshError.CORRUPTED)
        if (root.tagName.substringAfter(':').lowercase(Locale.ROOT) != "model") {
            throw MeshException(MeshError.NOT_MODEL)
        }
        val unit = root.getAttribute("unit").lowercase(Locale.ROOT).ifBlank { "millimeter" }
        val unitFactor = unitFactor(unit) ?: throw MeshException(MeshError.CORRUPTED)

        val objects = LinkedHashMap<String, ObjectNode>()
        val tags = root.getElementsByTagName("*")
        for (index in 0 until tags.length) {
            val element = tags.item(index) as? Element ?: continue
            if (element.tagName.substringAfter(':').lowercase(Locale.ROOT) != "object") continue
            val id = element.getAttribute("id")
            if (id.isBlank()) continue
            val name = element.getAttribute("name").ifBlank { id }
            val vertices = mutableListOf<Double>()
            val triangles = mutableListOf<Int>()
            val components = mutableListOf<ComponentRef>()
            val children = element.childNodes
            for (childIndex in 0 until children.length) {
                val child = children.item(childIndex) as? Element ?: continue
                when (child.tagName.substringAfter(':').lowercase(Locale.ROOT)) {
                    "mesh" -> {
                        val meshChildren = child.childNodes
                        for (meshIndex in 0 until meshChildren.length) {
                            val meshChild = meshChildren.item(meshIndex) as? Element ?: continue
                            when (meshChild.tagName.substringAfter(':').lowercase(Locale.ROOT)) {
                                "vertices" -> {
                                    val vertexNodes = meshChild.childNodes
                                    for (vIndex in 0 until vertexNodes.length) {
                                        val vertex = vertexNodes.item(vIndex) as? Element ?: continue
                                        if (vertex.tagName.substringAfter(':').lowercase(Locale.ROOT) != "vertex") continue
                                        val x = vertex.getAttribute("x").toDoubleOrNull()
                                        val y = vertex.getAttribute("y").toDoubleOrNull()
                                        val z = vertex.getAttribute("z").toDoubleOrNull()
                                        if (x == null || y == null || z == null || !x.isFinite() || !y.isFinite() || !z.isFinite()) {
                                            throw MeshException(MeshError.CORRUPTED)
                                        }
                                        vertices += x
                                        vertices += y
                                        vertices += z
                                    }
                                }

                                "triangles" -> {
                                    val triangleNodes = meshChild.childNodes
                                    for (tIndex in 0 until triangleNodes.length) {
                                        val triangle = triangleNodes.item(tIndex) as? Element ?: continue
                                        if (triangle.tagName.substringAfter(':').lowercase(Locale.ROOT) != "triangle") continue
                                        val v1 = triangle.getAttribute("v1").toIntOrNull()
                                        val v2 = triangle.getAttribute("v2").toIntOrNull()
                                        val v3 = triangle.getAttribute("v3").toIntOrNull()
                                        if (v1 == null || v2 == null || v3 == null) {
                                            throw MeshException(MeshError.CORRUPTED)
                                        }
                                        triangles += v1
                                        triangles += v2
                                        triangles += v3
                                    }
                                }
                            }
                        }
                    }

                    "components" -> {
                        val componentNodes = child.childNodes
                        for (cIndex in 0 until componentNodes.length) {
                            val component = componentNodes.item(cIndex) as? Element ?: continue
                            if (component.tagName.substringAfter(':').lowercase(Locale.ROOT) != "component") continue
                            val objectId = component.getAttribute("objectid")
                            if (objectId.isBlank()) continue
                            components += ComponentRef(objectId, parseMatrix(component.getAttribute("transform")))
                        }
                    }
                }
            }
            objects[id] = ObjectNode(
                id = id,
                name = name,
                vertices = vertices,
                triangles = triangles,
                components = components,
            )
        }

        val buildItems = mutableListOf<Pair<String, Matrix>>()
        for (index in 0 until tags.length) {
            val element = tags.item(index) as? Element ?: continue
            if (element.tagName.substringAfter(':').lowercase(Locale.ROOT) != "item") continue
            val parent = element.parentNode
            if (parent is Element && parent.tagName.substringAfter(':').lowercase(Locale.ROOT) != "build") continue
            val objectId = element.getAttribute("objectid")
            if (objectId.isBlank()) continue
            buildItems += objectId to parseMatrix(element.getAttribute("transform"))
        }

        val roots = if (buildItems.isNotEmpty()) {
            buildItems
        } else {
            objects.values.filter { node -> node.triangles.isNotEmpty() }.map { node -> node.id to identity }
        }

        val parts = mutableListOf<MeshPart>()
        roots.forEachIndexed { index, (objectId, transform) ->
            val output = FloatList(1024)
            emitObject(
                objectId = objectId,
                matrix = transform,
                unitFactor = unitFactor,
                objects = objects,
                output = output,
                depth = 0,
            )
            if (output.size >= 9) {
                val node = objects[objectId]
                val rawName = node?.name?.takeIf { name -> name.isNotBlank() && name != objectId }
                parts += MeshPart(rawName ?: "pieza_${index + 1}", TriangleMesh(output.toArray()))
            }
        }
        if (parts.isEmpty()) throw MeshException(MeshError.CORRUPTED)
        val joined = joinParts(parts)
        if (joined.isEmpty) throw MeshException(MeshError.CORRUPTED)
        return ThreeMfModel(unit = unit, parts = parts, mesh = joined)
    }

    private data class ComponentRef(val objectId: String, val matrix: Matrix)

    private data class ObjectNode(
        val id: String,
        val name: String,
        val vertices: List<Double>,
        val triangles: List<Int>,
        val components: List<ComponentRef>,
    )

    private fun emitObject(
        objectId: String,
        matrix: Matrix,
        unitFactor: Double,
        objects: Map<String, ObjectNode>,
        output: FloatList,
        depth: Int,
    ) {
        if (depth > 16) throw MeshException(MeshError.CORRUPTED)
        val node = objects[objectId] ?: return
        val vertexCount = node.vertices.size / 3
        if (node.triangles.isNotEmpty()) {
            if (node.triangles.size % 3 != 0) throw MeshException(MeshError.CORRUPTED)
            for (triangle in node.triangles.indices step 3) {
                for (corner in 0 until 3) {
                    val vertexIndex = node.triangles[triangle + corner]
                    if (vertexIndex < 0 || vertexIndex >= vertexCount) {
                        throw MeshException(MeshError.CORRUPTED)
                    }
                    val base = vertexIndex * 3
                    val point = matrix.transform(
                        node.vertices[base],
                        node.vertices[base + 1],
                        node.vertices[base + 2],
                    )
                    output.add(
                        (point[0] * unitFactor).toFloat(),
                        (point[1] * unitFactor).toFloat(),
                        (point[2] * unitFactor).toFloat(),
                    )
                }
            }
        }
        node.components.forEach { component ->
            emitObject(
                objectId = component.objectId,
                matrix = multiply(component.matrix, matrix),
                unitFactor = unitFactor,
                objects = objects,
                output = output,
                depth = depth + 1,
            )
        }
    }

    /** Compone dos matrices 4x3 del 3MF (fila × columna): primero hija, luego padre. */
    private fun multiply(child: Matrix, parent: Matrix): Matrix {
        val c = child.values
        val p = parent.values
        val result = DoubleArray(12)
        for (row in 0 until 3) {
            for (col in 0 until 3) {
                var value = 0.0
                for (k in 0 until 3) value += c[row * 3 + k] * p[k * 3 + col]
                result[row * 3 + col] = value
            }
        }
        for (col in 0 until 3) {
            var value = p[9 + col]
            for (k in 0 until 3) value += c[9 + k] * p[k * 3 + col]
            result[9 + col] = value
        }
        return Matrix(result)
    }

    private fun parseMatrix(raw: String): Matrix {
        if (raw.isBlank()) return identity
        val parts = raw.trim().split(Regex("\\s+")).mapNotNull { token -> token.toDoubleOrNull() }
        if (parts.size != 12 || parts.any { value -> !value.isFinite() }) return identity
        return Matrix(parts.toDoubleArray())
    }

    private fun resolveModelPath(entries: Map<String, ByteArray>): String {
        val relsBytes = entries.entries.firstOrNull { entry ->
            entry.key.equals("_rels/.rels", ignoreCase = true)
        }?.value ?: return "3D/3dmodel.model"
        val document = runCatching { parseXml(relsBytes) }.getOrNull() ?: return "3D/3dmodel.model"
        val tags = document.getElementsByTagName("*")
        for (index in 0 until tags.length) {
            val element = tags.item(index) as? Element ?: continue
            if (element.tagName.substringAfter(':').lowercase(Locale.ROOT) != "relationship") continue
            if (element.getAttribute("Type").trim() == MODEL_RELATION) {
                val target = element.getAttribute("Target").trim()
                if (target.isNotEmpty()) return target.trimStart('/')
            }
        }
        return "3D/3dmodel.model"
    }

    private fun parseXml(bytes: ByteArray): org.w3c.dom.Document {
        try {
            val factory = DocumentBuilderFactory.newInstance()
            factory.isNamespaceAware = false
            runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { factory.isXIncludeAware = false }
            runCatching { factory.isExpandEntityReferences = false }
            val builder = factory.newDocumentBuilder()
            return builder.parse(java.io.ByteArrayInputStream(bytes))
        } catch (e: Exception) {
            throw MeshException(MeshError.CORRUPTED, e)
        }
    }

    fun unitFactor(unit: String): Double? = when (unit.lowercase(Locale.ROOT)) {
        "micron" -> 0.001
        "millimeter" -> 1.0
        "centimeter" -> 10.0
        "inch" -> 25.4
        "foot" -> 304.8
        "meter" -> 1000.0
        else -> null
    }

    /** Escribe una malla como 3MF en milímetros, con un solo objeto en la escena. */
    fun write(mesh: TriangleMesh, output: OutputStream, title: String = "AsvTools") {
        val zip = ZipOutputStream(BufferedOutputStream(output, 64 * 1024))
        zip.putNextEntry(ZipEntry("[Content_Types].xml"))
        zip.write(CONTENT_TYPES.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
        zip.putNextEntry(ZipEntry("_rels/.rels"))
        zip.write(RELS.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
        zip.putNextEntry(ZipEntry("3D/3dmodel.model"))
        val writer = BufferedWriter(OutputStreamWriter(zip, Charsets.UTF_8), 64 * 1024)
        writer.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        writer.write("<model unit=\"millimeter\" xml:lang=\"en-US\" ")
        writer.write("xmlns=\"http://schemas.microsoft.com/3dmanufacturing/core/2015/02\">\n")
        writer.write(" <metadata name=\"Title\">${escapeXml(title)}</metadata>\n")
        writer.write(" <resources>\n  <object id=\"1\" type=\"model\">\n   <mesh>\n    <vertices>\n")

        // Índice de vértices únicos para no repetir coordenadas.
        val positions = mesh.positions
        val rawVertices = positions.size / 3
        val map = HashMap<VertexKey, Int>(rawVertices.coerceAtMost(1_500_000))
        val indices = IntArray(rawVertices)
        var uniqueCount = 0
        for (vertex in 0 until rawVertices) {
            val base = vertex * 3
            val x = positions[base]
            val y = positions[base + 1]
            val z = positions[base + 2]
            val key = VertexKey(
                java.lang.Float.floatToIntBits(x).toLong(),
                java.lang.Float.floatToIntBits(y).toLong(),
                java.lang.Float.floatToIntBits(z).toLong(),
            )
            val existing = map[key]
            if (existing != null) {
                indices[vertex] = existing
            } else {
                val index = uniqueCount
                uniqueCount++
                map[key] = index
                indices[vertex] = index
                writer.write("     <vertex x=\"")
                writer.write(formatCoord(x))
                writer.write("\" y=\"")
                writer.write(formatCoord(y))
                writer.write("\" z=\"")
                writer.write(formatCoord(z))
                writer.write("\"/>\n")
            }
        }
        writer.write("    </vertices>\n    <triangles>\n")
        val triangles = mesh.triangleCount
        for (triangle in 0 until triangles) {
            writer.write("     <triangle v1=\"")
            writer.write(indices[triangle * 3].toString())
            writer.write("\" v2=\"")
            writer.write(indices[triangle * 3 + 1].toString())
            writer.write("\" v3=\"")
            writer.write(indices[triangle * 3 + 2].toString())
            writer.write("\"/>\n")
        }
        writer.write("    </triangles>\n   </mesh>\n  </object>\n </resources>\n")
        writer.write(" <build>\n  <item objectid=\"1\"/>\n </build>\n</model>\n")
        writer.flush()
        zip.closeEntry()
        zip.finish()
        zip.flush()
    }

    private fun formatCoord(value: Float): String {
        val text = String.format(Locale.US, "%.6f", value.toDouble())
        return if (text.contains('.')) text.trimEnd('0').trimEnd('.') else text
    }

    private fun escapeXml(value: String): String = buildString {
        value.forEach { character ->
            when (character) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(character)
            }
        }
    }
}

/** Escritura OBJ (solo vértices y caras triangulares, en milímetros). */
object ObjWriter {

    fun write(mesh: TriangleMesh, output: OutputStream) {
        val writer = BufferedWriter(OutputStreamWriter(BufferedOutputStream(output, 64 * 1024), Charsets.UTF_8), 64 * 1024)
        writer.write("# AsvTools\n")
        writer.write("# unidad: milimetros\n")
        val positions = mesh.positions
        val vertexCount = positions.size / 3
        for (vertex in 0 until vertexCount) {
            val base = vertex * 3
            writer.write("v ")
            writer.write(format(positions[base]))
            writer.write(" ")
            writer.write(format(positions[base + 1]))
            writer.write(" ")
            writer.write(format(positions[base + 2]))
            writer.write("\n")
        }
        val triangles = mesh.triangleCount
        for (triangle in 0 until triangles) {
            writer.write("f ")
            writer.write((triangle * 3 + 1).toString())
            writer.write(" ")
            writer.write((triangle * 3 + 2).toString())
            writer.write(" ")
            writer.write((triangle * 3 + 3).toString())
            writer.write("\n")
        }
        writer.flush()
    }

    private fun format(value: Float): String {
        val text = String.format(Locale.US, "%.6f", value.toDouble())
        return if (text.contains('.')) text.trimEnd('0').trimEnd('.') else text
    }
}
