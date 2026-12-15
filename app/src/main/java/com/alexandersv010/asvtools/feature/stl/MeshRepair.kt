package com.alexandersv010.asvtools.feature.stl

import kotlin.math.sqrt

/** Opciones de reparación básica de una malla. */
data class RepairOptions(
    val weldToleranceMm: Float = 0.01f,
    val fillHoles: Boolean = true,
    val removeDegenerate: Boolean = true,
    val removeDuplicates: Boolean = true,
    val fixNormals: Boolean = true,
)

data class RepairReport(
    val trianglesBefore: Int,
    val trianglesAfter: Int,
    val verticesBefore: Int,
    val verticesAfter: Int,
    val weldedVerticesRemoved: Int,
    val removedDegenerate: Int,
    val removedDuplicates: Int,
    val filledHoles: Int,
    val addedCapTriangles: Int,
    val flippedNormals: Boolean,
    val boundaryEdgesBefore: Int,
    val boundaryEdgesAfter: Int,
    val nonManifoldEdgesAfter: Int,
    val inconsistentEdgesAfter: Int,
    val watertightAfter: Boolean,
    val failedHoleLoops: Int,
)

data class RepairResult(
    val mesh: TriangleMesh,
    val report: RepairReport,
)

/**
 * Reparación básica y honesta: suelda vértices con tolerancia, quita
 * triángulos degenerados y repetidos, tapa agujeros simples con un abanico
 * desde el centro del borde y pone las normales hacia fuera si el volumen
 * firmado sale negativo. No es una reparación perfecta: puede dejar huecos
 * complejos, aristas no manifold o piezas con orientación mezclada.
 */
object MeshRepair {

    private const val DEGENERATE_AREA_MM2 = 1e-10

    fun repair(mesh: TriangleMesh, options: RepairOptions = RepairOptions()): RepairResult {
        val trianglesBefore = mesh.triangleCount
        val exactVerticesBefore = MeshWelder.weld(mesh, 0f).vertexCount
        val welded = MeshWelder.weld(mesh, options.weldToleranceMm)
        val toleranceVertices = welded.vertexCount
        val beforeEdges = MeshTopology.edgeStats(welded)

        val positions = FloatList(welded.positions.size + 9)
        var p = 0
        while (p < welded.positions.size) {
            positions.add(welded.positions[p], welded.positions[p + 1], welded.positions[p + 2])
            p += 3
        }
        val kept = IntList(welded.indices.size)
        val seenTriangles = HashSet<TriKey>()
        var removedDegenerate = 0
        var removedDuplicates = 0
        val sourceIndices = welded.indices
        val triCount = sourceIndices.size / 3
        for (t in 0 until triCount) {
            val a = sourceIndices[t * 3]
            val b = sourceIndices[t * 3 + 1]
            val c = sourceIndices[t * 3 + 2]
            val repeated = a == b || b == c || a == c
            val area = if (repeated) 0.0 else area(positions, a, b, c)
            if (options.removeDegenerate && (repeated || area <= DEGENERATE_AREA_MM2)) {
                removedDegenerate++
                continue
            }
            val key = TriKey(minOf(a, b, c), sortedMiddle(a, b, c), maxOf(a, b, c))
            if (options.removeDuplicates && !seenTriangles.add(key)) {
                removedDuplicates++
                continue
            }
            kept.add(a)
            kept.add(b)
            kept.add(c)
        }

        var filledHoles = 0
        var addedCapTriangles = 0
        var failedLoops = 0
        if (options.fillHoles) {
            val cap = fillBoundaryLoops(kept, positions)
            filledHoles = cap.filledLoops
            addedCapTriangles = cap.addedTriangles
            failedLoops = cap.failedLoops
        }

        var flipped = false
        if (options.fixNormals) {
            val signed = MeshTopology.signedVolumeMm3(positions.toArray(), kept.toArray())
            if (signed < -1e-6) {
                val tri = kept.toArray()
                var index = 0
                while (index < tri.size) {
                    val swap = tri[index + 1]
                    tri[index + 1] = tri[index + 2]
                    tri[index + 2] = swap
                    index += 3
                }
                kept.replaceWith(tri)
                flipped = true
            }
        }

        val output = buildMesh(positions, kept)
        if (output.isEmpty) throw MeshException(MeshError.CORRUPTED)

        val afterWelded = MeshWelder.weld(output, MeshAnalysis.DEFAULT_WELD_TOLERANCE_MM)
        val afterEdges = MeshTopology.edgeStats(afterWelded)
        val watertight = afterEdges.boundaryEdges == 0 &&
            afterEdges.nonManifoldEdges == 0 &&
            afterEdges.inconsistentEdges == 0
        val report = RepairReport(
            trianglesBefore = trianglesBefore,
            trianglesAfter = output.triangleCount,
            verticesBefore = exactVerticesBefore,
            verticesAfter = afterWelded.vertexCount,
            weldedVerticesRemoved = (exactVerticesBefore - toleranceVertices).coerceAtLeast(0),
            removedDegenerate = removedDegenerate,
            removedDuplicates = removedDuplicates,
            filledHoles = filledHoles,
            addedCapTriangles = addedCapTriangles,
            flippedNormals = flipped,
            boundaryEdgesBefore = beforeEdges.boundaryEdges,
            boundaryEdgesAfter = afterEdges.boundaryEdges,
            nonManifoldEdgesAfter = afterEdges.nonManifoldEdges,
            inconsistentEdgesAfter = afterEdges.inconsistentEdges,
            watertightAfter = watertight,
            failedHoleLoops = failedLoops,
        )
        return RepairResult(mesh = output, report = report)
    }

