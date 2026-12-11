package com.alexandersv010.asvtools.feature.docs

import com.alexandersv010.asvtools.feature.docs.scanner.DocCorner
import com.alexandersv010.asvtools.feature.docs.scanner.QuadMap
import com.alexandersv010.asvtools.feature.docs.scanner.a4Height
import com.alexandersv010.asvtools.feature.docs.scanner.clampCorner
import com.alexandersv010.asvtools.feature.docs.scanner.contrastLut
import com.alexandersv010.asvtools.feature.docs.scanner.defaultCorners
import com.alexandersv010.asvtools.feature.docs.scanner.detectCropHandle
import com.alexandersv010.asvtools.feature.docs.scanner.detectDocumentCorners
import com.alexandersv010.asvtools.feature.docs.scanner.distance
import com.alexandersv010.asvtools.feature.docs.scanner.fitRectToA4
import com.alexandersv010.asvtools.feature.docs.scanner.isConvex
import com.alexandersv010.asvtools.feature.docs.scanner.luminanceOf
import com.alexandersv010.asvtools.feature.docs.scanner.orderCorners
import com.alexandersv010.asvtools.feature.docs.scanner.quadArea
import com.alexandersv010.asvtools.feature.docs.scanner.scaleCorner
import com.alexandersv010.asvtools.feature.docs.scanner.warpOutputSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Geometría pura del escáner: esquinas, perspectiva y página A4. */
class DocGeometryTest {

    private val tl = DocCorner(0.1f, 0.1f)
    private val tr = DocCorner(0.9f, 0.15f)
    private val br = DocCorner(0.85f, 0.9f)
    private val bl = DocCorner(0.15f, 0.85f)

    @Test
    fun `ordena cuatro esquinas desordenadas como TL TR BR BL`() {
        val shuffled = listOf(br, tl, bl, tr)
        val ordered = orderCorners(shuffled)

        assertEquals(tl, ordered[0])
        assertEquals(tr, ordered[1])
        assertEquals(br, ordered[2])
        assertEquals(bl, ordered[3])
    }

    @Test
    fun `las esquinas por defecto dejan un margen interior`() {
        val corners = defaultCorners(0.1f)

        assertEquals(0.1f, corners[0].x, 0.0001f)
        assertEquals(0.9f, corners[2].x, 0.0001f)
        assertEquals(4, corners.size)
    }

    @Test
    fun `el area del cuadrado unidad es uno`() {
        val square = listOf(
            DocCorner(0f, 0f),
            DocCorner(1f, 0f),
            DocCorner(1f, 1f),
            DocCorner(0f, 1f),
        )

        assertEquals(1f, quadArea(square), 0.0001f)
    }

    @Test
    fun `un cuadrado es convexo y un lazo no`() {
        val square = listOf(
            DocCorner(0f, 0f),
            DocCorner(1f, 0f),
            DocCorner(1f, 1f),
            DocCorner(0f, 1f),
        )
        val bowtie = listOf(
            DocCorner(0f, 0f),
            DocCorner(1f, 1f),
            DocCorner(1f, 0f),
            DocCorner(0f, 1f),
        )

        assertTrue(isConvex(square))
        assertFalse(isConvex(bowtie))
    }

    @Test
    fun `limitra una esquina fuera de la imagen`() {
        assertEquals(DocCorner(0f, 1f), clampCorner(DocCorner(-0.5f, 1.4f)))
    }

    @Test
    fun `detecta el tirador mas cercano dentro del radio`() {
        val corners = defaultCorners(0.1f)

        assertEquals(0, detectCropHandle(DocCorner(0.11f, 0.12f), corners, 0.05f))
        assertEquals(2, detectCropHandle(DocCorner(0.88f, 0.91f), corners, 0.05f))
        assertNull(detectCropHandle(DocCorner(0.5f, 0.5f), corners, 0.05f))
    }

    @Test
    fun `la homografia mapea el cuadrado unidad a las cuatro esquinas`() {
        val corners = listOf(tl, tr, br, bl)
        val map = QuadMap.fromCorners(corners)

        assertCorner(tl, map.map(0f, 0f))
        assertCorner(tr, map.map(1f, 0f))
        assertCorner(br, map.map(1f, 1f))
        assertCorner(bl, map.map(0f, 1f))
    }

