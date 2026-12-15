package com.alexandersv010.asvtools.feature.stl.generators

import com.alexandersv010.asvtools.feature.stl.FloatList
import com.alexandersv010.asvtools.feature.stl.TriangleMesh
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Punto 2D en milímetros para los perfiles que se extruyen. */
data class Point2(val x: Double, val y: Double)

/** Se lanza cuando el usuario cancela un generador en curso. */
class GenerationCancelledException : Exception("Generación cancelada")

/**
 * Generador de mallas común a todos los generadores de STL de la pieza 4.
 *
 * No usa Android ni librerías externas: trabaja con triángulos sueltos y
 * devuelve siempre mallas cerradas con las normales hacia fuera. Comparte
 * los mismos vértices por coordenada y evita triángulos degenerados.
 */
object MeshBuilders {

    fun box(
        width: Double,
        depth: Double,
        height: Double,
        minX: Double = -width / 2.0,
        minY: Double = -depth / 2.0,
        z0: Double = 0.0,
    ): TriangleMesh {
        val list = FloatList(36)
        val x0 = minX
        val x1 = minX + width
        val y0 = minY
        val y1 = minY + depth
        val z1 = z0 + height
        // Cara inferior (-Z).
        list.addTriangle(x0.toFloat(), y0.toFloat(), z0.toFloat(), x0.toFloat(), y1.toFloat(), z0.toFloat(), x1.toFloat(), y1.toFloat(), z0.toFloat())
        list.addTriangle(x0.toFloat(), y0.toFloat(), z0.toFloat(), x1.toFloat(), y1.toFloat(), z0.toFloat(), x1.toFloat(), y0.toFloat(), z0.toFloat())
        // Cara superior (+Z).
        list.addTriangle(x0.toFloat(), y0.toFloat(), z1.toFloat(), x1.toFloat(), y0.toFloat(), z1.toFloat(), x1.toFloat(), y1.toFloat(), z1.toFloat())
        list.addTriangle(x0.toFloat(), y0.toFloat(), z1.toFloat(), x1.toFloat(), y1.toFloat(), z1.toFloat(), x0.toFloat(), y1.toFloat(), z1.toFloat())
        // Caras laterales.
        list.addTriangle(x0.toFloat(), y0.toFloat(), z0.toFloat(), x1.toFloat(), y0.toFloat(), z0.toFloat(), x1.toFloat(), y0.toFloat(), z1.toFloat())
        list.addTriangle(x0.toFloat(), y0.toFloat(), z0.toFloat(), x1.toFloat(), y0.toFloat(), z1.toFloat(), x0.toFloat(), y0.toFloat(), z1.toFloat())

        list.addTriangle(x0.toFloat(), y1.toFloat(), z0.toFloat(), x0.toFloat(), y1.toFloat(), z1.toFloat(), x1.toFloat(), y1.toFloat(), z1.toFloat())
        list.addTriangle(x0.toFloat(), y1.toFloat(), z0.toFloat(), x1.toFloat(), y1.toFloat(), z1.toFloat(), x1.toFloat(), y1.toFloat(), z0.toFloat())

        list.addTriangle(x0.toFloat(), y0.toFloat(), z0.toFloat(), x0.toFloat(), y0.toFloat(), z1.toFloat(), x0.toFloat(), y1.toFloat(), z1.toFloat())
        list.addTriangle(x0.toFloat(), y0.toFloat(), z0.toFloat(), x0.toFloat(), y1.toFloat(), z1.toFloat(), x0.toFloat(), y1.toFloat(), z0.toFloat())

        list.addTriangle(x1.toFloat(), y0.toFloat(), z0.toFloat(), x1.toFloat(), y1.toFloat(), z0.toFloat(), x1.toFloat(), y1.toFloat(), z1.toFloat())
        list.addTriangle(x1.toFloat(), y0.toFloat(), z0.toFloat(), x1.toFloat(), y1.toFloat(), z1.toFloat(), x1.toFloat(), y0.toFloat(), z1.toFloat())
        return TriangleMesh(list.toArray())
    }

