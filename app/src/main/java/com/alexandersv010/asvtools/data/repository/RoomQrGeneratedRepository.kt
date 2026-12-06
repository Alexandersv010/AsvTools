package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.QrGeneratedDao
import com.alexandersv010.asvtools.data.local.entity.QrGeneratedEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Implementación de [QrGeneratedRepository] sobre Room. */
@Singleton
class RoomQrGeneratedRepository @Inject constructor(
    private val qrGeneratedDao: QrGeneratedDao,
) : QrGeneratedRepository {

    override fun observeGenerated(): Flow<List<QrGeneratedEntity>> =
        qrGeneratedDao.observeGenerated()

    override suspend fun getById(generatedId: Long): QrGeneratedEntity? =
        qrGeneratedDao.getById(generatedId)

    override suspend fun save(generated: QrGeneratedEntity): Long =
        qrGeneratedDao.insert(generated)

    override suspend fun deleteById(generatedId: Long) =
        qrGeneratedDao.deleteById(generatedId)
}
