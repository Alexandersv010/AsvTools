package com.alexandersv010.asvtools.feature.stl.generators

import com.alexandersv010.asvtools.feature.stl.FloatList
import com.alexandersv010.asvtools.feature.stl.TriangleMesh

/**
 * Marcha de cubos propia, sin dependencias, para los campos de altura.
 *
 * Cada cubo de la rejilla se divide en 6 tetraedros alrededor de su diagonal
 * principal; las diagonales de las caras compartidas coinciden siempre entre
 * cubos vecinos, así que la superficie extraída es cerrada (watertight).
 * El campo debe ser continuo y positivo dentro del sólido; la superficie se
 * orienta con el gradiente para que las normales miren hacia fuera.
 */
object HeightMapMarchingCubes {

    // Tetraedros del cubo; los vértices se numeran x*4 + y*2 + z.
    private val TETRAHEDRA = arrayOf(
        intArrayOf(0, 1, 3, 7),
        intArrayOf(0, 1, 5, 7),
        intArrayOf(0, 2, 3, 7),
        intArrayOf(0, 2, 6, 7),
        intArrayOf(0, 4, 5, 7),
        intArrayOf(0, 4, 6, 7),
    )

    /**
     * Extrae la superficie de nivel 0 del campo `values`.
     * values se indexa como (x * ny + y) * nz + z.
     */
    fun extract(
        nx: Int,
        ny: Int,
        nz: Int,
        x0: Double,
        y0: Double,
        z0: Double,
        dx: Double,
        dy: Double,
        dz: Double,
        values: FloatArray,
        onProgress: (Float) -> Unit = {},
        shouldCancel: () -> Boolean = { false },
    ): TriangleMesh {
        require(nx >= 2 && ny >= 2 && nz >= 2) { "Rejilla demasiado pequeña" }
        require(values.size == nx * ny * nz) { "Campo con tamaño incorrecto" }
        val out = FloatList(nx * ny * 24)

        // Coordenadas de los 8 vértices de un cubo y valores escalares.
        val cx = DoubleArray(8)
        val cy = DoubleArray(8)
        val cz = DoubleArray(8)
        val cv = FloatArray(8)

        val px = DoubleArray(4)
        val py = DoubleArray(4)
        val pz = DoubleArray(4)
        val pv = FloatArray(4)
        // Puntos de intersección del tetraedro actual.
        val qx = DoubleArray(4)
        val qy = DoubleArray(4)
        val qz = DoubleArray(4)

        for (ix in 0 until nx - 1) {
            if (shouldCancel()) throw GenerationCancelledException()
            for (iy in 0 until ny - 1) {
                for (iz in 0 until nz - 1) {
                    for (corner in 0 until 8) {
                        val ox = (corner ushr 2) and 1
                        val oy = (corner ushr 1) and 1
                        val oz = corner and 1
                        cx[corner] = x0 + (ix + ox) * dx
                        cy[corner] = y0 + (iy + oy) * dy
                        cz[corner] = z0 + (iz + oz) * dz
                        cv[corner] = values[((ix + ox) * ny + (iy + oy)) * nz + (iz + oz)]
                    }
                    for (tetra in TETRAHEDRA) {
                        for (k in 0 until 4) {
                            val corner = tetra[k]
                            px[k] = cx[corner]
                            py[k] = cy[corner]
                            pz[k] = cz[corner]
                            pv[k] = cv[corner]
                        }
                        extractTetrahedron(px, py, pz, pv, qx, qy, qz, out)
                    }
                }
            }
            onProgress((ix + 1).toFloat() / (nx - 1).toFloat())
        }
        return TriangleMesh(out.toArray())
    }