    private fun buildMesh(positions: FloatList, triangles: IntList): TriangleMesh {
        val tri = triangles.toArray()
        val output = FloatList(tri.size * 3)
        var index = 0
        while (index < tri.size) {
            val a = tri[index] * 3
            val b = tri[index + 1] * 3
            val c = tri[index + 2] * 3
            output.add(positions.get(a), positions.get(a + 1), positions.get(a + 2))
            output.add(positions.get(b), positions.get(b + 1), positions.get(b + 2))
            output.add(positions.get(c), positions.get(c + 1), positions.get(c + 2))
            index += 3
        }
        return TriangleMesh(output.toArray())
    }

    private data class CapResult(val filledLoops: Int, val addedTriangles: Int, val failedLoops: Int)

    private fun fillBoundaryLoops(triangles: IntList, positions: FloatList): CapResult {
        val tri = triangles.toArray()
        val directed = HashSet<Long>()
        val count = tri.size / 3
        for (t in 0 until count) {
            val a = tri[t * 3]
            val b = tri[t * 3 + 1]
            val c = tri[t * 3 + 2]
            if (a == b || b == c || a == c) continue
            directed.add(edgeKey(a, b))
            directed.add(edgeKey(b, c))
            directed.add(edgeKey(c, a))
        }
        val outgoing = HashMap<Int, MutableList<Int>>()
        directed.forEach { key ->
            val from = (key ushr 32).toInt()
            val to = (key and 0xffffffffL).toInt()
            if (!directed.contains(edgeKey(to, from))) {
                outgoing.getOrPut(from) { mutableListOf() }.add(to)
            }
        }
        var filled = 0
        var added = 0
        var failed = 0
        val maxSteps = (tri.size * 3).coerceAtLeast(3)
        while (true) {
            val startEntry = outgoing.entries.firstOrNull { entry -> entry.value.isNotEmpty() } ?: break
            val start = startEntry.key
            val loop = mutableListOf<Int>()
            val visited = HashSet<Int>()
            var current = start
            loop.add(start)
            visited.add(start)
            var closed = false
            var steps = 0
            while (steps++ < maxSteps) {
                val list = outgoing[current]
                if (list.isNullOrEmpty()) break
                val next = list.removeAt(list.size - 1)
                if (next == start) {
                    closed = true
                    break
                }
                if (!visited.add(next)) break
                loop.add(next)
                current = next
            }
            if (!closed || loop.size < 3) {
                failed++
                continue
            }
            // Centro del borde; el abanico (b, a, centro) usa la arista al revés
            // que la malla existente, así la cara nueva queda orientada igual.
            var cx = 0.0
            var cy = 0.0
            var cz = 0.0
            loop.forEach { vertex ->
                cx += positions.get(vertex * 3)
                cy += positions.get(vertex * 3 + 1)
                cz += positions.get(vertex * 3 + 2)
            }
            val centroidIndex = positions.size / 3
            positions.add(
                (cx / loop.size).toFloat(),
                (cy / loop.size).toFloat(),
                (cz / loop.size).toFloat(),
            )
            for (i in loop.indices) {
                val a = loop[i]
                val b = loop[(i + 1) % loop.size]
                triangles.add(b)
                triangles.add(a)
                triangles.add(centroidIndex)
                added++
            }
            filled++
        }
        return CapResult(filled, added, failed)
    }

    private fun edgeKey(from: Int, to: Int): Long =
        (from.toLong() shl 32) or (to.toLong() and 0xffffffffL)

