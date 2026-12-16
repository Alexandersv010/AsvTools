package com.alexandersv010.asvtools.feature.wifi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Marca del router a partir del BSSID: disponible, desconocida o no disponible. */
class RouterBrandTest {

    @Test
    fun `un BSSID sin datos no esta disponible`() {
        assertEquals(RouterBrand.Unavailable, routerBrandFor(null, null))
        assertEquals(RouterBrand.Unavailable, routerBrandFor("", "TP-Link"))
        assertEquals(RouterBrand.Unavailable, routerBrandFor("   ", null))
        assertEquals(RouterBrand.Unavailable, routerBrandFor("02:00:00:00:00:00", null))
        assertEquals(RouterBrand.Unavailable, routerBrandFor("00:00:00:00:00:00", null))
        assertEquals(RouterBrand.Unavailable, routerBrandFor("no-es-mac", "TP-Link"))
    }

    @Test
    fun `un BSSID valido con fabricante devuelve la marca`() {
        val result = routerBrandFor("34:e8:94:11:22:33", "TP-Link")
        assertTrue(result is RouterBrand.Known)
        val known = result as RouterBrand.Known
        assertEquals("TP-Link", known.vendor)
        assertEquals("34:E8:94", known.oui)
    }

    @Test
    fun `una OUI desconocida muestra la OUI en hexadecimal`() {
        val result = routerBrandFor("aa-bb-cc-11-22-33", null)
        assertTrue(result is RouterBrand.Unknown)
        val unknown = result as RouterBrand.Unknown
        assertEquals("AA:BB:CC", unknown.oui)
    }

    @Test
    fun `el BSSID todo ceros o el de Android no se confunden con fabricante`() {
        assertEquals(
            RouterBrand.Unavailable,
            routerBrandFor("02:00:00:00:00:00", "Fabricante falso"),
        )
    }
}