    /**
     * Sólido de alturas por celdas (estilo vóxel): cada celda es un prisma de
     * `0..altura`; las celdas con altura 0 no existen. Sirve para siluetas,
     * QR en relieve y organizadores. Las coordenadas xs e ys están en mm y
     * deben ser crecientes; heights va indexado como ix * (ys.size - 1) + iy.
     */
    fun steppedSolid(
        xs: DoubleArray,
        ys: DoubleArray,
        heights: FloatArray,
    ): TriangleMesh {
        val nx = xs.size - 1
        val ny = ys.size - 1
        require(nx >= 1 && ny >= 1) { "Rejilla vacía" }
        require(heights.size == nx * ny) { "Alturas con tamaño incorrecto" }
        val list = FloatList(max(256, nx * ny * 24))
        fun h(ix: Int, iy: Int): Float =
            if (ix in 0 until nx && iy in 0 until ny) heights[ix * ny + iy] else 0f

        // Tapas superior e inferior de cada celda con altura.
        for (ix in 0 until nx) {
            val x0 = xs[ix].toFloat()
            val x1 = xs[ix + 1].toFloat()
            for (iy in 0 until ny) {
                val z = heights[ix * ny + iy]
                if (z <= 0f) continue
                val y0 = ys[iy].toFloat()
                val y1 = ys[iy + 1].toFloat()
                // Tapa superior (+Z).
                list.addTriangle(x0, y0, z, x1, y0, z, x1, y1, z)
                list.addTriangle(x0, y0, z, x1, y1, z, x0, y1, z)
                // Tapa inferior (-Z).
                list.addTriangle(x0, y0, 0f, x0, y1, 0f, x1, y1, 0f)
                list.addTriangle(x0, y0, 0f, x1, y1, 0f, x1, y0, 0f)
            }
        }

        // Alturas de las celdas que rodean cada vértice de la rejilla. Las
        // paredes verticales se parten en esos niveles para no dejar
        // uniones en T entre celdas de distinta altura.
        val vertexLevels = Array((nx + 1) * (ny + 1)) { index ->
            val vx = index / (ny + 1)
            val vy = index % (ny + 1)
            val values = ArrayList<Float>(4)
            for (cx in (vx - 1)..vx) {
                if (cx < 0 || cx >= nx) continue
                for (cy in (vy - 1)..vy) {
                    if (cy < 0 || cy >= ny) continue
                    values += h(cx, cy)
                }
            }
            values.sort()
            val unique = ArrayList<Float>(values.size)
            for (value in values) {
                if (unique.isEmpty() || abs(unique.last() - value) > 1e-6f) unique += value
            }
            unique.toFloatArray()
        }
        fun chain(vx: Int, vy: Int, low: Float, high: Float): FloatArray {
            val levels = vertexLevels[vx * (ny + 1) + vy]
            val result = ArrayList<Float>(levels.size + 2)
            result += low
            for (value in levels) {
                if (value > low + 1e-6f && value < high - 1e-6f) result += value
            }
            result += high
            return result.toFloatArray()
        }

        // Paredes paralelas al eje X (líneas y = ys[j]).
        for (j in 0..ny) {
            val y = ys[j].toFloat()
            for (ix in 0 until nx) {
                val below = if (j > 0) h(ix, j - 1) else 0f
                val above = if (j < ny) h(ix, j) else 0f
                val low = min(below, above)
                val high = max(below, above)
                if (high <= low + 1e-6f) continue
                val signY = if (above > below) -1f else 1f
                val left = chain(ix, j, low, high)
                val right = chain(ix + 1, j, low, high)
                addWallStripX(list, xs[ix].toFloat(), xs[ix + 1].toFloat(), y, left, right, signY)
            }
        }

        // Paredes paralelas al eje Y (líneas x = xs[i]).
        for (i in 0..nx) {
            val x = xs[i].toFloat()
            for (iy in 0 until ny) {
                val west = if (i > 0) h(i - 1, iy) else 0f
                val east = if (i < nx) h(i, iy) else 0f
                val low = min(west, east)
                val high = max(west, east)
                if (high <= low + 1e-6f) continue
                val signX = if (east > west) -1f else 1f
                val left = chain(i, iy, low, high)
                val right = chain(i, iy + 1, low, high)
                addWallStripY(list, x, ys[iy].toFloat(), ys[iy + 1].toFloat(), left, right, signX)
            }
        }
        return ensureOutward(TriangleMesh(list.toArray()))
    }

