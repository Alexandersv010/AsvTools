package com.alexandersv010.asvtools.feature.stl

import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMath
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.math.sqrt

data class MeshStats(
    val triangleCount: Int,
    val vertexCount: Int,
    val bounds: MeshBounds,
    val volumeCm3: Double,
    val signedVolumeMm3: Double,
    val surfaceAreaCm2: Double,
    val watertight: Boolean,
    val boundaryEdges: Int,
    val nonManifoldEdges: Int,
    val inconsistentEdges: Int,
    val degenerateTriangles: Int,
    val invertedNormals: Boolean,
)

data class VertexKey(val x: Long, val y: Long, val z: Long)

/** Malla indexada: posiciones únicas y tres índices por triángulo. */
class WeldedMesh(
    val positions: FloatArray,
    val indices: IntArray,
) {
    val vertexCount: Int get() = positions.size / 3
    val triangleCount: Int get() = indices.size / 3
}

/** Soldadura de vértices por rejilla de tolerancia (o exacta si es 0). */
object MeshWelder {

    fun weld(mesh: TriangleMesh, toleranceMm: Float): WeldedMesh {
        val source = mesh.positions
        val rawVertices = source.size / 3
        val unique = FloatList()
        val indices = IntArray(rawVertices)
        val map = HashMap<VertexKey, Int>(rawVertices.coerceAtMost(1_500_000))
        val exact = toleranceMm <= 0f
        val safeTolerance: Double = if (exact) 1.0 else toleranceMm.toDouble()
        var vertexIndex = 0
        for (vertex in 0 until rawVertices) {
            val base = vertex * 3
            val x = source[base]
            val y = source[base + 1]
            val z = source[base + 2]
            val key = if (exact) {
                VertexKey(
                    java.lang.Float.floatToIntBits(x).toLong(),
                    java.lang.Float.floatToIntBits(y).toLong(),
                    java.lang.Float.floatToIntBits(z).toLong(),
                )
            } else {
                VertexKey(
                    (x.toDouble() / safeTolerance).roundToLong(),
                    (y.toDouble() / safeTolerance).roundToLong(),
                    (z.toDouble() / safeTolerance).roundToLong(),
                )
            }
            val existing = map[key]
            if (existing != null) {
                indices[vertex] = existing
            } else {
                val newIndex = vertexIndex
                vertexIndex++
                map[key] = newIndex
                unique.add(x, y, z)
                indices[vertex] = newIndex
            }
        }
        return WeldedMesh(unique.toArray(), indices)
    }
}

internal data class EdgeStats(
    val boundaryEdges: Int,
    val nonManifoldEdges: Int,
    val inconsistentEdges: Int,
)

internal object MeshTopology {

    /** Analiza las aristas aristas de una malla indexada. */
    fun edgeStats(welded: WeldedMesh, triangles: IntArray = welded.indices): EdgeStats {
        val triCount = triangles.size / 3
        val edges = LongArray(triCount * 3)
        var count = 0
        var t = 0
        while (t < triCount) {
            val a = triangles[t * 3]
            val b = triangles[t * 3 + 1]
            val c = triangles[t * 3 + 2]
            if (a != b && b != c && a != c) {
                count = addEdge(edges, count, a, b)
                count = addEdge(edges, count, b, c)
                count = addEdge(edges, count, c, a)
            }
            t++
        }
        java.util.Arrays.sort(edges, 0, count)
        var boundary = 0
        var nonManifold = 0
        var inconsistent = 0
        var index = 0
        while (index < count) {
            val group = edges[index] ushr 1
            var uses = 0
            var balance = 0
            while (index < count && (edges[index] ushr 1) == group) {
                uses++
                balance += if ((edges[index] and 1L) == 1L) 1 else -1
                index++
            }
            when {
                uses == 1 -> boundary++
                uses == 2 -> if (balance != 0) inconsistent++
                uses > 2 -> nonManifold++
            }
        }
        return EdgeStats(boundary, nonManifold, inconsistent)
    }

    private fun addEdge(array: LongArray, index: Int, from: Int, to: Int): Int {
        val min = if (from < to) from else to
        val max = if (from < to) to else from
        val group = (min.toLong() shl 32) or (max.toLong() and 0xffffffffL)
        // El bit bajo guarda la dirección: 1 si va de menor a mayor.
        array[index] = (group shl 1) or (if (from < to) 1L else 0L)
        return index + 1
    }

    fun signedVolumeMm3(positions: FloatArray, triangles: IntArray): Double {
        var sum = 0.0
        val triCount = triangles.size / 3
        for (t in 0 until triCount) {
            val ia = triangles[t * 3] * 3
            val ib = triangles[t * 3 + 1] * 3
            val ic = triangles[t * 3 + 2] * 3
            val ax = positions[ia].toDouble()
            val ay = positions[ia + 1].toDouble()
            val az = positions[ia + 2].toDouble()
            val bx = positions[ib].toDouble()
            val by = positions[ib + 1].toDouble()
            val bz = positions[ib + 2].toDouble()
            val cx = positions[ic].toDouble()
            val cy = positions[ic + 1].toDouble()
            val cz = positions[ic + 2].toDouble()
            sum += ax * (by * cz - bz * cy) -
                ay * (bx * cz - bz * cx) +
                az * (bx * cy - by * cx)
        }
        return sum / 6.0
    }

