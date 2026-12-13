package com.alexandersv010.asvtools.feature.networkscan.identify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de la identificación, la MAC, los nombres y los dispositivos nuevos. */
class DeviceIdentifyTest {

    private val prefixes = mapOf(
        "B8:27:EB" to "Raspberry Pi",
        "00:1A:11" to "Google",
        "3C:5A:B4" to "Google",
        "AC:BC:32" to "Apple",
    )

    // --- Tipo probable ---

    @Test
    fun `la puerta de enlace es un router`() {
        val identity = identifyDevice(DeviceHints(ip = "192.168.1.1", isGateway = true))
        assertEquals(DeviceKind.ROUTER, identity.kind)
        assertEquals(100, identity.confidence)
    }

    @Test
    fun `dns y web abiertos indican router`() {
        val identity = identifyDevice(
            DeviceHints(ip = "192.168.1.2", openPorts = setOf(53, 80, 443)),
        )
        assertEquals(DeviceKind.ROUTER, identity.kind)
    }

    @Test
    fun `googlecast es un chromecast`() {
        val identity = identifyDevice(
            DeviceHints(ip = "192.168.1.30", mdnsServices = setOf("_googlecast._tcp.local")),
        )
        assertEquals(DeviceKind.CHROMECAST, identity.kind)
        assertTrue(identity.reason.contains("googlecast"))
    }

    @Test
    fun `los puertos 8008 y 8009 tambien son chromecast`() {
        assertEquals(
            DeviceKind.CHROMECAST,
            identifyDevice(DeviceHints(ip = "192.168.1.31", openPorts = setOf(8009))).kind,
        )
    }

    @Test
    fun `airplay es un apple tv`() {
        assertEquals(
            DeviceKind.APPLE_TV,
            identifyDevice(
                DeviceHints(ip = "192.168.1.40", mdnsServices = setOf("_raop._tcp.local")),
            ).kind,
        )
    }

    @Test
    fun `el puerto 631 es una impresora`() {
        assertEquals(
            DeviceKind.PRINTER,
            identifyDevice(DeviceHints(ip = "192.168.1.50", openPorts = setOf(631))).kind,
        )
    }

    @Test
    fun `smb es un nas`() {
        assertEquals(
            DeviceKind.NAS,
            identifyDevice(DeviceHints(ip = "192.168.1.60", openPorts = setOf(445))).kind,
        )
    }

    @Test
    fun `rtsp es una camara`() {
        assertEquals(
            DeviceKind.CAMERA,
            identifyDevice(DeviceHints(ip = "192.168.1.70", openPorts = setOf(554))).kind,
        )
    }

    @Test
    fun `un nombre de impresora gana al resto sin puertos`() {
        assertEquals(
            DeviceKind.PRINTER,
            identifyDevice(DeviceHints(ip = "192.168.1.80", hostname = "EPSON-1234")).kind,
        )
    }

    @Test
    fun `sin pistas el tipo es desconocido`() {
        val identity = identifyDevice(DeviceHints(ip = "192.168.1.90"))
        assertEquals(DeviceKind.UNKNOWN, identity.kind)
        assertTrue(identity.isUnknown)
    }

    @Test
    fun `la cabecera server ayuda a reconocer un ordenador`() {
        assertEquals(
            DeviceKind.COMPUTER,
            identifyDevice(
                DeviceHints(ip = "192.168.1.100", httpServer = "nginx/1.24"),
            ).kind,
        )
    }

    @Test
    fun `el friendly name de upnp identifica una impresora`() {
        assertEquals(
            DeviceKind.PRINTER,
            identifyDevice(
                DeviceHints(ip = "192.168.1.110", ssdpFriendlyName = "Printer de Alex"),
            ).kind,
        )
    }

    // --- MAC y fabricante ---

    @Test
    fun `la mac se normaliza a mayusculas con dos puntos`() {
        assertEquals("AA:BB:CC:DD:EE:FF", normalizeMac("aa-bb-cc-dd-ee-ff"))
        assertEquals("AA:BB:CC:DD:EE:FF", normalizeMac("aabb.ccdd.eeff"))
        assertEquals("AA:BB:CC:DD:EE:FF", normalizeMac(" AA:BB:CC:DD:EE:FF "))
    }

