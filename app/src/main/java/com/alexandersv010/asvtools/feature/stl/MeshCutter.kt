package com.alexandersv010.asvtools.feature.stl

import kotlin.math.roundToLong

enum class CutAxis(val index: Int) {
    X(0),
    Y(1),
    Z(2),
}

data class CutResult(
    val axis: CutAxis,
    val value: Double,
    val cap: Boolean,
    val negative: TriangleMesh?,
    val positive: TriangleMesh?,
)

/** Partición de puntos del plano de corte para coser el tapón. */
internal data class CutPointKey(val x: Long, val y: Long, val z: Long)

/**
 * Corte de una malla por un plano X, Y o Z.
 *
 * La mitad negativa queda en el lado ≤ valor del eje y la positiva en ≥ valor.
 * Si `cap` es true se cierra la cara del corte con un abanico plano desde el
 * centro de cada borde (sirve para huecos simples; no rellena formas cóncavas
 * complicadas).
 */
object MeshCutter {

    private const val EPS = 1e-6
    private const val SEGMENT_QUANT_MM = 1e-4

    fun cut(mesh: TriangleMesh, axis: CutAxis, value: Double, cap: Boolean = true): CutResult {
        val negative = FloatList(1024)
        val positive = FloatList(1024)
        val segments = mutableListOf<Segment>()
        val positions = mesh.positions
        val triangleCount = mesh.triangleCount
        val coordIndex = axis.index

        val p0 = DoubleArray(3)
        val p1 = DoubleArray(3)
        val p2 = DoubleArray(3)
        val d = DoubleArray(3)

        for (t in 0 until triangleCount) {
            val base = t * 9
            for (k in 0 until 3) {
                p0[k] = positions[base + k].toDouble()
                p1[k] = positions[base + 3 + k].toDouble()
                p2[k] = positions[base + 6 + k].toDouble()
            }
            d[0] = p0[coordIndex] - value
            d[1] = p1[coordIndex] - value
            d[2] = p2[coordIndex] - value
            var hasNegative = false
            var hasPositive = false
            for (k in 0 until 3) {
                if (d[k] < -EPS) hasNegative = true
                if (d[k] > EPS) hasPositive = true
            }

            if (!hasNegative && !hasPositive) {
                // Triángulo tumbado sobre el plano: se queda en la mitad positiva.
                addTriangle(positive, p0, p1, p2)
                continue
            }
            if (!hasPositive) {
                addTriangle(negative, p0, p1, p2)
                continue
            }
            if (!hasNegative) {
                addTriangle(positive, p0, p1, p2)
                continue
            }

            val negPoly = ArrayList<DoubleArray>(4)
            val posPoly = ArrayList<DoubleArray>(4)
            val onPlane = ArrayList<DoubleArray>(2)
            val crossings = ArrayList<DoubleArray>(2)

            for (i in 0 until 3) {
                val current = vertex(p0, p1, p2, i)
                val currentD = d[i]
                if (currentD <= EPS) negPoly += current
                if (currentD >= -EPS) posPoly += current
                if (currentD >= -EPS && currentD <= EPS) onPlane += current
            }
            for (i in 0 until 3) {
                val j = (i + 1) % 3
                if ((d[i] > EPS && d[j] < -EPS) || (d[i] < -EPS && d[j] > EPS)) {
                    val point = intersection(vertex(p0, p1, p2, i), vertex(p0, p1, p2, j), d[i], d[j])
                    negPoly += point
                    posPoly += point
                    crossings += point
                }
            }
            // Reordenar los polígonos: los vértices deben ir en el orden del
            // triángulo original (recorrido de aristas), no agrupados.
            val orderedNeg = clipPolygon(p0, p1, p2, d, keepNegative = true)
            val orderedPos = clipPolygon(p0, p1, p2, d, keepNegative = false)
            addPolygon(negative, orderedNeg)
            addPolygon(positive, orderedPos)

            val segmentPoints = ArrayList<DoubleArray>(2)
            onPlane.forEach { point -> if (segmentPoints.none { it near point }) segmentPoints += point }
            crossings.forEach { point -> if (segmentPoints.none { it near point }) segmentPoints += point }
            if (segmentPoints.size >= 2) {
                val a = segmentPoints[0]
                val b = segmentPoints[1]
                if (!(a near b)) segments += Segment(a, b)
            }
        }

        if (cap && segments.isNotEmpty()) {
            capSide(negative, segments, axis, desiredSign = 1.0)
            capSide(positive, segments, axis, desiredSign = -1.0)
        }

        return CutResult(
            axis = axis,
            value = value,
            cap = cap,
            negative = if (negative.size >= 9) TriangleMesh(negative.toArray()) else null,
            positive = if (positive.size >= 9) TriangleMesh(positive.toArray()) else null,
        )
    }