    private fun addWallStripX(
        list: FloatList,
        x0: Float,
        x1: Float,
        y: Float,
        leftLevels: FloatArray,
        rightLevels: FloatArray,
        signY: Float,
    ) {
        var i = 0
        var j = 0
        while (i < leftLevels.size - 1 || j < rightLevels.size - 1) {
            val advanceLeft = if (i == leftLevels.size - 1) {
                false
            } else if (j == rightLevels.size - 1) {
                true
            } else {
                leftLevels[i + 1] <= rightLevels[j + 1]
            }
            val az = leftLevels[i]
            val bz = rightLevels[j]
            if (advanceLeft) {
                val cz = leftLevels[i + 1]
                emitWallTriangle(list, x0, y, az, x1, y, bz, x0, y, cz, 0f, signY, 0f)
                i++
            } else {
                val cz = rightLevels[j + 1]
                emitWallTriangle(list, x0, y, az, x1, y, bz, x1, y, cz, 0f, signY, 0f)
                j++
            }
        }
    }

    private fun addWallStripY(
        list: FloatList,
        x: Float,
        y0: Float,
        y1: Float,
        leftLevels: FloatArray,
        rightLevels: FloatArray,
        signX: Float,
    ) {
        var i = 0
        var j = 0
        while (i < leftLevels.size - 1 || j < rightLevels.size - 1) {
            val advanceLeft = if (i == leftLevels.size - 1) {
                false
            } else if (j == rightLevels.size - 1) {
                true
            } else {
                leftLevels[i + 1] <= rightLevels[j + 1]
            }
            val az = leftLevels[i]
            val bz = rightLevels[j]
            if (advanceLeft) {
                val cz = leftLevels[i + 1]
                emitWallTriangle(list, x, y0, az, x, y1, bz, x, y0, cz, signX, 0f, 0f)
                i++
            } else {
                val cz = rightLevels[j + 1]
                emitWallTriangle(list, x, y0, az, x, y1, bz, x, y1, cz, signX, 0f, 0f)
                j++
            }
        }
    }

    private fun emitWallTriangle(
        list: FloatList,
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        nx: Float, ny: Float, nz: Float,
    ) {
        val e1x = bx - ax; val e1y = by - ay; val e1z = bz - az
        val e2x = cx - ax; val e2y = cy - ay; val e2z = cz - az
        val tx = e1y * e2z - e1z * e2y
        val ty = e1z * e2x - e1x * e2z
        val tz = e1x * e2y - e1y * e2x
        val dot = tx * nx + ty * ny + tz * nz
        if (dot >= 0f) {
            list.addTriangle(ax, ay, az, bx, by, bz, cx, cy, cz)
        } else {
            list.addTriangle(ax, ay, az, cx, cy, cz, bx, by, bz)
        }
    }

    /**
     * Sólido de campo de alturas continuo: superficie superior con
     * (cols+1) × (rows+1) vértices, base plana en Z=0 y paredes laterales.
     * heights va indexado como ix * (rows + 1) + iy. Centrado en X/Y.
     */
    fun heightFieldSolid(
        cols: Int,
        rows: Int,
        widthMm: Double,
        depthMm: Double,
        heights: FloatArray,
    ): TriangleMesh {
        require(cols >= 1 && rows >= 1) { "Rejilla vacía" }
        require(heights.size == (cols + 1) * (rows + 1)) { "Alturas con tamaño incorrecto" }
        val list = FloatList(max(256, cols * rows * 24))
        val dx = widthMm / cols
        val dy = depthMm / rows
        fun x(ix: Int): Float = (-widthMm / 2.0 + ix * dx).toFloat()
        fun y(iy: Int): Float = (-depthMm / 2.0 + iy * dy).toFloat()
        fun h(ix: Int, iy: Int): Float = heights[ix * (rows + 1) + iy]

        for (ix in 0 until cols) {
            for (iy in 0 until rows) {
                val x0 = x(ix)
                val x1 = x(ix + 1)
                val y0 = y(iy)
                val y1 = y(iy + 1)
                // Superficie superior.
                list.addTriangle(x0, y0, h(ix, iy), x1, y0, h(ix + 1, iy), x1, y1, h(ix + 1, iy + 1))
                list.addTriangle(x0, y0, h(ix, iy), x1, y1, h(ix + 1, iy + 1), x0, y1, h(ix, iy + 1))
                // Base plana en Z=0.
                list.addTriangle(x0, y0, 0f, x0, y1, 0f, x1, y1, 0f)
                list.addTriangle(x0, y0, 0f, x1, y1, 0f, x1, y0, 0f)
            }
        }
        // Pared frontal (Y mínima, normal -Y).
        for (ix in 0 until cols) {
            val x0 = x(ix)
            val x1 = x(ix + 1)
            val y0 = y(0)
            val ta = h(ix, 0)
            val tb = h(ix + 1, 0)
            list.addTriangle(x0, y0, ta, x0, y0, 0f, x1, y0, 0f)
            list.addTriangle(x0, y0, ta, x1, y0, 0f, x1, y0, tb)
        }
        // Pared trasera (Y máxima, normal +Y).
        for (ix in 0 until cols) {
            val x0 = x(ix)
            val x1 = x(ix + 1)
            val y1 = y(rows)
            val ta = h(ix, rows)
            val tb = h(ix + 1, rows)
            list.addTriangle(x0, y1, ta, x1, y1, tb, x1, y1, 0f)
            list.addTriangle(x0, y1, ta, x1, y1, 0f, x0, y1, 0f)
        }
        // Pared izquierda (X mínima, normal -X).
        for (iy in 0 until rows) {
            val x0 = x(0)
            val y0 = y(iy)
            val y1 = y(iy + 1)
            val ta = h(0, iy)
            val tb = h(0, iy + 1)
            list.addTriangle(x0, y0, ta, x0, y1, 0f, x0, y0, 0f)
            list.addTriangle(x0, y0, ta, x0, y1, tb, x0, y1, 0f)
        }
        // Pared derecha (X máxima, normal +X).
        for (iy in 0 until rows) {
            val x1 = x(cols)
            val y0 = y(iy)
            val y1 = y(iy + 1)
            val ta = h(cols, iy)
            val tb = h(cols, iy + 1)
            list.addTriangle(x1, y0, ta, x1, y0, 0f, x1, y1, 0f)
            list.addTriangle(x1, y0, ta, x1, y1, 0f, x1, y1, tb)
        }
        return ensureOutward(TriangleMesh(list.toArray()))
    }

