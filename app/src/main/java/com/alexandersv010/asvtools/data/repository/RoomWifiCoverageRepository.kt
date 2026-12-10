package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.WifiCoverageDao
import com.alexandersv010.asvtools.data.local.entity.WifiRoomEntity
import com.alexandersv010.asvtools.data.local.entity.WifiRoomScanEntity
import com.alexandersv010.asvtools.feature.networktools.wificoverage.CoverageRoom
import com.alexandersv010.asvtools.feature.networktools.wificoverage.RoomScan
import com.alexandersv010.asvtools.feature.networktools.wificoverage.WifiCoverageRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Implementación de [WifiCoverageRepository] sobre Room. */
@Singleton
class RoomWifiCoverageRepository @Inject constructor(
    private val dao: WifiCoverageDao,
) : WifiCoverageRepository {

    override fun observeRooms(): Flow<List<CoverageRoom>> =
        dao.observeRooms().map { entities -> entities.map { entity -> entity.toRoom() } }

    override fun observeScans(): Flow<List<RoomScan>> =
        dao.observeScans().map { entities -> entities.map { entity -> entity.toScan() } }

    override suspend fun addRoom(name: String): Long = dao.insertRoom(
        WifiRoomEntity(name = name.trim(), createdAt = System.currentTimeMillis()),
    )

    override suspend fun deleteRoom(roomId: Long) = dao.deleteRoom(roomId)

    override suspend fun replaceRoomScans(roomId: Long, scans: List<RoomScan>) {
        dao.deleteScansForRoom(roomId)
        if (scans.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.insertScans(
            scans.map { scan ->
                WifiRoomScanEntity(
                    roomId = roomId,
                    ssid = scan.ssid,
                    bssid = scan.bssid,
                    rssi = scan.rssiDbm,
                    channel = scan.channel,
                    band = scan.band,
                    createdAt = now,
                )
            },
        )
    }

    private fun WifiRoomEntity.toRoom(): CoverageRoom =
        CoverageRoom(id = id, name = name, createdAt = createdAt)

    private fun WifiRoomScanEntity.toScan(): RoomScan = RoomScan(
        id = id,
        roomId = roomId,
        ssid = ssid,
        bssid = bssid,
        rssiDbm = rssi,
        channel = channel,
        band = band,
        createdAt = createdAt,
    )
}