    fun areaMm2(
        ax: Double, ay: Double, az: Double,
        bx: Double, by: Double, bz: Double,
        cx: Double, cy: Double, cz: Double,
    ): Double {
        val ux = bx - ax
        val uy = by - ay
        val uz = bz - az
        val vx = cx - ax
        val vy = cy - ay
        val vz = cz - az
        val nx = uy * vz - uz * vy
        val ny = uz * vx - ux * vz
        val nz = ux * vy - uy * vx
        return sqrt(nx * nx + ny * ny + nz * nz) / 2.0
    }
}

/** Medidas y comprobaciones de la malla, sin Android para poder probarlas. */
object MeshAnalysis {

    const val DEFAULT_WELD_TOLERANCE_MM = 1e-4f
    private const val DEGENERATE_AREA_MM2 = 1e-10

    fun analyze(
        mesh: TriangleMesh,
        weldToleranceMm: Float = DEFAULT_WELD_TOLERANCE_MM,
        onProgress: (Float) -> Unit = {},
    ): MeshStats {
        val welded = MeshWelder.weld(mesh, weldToleranceMm)
        val positions = welded.positions
        val indices = welded.indices
        val triCount = indices.size / 3
        var signedVolume = 0.0
        var areaMm2 = 0.0
        var degenerate = 0
        var processed = 0
        var lastReported = -1
        val reportStep = (triCount / 20).coerceAtLeast(1)
        for (t in 0 until triCount) {
            val ia = indices[t * 3] * 3
            val ib = indices[t * 3 + 1] * 3
            val ic = indices[t * 3 + 2] * 3
            val ax = positions[ia].toDouble()
            val ay = positions[ia + 1].toDouble()
            val az = positions[ia + 2].toDouble()
            val bx = positions[ib].toDouble()
            val by = positions[ib + 1].toDouble()
            val bz = positions[ib + 2].toDouble()
            val cx = positions[ic].toDouble()
            val cy = positions[ic + 1].toDouble()
            val cz = positions[ic + 2].toDouble()
            val area = MeshTopology.areaMm2(ax, ay, az, bx, by, bz, cx, cy, cz)
            if (indices[t * 3] == indices[t * 3 + 1] ||
                indices[t * 3 + 1] == indices[t * 3 + 2] ||
                indices[t * 3] == indices[t * 3 + 2] ||
                area <= DEGENERATE_AREA_MM2
            ) {
                degenerate++
            } else {
                areaMm2 += area
                signedVolume += ax * (by * cz - bz * cy) -
                    ay * (bx * cz - bz * cx) +
                    az * (bx * cy - by * cx)
            }
            processed++
            if (processed - lastReported >= reportStep) {
                lastReported = processed
                onProgress(processed.toFloat() / triCount.toFloat())
            }
        }
        onProgress(1f)
        val edges = MeshTopology.edgeStats(welded)
        val watertight = edges.boundaryEdges == 0 &&
            edges.nonManifoldEdges == 0 &&
            edges.inconsistentEdges == 0
        val signed = signedVolume / 6.0
        return MeshStats(
            triangleCount = triCount,
            vertexCount = welded.vertexCount,
            bounds = mesh.bounds(),
            volumeCm3 = abs(signed) / 1000.0,
            signedVolumeMm3 = signed,
            surfaceAreaCm2 = areaMm2 / 100.0,
            watertight = watertight,
            boundaryEdges = edges.boundaryEdges,
            nonManifoldEdges = edges.nonManifoldEdges,
            inconsistentEdges = edges.inconsistentEdges,
            degenerateTriangles = degenerate,
            invertedNormals = signed < -1e-6,
        )
    }

    /**
     * Peso sólido estimado en gramos con el material y el diámetro del perfil.
     *
     * Calcula la longitud de filamento equivalente al volumen del modelo y
     * reutiliza [FilamentMath.grams] de la pieza 2 (analizador de G-code).
     */
    fun estimatedWeightGrams(
        volumeCm3: Double,
        material: FilamentMaterial,
        filamentDiameterMm: Double,
    ): Double {
        if (volumeCm3 <= 0.0 || filamentDiameterMm <= 0.0) return 0.0
        val radius = filamentDiameterMm / 2.0
        val areaMm2 = Math.PI * radius * radius
        val lengthMm = volumeCm3 * 1000.0 / areaMm2
        return FilamentMath.grams(lengthMm, filamentDiameterMm, material.densityGCm3)
    }

    /** Longitud de filamento en metros que ocupa un volumen sólido. */
    fun filamentMeters(volumeCm3: Double, filamentDiameterMm: Double): Double {
        if (volumeCm3 <= 0.0 || filamentDiameterMm <= 0.0) return 0.0
        val radius = filamentDiameterMm / 2.0
        val areaMm2 = Math.PI * radius * radius
        return volumeCm3 * 1000.0 / areaMm2 / 1000.0
    }
}

/** Formato corto de medidas para la pantalla. */
object StlFormat {
    fun number(value: Double, decimals: Int = 2): String =
        String.format(Locale.getDefault(), "%.${decimals}f", value)

    fun size(bounds: MeshBounds): String = String.format(
        Locale.getDefault(),
        "%.2f × %.2f × %.2f mm",
        bounds.sizeX.toDouble(),
        bounds.sizeY.toDouble(),
        bounds.sizeZ.toDouble(),
    )
}
