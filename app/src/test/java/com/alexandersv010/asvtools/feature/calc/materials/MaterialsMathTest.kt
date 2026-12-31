package com.alexandersv010.asvtools.feature.calc.materials

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MaterialsMathTest {

    @Test
    fun `pintura calcula litros y botes`() {
        val result = MaterialsMath.paint(50.0, 2.0, 10.0, 4.0)
        assertNotNull(result)
        assertEquals(10.0, result!!.liters, 0.001)
        assertEquals(3, result.cans)
    }

    @Test
    fun `baldosas aplica merma y cajas`() {
        val result = MaterialsMath.tiles(20.0, 40.0, 40.0, 10.0, 4)
        assertNotNull(result)
        assertEquals(125.0, result!!.rawTiles, 0.001)
        assertEquals(138, result.tiles)
        assertEquals(35, result.boxes)
    }

    @Test
    fun `suelo calcula cajas con merma`() {
        val result = MaterialsMath.floor(30.0, 2.2, 7.0)
        assertNotNull(result)
        assertEquals(32.1, result!!.areaWithWasteM2, 0.001)
        assertEquals(15, result.boxes)
    }

    @Test
    fun `hormigon calcula volumen y sacos`() {
        val result = MaterialsMath.concrete(5.0, 3.0, 10.0, 5.0, 12.5)
        assertNotNull(result)
        assertEquals(1.5, result!!.volumeM3, 0.001)
        assertEquals(1.575, result.volumeWithWasteM3, 0.001)
        assertEquals(126, result.sacks)
    }

    @Test
    fun `rechaza valores no validos`() {
        assertNull(MaterialsMath.paint(0.0, 2.0, 10.0, 4.0))
        assertNull(MaterialsMath.paint(10.0, 0.0, 10.0, 4.0))
        assertNull(MaterialsMath.tiles(10.0, 0.0, 40.0, 10.0, 4))
        assertNull(MaterialsMath.tiles(10.0, 40.0, 40.0, -1.0, 4))
        assertNull(MaterialsMath.floor(10.0, 0.0, 5.0))
        assertNull(MaterialsMath.concrete(2.0, 2.0, 10.0, 5.0, 0.0))
    }

    @Test
    fun `acepta coma y punto decimal`() {
        assertEquals(12.5, MaterialsMath.parseNumber("12,5")!!, 0.0)
        assertEquals(12.5, MaterialsMath.parseNumber("12.5")!!, 0.0)
        assertNull(MaterialsMath.parseNumber("doce"))
        assertNull(MaterialsMath.parseNumber(""))
    }
}
