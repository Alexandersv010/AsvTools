package com.alexandersv010.asvtools.feature.stl

/** Errores de lectura de un modelo, con mensaje claro en pantalla. */
enum class MeshError {
    UNREADABLE,
    NOT_MODEL,
    CORRUPTED,
}

class MeshException(
    val error: MeshError,
    cause: Throwable? = null,
) : Exception(error.name, cause)

/**
 * Malla triangular: cada triángulo ocupa 9 flotantes (x, y, z de tres vértices).
 * Es el formato común de STL y de la vista previa; para 3MF se indexa al leer.
 */
class TriangleMesh(val positions: FloatArray) {
    val triangleCount: Int get() = positions.size / 3 / 3
    val isEmpty: Boolean get() = positions.size < 9

    fun bounds(): MeshBounds {
        if (positions.size < 3) return MeshBounds(0f, 0f, 0f, 0f, 0f, 0f)
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        var index = 0
        while (index + 2 < positions.size) {
            val x = positions[index]
            val y = positions[index + 1]
            val z = positions[index + 2]
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
            if (z < minZ) minZ = z
            if (z > maxZ) maxZ = z
            index += 3
        }
        return MeshBounds(minX, minY, minZ, maxX, maxY, maxZ)
    }
}

data class MeshBounds(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
) {
    val sizeX: Float get() = maxX - minX
    val sizeY: Float get() = maxY - minY
    val sizeZ: Float get() = maxZ - minZ
    val centerX: Float get() = (minX + maxX) / 2f
    val centerY: Float get() = (minY + maxY) / 2f
    val centerZ: Float get() = (minZ + maxZ) / 2f
}

data class MeshPart(val name: String, val mesh: TriangleMesh)

fun joinMeshes(meshes: List<TriangleMesh>): TriangleMesh {
    val usable = meshes.filter { mesh -> !mesh.isEmpty }
    if (usable.isEmpty()) return TriangleMesh(FloatArray(0))
    if (usable.size == 1) return usable.first()
    val total = usable.sumOf { mesh -> mesh.positions.size }
    val output = FloatArray(total)
    var offset = 0
    usable.forEach { mesh ->
        mesh.positions.copyInto(output, offset)
        offset += mesh.positions.size
    }
    return TriangleMesh(output)
}

fun joinParts(parts: List<MeshPart>): TriangleMesh = joinMeshes(parts.map { part -> part.mesh })

/** Acumulador de flotantes para construir mallas sin cajas. */
internal class FloatList(initialCapacity: Int = 256) {
    private var data = FloatArray(initialCapacity.coerceAtLeast(3))
    var size: Int = 0
        private set

    fun add(x: Float, y: Float, z: Float) {
        if (size + 3 > data.size) {
            var next = data.size * 2
            while (next < size + 3) next *= 2
            data = data.copyOf(next)
        }
        data[size] = x
        data[size + 1] = y
        data[size + 2] = z
        size += 3
    }

    fun addTriangle(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
    ) {
        add(ax, ay, az)
        add(bx, by, bz)
        add(cx, cy, cz)
    }

    fun get(index: Int): Float = data[index]

    fun set(index: Int, value: Float) {
        data[index] = value
    }

    fun toArray(): FloatArray = data.copyOf(size)
}

/** Malla reducida para pintar en pantalla sin bloquearla. */
data class PreviewMesh(val positions: FloatArray, val sourceTriangles: Int) {
    val triangleCount: Int get() = positions.size / 9
}

object MeshPreview {
    const val MAX_PREVIEW_TRIANGLES = 1500

    fun build(mesh: TriangleMesh, maxTriangles: Int = MAX_PREVIEW_TRIANGLES): PreviewMesh {
        val total = mesh.triangleCount
        if (total <= maxTriangles || maxTriangles <= 0) {
            return PreviewMesh(mesh.positions.copyOf(), total)
        }
        val output = FloatArray(maxTriangles * 9)
        val stride = total.toDouble() / maxTriangles.toDouble()
        for (index in 0 until maxTriangles) {
            val source = (index * stride).toInt().coerceIn(0, total - 1)
            System.arraycopy(mesh.positions, source * 9, output, index * 9, 9)
        }
        return PreviewMesh(output, total)
    }

    fun merge(previews: List<PreviewMesh>): PreviewMesh? {
        val usable = previews.filter { preview -> preview.triangleCount > 0 }
        if (usable.isEmpty()) return null
        if (usable.size == 1) return usable.first()
        val output = FloatArray(usable.sumOf { preview -> preview.positions.size })
        var offset = 0
        usable.forEach { preview ->
            preview.positions.copyInto(output, offset)
            offset += preview.positions.size
        }
        return PreviewMesh(output, usable.sumOf { preview -> preview.sourceTriangles })
    }
}

/** Formatos en los que se puede convertir un modelo. */
enum class ConvertFormat(val extension: String) {
    STL_BINARY("stl"),
    STL_ASCII("stl"),
    THREE_MF("3mf"),
    OBJ("obj"),
}
