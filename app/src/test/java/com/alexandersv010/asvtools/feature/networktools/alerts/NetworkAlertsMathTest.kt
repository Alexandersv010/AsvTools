package com.alexandersv010.asvtools.feature.networktools.alerts

import com.alexandersv010.asvtools.feature.networkscan.DeviceType
import com.alexandersv010.asvtools.feature.networkscan.ScannedDevice
import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkAlertsMathTest {

    private fun scanned(
        ip: String,
        mac: String? = null,
        hostname: String? = null,
        vendor: String? = null,
        deviceType: DeviceType = DeviceType.UNKNOWN,
    ) = ScannedDevice(
        ip = ip,
        mac = mac,
        hostname = hostname,
        vendor = vendor,
        kind = deviceType.toDeviceKind(),
        reason = "",
        name = hostname,
        responseTimeMs = 12L,
    )

    /** El escaneo pasó a [DeviceKind]; el aviso de red sigue usando [DeviceType]. */
    private fun DeviceType.toDeviceKind(): DeviceKind = when (this) {
        DeviceType.GATEWAY -> DeviceKind.ROUTER
        DeviceType.MOBILE -> DeviceKind.MOBILE
        DeviceType.COMPUTER -> DeviceKind.COMPUTER
        DeviceType.TV -> DeviceKind.TV
        DeviceType.PRINTER -> DeviceKind.PRINTER
        DeviceType.IOT -> DeviceKind.IOT
        DeviceType.UNKNOWN -> DeviceKind.UNKNOWN
    }

    private fun known(
        key: String,
        name: String,
        ip: String,
        mac: String? = null,
        firstSeen: Long = 1_000L,
        lastSeen: Long = 1_000L,
        seenCount: Int = 1,
        isKnown: Boolean = true,
    ) = KnownDevice(
        key = key,
        name = name,
        ip = ip,
        mac = mac,
        vendor = null,
        deviceType = DeviceType.UNKNOWN,
        firstSeen = firstSeen,
        lastSeen = lastSeen,
        seenCount = seenCount,
        isKnown = isKnown,
    )

    @Test
    fun `la clave usa la mac cuando existe`() {
        assertEquals("mac:AA:BB:CC:DD:EE:FF", NetworkAlertsMath.deviceKey("aa:bb:cc:dd:ee:ff", "10.0.0.2"))
    }

    @Test
    fun `la clave recorta espacios de la mac`() {
        assertEquals(
            "mac:AA:BB:CC:DD:EE:FF",
            NetworkAlertsMath.deviceKey("  aa:bb:cc:dd:ee:ff  ", "10.0.0.2"),
        )
    }

    @Test
    fun `sin mac la clave usa la ip`() {
        assertEquals("ip:10.0.0.2", NetworkAlertsMath.deviceKey(null, "10.0.0.2"))
        assertEquals("ip:10.0.0.2", NetworkAlertsMath.deviceKey("   ", "10.0.0.2"))
    }

    @Test
    fun `el nombre visible usa el hostname`() {
        assertEquals(
            "router-casa",
            NetworkAlertsMath.displayName("router-casa", "TP-Link", "10.0.0.1"),
        )
    }

    @Test
    fun `sin hostname el nombre usa el fabricante y la ip`() {
        assertEquals(
            "Samsung (10.0.0.7)",
            NetworkAlertsMath.displayName("  ", "Samsung", "10.0.0.7"),
        )
    }

    @Test
    fun `un hostname igual a la ip no se usa como nombre`() {
        assertEquals(
            "Dispositivo sin nombre",
            NetworkAlertsMath.displayName("10.0.0.7", null, "10.0.0.7"),
        )
    }

    @Test
    fun `un dispositivo nuevo empieza sin marcar y con una aparicion`() {
        val now = 5_000L
        val device = NetworkAlertsMath.mergeDevice(null, scanned("10.0.0.9", hostname = "impresora"), now)

        assertEquals("ip:10.0.0.9", device.key)
        assertEquals("impresora", device.name)
        assertEquals(now, device.firstSeen)
        assertEquals(now, device.lastSeen)
        assertEquals(1, device.seenCount)
        assertFalse(device.isKnown)
    }

    @Test
    fun `un dispositivo guardado conserva su primera vez y suma apariciones`() {
        val previous = known(key = "mac:AA:BB", name = "tele", ip = "10.0.0.4", mac = "AA:BB")
        val merged = NetworkAlertsMath.mergeDevice(
            previous,
            scanned("10.0.0.4", mac = "aa:bb", hostname = "tele"),
            now = 9_000L,
        )

        assertEquals(previous.firstSeen, merged.firstSeen)
        assertEquals(9_000L, merged.lastSeen)
        assertEquals(2, merged.seenCount)
        assertEquals(previous.key, merged.key)
        assertTrue(merged.isKnown)
    }

    @Test
    fun `si el escaneo no trae nombre se conserva el anterior`() {
        val previous = known(key = "ip:10.0.0.4", name = "router-casa", ip = "10.0.0.4")
        val merged = NetworkAlertsMath.mergeDevice(previous, scanned("10.0.0.4"), now = 9_000L)

        assertEquals("router-casa", merged.name)
    }

    @Test
    fun `la mac se usa para no duplicar un aparato que cambia de ip`() {
        val previous = known(key = "mac:AA:BB", name = "tele", ip = "10.0.0.4", mac = "AA:BB")
        val merged = NetworkAlertsMath.mergeAll(
            existing = listOf(previous),
            scanned = listOf(scanned("10.0.0.8", mac = "aa:bb", hostname = "tele")),
            now = 9_000L,
        )

        assertEquals(1, merged.size)
        assertEquals("10.0.0.8", merged.first().ip)
        assertEquals(2, merged.first().seenCount)
    }

    @Test
    fun `la mezcla conserva los dispositivos que no aparecen`() {
        val previous = known(key = "mac:AA:BB", name = "tele", ip = "10.0.0.4", mac = "AA:BB")
        val merged = NetworkAlertsMath.mergeAll(
            existing = listOf(previous),
            scanned = listOf(scanned("10.0.0.9", hostname = "tablet")),
            now = 9_000L,
        )

        assertEquals(2, merged.size)
        assertTrue(merged.any { device -> device.name == "tele" })
    }

    @Test
    fun `la mezcla no cuenta dos veces el mismo dispositivo en un escaneo`() {
        val merged = NetworkAlertsMath.mergeAll(
            existing = emptyList(),
            scanned = listOf(
                scanned("10.0.0.9", mac = "AA:BB", hostname = "uno"),
                scanned("10.0.0.9", mac = "aa:bb", hostname = "uno"),
            ),
            now = 9_000L,
        )

        assertEquals(1, merged.size)
        assertEquals(1, merged.first().seenCount)
    }

    @Test
    fun `los desconocidos van primero y despues por ultima vez visto`() {
        val devices = listOf(
            known("mac:AA", "conocido-viejo", "10.0.0.1", lastSeen = 1_000L),
            known("mac:BB", "conocido-nuevo", "10.0.0.2", lastSeen = 8_000L),
            known("mac:CC", "nuevo", "10.0.0.3", lastSeen = 5_000L, isKnown = false),
        )

        val sorted = NetworkAlertsMath.sortDevices(devices)

        assertEquals(listOf("nuevo", "conocido-nuevo", "conocido-viejo"), sorted.map { it.name })
    }

    @Test
    fun `solo son nuevos los que no estaban guardados`() {
        val previous = listOf(known("mac:AA", "tele", "10.0.0.4", mac = "AA"))
        val fresh = NetworkAlertsMath.findNewDevices(
            existing = previous,
            scanned = listOf(
                scanned("10.0.0.4", mac = "AA", hostname = "tele"),
                scanned("10.0.0.9", hostname = "tablet"),
            ),
        )

        assertEquals(listOf("10.0.0.9"), fresh.map { device -> device.ip })
    }

    @Test
    fun `una ip ya conocida no se marca como nueva aunque falte la mac`() {
        val previous = listOf(known("mac:AA", "tele", "10.0.0.4", mac = "AA"))
        val fresh = NetworkAlertsMath.findNewDevices(
            existing = previous,
            scanned = listOf(scanned("10.0.0.4")),
        )

        assertTrue(fresh.isEmpty())
    }

    @Test
    fun `la edad relativa usa segundos minutos horas y dias`() {
        val now = 100_000_000L

        assertEquals(RelativeAgeKind.JUST_NOW, NetworkAlertsMath.relativeAge(now, now - 30_000L).kind)
        assertEquals(
            RelativeAge(RelativeAgeKind.MINUTES, 5),
            NetworkAlertsMath.relativeAge(now, now - 5 * 60_000L),
        )
        assertEquals(
            RelativeAge(RelativeAgeKind.HOURS, 3),
            NetworkAlertsMath.relativeAge(now, now - 3 * 3_600_000L),
        )
        assertEquals(
            RelativeAge(RelativeAgeKind.DAYS, 2),
            NetworkAlertsMath.relativeAge(now, now - 2 * 86_400_000L),
        )
    }

    @Test
    fun `el texto de la edad esta en espanol y no da tiempos negativos`() {
        val now = 100_000_000L

        assertEquals("hace un momento", NetworkAlertsMath.relativeAgeText(now, now))
        assertEquals("hace 5 min", NetworkAlertsMath.relativeAgeText(now, now - 5 * 60_000L))
        assertEquals("hace 2 h", NetworkAlertsMath.relativeAgeText(now, now - 2 * 3_600_000L))
        assertEquals("hace 1 d", NetworkAlertsMath.relativeAgeText(now, now - 86_400_000L))
        assertEquals("hace un momento", NetworkAlertsMath.relativeAgeText(now, now + 60_000L))
    }

    @Test
    fun `el texto de la notificacion nombra uno o varios dispositivos`() {
        assertEquals(
            "Nuevo dispositivo en tu red: impresora",
            NetworkAlertsMath.notificationText(listOf("impresora")),
        )
        assertEquals(
            "2 dispositivos nuevos en tu red: tele, tablet",
            NetworkAlertsMath.notificationText(listOf("tele", "tablet")),
        )
        assertEquals("", NetworkAlertsMath.notificationText(emptyList()))
    }

    @Test
    fun `la notificacion recorta la lista larga`() {
        assertEquals(
            "5 dispositivos nuevos en tu red: a, b, c y 2 más",
            NetworkAlertsMath.notificationText(listOf("a", "b", "c", "d", "e")),
        )
    }
}
