package com.alexandersv010.asvtools.feature.wifi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WifiModelsTest {

    @Test
    fun `mantiene la clasificacion de WPA2 WPA3 abierta y WEP`() {
        assertEquals(WifiSecurity.WPA3, securityFromCapabilities("[RSN-SAE-CCMP][ESS]"))
        assertEquals(
            WifiSecurity.WPA2_WPA3,
            securityFromCapabilities("[RSN-SAE-PSK-CCMP][ESS]"),
        )
        assertEquals(WifiSecurity.WPA2, securityFromCapabilities("[WPA2-PSK-CCMP][RSN-PSK-CCMP][ESS]"))
        assertEquals(WifiSecurity.OPEN, securityFromCapabilities("[ESS]"))
        assertFalse(WifiSecurity.OPEN.isSecure)
        assertEquals(WifiSecurity.WEP, securityFromCapabilities("[WEP][ESS]"))
        assertFalse(WifiSecurity.WEP.isSecure)
        assertEquals(WifiSecurity.UNKNOWN, securityFromCapabilities(null))
    }

    @Test
    fun `el filtro de 6 GHz solo deja las redes de esa banda`() {
        val networks = listOf(
            network(bssid = "AA:00:01", band = WifiBand.GHZ_2_4, frequency = 2437),
            network(bssid = "AA:00:02", band = WifiBand.GHZ_5, frequency = 5200),
            network(bssid = "AA:00:03", band = WifiBand.GHZ_6, frequency = 6135),
        )

        val filtered = filterNetworks(networks, WifiFilter.BAND_6)

        assertEquals(listOf("AA:00:03"), filtered.map { it.bssid })
        assertEquals(3, filterNetworks(networks, WifiFilter.ALL).size)
    }

    @Test
    fun `las redes seguras siguen saliendo en su filtro`() {
        val networks = listOf(
            network(bssid = "AA:00:01", security = WifiSecurity.WPA3),
            network(bssid = "AA:00:02", security = WifiSecurity.OPEN),
        )

        val filtered = filterNetworks(networks, WifiFilter.SECURE)

        assertEquals(listOf("AA:00:01"), filtered.map { it.bssid })
    }

    @Test
    fun `la banda y el canal de 6 GHz se calculan desde la frecuencia`() {
        assertEquals(WifiBand.GHZ_6, bandForFrequency(6135))
        assertEquals(1, channelForFrequency(5955))
        assertEquals(37, channelForFrequency(6135))
    }

    private fun network(
        bssid: String,
        band: WifiBand = WifiBand.GHZ_2_4,
        frequency: Int = 2412,
        security: WifiSecurity = WifiSecurity.WPA2,
    ) = NearbyNetwork(
        ssid = "Red",
        bssid = bssid,
        vendor = null,
        frequencyMhz = frequency,
        channel = channelForFrequency(frequency),
        band = band,
        channelWidthMhz = 20,
        security = security,
        capabilities = "",
        rssiDbm = -50,
        signalPercent = 80,
        groupKey = "Red",
        distanceMeters = null,
    )
}