    private fun area(positions: FloatList, a: Int, b: Int, c: Int): Double {
        val ia = a * 3
        val ib = b * 3
        val ic = c * 3
        val ax = positions.get(ia).toDouble()
        val ay = positions.get(ia + 1).toDouble()
        val az = positions.get(ia + 2).toDouble()
        val bx = positions.get(ib).toDouble()
        val by = positions.get(ib + 1).toDouble()
        val bz = positions.get(ib + 2).toDouble()
        val cx = positions.get(ic).toDouble()
        val cy = positions.get(ic + 1).toDouble()
        val cz = positions.get(ic + 2).toDouble()
        return MeshTopology.areaMm2(ax, ay, az, bx, by, bz, cx, cy, cz)
    }

    private fun sortedMiddle(a: Int, b: Int, c: Int): Int = a + b + c - minOf(a, b, c) - maxOf(a, b, c)

    private data class TriKey(val a: Int, val b: Int, val c: Int)

    private class IntList(initialCapacity: Int) {
        private var data = IntArray(initialCapacity.coerceAtLeast(3))
        private var size = 0

        fun add(value: Int) {
            if (size == data.size) data = data.copyOf(data.size * 2)
            data[size] = value
            size++
        }

        fun toArray(): IntArray = data.copyOf(size)

        fun replaceWith(values: IntArray) {
            data = values.copyOf()
            size = values.size
        }
    }
}

/** Escala, rotación y colocación sobre la cama. */
object MeshTransform {

    fun scale(mesh: TriangleMesh, factorX: Double, factorY: Double, factorZ: Double): TriangleMesh {
        val source = mesh.positions
        val output = FloatArray(source.size)
        var index = 0
        while (index < source.size) {
            output[index] = (source[index] * factorX).toFloat()
            output[index + 1] = (source[index + 1] * factorY).toFloat()
            output[index + 2] = (source[index + 2] * factorZ).toFloat()
            index += 3
        }
        return TriangleMesh(output)
    }

    /** Gira alrededor del origen en grados: primero X, luego Y, luego Z. */
    fun rotate(mesh: TriangleMesh, degreesX: Double, degreesY: Double, degreesZ: Double): TriangleMesh {
        val rx = Math.toRadians(degreesX)
        val ry = Math.toRadians(degreesY)
        val rz = Math.toRadians(degreesZ)
        val cosX = Math.cos(rx)
        val sinX = Math.sin(rx)
        val cosY = Math.cos(ry)
        val sinY = Math.sin(ry)
        val cosZ = Math.cos(rz)
        val sinZ = Math.sin(rz)
        val source = mesh.positions
        val output = FloatArray(source.size)
        var index = 0
        while (index < source.size) {
            var x = source[index].toDouble()
            var y = source[index + 1].toDouble()
            var z = source[index + 2].toDouble()
            // X
            val y1 = y * cosX - z * sinX
            val z1 = y * sinX + z * cosX
            y = y1
            z = z1
            // Y
            val x2 = x * cosY + z * sinY
            val z2 = -x * sinY + z * cosY
            x = x2
            z = z2
            // Z
            val x3 = x * cosZ - y * sinZ
            val y3 = x * sinZ + y * cosZ
            output[index] = x3.toFloat()
            output[index + 1] = y3.toFloat()
            output[index + 2] = z.toFloat()
            index += 3
        }
        return TriangleMesh(output)
    }

    fun translate(mesh: TriangleMesh, dx: Double, dy: Double, dz: Double): TriangleMesh {
        if (dx == 0.0 && dy == 0.0 && dz == 0.0) return mesh
        val source = mesh.positions
        val output = FloatArray(source.size)
        var index = 0
        while (index < source.size) {
            output[index] = (source[index] + dx).toFloat()
            output[index + 1] = (source[index + 1] + dy).toFloat()
            output[index + 2] = (source[index + 2] + dz).toFloat()
            index += 3
        }
        return TriangleMesh(output)
    }

    fun dropToBed(mesh: TriangleMesh): TriangleMesh {
        if (mesh.isEmpty) return mesh
        return translate(mesh, 0.0, 0.0, -mesh.bounds().minZ.toDouble())
    }

    fun centerXY(mesh: TriangleMesh): TriangleMesh {
        if (mesh.isEmpty) return mesh
        val bounds = mesh.bounds()
        return translate(mesh, -bounds.centerX.toDouble(), -bounds.centerY.toDouble(), 0.0)
    }

    fun apply(
        mesh: TriangleMesh,
        factorX: Double,
        factorY: Double,
        factorZ: Double,
        rotateX: Double,
        rotateY: Double,
        rotateZ: Double,
        dropToBed: Boolean,
        centerXY: Boolean,
    ): TriangleMesh {
        var result = scale(mesh, factorX, factorY, factorZ)
        if (rotateX != 0.0 || rotateY != 0.0 || rotateZ != 0.0) {
            result = rotate(result, rotateX, rotateY, rotateZ)
        }
        if (dropToBed) result = dropToBed(result)
        if (centerXY) result = centerXY(result)
        return result
    }
}
