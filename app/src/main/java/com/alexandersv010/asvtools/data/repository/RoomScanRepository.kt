package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.ScanDao
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.ScanWithDevices
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementación de [ScanRepository] sobre Room.
 *
 * Convierte las filas de presencia que devuelve el DAO en el resultado
 * legible de la comparación: nuevos, desaparecidos y presentes en ambos.
 */
@Singleton
class RoomScanRepository @Inject constructor(
    private val scanDao: ScanDao,
) : ScanRepository {

    override fun observeScans(): Flow<List<ScanWithDevices>> = scanDao.observeScans()

    override fun observeLatestScan(): Flow<ScanEntity?> =
        scanDao.observeLatestScan().map { scans -> scans.firstOrNull() }

    override suspend fun getScan(scanId: Long): ScanWithDevices? =
        scanDao.getScanWithDevices(scanId)

    override suspend fun saveScan(scan: ScanEntity, devices: List<DeviceEntity>): Long =
        scanDao.insertScanWithDevices(scan, devices)

    override suspend fun findFirstSeenByMac(mac: String): Long? =
        scanDao.findFirstDeviceSeenByMac(mac)?.firstSeen

    override suspend fun compareScans(firstScanId: Long, secondScanId: Long): ScanComparison {
        val presence = scanDao.compareDevices(firstScanId, secondScanId)

        return ScanComparison(
            newDevices = presence.filter { entry -> !entry.inFirst && entry.inSecond }
                .map { entry -> entry.ip },
            missingDevices = presence.filter { entry -> entry.inFirst && !entry.inSecond }
                .map { entry -> entry.ip },
            unchangedDevices = presence.filter { entry -> entry.inFirst && entry.inSecond }
                .map { entry -> entry.ip },
        )
    }
}
