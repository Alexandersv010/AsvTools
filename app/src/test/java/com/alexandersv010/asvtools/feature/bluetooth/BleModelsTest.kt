package com.alexandersv010.asvtools.feature.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BleModelsTest {

    @Test
    fun `los dispositivos emparejados van primero y luego por senal`() {
        val devices = listOf(
            snapshot(address = "AA:00:01", rssiEma = -40.0, bonded = false),
            snapshot(address = "AA:00:02", rssiEma = -80.0, bonded = true),
            snapshot(address = "AA:00:03", rssiEma = -55.0, bonded = false),
            snapshot(address = "AA:00:04", rssiEma = -60.0, bonded = true),
        )

        val sorted = sortBleDevices(devices)

        assertEquals(
            listOf("AA:00:04", "AA:00:02", "AA:00:01", "AA:00:03"),
            sorted.map { device -> device.address },
        )
    }

    @Test
    fun `sin emparejados mantiene el orden por senal`() {
        val devices = listOf(
            snapshot(address = "AA:00:01", rssiEma = -70.0),
            snapshot(address = "AA:00:02", rssiEma = -45.0),
        )

        assertEquals(
            listOf("AA:00:02", "AA:00:01"),
            sortBleDevices(devices).map { device -> device.address },
        )
    }

    @Test
    fun `guarda el fabricante OUI y el estado de emparejamiento`() {
        val bonded = snapshot(address = "AA:00:01", rssiEma = -50.0, vendor = "TP-Link", bonded = true)
        assertTrue(bonded.bonded)
        assertEquals("TP-Link", bonded.vendor)

        val free = snapshot(address = "AA:00:02", rssiEma = -50.0)
        assertFalse(free.bonded)
        assertEquals(null, free.vendor)
    }

    private fun snapshot(
        address: String,
        rssiEma: Double,
        bonded: Boolean = false,
        vendor: String? = null,
    ) = BleDeviceSnapshot(
        address = address,
        name = "Prueba",
        rssi = rssiEma.toInt(),
        rssiEma = rssiEma,
        rssiMax = rssiEma.toInt(),
        firstSeen = 1L,
        lastSeen = 2L,
        trend = SignalTrend.STABLE,
        manufacturerId = null,
        manufacturerName = null,
        manufacturerDataHex = null,
        serviceUuids = emptyList(),
        connectable = false,
        rawAdvertisementHex = null,
        kind = BleDeviceKind.UNKNOWN,
        seenCount = 1,
        vendor = vendor,
        bonded = bonded,
    )
}