    @Test
    fun `la homografia funciona con un paralelogramo sin perspectiva`() {
        val corners = listOf(
            DocCorner(0.2f, 0.1f),
            DocCorner(0.7f, 0.1f),
            DocCorner(0.8f, 0.6f),
            DocCorner(0.3f, 0.6f),
        )
        val map = QuadMap.fromCorners(corners)

        assertCorner(corners[0], map.map(0f, 0f))
        assertCorner(corners[1], map.map(1f, 0f))
        assertCorner(corners[2], map.map(1f, 1f))
        assertCorner(corners[3], map.map(0f, 1f))
        assertCorner(DocCorner(0.5f, 0.35f), map.map(0.5f, 0.5f))
    }

    @Test
    fun `el recorte conserva la proporcion del papel`() {
        val size = warpOutputSize(defaultCorners(0f), 1_000, 1_400, 1_240)

        assertEquals(1_240, size.width)
        assertEquals(1_736, size.height)
    }

    @Test
    fun `un recorte degenerado usa un cuadrado del ancho pedido`() {
        val size = warpOutputSize(defaultCorners(0.5f), 1_000, 1_000, 1_240)

        assertEquals(1_240, size.width)
        assertTrue(size.height >= 320)
    }

    @Test
    fun `la pagina A4 conserva la proporcion vertical`() {
        assertEquals(841, a4Height(595))
        assertEquals(1_753, a4Height(1_240))
    }

    @Test
    fun `una foto vertical cabe centrada en A4 sin deformarse`() {
        val rect = fitRectToA4(1_000, 1_400, 595, 842)

        assertEquals(0f, rect.left, 0.01f)
        assertEquals(595f, rect.right, 0.01f)
        assertEquals(4.5f, rect.top, 0.5f)
        assertEquals(833f, rect.bottom - rect.top, 1f)
    }

    @Test
    fun `una foto horizontal se centra con margen arriba y abajo`() {
        val rect = fitRectToA4(1_400, 1_000, 595, 842)

        assertEquals(0f, rect.left, 0.01f)
        assertEquals(425f, rect.bottom - rect.top, 1f)
        assertTrue(rect.top > 200f)
        assertTrue(rect.bottom < 642f)
    }

    @Test
    fun `detecta un rectangulo claro sobre fondo oscuro`() {
        val width = 40
        val height = 60
        val pixels = IntArray(width * height) { 0 }
        for (y in 10 until 50) {
            for (x in 8 until 32) {
                pixels[y * width + x] = 255
            }
        }

        val detection = detectDocumentCorners(pixels, width, height)

        assertEquals(0.2f, detection.corners[0].x, 0.01f)
        assertEquals(10f / 60f, detection.corners[0].y, 0.01f)
        assertEquals(0.8f, detection.corners[2].x, 0.01f)
        assertTrue(detection.confidence > 0.5f)
    }

    @Test
    fun `una imagen en blanco no da esquinas automaticas con confianza`() {
        val detection = detectDocumentCorners(IntArray(40 * 60) { 255 }, 40, 60)

        assertEquals(defaultCorners(), detection.corners)
        assertTrue(detection.confidence < 0.25f)
    }

    @Test
    fun `la tabla de contraste deja igual el valor 1`() {
        val lut = contrastLut(1f)

        assertEquals(0, lut[0])
        assertEquals(128, lut[128])
        assertEquals(255, lut[255])
    }

    @Test
    fun `el contraste bajo acerca todo al gris medio`() {
        val lut = contrastLut(0.2f)

        assertTrue(lut[0] > 90)
        assertTrue(lut[255] < 160)
        assertEquals(128, lut[128])
    }

    @Test
    fun `el brillo de blanco y negro es el esperado`() {
        assertEquals(255, luminanceOf(0xFFFFFFFF.toInt()))
        assertEquals(0, luminanceOf(0xFF000000.toInt()))
    }

    @Test
    fun `las esquinas normalizadas se escalan a la imagen`() {
        val scaled = scaleCorner(DocCorner(0.5f, 0.25f), 1_000, 2_000)

        assertEquals(500f, scaled.x, 0.01f)
        assertEquals(500f, scaled.y, 0.01f)
    }

    @Test
    fun `la distancia entre esquinas es la euclidiana`() {
        assertEquals(5f, distance(DocCorner(0f, 0f), DocCorner(3f, 4f)), 0.0001f)
    }

    private fun assertCorner(expected: DocCorner, actual: DocCorner) {
        assertEquals(expected.x, actual.x, 0.0005f)
        assertEquals(expected.y, actual.y, 0.0005f)
    }
}
