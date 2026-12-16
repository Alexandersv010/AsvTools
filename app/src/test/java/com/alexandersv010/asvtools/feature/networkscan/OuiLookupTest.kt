package com.alexandersv010.asvtools.feature.networkscan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Búsqueda de OUI: mayúsculas/minúsculas, con y sin separadores. */
class OuiLookupTest {

    private val table = mapOf(
        "34:E8:94" to "TP-Link",
        "A0:02:A5" to "Intel",
        "58:1D:D8" to "Sagemcom",
    )

    @Test
    fun `encuentra la OUI en mayusculas y minusculas`() {
        assertEquals("TP-Link", OuiLookup.lookup("34:E8:94:11:22:33", table))
        assertEquals("TP-Link", OuiLookup.lookup("34:e8:94:11:22:33", table))
        assertEquals("TP-Link", OuiLookup.lookup("34:E8:94", table))
        assertEquals("TP-Link", OuiLookup.lookup("34:e8:94", table))
    }

    @Test
    fun `acepta MAC con guiones, sin separadores y con puntos`() {
        assertEquals("Sagemcom", OuiLookup.lookup("58-1D-D8-11-22-33", table))
        assertEquals("Sagemcom", OuiLookup.lookup("581DD8112233", table))
        assertEquals("Intel", OuiLookup.lookup("a002.a5ff.ee11", table))
        assertEquals("Intel", OuiLookup.lookup("a0:02:a5:ff:ee:11", table))
    }

    @Test
    fun `normaliza la OUI a mayusculas con dos puntos`() {
        assertEquals("34:E8:94", OuiLookup.formatOui("34-e8-94-11-22-33"))
        assertEquals("34:E8:94", OuiLookup.formatOui("34e894112233"))
        assertEquals("34:E8:94", OuiLookup.formatOui("34:e8:94"))
    }

    @Test
    fun `una OUI desconocida o una MAC invalida devuelve null`() {
        assertNull(OuiLookup.lookup("AA:BB:CC:DD:EE:FF", table))
        assertNull(OuiLookup.lookup(null, table))
        assertNull(OuiLookup.lookup("", table))
        assertNull(OuiLookup.lookup("ZZ:ZZ:ZZ:ZZ:ZZ:ZZ", table))
        assertNull(OuiLookup.formatOui("12345"))
        assertNull(OuiLookup.formatOui(null))
        assertNull(OuiLookup.formatOui("  "))
    }
}
