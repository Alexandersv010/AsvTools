package com.alexandersv010.asvtools.feature.stl

import java.io.ByteArrayOutputStream
import java.io.OutputStream

/** Mallas de prueba: cubos de 20 mm cerrados, abiertos e invertidos. */
object StlTestMeshes {

    private val faces = listOf(
        // +X
        intArrayOf(1, 2, 6), intArrayOf(1, 6, 5),
        // -X
        intArrayOf(0, 7, 3), intArrayOf(0, 4, 7),
        // +Y
        intArrayOf(3, 6, 2), intArrayOf(3, 7, 6),
        // -Y
        intArrayOf(0, 1, 5), intArrayOf(0, 5, 4),
        // +Z (índices 8 y 9)
        intArrayOf(4, 5, 6), intArrayOf(4, 6, 7),
        // -Z
        intArrayOf(0, 3, 2), intArrayOf(0, 2, 1),
    )

    fun cube(size: Float = 20f, center: Boolean = true): TriangleMesh {
        val half = size / 2f
        val offset = if (center) 0f else half
        val coordinates = floatArrayOf(
            -half, -half, -half,
            half, -half, -half,
            half, half, -half,
            -half, half, -half,
            -half, -half, half,
            half, -half, half,
            half, half, half,
            -half, half, half,
        )
        val output = FloatList(faces.size * 9)
        faces.forEach { face ->
            face.forEach { index ->
                output.add(
                    coordinates[index * 3] + offset,
                    coordinates[index * 3 + 1] + offset,
                    coordinates[index * 3 + 2] + offset,
                )
            }
        }
        return TriangleMesh(output.toArray())
    }

    /** Cubo sin la cara superior (+Z): 10 triángulos y 4 bordes abiertos. */
    fun openCube(size: Float = 20f, center: Boolean = true): TriangleMesh {
        val full = cube(size, center).positions
        val output = FloatArray(10 * 9)
        full.copyInto(output, 0, 0, 8 * 9)
        full.copyInto(output, 8 * 9, 10 * 9, 12 * 9)
        return TriangleMesh(output)
    }

    fun invertedCube(size: Float = 20f, center: Boolean = true): TriangleMesh {
        val source = cube(size, center).positions
        val output = FloatArray(source.size)
        var triangle = 0
        while (triangle < 12) {
            val base = triangle * 9
            source.copyInto(output, base, base, base + 3)
            source.copyInto(output, base + 3, base + 6, base + 9)
            source.copyInto(output, base + 6, base + 3, base + 6)
            triangle++
        }
        return TriangleMesh(output)
    }

    fun box(sizeX: Float, sizeY: Float, sizeZ: Float): TriangleMesh =
        MeshTransform.scale(cube(20f), sizeX / 20.0, sizeY / 20.0, sizeZ / 20.0)

    fun bytes(block: (OutputStream) -> Unit): ByteArray {
        val output = ByteArrayOutputStream()
        block(output)
        return output.toByteArray()
    }
}
