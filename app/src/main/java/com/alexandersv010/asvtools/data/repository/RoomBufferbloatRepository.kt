package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.BufferbloatDao
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Implementación de [BufferbloatRepository] sobre Room. */
@Singleton
class RoomBufferbloatRepository @Inject constructor(
    private val bufferbloatDao: BufferbloatDao,
) : BufferbloatRepository {

    override fun observeResults(): Flow<List<BufferbloatResultEntity>> =
        bufferbloatDao.observeResults()

    override suspend fun getResult(resultId: Long): BufferbloatResultEntity? =
        bufferbloatDao.getResult(resultId)

    override suspend fun saveResult(result: BufferbloatResultEntity): Long =
        bufferbloatDao.insert(result)

    override suspend fun deleteResult(resultId: Long) =
        bufferbloatDao.deleteResult(resultId)

    override suspend fun deleteAll() = bufferbloatDao.deleteAll()
}
