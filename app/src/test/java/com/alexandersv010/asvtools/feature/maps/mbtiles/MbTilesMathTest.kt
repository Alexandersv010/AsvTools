package com.alexandersv010.asvtools.feature.maps.mbtiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Teselas XYZ/TMS, arrastre, teselas visibles, nombres y metadatos MBTiles. */
class MbTilesMathTest {

    @Test
    fun `la longitud y la latitud caen en la tesela esperada`() {
        assertEquals(0, MbTilesMath.lonToTileX(-180.0, 0))
        assertEquals(0, MbTilesMath.lonToTileX(0.0, 0))
        assertEquals(0, MbTilesMath.lonToTileX(-170.0, 1))
        assertEquals(1, MbTilesMath.lonToTileX(10.0, 1))
        assertEquals(0, MbTilesMath.latToTileY(10.0, 1))
        assertEquals(1, MbTilesMath.latToTileY(-10.0, 1))
        assertEquals(1, MbTilesMath.latToTileY(0.0, 1))
    }

    @Test
    fun `el centro de la tesela vuelve a la misma tesela`() {
        val zoom = 12
        val x = MbTilesMath.lonToTileX(-3.7038, zoom)
        val y = MbTilesMath.latToTileY(40.4168, zoom)
        assertEquals(x, MbTilesMath.lonToTileX(MbTilesMath.tileXToLon(x, zoom), zoom))
        assertEquals(y, MbTilesMath.latToTileY(MbTilesMath.tileYToLat(y, zoom), zoom))
        assertEquals(1, MbTilesMath.latToTileY(MbTilesMath.tileYToLat(1, 1), 1))
        assertEquals(90.0, MbTilesMath.tileXToLon(1, 1), 1e-9)
    }

    @Test
    fun `la fila TMS se invierte respecto a XYZ`() {
        assertEquals(3, MbTilesMath.tmsRow(0, 2))
        assertEquals(0, MbTilesMath.tmsRow(3, 2))
        assertEquals(2, MbTilesMath.tmsRow(1, 2))
        assertEquals(1, MbTilesMath.xyzRow(2, 2))
        assertEquals(0, MbTilesMath.xyzRow(3, 2))
    }

    @Test
    fun `mover el centro con el dedo cambia la latitud y la longitud`() {
        val center = MbTilePoint(40.4168, -3.7038)
        val still = MbTilesMath.panCenter(center, 10.0, 0.0, 0.0)
        assertEquals(center.latitude, still.latitude, 1e-9)
        assertEquals(center.longitude, still.longitude, 1e-9)

        val right = MbTilesMath.panCenter(center, 10.0, 80.0, 0.0)
        assertTrue(right.longitude < center.longitude)
        assertEquals(center.latitude, right.latitude, 1e-9)

        val down = MbTilesMath.panCenter(center, 10.0, 0.0, 80.0)
        assertTrue(down.latitude > center.latitude)
        assertEquals(center.longitude, down.longitude, 1e-9)
    }

    @Test
    fun `las teselas visibles cubren el lienzo alrededor del centro`() {
        val keys = MbTilesMath.visibleTileKeys(
            center = MbTilePoint(0.0, 0.0),
            zoom = 1.0,
            width = 512.0,
            height = 512.0,
        )
        assertEquals(4, keys.size)
        assertEquals(setOf(0, 1), keys.map { key -> key.x }.toSet())
        assertEquals(setOf(0, 1), keys.map { key -> key.y }.toSet())
        assertTrue(keys.all { key -> key.zoom == 1 })
        assertEquals("1/1/1", MbTilesMath.tileKeyString(MbTileKey(1, 1, 1)))
        assertTrue(MbTilesMath.visibleTileKeys(MbTilePoint(0.0, 0.0), 2.0, 0.0, 10.0).isEmpty())
    }

    @Test
    fun `el zoom se limita al rango del archivo`() {
        assertEquals(5.0, MbTilesMath.clampZoom(2.0, 5, 14), 0.001)
        assertEquals(14.0, MbTilesMath.clampZoom(20.0, 5, 14), 0.001)
        assertEquals(8.5, MbTilesMath.clampZoom(8.5, 0, 20), 0.001)
        assertEquals(MbTilesMath.DEFAULT_ZOOM, MbTilesMath.clampZoom(Double.NaN), 0.001)
    }

    @Test
    fun `el nombre del archivo se limpia y conserva la extension`() {
        assertEquals("mapa.mbtiles", MbTilesMath.sanitizeFileName("mapa.mbtiles"))
        assertEquals("Mi Mapa.MBTILES", MbTilesMath.sanitizeFileName("/ruta/Mi Mapa.MBTILES"))
        assertEquals("ciudad.mbtiles", MbTilesMath.sanitizeFileName("ciudad"))
        assertEquals("mapa.mbtiles", MbTilesMath.sanitizeFileName(null))
        assertEquals("a_b.mbtiles", MbTilesMath.sanitizeFileName("../a?b"))
        val long = MbTilesMath.sanitizeFileName("x".repeat(200) + ".mbtiles")
        assertTrue(long.length <= 80)
        assertTrue(long.endsWith(".mbtiles"))
        assertTrue(MbTilesMath.isMbTilesName("MAPA.MBTILES"))
        assertFalse(MbTilesMath.isMbTilesName("mapa.sqlite"))
    }

    @Test
    fun `los metadatos bounds y center se leen con validacion`() {
        val bounds = MbTilesMath.parseBounds("-4.0,39.0,-3.0,41.0")
        assertNotNull(bounds)
        assertEquals(-4.0, bounds!!.minLon, 0.001)
        assertEquals(41.0, bounds.maxLat, 0.001)
        assertNull(MbTilesMath.parseBounds("-4,39,-3"))
        assertNull(MbTilesMath.parseBounds("10,39,-3,41"))
        assertNull(MbTilesMath.parseBounds("abc"))

        val center = MbTilesMath.parseCenter("-3.7,40.4,12")
        assertNotNull(center)
        assertEquals(40.4, center!!.first.latitude, 0.001)
        assertEquals(-3.7, center.first.longitude, 0.001)
        assertEquals(12, center.second)
        assertNull(MbTilesMath.parseCenter("-3.7,95,12"))
    }

    @Test
    fun `el tamano se escribe legible`() {
        assertEquals("512 B", MbTilesMath.formatSize(512))
        assertEquals("2 KB", MbTilesMath.formatSize(2_048))
        assertEquals("1,5 MB", MbTilesMath.formatSize(1_572_864))
        assertEquals("—", MbTilesMath.formatSize(-1))
    }
}