    /** Prisma macizo a partir de un polígono simple en X/Y (centrado o no), de z=0 a height. */
    fun prismSolid(polygon: List<Point2>, height: Double): TriangleMesh {
        val points = normalizedCcw(polygon)
        val tris = triangulate(points)
        val list = FloatList(tris.size * 18 + points.size * 18)
        val z0 = 0f
        val z1 = height.toFloat()
        // Tapa inferior (-Z).
        for (tri in tris) {
            val a = points[tri[0]]
            val b = points[tri[1]]
            val c = points[tri[2]]
            list.addTriangle(a.x.toFloat(), a.y.toFloat(), z0, c.x.toFloat(), c.y.toFloat(), z0, b.x.toFloat(), b.y.toFloat(), z0)
        }
        // Tapa superior (+Z).
        for (tri in tris) {
            val a = points[tri[0]]
            val b = points[tri[1]]
            val c = points[tri[2]]
            list.addTriangle(a.x.toFloat(), a.y.toFloat(), z1, b.x.toFloat(), b.y.toFloat(), z1, c.x.toFloat(), c.y.toFloat(), z1)
        }
        // Laterales.
        val n = points.size
        for (i in 0 until n) {
            val a = points[i]
            val b = points[(i + 1) % n]
            list.addTriangle(a.x.toFloat(), a.y.toFloat(), z0, b.x.toFloat(), b.y.toFloat(), z0, b.x.toFloat(), b.y.toFloat(), z1)
            list.addTriangle(a.x.toFloat(), a.y.toFloat(), z0, b.x.toFloat(), b.y.toFloat(), z1, a.x.toFloat(), a.y.toFloat(), z1)
        }
        return ensureOutward(TriangleMesh(list.toArray()))
    }

