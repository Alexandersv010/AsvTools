package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.SpeedTestRecordDao
import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Implementación de [SpeedHistoryRepository] sobre Room. */
@Singleton
class RoomSpeedHistoryRepository @Inject constructor(
    private val dao: SpeedTestRecordDao,
) : SpeedHistoryRepository {

    override fun observeAll(): Flow<List<SpeedTestRecordEntity>> = dao.observeAll()

    override suspend fun latest(): SpeedTestRecordEntity? = dao.latest()

    override suspend fun save(record: SpeedTestRecordEntity): Long = dao.insert(record)

    override suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun deleteAll() = dao.deleteAll()
}
