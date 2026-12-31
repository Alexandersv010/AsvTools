package com.alexandersv010.asvtools.feature.networktools.wifidirect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validaciones de nombres y utilidades de Wi-Fi Direct y Aware. */
class NearbyWifiMathTest {

    @Test
    fun `el nombre del servicio Aware exige contenido y limite de bytes`() {
        assertNull(NearbyWifiMath.validateServiceName("asvtools-nearby"))
        assertEquals(NearbyWifiError.EMPTY_SERVICE_NAME, NearbyWifiMath.validateServiceName("   "))
        assertEquals(
            NearbyWifiError.SERVICE_NAME_TOO_LONG,
            NearbyWifiMath.validateServiceName("a".repeat(256)),
        )
        assertEquals(
            NearbyWifiError.INVALID_CHARACTERS,
            NearbyWifiMath.validateServiceName("casa\nmal"),
        )
    }

    @Test
    fun `la informacion extra admite hasta 255 bytes`() {
        assertNull(NearbyWifiMath.validateServiceInfo("AsvTools"))
        assertNull(NearbyWifiMath.validateServiceInfo("a".repeat(255)))
        assertEquals(
            NearbyWifiError.SERVICE_INFO_TOO_LONG,
            NearbyWifiMath.validateServiceInfo("a".repeat(256)),
        )
    }

    @Test
    fun `los nombres de dispositivo nunca quedan vacios`() {
        assertEquals("Movil de Ana", NearbyWifiMath.cleanDeviceName("  Movil de Ana  "))
        assertEquals("Dispositivo sin nombre", NearbyWifiMath.cleanDeviceName(null))
        assertEquals("Dispositivo sin nombre", NearbyWifiMath.cleanDeviceName("   "))
        assertEquals("Dispositivo sin nombre", NearbyWifiMath.cleanDeviceName("0.0.0.0"))
    }

    @Test
    fun `los estados P2P y las direcciones tienen formato estable`() {
        assertEquals("Conectado", NearbyWifiMath.p2pStatusLabel(0))
        assertEquals("Disponible", NearbyWifiMath.p2pStatusLabel(3))
        assertEquals("Estado desconocido", NearbyWifiMath.p2pStatusLabel(99))
        assertEquals("AA:BB:CC:DD:EE:FF", NearbyWifiMath.formatAddress("aa:bb:cc:dd:ee:ff"))
        assertEquals("—", NearbyWifiMath.formatAddress("no-es-mac"))
        assertEquals("—", NearbyWifiMath.formatAddress(null))
    }

    @Test
    fun `el resumen WPS solo sale si hay algun metodo`() {
        assertNull(NearbyWifiMath.wpsSummary(false, false, false))
        assertEquals("PBC", NearbyWifiMath.wpsSummary(true, false, false))
        assertEquals("PBC · Teclado", NearbyWifiMath.wpsSummary(true, true, false))
        assertTrue(NearbyWifiMath.wpsSummary(false, false, true)!!.contains("Pantalla"))
    }
}
