package com.alexandersv010.asvtools.data.repository

import androidx.room.withTransaction
import com.alexandersv010.asvtools.data.local.AsvToolsDatabase
import com.alexandersv010.asvtools.data.local.BtDao
import com.alexandersv010.asvtools.data.local.entity.BtDeviceEntity
import com.alexandersv010.asvtools.data.local.entity.BtIgnoredEntity
import com.alexandersv010.asvtools.data.local.entity.BtSightingEntity
import com.alexandersv010.asvtools.data.local.entity.BtWatchSessionEntity
import com.alexandersv010.asvtools.feature.bluetooth.BleCompanies
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceKind
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceSnapshot
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** Implementación de [BtRepository] sobre Room. */
@Singleton
class RoomBtRepository @Inject constructor(
    private val database: AsvToolsDatabase,
    private val btDao: BtDao,
) : BtRepository {

    override fun observeDevices(): Flow<List<BtDeviceEntity>> = flow {
        cleanupOldSightings()
        emitAll(btDao.observeDevices())
    }

    override suspend fun getDevice(address: String): BtDeviceEntity? =
        btDao.getDevice(address)

    override suspend fun saveScan(devices: List<BleDeviceSnapshot>) {
        if (devices.isEmpty()) return

        val existing = btDao.getDevices().associateBy { device -> device.address }
        val now = System.currentTimeMillis()
        val savedDevices = devices.map { device ->
            val previous = existing[device.address]
            BtDeviceEntity(
                address = device.address,
                name = if (device.name != "Desconocido") {
                    device.name
                } else {
                    previous?.name ?: device.name
                },
                type = if (device.kind != BleDeviceKind.UNKNOWN) {
                    device.kind.name
                } else {
                    previous?.type ?: device.kind.name
                },
                firstSeen = previous?.firstSeen ?: device.firstSeen,
                lastSeen = maxOf(previous?.lastSeen ?: 0L, device.lastSeen),
                maxRssi = maxOf(previous?.maxRssi ?: Int.MIN_VALUE, device.rssiMax),
                avgRssi = previous?.avgRssi ?: device.rssiEma,
                manufacturer = device.manufacturerId?.let(BleCompanies::labelOf)
                    ?: previous?.manufacturer,
                isFavorite = previous?.isFavorite ?: false,
            )
        }
        val sightings = devices.map { device ->
            BtSightingEntity(
                address = device.address,
                timestamp = device.lastSeen,
                rssi = device.rssiEma.toInt(),
            )
        }

        database.withTransaction {
            btDao.upsertDevices(savedDevices)
            btDao.insertSightings(sightings)
            savedDevices.forEach { device -> btDao.refreshAverageRssi(device.address) }
            btDao.deleteSightingsBefore(now - MAX_SIGHTING_AGE_MS)
        }
    }

    override suspend fun setFavorite(address: String, favorite: Boolean) {
        btDao.setFavorite(address, favorite)
    }

    override suspend fun clearHistory() {
        database.withTransaction {
            btDao.deleteAllSightings()
            btDao.deleteNonFavoriteDevices()
        }
    }

    override fun observeIgnored(): Flow<List<BtIgnoredEntity>> = btDao.observeIgnored()

    override suspend fun getIgnoredAddresses(): Set<String> =
        btDao.getIgnoredAddresses().toSet()

    override suspend fun addIgnored(address: String, label: String) {
        btDao.upsertIgnored(
            BtIgnoredEntity(
                address = address,
                label = label,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun removeIgnored(address: String) {
        btDao.deleteIgnored(address)
    }

    override suspend fun saveWatchSessions(sessions: List<BtWatchSessionEntity>) {
        if (sessions.isEmpty()) return
        btDao.insertWatchSessions(sessions)
    }

    private suspend fun cleanupOldSightings() {
        btDao.deleteSightingsBefore(System.currentTimeMillis() - MAX_SIGHTING_AGE_MS)
    }

    private companion object {
        /** Los avistamientos se conservan 30 días. */
        const val MAX_SIGHTING_AGE_MS = 30L * 24L * 60L * 60L * 1000L
    }
}