    @Test
    fun `una mac invalida no se inventa`() {
        assertNull(normalizeMac(null))
        assertNull(normalizeMac(""))
        assertNull(normalizeMac("AA:BB:CC"))
        assertNull(normalizeMac("ZZ:BB:CC:DD:EE:FF"))
    }

    @Test
    fun `el fabricante sale del prefijo oui`() {
        assertEquals("Google", macVendor("3c:5a:b4:11:22:33", prefixes))
        assertEquals("Raspberry Pi", macVendor("B8:27:EB:00:11:22", prefixes))
        assertNull(macVendor("02:00:00:00:00:01", prefixes))
        assertNull(macVendor(null, prefixes))
    }

    @Test
    fun `la mac aleatoria es localmente administrada`() {
        assertTrue(isLocallyAdministeredMac("02:00:00:00:00:01"))
        assertFalse(isLocallyAdministeredMac("3C:5A:B4:11:22:33"))
        assertFalse(isLocallyAdministeredMac(null))
    }

    @Test
    fun `la mac no disponible no muestra una cadena vacia`() {
        assertEquals("MAC no disponible", macLabel(null, "MAC no disponible"))
        assertEquals("AA:BB:CC:DD:EE:FF", macLabel("aabbccddeeff", "MAC no disponible"))
    }

    // --- Nombres ---

    @Test
    fun `el nombre se limpia de espacios y controles`() {
        assertEquals("Mi iPhone", normalizeDeviceName("  Mi   iPhone  "))
        assertEquals("Salon TV", normalizeDeviceName("Salon\nTV"))
        assertNull(normalizeDeviceName("   "))
        assertNull(normalizeDeviceName(null))
    }

    @Test
    fun `un nombre larguisimo se corta`() {
        val name = normalizeDeviceName("A".repeat(120))!!
        assertEquals(60, name.length)
    }

    @Test
    fun `el nombre de upnp manda sobre el dns inverso`() {
        val hints = DeviceHints(
            ip = "192.168.1.20",
            hostname = "nas.local",
            ssdpFriendlyName = "NAS del salon",
        )
        assertEquals("NAS del salon", detectedName(hints))
    }

    @Test
    fun `no se usa la ip como nombre`() {
        val hints = DeviceHints(ip = "192.168.1.21", hostname = "192.168.1.21")
        assertNull(detectedName(hints))
    }

    // --- Dispositivos nuevos ---

    @Test
    fun `un dispositivo que no estaba es nuevo`() {
        val new = newDeviceKeys(
            current = listOf(SeenDeviceKey("192.168.1.10"), SeenDeviceKey("192.168.1.11")),
            previous = listOf(SeenDeviceKey("192.168.1.10")),
        )
        assertEquals(setOf("ip:192.168.1.11"), new)
    }

    @Test
    fun `un movil que cambia de ip no es nuevo si se conoce su mac`() {
        val new = newDeviceKeys(
            current = listOf(SeenDeviceKey("192.168.1.50", "AA:BB:CC:DD:EE:01")),
            previous = listOf(SeenDeviceKey("192.168.1.20", "aa:bb:cc:dd:ee:01")),
        )
        assertTrue(new.isEmpty())
    }

    @Test
    fun `sin mac se compara por ip`() {
        val new = newDeviceKeys(
            current = listOf(SeenDeviceKey("192.168.1.20")),
            previous = listOf(SeenDeviceKey("192.168.1.21")),
        )
        assertEquals(setOf("ip:192.168.1.20"), new)
    }

    @Test
    fun `primer escaneo de una red marca todo como nuevo`() {
        val new = newDeviceKeys(
            current = listOf(SeenDeviceKey("192.168.1.2"), SeenDeviceKey("192.168.1.3")),
            previous = emptyList(),
        )
        assertEquals(2, new.size)
    }
}