    private data class Segment(val a: DoubleArray, val b: DoubleArray)

    private infix fun DoubleArray.near(other: DoubleArray): Boolean {
        val dx = this[0] - other[0]
        val dy = this[1] - other[1]
        val dz = this[2] - other[2]
        return dx * dx + dy * dy + dz * dz <= 1e-12
    }

    private fun vertex(a: DoubleArray, b: DoubleArray, c: DoubleArray, index: Int): DoubleArray =
        when (index) {
            0 -> a
            1 -> b
            else -> c
        }

    private fun clipPolygon(
        a: DoubleArray,
        b: DoubleArray,
        c: DoubleArray,
        d: DoubleArray,
        keepNegative: Boolean,
    ): List<DoubleArray> {
        val points = listOf(a, b, c)
        val output = ArrayList<DoubleArray>(4)
        for (i in 0 until 3) {
            val j = (i + 1) % 3
            val di = if (keepNegative) d[i] else -d[i]
            val dj = if (keepNegative) d[j] else -d[j]
            if (di <= EPS) output += points[i]
            val crossesOut = di > EPS && dj < -EPS
            val crossesIn = di < -EPS && dj > EPS
            if (crossesOut || crossesIn) {
                output += intersection(points[i], points[j], d[i], d[j])
            }
        }
        // Quitar puntos repetidos seguidos.
        val cleaned = ArrayList<DoubleArray>(output.size)
        output.forEach { point ->
            if (cleaned.isEmpty() || !(cleaned.last() near point)) cleaned += point
        }
        if (cleaned.size > 1 && cleaned.first() near cleaned.last()) cleaned.removeAt(cleaned.size - 1)
        return cleaned
    }

    private fun intersection(
        from: DoubleArray,
        to: DoubleArray,
        dFrom: Double,
        dTo: Double,
    ): DoubleArray {
        val denominator = dFrom - dTo
        val t = if (kotlin.math.abs(denominator) < 1e-15) 0.0 else dFrom / denominator
        return doubleArrayOf(
            from[0] + (to[0] - from[0]) * t,
            from[1] + (to[1] - from[1]) * t,
            from[2] + (to[2] - from[2]) * t,
        )
    }

    private fun addPolygon(list: FloatList, polygon: List<DoubleArray>) {
        if (polygon.size < 3) return
        val first = polygon[0]
        for (i in 1 until polygon.size - 1) {
            val second = polygon[i]
            val third = polygon[i + 1]
            list.addTriangle(
                first[0].toFloat(), first[1].toFloat(), first[2].toFloat(),
                second[0].toFloat(), second[1].toFloat(), second[2].toFloat(),
                third[0].toFloat(), third[1].toFloat(), third[2].toFloat(),
            )
        }
    }

    private fun addTriangle(list: FloatList, a: DoubleArray, b: DoubleArray, c: DoubleArray) {
        list.addTriangle(
            a[0].toFloat(), a[1].toFloat(), a[2].toFloat(),
            b[0].toFloat(), b[1].toFloat(), b[2].toFloat(),
            c[0].toFloat(), c[1].toFloat(), c[2].toFloat(),
        )
    }