    private fun extractTetrahedron(
        px: DoubleArray,
        py: DoubleArray,
        pz: DoubleArray,
        pv: FloatArray,
        qx: DoubleArray,
        qy: DoubleArray,
        qz: DoubleArray,
        out: FloatList,
    ) {
        var insideCount = 0
        for (k in 0 until 4) if (pv[k] > 0f) insideCount++
        if (insideCount == 0 || insideCount == 4) return

        // Gradiente del campo en el tetraedro (constante): M * grad = dv.
        val e1x = px[1] - px[0]; val e1y = py[1] - py[0]; val e1z = pz[1] - pz[0]
        val e2x = px[2] - px[0]; val e2y = py[2] - py[0]; val e2z = pz[2] - pz[0]
        val e3x = px[3] - px[0]; val e3y = py[3] - py[0]; val e3z = pz[3] - pz[0]
        val c23x = e2y * e3z - e2z * e3y
        val c23y = e2z * e3x - e2x * e3z
        val c23z = e2x * e3y - e2y * e3x
        val c31x = e3y * e1z - e3z * e1y
        val c31y = e3z * e1x - e3x * e1z
        val c31z = e3x * e1y - e3y * e1x
        val c12x = e1y * e2z - e1z * e2y
        val c12y = e1z * e2x - e1x * e2z
        val c12z = e1x * e2y - e1y * e2x
        val det = e1x * c23x + e1y * c23y + e1z * c23z
        if (kotlin.math.abs(det) < 1e-18) return
        val v1 = (pv[1] - pv[0]).toDouble()
        val v2 = (pv[2] - pv[0]).toDouble()
        val v3 = (pv[3] - pv[0]).toDouble()
        val gx = (v1 * c23x + v2 * c31x + v3 * c12x) / det
        val gy = (v1 * c23y + v2 * c31y + v3 * c12y) / det
        val gz = (v1 * c23z + v2 * c31z + v3 * c12z) / det
        if (gx == 0.0 && gy == 0.0 && gz == 0.0) return

        var qCount = 0
        if (insideCount == 1 || insideCount == 3) {
            // Un vértice de un lado y tres del otro: un triángulo.
            val lone = if (insideCount == 1) {
                (0 until 4).first { k -> pv[k] > 0f }
            } else {
                (0 until 4).first { k -> pv[k] <= 0f }
            }
            for (k in 0 until 4) {
                if (k == lone) continue
                edgePoint(px, py, pz, pv, lone, k, qx, qy, qz, qCount)
                qCount++
            }
            addOriented(out, qx, qy, qz, 0, 1, 2, gx, gy, gz)
        } else {
            // Dos dentro y dos fuera: un cuadrilátero.
            val inside = IntArray(2)
            val outside = IntArray(2)
            var ii = 0
            var oi = 0
            for (k in 0 until 4) {
                if (pv[k] > 0f) inside[ii++] = k else outside[oi++] = k
            }
            edgePoint(px, py, pz, pv, inside[0], outside[0], qx, qy, qz, 0)
            edgePoint(px, py, pz, pv, inside[1], outside[0], qx, qy, qz, 1)
            edgePoint(px, py, pz, pv, inside[1], outside[1], qx, qy, qz, 2)
            edgePoint(px, py, pz, pv, inside[0], outside[1], qx, qy, qz, 3)
            addOriented(out, qx, qy, qz, 0, 1, 2, gx, gy, gz)
            addOriented(out, qx, qy, qz, 0, 2, 3, gx, gy, gz)
        }
    }

    private fun edgePoint(
        px: DoubleArray,
        py: DoubleArray,
        pz: DoubleArray,
        pv: FloatArray,
        first: Int,
        second: Int,
        qx: DoubleArray,
        qy: DoubleArray,
        qz: DoubleArray,
        slot: Int,
    ) {
        val inside = if (pv[first] > 0f) first else second
        val outside = if (inside == first) second else first
        val vi = pv[inside].toDouble()
        val vo = pv[outside].toDouble()
        val denominator = vi - vo
        val t = if (denominator <= 1e-12) 0.5 else (vi / denominator).coerceIn(0.0, 1.0)
        qx[slot] = px[inside] + (px[outside] - px[inside]) * t
        qy[slot] = py[inside] + (py[outside] - py[inside]) * t
        qz[slot] = pz[inside] + (pz[outside] - pz[inside]) * t
    }

    private fun addOriented(
        out: FloatList,
        qx: DoubleArray,
        qy: DoubleArray,
        qz: DoubleArray,
        ia: Int,
        ib: Int,
        ic: Int,
        gx: Double,
        gy: Double,
        gz: Double,
    ) {
        val abx = qx[ib] - qx[ia]
        val aby = qy[ib] - qy[ia]
        val abz = qz[ib] - qz[ia]
        val acx = qx[ic] - qx[ia]
        val acy = qy[ic] - qy[ia]
        val acz = qz[ic] - qz[ia]
        val nx = aby * acz - abz * acy
        val ny = abz * acx - abx * acz
        val nz = abx * acy - aby * acx
        val lengthSq = nx * nx + ny * ny + nz * nz
        if (lengthSq < 1e-24) return
        val dot = nx * gx + ny * gy + nz * gz
        // La normal debe apuntar hacia donde el campo disminuye (hacia fuera).
        if (dot > 0.0) {
            out.addTriangle(
                qx[ia].toFloat(), qy[ia].toFloat(), qz[ia].toFloat(),
                qx[ic].toFloat(), qy[ic].toFloat(), qz[ic].toFloat(),
                qx[ib].toFloat(), qy[ib].toFloat(), qz[ib].toFloat(),
            )
        } else {
            out.addTriangle(
                qx[ia].toFloat(), qy[ia].toFloat(), qz[ia].toFloat(),
                qx[ib].toFloat(), qy[ib].toFloat(), qz[ib].toFloat(),
                qx[ic].toFloat(), qy[ic].toFloat(), qz[ic].toFloat(),
            )
        }
    }
}
