package com.alexandersv010.asvtools.feature.images.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Colocación de imágenes, recorte central, tope de páginas y orden. */
class ImagesToPdfMathTest {

    @Test
    fun `encajar una foto apaisada la centra con margen`() {
        val rect = ImagesToPdfMath.fitRect(2000, 1000, 595f, 842f, margin = 0f)
        assertEquals(595f, rect.width, 0.01f)
        assertEquals(297.5f, rect.height, 0.05f)
        assertEquals(0f, rect.left, 0.01f)
        assertEquals(272.25f, rect.top, 0.05f)
    }

    @Test
    fun `encajar una foto vertical respeta el margen superior e inferior`() {
        val rect = ImagesToPdfMath.fitRect(1000, 2000, 595f, 842f, margin = 18f)
        assertEquals(806f, rect.height, 0.01f)
        assertEquals(403f, rect.width, 0.05f)
        assertTrue(rect.left > 0f)
        assertEquals(18f, rect.top, 0.05f)
    }

    @Test
    fun `rellenar una foto apaisada recorta los lados por el centro`() {
        val src = ImagesToPdfMath.fillSourceRect(2000, 1000, 595f, 842f)
        assertEquals(0f, src.top, 0.01f)
        assertEquals(1000f, src.bottom, 0.01f)
        val expectedWidth = 1000f * 595f / 842f
        assertEquals(expectedWidth, src.width, 0.05f)
        assertEquals((2000f - expectedWidth) / 2f, src.left, 0.05f)
    }

    @Test
    fun `rellenar una foto vertical recorta arriba y abajo por el centro`() {
        val src = ImagesToPdfMath.fillSourceRect(1000, 2000, 595f, 842f)
        assertEquals(0f, src.left, 0.01f)
        assertEquals(1000f, src.right, 0.01f)
        val expectedHeight = 1000f * 842f / 595f
        assertEquals(expectedHeight, src.height, 0.05f)
        assertEquals((2000f - expectedHeight) / 2f, src.top, 0.05f)
    }

    @Test
    fun `el tope de paginas descarta las imagenes que sobran`() {
        assertEquals(0, ImagesToPdfMath.acceptedCount(50, 5))
        assertEquals(3, ImagesToPdfMath.acceptedCount(47, 5))
        assertEquals(5, ImagesToPdfMath.acceptedCount(0, 5))
    }

    @Test
    fun `mover cambia el orden y conserva el resto`() {
        val pages = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), ImagesToPdfMath.move(pages, 0, 1))
        assertEquals(listOf("a", "c", "b"), ImagesToPdfMath.move(pages, 1, 2))
        assertEquals(pages, ImagesToPdfMath.move(pages, 0, 9))
        assertEquals(pages, ImagesToPdfMath.move(pages, 1, 1))
    }
}
