package com.alexandersv010.asvtools.feature.images.exif

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Formato de la apertura EXIF que se enseña en la ficha de la foto. */
class ExifModelsTest {

    @Test
    fun `convierte la apertura racional o decimal a f numero`() {
        assertEquals("f/1.8", formatAperture("18/10"))
        assertEquals("f/2.8", formatAperture("28/10"))
        assertEquals("f/2", formatAperture("2"))
        assertEquals("f/2", formatAperture("2.0"))
        assertEquals("f/1.4", formatAperture("f/1.4"))
        assertEquals("f/3.5", formatAperture("3,5"))
        assertEquals("f/4", formatAperture("8/2"))
        assertEquals("f/2", formatAperture("F/2.0"))
    }

    @Test
    fun `la apertura vacia o invalida no se muestra`() {
        assertNull(formatAperture(null))
        assertNull(formatAperture("  "))
        assertNull(formatAperture("abc"))
        assertNull(formatAperture("0"))
        assertNull(formatAperture("1/0"))
        assertNull(formatAperture("-2"))
        assertNull(formatAperture("1/2/3"))
    }
}
