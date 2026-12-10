package com.alexandersv010.asvtools.feature.networktools.wificoverage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WifiCoverageMathTest {

    private fun scan(
        ssid: String,
        roomId: Long,
        rssi: Int,
        channel: Int? = 6,
        bssid: String = "AA:BB:CC:DD:EE:FF",
        id: Long = 1L,
    ) = RoomScan(
        id = id,
        roomId = roomId,
        ssid = ssid,
        bssid = bssid,
        rssiDbm = rssi,
        channel = channel,
        band = if ((channel ?: 6) <= 14) "2,4 GHz" else "5 GHz",
        createdAt = 1_000L,
    )

    private val rooms = listOf(
        CoverageRoom(1L, "Salón", 1_000L),
        CoverageRoom(2L, "Cocina", 1_000L),
    )

    @Test
    fun `la senal se clasifica en tres colores`() {
        assertEquals(SignalClass.GOOD, WifiCoverageMath.signalClass(-50))
        assertEquals(SignalClass.GOOD, WifiCoverageMath.signalClass(-60))
        assertEquals(SignalClass.FAIR, WifiCoverageMath.signalClass(-65))
        assertEquals(SignalClass.FAIR, WifiCoverageMath.signalClass(-70))
        assertEquals(SignalClass.POOR, WifiCoverageMath.signalClass(-75))
        assertEquals(SignalClass.POOR, WifiCoverageMath.signalClass(null))
    }

    @Test
    fun `la media de senal redondea`() {
        assertEquals(-60, WifiCoverageMath.averageRssi(listOf(-50, -70)))
        assertNull(WifiCoverageMath.averageRssi(emptyList()))
    }

    @Test
    fun `la cobertura agrupa por red y habitacion`() {
        val coverage = WifiCoverageMath.coverage(
            rooms = rooms,
            scans = listOf(
                scan("Casa", 1L, -45, id = 1),
                scan("Casa", 2L, -72, id = 2),
                scan("Casa", 2L, -68, id = 3),
            ),
        )

        assertEquals(1, coverage.size)
        val network = coverage.first()
        assertEquals("Casa", network.ssid)
        assertEquals(2, network.rooms.size)
        assertEquals("Salón", network.bestRoom?.roomName)
        assertEquals("Cocina", network.worstRoom?.roomName)
    }

    @Test
    fun `la media de una habitacion usa todas sus medidas`() {
        val coverage = WifiCoverageMath.coverage(
            rooms = rooms,
            scans = listOf(scan("Casa", 2L, -70, id = 1), scan("Casa", 2L, -60, id = 2)),
        )

        assertEquals(-65, coverage.first().rooms.first().rssiDbm)
        assertEquals(SignalClass.FAIR, coverage.first().rooms.first().signalClass)
    }

    @Test
    fun `las redes se ordenan por senal media`() {
        val coverage = WifiCoverageMath.coverage(
            rooms = rooms,
            scans = listOf(
                scan("Lejos", 1L, -80, id = 1),
                scan("Cerca", 1L, -40, id = 2),
            ),
        )

        assertEquals(listOf("Cerca", "Lejos"), coverage.map { network -> network.ssid })
    }

    @Test
    fun `el canal propio no cuenta como interferencia`() {
        val counts = WifiCoverageMath.channelCounts(
            scans = listOf(
                scan("Casa", 1L, -50, channel = 6, id = 1),
                scan("Vecino", 1L, -70, channel = 6, id = 2),
                scan("Otro", 1L, -80, channel = 1, id = 3),
            ),
            ownSsid = "Casa",
            channels = WifiCoverageMath.CHANNELS_24,
        )

        assertEquals(1, counts.first { count -> count.channel == 6 }.count)
        assertEquals(1, counts.first { count -> count.channel == 1 }.count)
        assertEquals(0, counts.first { count -> count.channel == 11 }.count)
    }

    @Test
    fun `el mejor canal es el que tiene menos redes`() {
        val counts = listOf(
            ChannelCount(1, 4),
            ChannelCount(6, 1),
            ChannelCount(11, 2),
        )

        assertEquals(6, WifiCoverageMath.bestChannel(counts))
        assertEquals(1, WifiCoverageMath.bestChannel(listOf(
            ChannelCount(1, 0),
            ChannelCount(6, 0),
        )))
        assertNull(WifiCoverageMath.bestChannel(emptyList()))
    }

    @Test
    fun `la recomendacion cubre 2 y 5 GHz`() {
        val recommendation = WifiCoverageMath.recommend(
            scans = listOf(
                scan("Casa", 1L, -50, channel = 6, id = 1),
                scan("Vecino", 1L, -70, channel = 6, id = 2),
                scan("Vecino5", 1L, -75, channel = 44, id = 3),
            ),
            ownSsid = "Casa",
        )

        assertEquals(3, recommendation.band24Counts.size)
        assertEquals(8, recommendation.band5Counts.size)
        assertEquals(1, recommendation.band24Best)
        assertEquals(36, recommendation.band5Best)
    }

    @Test
    fun `sin redes visibles no hay canal recomendado`() {
        val recommendation = WifiCoverageMath.recommend(emptyList(), ownSsid = null)

        assertEquals(1, recommendation.band24Best)
        assertEquals(36, recommendation.band5Best)
        assertEquals(0, recommendation.band24Counts.first().count)
    }

    @Test
    fun `el texto de la senal lleva las unidades`() {
        assertEquals("-67 dBm", WifiCoverageMath.signalLabel(-67))
    }
}