    private fun pointKey(point: DoubleArray): CutPointKey = CutPointKey(
        (point[0] / SEGMENT_QUANT_MM).roundToLong(),
        (point[1] / SEGMENT_QUANT_MM).roundToLong(),
        (point[2] / SEGMENT_QUANT_MM).roundToLong(),
    )

    private fun capSide(
        output: FloatList,
        segments: List<Segment>,
        axis: CutAxis,
        desiredSign: Double,
    ) {
        val keys = HashMap<CutPointKey, DoubleArray>()
        val adjacency = HashMap<CutPointKey, MutableList<Pair<CutPointKey, Segment>>>()
        val used = BooleanArray(segments.size)
        val segmentIndex = java.util.IdentityHashMap<Segment, Int>()
        segments.forEachIndexed { index, segment ->
            segmentIndex[segment] = index
            val keyA = pointKey(segment.a)
            val keyB = pointKey(segment.b)
            if (keyA == keyB) return@forEachIndexed
            keys.putIfAbsent(keyA, segment.a)
            keys.putIfAbsent(keyB, segment.b)
            adjacency.getOrPut(keyA) { mutableListOf() }.add(keyB to segment)
            adjacency.getOrPut(keyB) { mutableListOf() }.add(keyA to segment)
        }

        while (true) {
            val startPair = adjacency.entries.firstOrNull { entry ->
                entry.value.any { pair -> used[segmentIndex[pair.second] ?: 0].not() && segmentIndex.containsKey(pair.second) }
            } ?: break
            val start = startPair.key
            val loopKeys = mutableListOf<CutPointKey>()
            val loopPoints = mutableListOf<DoubleArray>()
            loopKeys += start
            loopPoints += keys.getValue(start)
            var current = start
            var closed = false
            val maxSteps = segments.size + 1
            var steps = 0
            while (steps++ < maxSteps) {
                val neighbours = adjacency[current] ?: break
                val nextPair = neighbours.firstOrNull { pair ->
                    val index = segmentIndex[pair.second]
                    index != null && !used[index]
                } ?: break
                val nextIndex = segmentIndex[nextPair.second]
                if (nextIndex != null) used[nextIndex] = true
                val nextKey = nextPair.first
                if (nextKey == start) {
                    closed = true
                    break
                }
                if (loopKeys.contains(nextKey)) break
                loopKeys += nextKey
                loopPoints += keys.getValue(nextKey)
                current = nextKey
            }
            if (!closed || loopPoints.size < 3) continue

            // Orientar el borde para que la cara del tapón mire hacia fuera.
            val normal = newell(loopPoints)
            val component = when (axis) {
                CutAxis.X -> normal[0]
                CutAxis.Y -> normal[1]
                CutAxis.Z -> normal[2]
            }
            val oriented = if (component * desiredSign >= 0.0) loopPoints else loopPoints.reversed()

            var cx = 0.0
            var cy = 0.0
            var cz = 0.0
            oriented.forEach { point ->
                cx += point[0]
                cy += point[1]
                cz += point[2]
            }
            val count = oriented.size
            cx /= count
            cy /= count
            cz /= count
            for (i in 0 until count) {
                val a = oriented[i]
                val b = oriented[(i + 1) % count]
                output.addTriangle(
                    a[0].toFloat(), a[1].toFloat(), a[2].toFloat(),
                    b[0].toFloat(), b[1].toFloat(), b[2].toFloat(),
                    cx.toFloat(), cy.toFloat(), cz.toFloat(),
                )
            }
        }
    }

    private fun newell(points: List<DoubleArray>): DoubleArray {
        var nx = 0.0
        var ny = 0.0
        var nz = 0.0
        for (i in points.indices) {
            val current = points[i]
            val next = points[(i + 1) % points.size]
            nx += (current[1] - next[1]) * (current[2] + next[2])
            ny += (current[2] - next[2]) * (current[0] + next[0])
            nz += (current[0] - next[0]) * (current[1] + next[1])
        }
        return doubleArrayOf(nx, ny, nz)
    }
}
