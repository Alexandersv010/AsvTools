package com.alexandersv010.asvtools.feature.docs.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de rangos de páginas, orden al unir y separar, nombres y render. */
class PdfToolsMathTest {

    @Test
    fun `lee rangos y paginas sueltas en orden`() {
        val result = PdfToolsMath.parseRanges("1-3, 5, 7-9", pageCount = 10)
        assertTrue(result is RangeParseResult.Valid)
        val ranges = (result as RangeParseResult.Valid).ranges

        assertEquals(listOf(PageRange(1, 3), PageRange(5, 5), PageRange(7, 9)), ranges)
        assertEquals(listOf(1, 2, 3, 5, 7, 8, 9), PdfToolsMath.expandPages(ranges))
    }

    @Test
    fun `acepta espacios alrededor de la raya`() {
        val result = PdfToolsMath.parseRanges(" 2 - 4 ", pageCount = 5)
        assertTrue(result is RangeParseResult.Valid)
        assertEquals(listOf(PageRange(2, 4)), (result as RangeParseResult.Valid).ranges)
    }

    @Test
    fun `rechaza rangos vacios, fuera de paginas o al reves`() {
        assertEquals(
            RangeParseResult.Invalid(RangeError.EMPTY),
            PdfToolsMath.parseRanges("  ", 5),
        )
        assertEquals(
            RangeParseResult.Invalid(RangeError.OUT_OF_RANGE),
            PdfToolsMath.parseRanges("0", 5),
        )
        assertEquals(
            RangeParseResult.Invalid(RangeError.OUT_OF_RANGE),
            PdfToolsMath.parseRanges("6", 5),
        )
        assertEquals(
            RangeParseResult.Invalid(RangeError.OUT_OF_RANGE),
            PdfToolsMath.parseRanges("1-6", 5),
        )
        assertEquals(
            RangeParseResult.Invalid(RangeError.REVERSED),
            PdfToolsMath.parseRanges("5-2", 5),
        )
        assertEquals(
            RangeParseResult.Invalid(RangeError.BAD_TOKEN),
            PdfToolsMath.parseRanges("uno", 5),
        )
        assertEquals(
            RangeParseResult.Invalid(RangeError.BAD_TOKEN),
            PdfToolsMath.parseRanges("1,,3", 5),
        )
        assertEquals(
            RangeParseResult.Invalid(RangeError.OUT_OF_RANGE),
            PdfToolsMath.parseRanges("1", 0),
        )
    }

    @Test
    fun `separar por paginas da un rango por pagina`() {
        val ranges = PdfToolsMath.splitByPages(4)
        assertEquals(
            listOf(PageRange(1, 1), PageRange(2, 2), PageRange(3, 3), PageRange(4, 4)),
            ranges,
        )
        assertEquals(listOf(1, 2, 3, 4), PdfToolsMath.expandPages(ranges))
        assertTrue(PdfToolsMath.splitByPages(0).isEmpty())
    }

    @Test
    fun `al unir se respeta el orden de archivos y el de sus paginas`() {
        val order = PdfToolsMath.mergeOrder(filePageCounts = listOf(2, 3), order = listOf(1, 0))

        assertEquals(
            listOf(
                PageRef(fileIndex = 1, pageIndex = 0),
                PageRef(fileIndex = 1, pageIndex = 1),
                PageRef(fileIndex = 1, pageIndex = 2),
                PageRef(fileIndex = 0, pageIndex = 0),
                PageRef(fileIndex = 0, pageIndex = 1),
            ),
            order,
        )
    }

    @Test
    fun `al unir sin orden explicito se usan los archivos en su orden`() {
        val order = PdfToolsMath.mergeOrder(listOf(2, 1))
        assertEquals(
            listOf(
                PageRef(0, 0),
                PageRef(0, 1),
                PageRef(1, 0),
            ),
            order,
        )
        assertEquals(
            listOf(PageRef(0, 0), PageRef(1, 0)),
            PdfToolsMath.mergeOrder(listOf(1, 1), order = listOf(0, 0, 9, 1)),
        )
    }

    @Test
    fun `mover y quitar archivos conserva el resto`() {
        assertEquals(listOf("b", "c", "a"), PdfToolsMath.move(listOf("a", "b", "c"), 0, 2))
        assertEquals(listOf("a", "b", "c"), PdfToolsMath.move(listOf("a", "b", "c"), 0, 5))
        assertEquals(listOf("a", "b", "c"), PdfToolsMath.move(listOf("a", "b", "c"), -1, 1))
        assertEquals(listOf("a", "c"), PdfToolsMath.removeAt(listOf("a", "b", "c"), 1))
        assertEquals(listOf("a", "b", "c"), PdfToolsMath.removeAt(listOf("a", "b", "c"), 9))
    }

    @Test
    fun `los nombres de salida son ordenados y limpios`() {
        val names = PdfToolsMath.splitFileNames(
            "mi foto.pdf",
            listOf(PageRange(1, 1), PageRange(1, 3)),
        )
        assertEquals(listOf("mi_foto_p1_1.pdf", "mi_foto_p1-3_2.pdf"), names)

        val jpgs = PdfToolsMath.jpgFileNames("mi foto.pdf", listOf(1, 2, 12))
        assertEquals(
            listOf("mi_foto_01.jpg", "mi_foto_02.jpg", "mi_foto_12.jpg"),
            jpgs,
        )
        assertEquals("documento", PdfToolsMath.sanitizeBaseName("   "))
        assertFalse(jpgs.any { name -> name.contains(' ') })
    }

    @Test
    fun `el tamano de render usa los puntos por pulgada y limita el maximo`() {
        val medium = PdfToolsMath.renderSize(595, 842, 150)
        assertEquals(150.0, medium.dpiUsed, 1e-9)
        assertEquals(1240, medium.widthPx)
        assertEquals(1754, medium.heightPx)

        val capped = PdfToolsMath.renderSize(2000, 3000, 600)
        assertEquals(3600, capped.heightPx)
        assertTrue(capped.dpiUsed < 100.0)
        assertTrue(capped.widthPx <= 3600)
    }
}