    /**
     * Contenedor: polígono exterior e interior con el mismo número de puntos.
     * Fondo macizo de `floor` mm, paredes hasta `height` y cavidad abierta arriba.
     */
    fun containerRing(
        outer: List<Point2>,
        inner: List<Point2>,
        height: Double,
        floor: Double,
    ): TriangleMesh {
        require(outer.size == inner.size && outer.size >= 3) { "Perfiles incompatibles" }
        val n = outer.size
        val list = FloatList(n * 96)
        val zTop = height.toFloat()
        val zFloor = floor.toFloat()
        val outerCx = outer.sumOf { it.x } / n
        val outerCy = outer.sumOf { it.y } / n
        val innerCx = inner.sumOf { it.x } / n
        val innerCy = inner.sumOf { it.y } / n

        // Fondo exterior (-Z).
        for (i in 0 until n) {
            val a = outer[i]
            val b = outer[(i + 1) % n]
            list.addTriangle(outerCx.toFloat(), outerCy.toFloat(), 0f, b.x.toFloat(), b.y.toFloat(), 0f, a.x.toFloat(), a.y.toFloat(), 0f)
        }
        // Suelo de la cavidad (+Z).
        for (i in 0 until n) {
            val a = inner[i]
            val b = inner[(i + 1) % n]
            list.addTriangle(innerCx.toFloat(), innerCy.toFloat(), zFloor, a.x.toFloat(), a.y.toFloat(), zFloor, b.x.toFloat(), b.y.toFloat(), zFloor)
        }
        for (i in 0 until n) {
            val oa = outer[i]
            val ob = outer[(i + 1) % n]
            val ia = inner[i]
            val ib = inner[(i + 1) % n]
            // Pared exterior (de z=0 a z=height, normal hacia fuera).
            list.addTriangle(oa.x.toFloat(), oa.y.toFloat(), 0f, ob.x.toFloat(), ob.y.toFloat(), 0f, ob.x.toFloat(), ob.y.toFloat(), zTop)
            list.addTriangle(oa.x.toFloat(), oa.y.toFloat(), 0f, ob.x.toFloat(), ob.y.toFloat(), zTop, oa.x.toFloat(), oa.y.toFloat(), zTop)
            // Pared interior (de z=floor a z=height, normal hacia la cavidad).
            list.addTriangle(ia.x.toFloat(), ia.y.toFloat(), zFloor, ib.x.toFloat(), ib.y.toFloat(), zTop, ib.x.toFloat(), ib.y.toFloat(), zFloor)
            list.addTriangle(ia.x.toFloat(), ia.y.toFloat(), zFloor, ia.x.toFloat(), ia.y.toFloat(), zTop, ib.x.toFloat(), ib.y.toFloat(), zTop)
            // Borde superior (+Z).
            list.addTriangle(oa.x.toFloat(), oa.y.toFloat(), zTop, ob.x.toFloat(), ob.y.toFloat(), zTop, ib.x.toFloat(), ib.y.toFloat(), zTop)
            list.addTriangle(oa.x.toFloat(), oa.y.toFloat(), zTop, ib.x.toFloat(), ib.y.toFloat(), zTop, ia.x.toFloat(), ia.y.toFloat(), zTop)
        }
        return ensureOutward(TriangleMesh(list.toArray()))
    }

    /**
     * Tubo o arandela: pared exterior y agujero pasante. Si inner es null
     * devuelve un prisma macizo. Ambos perfiles deben tener el mismo tamaño.
     */
    fun tubeSolid(
        outer: List<Point2>,
        inner: List<Point2>?,
        height: Double,
    ): TriangleMesh {
        if (inner == null) return prismSolid(outer, height)
        require(outer.size == inner.size && outer.size >= 3) { "Perfiles incompatibles" }
        val n = outer.size
        val list = FloatList(n * 96)
        val zTop = height.toFloat()
        // Anillo inferior (-Z).
        for (i in 0 until n) {
            val oa = outer[i]
            val ob = outer[(i + 1) % n]
            val ia = inner[i]
            val ib = inner[(i + 1) % n]
            list.addTriangle(oa.x.toFloat(), oa.y.toFloat(), 0f, ib.x.toFloat(), ib.y.toFloat(), 0f, ob.x.toFloat(), ob.y.toFloat(), 0f)
            list.addTriangle(oa.x.toFloat(), oa.y.toFloat(), 0f, ia.x.toFloat(), ia.y.toFloat(), 0f, ib.x.toFloat(), ib.y.toFloat(), 0f)
        }
        for (i in 0 until n) {
            val oa = outer[i]
            val ob = outer[(i + 1) % n]
            val ia = inner[i]
            val ib = inner[(i + 1) % n]
            // Exterior.
            list.addTriangle(oa.x.toFloat(), oa.y.toFloat(), 0f, ob.x.toFloat(), ob.y.toFloat(), 0f, ob.x.toFloat(), ob.y.toFloat(), zTop)
            list.addTriangle(oa.x.toFloat(), oa.y.toFloat(), 0f, ob.x.toFloat(), ob.y.toFloat(), zTop, oa.x.toFloat(), oa.y.toFloat(), zTop)
            // Agujero (normal hacia dentro del tubo).
            list.addTriangle(ia.x.toFloat(), ia.y.toFloat(), 0f, ib.x.toFloat(), ib.y.toFloat(), zTop, ib.x.toFloat(), ib.y.toFloat(), 0f)
            list.addTriangle(ia.x.toFloat(), ia.y.toFloat(), 0f, ia.x.toFloat(), ia.y.toFloat(), zTop, ib.x.toFloat(), ib.y.toFloat(), zTop)
            // Anillo superior (+Z).
            list.addTriangle(oa.x.toFloat(), oa.y.toFloat(), zTop, ob.x.toFloat(), ob.y.toFloat(), zTop, ib.x.toFloat(), ib.y.toFloat(), zTop)
            list.addTriangle(oa.x.toFloat(), oa.y.toFloat(), zTop, ib.x.toFloat(), ib.y.toFloat(), zTop, ia.x.toFloat(), ia.y.toFloat(), zTop)
        }
        return ensureOutward(TriangleMesh(list.toArray()))
    }

