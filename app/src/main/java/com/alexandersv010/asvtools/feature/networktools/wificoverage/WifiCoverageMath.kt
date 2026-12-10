package com.alexandersv010.asvtools.feature.networktools.wificoverage

/** Calidad de la señal medida en una habitación. */
enum class SignalClass { GOOD, FAIR, POOR }

/** Una medida de una red en una habitación. */
data class RoomScan(
    val id: Long,
    val roomId: Long,
    val ssid: String,
    val bssid: String,
    val rssiDbm: Int,
    val channel: Int?,
    val band: String,
    val createdAt: Long,
)

/** Habitación con su nombre. */
data class CoverageRoom(
    val id: Long,
    val name: String,
    val createdAt: Long,
)

/** Media de una red en una habitación. */
data class RoomSignal(
    val roomId: Long,
    val roomName: String,
    val rssiDbm: Int,
    val signalClass: SignalClass,
    val channel: Int?,
    val band: String,
)

/** Resumen de una red (SSID) por habitaciones. */
data class NetworkCoverage(
    val ssid: String,
    val rooms: List<RoomSignal>,
    val averageRssiDbm: Int,
    val signalClass: SignalClass,
    val bestRoom: RoomSignal?,
    val worstRoom: RoomSignal?,
)

/** Canal con su número de redes alrededor. */
data class ChannelCount(
    val channel: Int,
    val count: Int,
)

/** Recomendación de canal por banda. */
data class ChannelRecommendation(
    val band24Counts: List<ChannelCount>,
    val band24Best: Int?,
    val band5Counts: List<ChannelCount>,
    val band5Best: Int?,
)

/**
 * Lógica pura del mapa de cobertura WiFi: clasifica la señal, agrupa por red y
 * habitación, encuentra la mejor y la peor, y recomienda el canal menos usado.
 */
object WifiCoverageMath {

    const val GOOD_MIN_DBM = -60
    const val FAIR_MIN_DBM = -70

    val CHANNELS_24 = listOf(1, 6, 11)
    val CHANNELS_5 = listOf(36, 40, 44, 48, 149, 153, 157, 161)

    /** Color de la señal a partir de los dBm. */
    fun signalClass(rssiDbm: Int?): SignalClass = when {
        rssiDbm == null -> SignalClass.POOR
        rssiDbm >= GOOD_MIN_DBM -> SignalClass.GOOD
        rssiDbm >= FAIR_MIN_DBM -> SignalClass.FAIR
        else -> SignalClass.POOR
    }

    /** Media de los dBm de unos valores; null si no hay ninguno. */
    fun averageRssi(values: List<Int>): Int? =
        if (values.isEmpty()) null else values.average().toInt()

    /**
     * Agrupa las medidas por SSID y habitación y calcula mejor y peor.
     *
     * Si una habitación tiene varias medidas de la misma red (varios puntos de
     * acceso o repeticiones), se usa la media.
     */
    fun coverage(
        rooms: List<CoverageRoom>,
        scans: List<RoomScan>,
    ): List<NetworkCoverage> {
        val roomNames = rooms.associate { room -> room.id to room.name }

        return scans.groupBy { scan -> scan.ssid }
            .map { (ssid, group) ->
                val byRoom = group.groupBy { scan -> scan.roomId }
                    .map { (roomId, roomScans) ->
                        val average = averageRssi(roomScans.map { scan -> scan.rssiDbm }) ?: 0
                        val first = roomScans.first()
                        RoomSignal(
                            roomId = roomId,
                            roomName = roomNames[roomId] ?: "Habitación",
                            rssiDbm = average,
                            signalClass = signalClass(average),
                            channel = first.channel,
                            band = first.band,
                        )
                    }
                    .sortedByDescending { signal -> signal.rssiDbm }

                val overall = averageRssi(byRoom.map { signal -> signal.rssiDbm }) ?: 0
                NetworkCoverage(
                    ssid = ssid,
                    rooms = byRoom,
                    averageRssiDbm = overall,
                    signalClass = signalClass(overall),
                    bestRoom = byRoom.firstOrNull(),
                    worstRoom = byRoom.lastOrNull(),
                )
            }
            .sortedByDescending { network -> network.averageRssiDbm }
    }

    /**
     * Cuenta las redes por canal, sin contar [ownSsid].
     *
     * Las redes del propio dueño no son interferencia, así que se excluyen.
     */
    fun channelCounts(
        scans: List<RoomScan>,
        ownSsid: String?,
        channels: List<Int>,
    ): List<ChannelCount> {
        val visible = scans
            .filter { scan -> ownSsid == null || scan.ssid != ownSsid }
            .mapNotNull { scan -> scan.channel }
            .toSet()

        return channels.map { channel ->
            ChannelCount(channel = channel, count = visible.count { used -> used == channel })
        }
    }

    /** Canal con menos redes; si empatan, el más bajo. */
    fun bestChannel(counts: List<ChannelCount>): Int? =
        counts.minWithOrNull(compareBy<ChannelCount> { item -> item.count }.thenBy { item -> item.channel })
            ?.channel

    /** Recomendación completa para 2,4 y 5 GHz. */
    fun recommend(scans: List<RoomScan>, ownSsid: String?): ChannelRecommendation {
        val counts24 = channelCounts(scans, ownSsid, CHANNELS_24)
        val counts5 = channelCounts(scans, ownSsid, CHANNELS_5)
        return ChannelRecommendation(
            band24Counts = counts24,
            band24Best = bestChannel(counts24),
            band5Counts = counts5,
            band5Best = bestChannel(counts5),
        )
    }

    /** Texto corto de la señal para la tabla. */
    fun signalLabel(rssiDbm: Int): String = "$rssiDbm dBm"
}
