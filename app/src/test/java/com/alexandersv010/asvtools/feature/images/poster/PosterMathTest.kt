package com.alexandersv010.asvtools.feature.images.poster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Pruebas de la rejilla del póster: hojas, solape, márgenes, escala y orden. */
class PosterMathTest {

    private val a4 = PosterSettings(
        pageSize = PosterPageSize.A4,
        mode = PosterGridMode.GRID,
        rows = 2,
        cols = 2,
        overlapMm = 5.0,
        marginMm = 8.0,
    )

    @Test
    fun `dos por dos en A4 con solape genera cuatro hojas en orden de lectura`() {
        val plan = PosterMath.build(a4, imageWidth = 1000, imageHeight = 1000)
        assertNotNull(plan)
        plan!!

        assertEquals(194.0, plan.printableWidthMm, 1e-9)
        assertEquals(281.0, plan.printableHeightMm, 1e-9)
        assertEquals(383.0, plan.posterWidthMm, 1e-9)
        assertEquals(557.0, plan.posterHeightMm, 1e-9)
        assertEquals(4, plan.sheetCount)
        assertEquals(listOf(0, 1, 2, 3), plan.tiles.map { tile -> tile.index })
        assertEquals(listOf(0, 0, 1, 1), plan.tiles.map { tile -> tile.row })
        assertEquals(listOf(0, 1, 0, 1), plan.tiles.map { tile -> tile.col })

        val first = plan.tiles[0]
        assertEquals(0.0, first.posterLeftMm, 1e-9)
        assertEquals(0.0, first.posterTopMm, 1e-9)
        assertEquals(194.0, first.posterRightMm, 1e-9)
        assertEquals(281.0, first.posterBottomMm, 1e-9)
        assertEquals(1, first.rowLabel)
        assertEquals(1, first.colLabel)

        val second = plan.tiles[1]
        assertEquals(189.0, second.posterLeftMm, 1e-9)
        assertEquals(383.0, second.posterRightMm, 1e-9)

        val third = plan.tiles[2]
        assertEquals(0.0, third.posterLeftMm, 1e-9)
        assertEquals(276.0, third.posterTopMm, 1e-9)
        assertEquals(557.0, third.posterBottomMm, 1e-9)
    }

    @Test
    fun `sin solape las hojas se reparten sin compartir franja`() {
        val plan = PosterMath.build(a4.copy(overlapMm = 0.0), 1000, 1000)!!
        assertEquals(388.0, plan.posterWidthMm, 1e-9)
        assertEquals(562.0, plan.posterHeightMm, 1e-9)
        assertEquals(194.0, plan.tiles[1].posterLeftMm, 1e-9)
        assertEquals(281.0, plan.tiles[2].posterTopMm, 1e-9)
    }

    @Test
    fun `en modo rejilla la imagen se encaja centrada sin deformarse`() {
        val plan = PosterMath.build(a4, imageWidth = 1000, imageHeight = 1000)!!
        assertEquals(383.0, plan.imageWidthMm, 1e-9)
        assertEquals(383.0, plan.imageHeightMm, 1e-9)
        assertEquals(87.0, plan.imageTopMm, 1e-9)
        assertEquals(0.0, plan.imageLeftMm, 1e-9)
    }

    @Test
    fun `en modo rejilla se recorta el area imprimible bajo los margenes`() {
        val plan = PosterMath.build(a4.copy(rows = 1, cols = 1), 800, 1200)!!
        assertEquals(210.0, plan.pageWidthMm, 1e-9)
        assertEquals(297.0, plan.pageHeightMm, 1e-9)
        assertEquals(8.0, plan.marginMm, 1e-9)
        assertEquals(194.0, plan.printableWidthMm, 1e-9)
        assertEquals(281.0, plan.printableHeightMm, 1e-9)
    }

    @Test
    fun `la escala al 100 por ciento cabe en una hoja`() {
        val settings = a4.copy(mode = PosterGridMode.SCALE, scalePercent = 100.0)
        val plan = PosterMath.build(settings, 1000, 1000)!!

        assertEquals(1, plan.cols)
        assertEquals(1, plan.rows)
        assertEquals(1, plan.sheetCount)
        assertEquals(194.0, plan.imageWidthMm, 1e-9)
        assertEquals(194.0, plan.imageHeightMm, 1e-9)
        assertEquals(43.5, plan.imageTopMm, 1e-9)
    }

    @Test
    fun `la escala al 200 por ciento duplica la rejilla`() {
        val settings = a4.copy(
            mode = PosterGridMode.SCALE,
            scalePercent = 200.0,
            overlapMm = 0.0,
        )
        val plan = PosterMath.build(settings, 1000, 1000)!!

        assertEquals(2, plan.cols)
        assertEquals(2, plan.rows)
        assertEquals(4, plan.sheetCount)
        assertEquals(388.0, plan.imageWidthMm, 1e-9)
        assertEquals(388.0, plan.imageHeightMm, 1e-9)
        assertEquals(388.0, plan.posterWidthMm, 1e-9)
        assertEquals(562.0, plan.posterHeightMm, 1e-9)
    }

    @Test
    fun `la escala respeta la proporcion de una imagen apaisada`() {
        val settings = a4.copy(
            mode = PosterGridMode.SCALE,
            scalePercent = 200.0,
            overlapMm = 0.0,
        )
        val plan = PosterMath.build(settings, 2000, 1000)!!

        // 100 %: 194 x 97 mm; al 200 %: 388 x 194 mm.
        assertEquals(388.0, plan.imageWidthMm, 1e-9)
        assertEquals(194.0, plan.imageHeightMm, 1e-9)
        assertEquals(2, plan.cols)
        assertEquals(1, plan.rows)
    }

    @Test
    fun `el solape no puede pasar de la mitad del lado corto imprimible`() {
        assertEquals(97.0, PosterMath.clampOverlap(500.0, 194.0, 281.0), 1e-9)
        assertEquals(5.0, PosterMath.clampOverlap(5.0, 194.0, 281.0), 1e-9)
        assertEquals(0.0, PosterMath.clampOverlap(-3.0, 194.0, 281.0), 0.0)
    }

    @Test
    fun `el tamano carta y la conversion a puntos son correctos`() {
        assertEquals(595.28, PosterMath.mmToPoints(210.0), 0.01)
        assertEquals(841.89, PosterMath.mmToPoints(297.0), 0.01)
        assertEquals(612.0, PosterMath.mmToPoints(215.9), 0.05)
        assertEquals(792.0, PosterMath.mmToPoints(279.4), 0.05)

        val plan = PosterMath.build(
            a4.copy(pageSize = PosterPageSize.LETTER, rows = 1, cols = 1),
            800,
            1000,
        )!!
        assertEquals(215.9, plan.pageWidthMm, 1e-9)
        assertEquals(279.4, plan.pageHeightMm, 1e-9)
    }

    @Test
    fun `rechaza imagenes sin tamano y limita filas y columnas`() {
        assertNull(PosterMath.build(a4, 0, 1000))
        assertNull(PosterMath.build(a4, 1000, 0))

        val huge = PosterMath.build(a4.copy(rows = 99, cols = 99), 1000, 1000)!!
        assertEquals(PosterMath.MAX_ROWS, huge.rows)
        assertEquals(PosterMath.MAX_COLS, huge.cols)
        assertEquals(400, huge.sheetCount)
    }
}