    /**
     * Extruye un polígono simple del plano Y/Z (puntos en (y, z)) a lo largo de X.
     * Se usa para el soporte en L.
     */
    fun extrudeYZ(polygonYZ: List<Point2>, x0: Double, x1: Double): TriangleMesh {
        val points = normalizedCcw(polygonYZ)
        val tris = triangulate(points)
        val list = FloatList(tris.size * 18 + points.size * 18)
        val xa = x0.toFloat()
        val xb = x1.toFloat()
        // Tapa en x1 (+X, normales +X): orden CCW en (y,z).
        for (tri in tris) {
            val a = points[tri[0]]
            val b = points[tri[1]]
            val c = points[tri[2]]
            list.addTriangle(xb, a.x.toFloat(), a.y.toFloat(), xb, b.x.toFloat(), b.y.toFloat(), xb, c.x.toFloat(), c.y.toFloat())
        }
        // Tapa en x0 (-X): orden inverso.
        for (tri in tris) {
            val a = points[tri[0]]
            val b = points[tri[1]]
            val c = points[tri[2]]
            list.addTriangle(xa, a.x.toFloat(), a.y.toFloat(), xa, c.x.toFloat(), c.y.toFloat(), xa, b.x.toFloat(), b.y.toFloat())
        }
        val n = points.size
        for (i in 0 until n) {
            val a = points[i]
            val b = points[(i + 1) % n]
            list.addTriangle(xa, a.x.toFloat(), a.y.toFloat(), xa, b.x.toFloat(), b.y.toFloat(), xb, b.x.toFloat(), b.y.toFloat())
            list.addTriangle(xa, a.x.toFloat(), a.y.toFloat(), xb, b.x.toFloat(), b.y.toFloat(), xb, a.x.toFloat(), a.y.toFloat())
        }
        return ensureOutward(TriangleMesh(list.toArray()))
    }

    fun circlePolygon(radius: Double, segments: Int = 48): List<Point2> {
        val count = segments.coerceAtLeast(4)
        return List(count) { index ->
            val angle = 2.0 * PI * index / count
            Point2(radius * cos(angle), radius * sin(angle))
        }
    }

    /**
     * Rectángulo redondeado centrado en el origen, en sentido antihorario.
     * radius se limita a un mínimo de 0,01 mm para que los puntos de cada
     * esquina no se repitan; con radios pequeños el efecto es despreciable.
     */
    fun roundedRectPolygon(
        width: Double,
        depth: Double,
        radius: Double,
        segmentsPerCorner: Int = 4,
    ): List<Point2> {
        val hx = width / 2.0
        val hy = depth / 2.0
        val r = radius.coerceIn(0.01, min(hx, hy))
        val segments = segmentsPerCorner.coerceAtLeast(1)
        val points = ArrayList<Point2>(4 * (segments + 1))
        // Esquinas en orden antihorario: superior derecha, superior izquierda,
        // inferior izquierda y inferior derecha.
        val corners = listOf(
            Triple(hx - r, hy - r, 0.0),
            Triple(-hx + r, hy - r, PI / 2.0),
            Triple(-hx + r, -hy + r, PI),
            Triple(hx - r, -hy + r, 3.0 * PI / 2.0),
        )
        for ((cx, cy, start) in corners) {
            for (k in 0..segments) {
                val angle = start + (PI / 2.0) * k / segments
                points += Point2(cx + r * cos(angle), cy + r * sin(angle))
            }
        }
        return points
    }

