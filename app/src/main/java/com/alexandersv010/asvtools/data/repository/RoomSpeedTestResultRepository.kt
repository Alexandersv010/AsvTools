package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.SpeedTestDao
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Implementación de [SpeedTestResultRepository] sobre Room. */
@Singleton
class RoomSpeedTestResultRepository @Inject constructor(
    private val speedTestDao: SpeedTestDao,
) : SpeedTestResultRepository {

    override fun observeResults(): Flow<List<SpeedTestResultEntity>> =
        speedTestDao.observeResults()

    override suspend fun saveResult(result: SpeedTestResultEntity): Long =
        speedTestDao.insert(result)

    override suspend fun deleteAll() {
        speedTestDao.deleteAll()
    }
}
