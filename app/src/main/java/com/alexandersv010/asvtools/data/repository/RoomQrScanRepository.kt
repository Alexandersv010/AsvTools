package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.QrScanDao
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Implementación de [QrScanRepository] sobre Room. */
@Singleton
class RoomQrScanRepository @Inject constructor(
    private val qrScanDao: QrScanDao,
) : QrScanRepository {

    override fun observeScans(): Flow<List<QrScanEntity>> = qrScanDao.observeScans()

    override suspend fun saveScan(scan: QrScanEntity): Long = qrScanDao.insert(scan)

    override suspend fun deleteAll() = qrScanDao.deleteAll()
}