    /** Nombre interno para reutilizar el mismo perfil redondeado en cajas y tubos. */
    fun roundRect(
        width: Double,
        depth: Double,
        radius: Double,
        segmentsPerCorner: Int = 4,
    ): List<Point2> = roundedRectPolygon(width, depth, radius, segmentsPerCorner)

    /** Invierte la malla completa si su volumen firmado es negativo. */
    fun ensureOutward(mesh: TriangleMesh): TriangleMesh {
        val p = mesh.positions
        var signed = 0.0
        var i = 0
        while (i + 8 < p.size) {
            val ax = p[i].toDouble()
            val ay = p[i + 1].toDouble()
            val az = p[i + 2].toDouble()
            val bx = p[i + 3].toDouble()
            val by = p[i + 4].toDouble()
            val bz = p[i + 5].toDouble()
            val cx = p[i + 6].toDouble()
            val cy = p[i + 7].toDouble()
            val cz = p[i + 8].toDouble()
            signed += ax * (by * cz - bz * cy) - ay * (bx * cz - bz * cx) + az * (bx * cy - by * cx)
            i += 9
        }
        if (signed >= 0.0) return mesh
        val flipped = FloatArray(p.size)
        var t = 0
        while (t + 8 < p.size) {
            // Se intercambian el segundo y el tercer vértice.
            flipped[t] = p[t]
            flipped[t + 1] = p[t + 1]
            flipped[t + 2] = p[t + 2]
            flipped[t + 3] = p[t + 6]
            flipped[t + 4] = p[t + 7]
            flipped[t + 5] = p[t + 8]
            flipped[t + 6] = p[t + 3]
            flipped[t + 7] = p[t + 4]
            flipped[t + 8] = p[t + 5]
            t += 9
        }
        return TriangleMesh(flipped)
    }

    /** Centroide y comprobación de área para un polígono simple. */
    fun signedArea(polygon: List<Point2>): Double {
        var sum = 0.0
        val n = polygon.size
        for (i in 0 until n) {
            val a = polygon[i]
            val b = polygon[(i + 1) % n]
            sum += a.x * b.y - b.x * a.y
        }
        return sum / 2.0
    }

    private fun normalizedCcw(polygon: List<Point2>): List<Point2> {
        require(polygon.size >= 3) { "Polígono con menos de 3 puntos" }
        return if (signedArea(polygon) < 0.0) polygon.reversed() else polygon
    }

    /** Triangulación por orejas para polígonos simples en sentido antihorario. */
    internal fun triangulate(polygon: List<Point2>): List<IntArray> {
        val n = polygon.size
        val result = ArrayList<IntArray>(max(1, n - 2))
        if (n < 3) return result
        val indices = MutableList(n) { it }
        var guard = 0
        while (indices.size > 3 && guard < n * n + 16) {
            guard++
            var clipped = false
            for (i in indices.indices) {
                val prevIndex = indices[(i + indices.size - 1) % indices.size]
                val currentIndex = indices[i]
                val nextIndex = indices[(i + 1) % indices.size]
                val a = polygon[prevIndex]
                val b = polygon[currentIndex]
                val c = polygon[nextIndex]
                val cross = cross(a, b, c)
                if (cross <= 1e-12) continue
                var contains = false
                for (j in indices.indices) {
                    val candidate = indices[j]
                    if (candidate == prevIndex || candidate == currentIndex || candidate == nextIndex) continue
                    if (pointInTriangle(polygon[candidate], a, b, c)) {
                        contains = true
                        break
                    }
                }
                if (contains) continue
                result += intArrayOf(prevIndex, currentIndex, nextIndex)
                indices.removeAt(i)
                clipped = true
                break
            }
            if (!clipped) break
        }
        if (indices.size == 3) {
            result += intArrayOf(indices[0], indices[1], indices[2])
        }
        return result
    }

    private fun cross(a: Point2, b: Point2, c: Point2): Double =
        (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)

    private fun pointInTriangle(p: Point2, a: Point2, b: Point2, c: Point2): Boolean {
        val d1 = cross(a, b, p)
        val d2 = cross(b, c, p)
        val d3 = cross(c, a, p)
        val hasNegative = d1 < -1e-12 || d2 < -1e-12 || d3 < -1e-12
        val hasPositive = d1 > 1e-12 || d2 > 1e-12 || d3 > 1e-12
        return !(hasNegative && hasPositive)
    }
}
