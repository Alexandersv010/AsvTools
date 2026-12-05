package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.StabilityDao
import com.alexandersv010.asvtools.data.local.entity.StabilitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionWithSamples
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/**
 * Implementación de [StabilityRepository] sobre Room.
 *
 * Ordena las muestras por tiempo al leerlas para que la gráfica y el CSV
 * siempre se pinten en el mismo orden en que se midieron.
 */
@Singleton
class RoomStabilityRepository @Inject constructor(
    private val stabilityDao: StabilityDao,
) : StabilityRepository {

    override fun observeSessions(): Flow<List<StabilitySessionEntity>> =
        stabilityDao.observeSessions()

    override suspend fun getSession(sessionId: Long): StabilitySessionWithSamples? =
        stabilityDao.getSessionWithSamples(sessionId)?.sorted()

    override suspend fun getPreviousSession(startedAt: Long): StabilitySessionWithSamples? =
        stabilityDao.getPreviousSession(startedAt)?.sorted()

    override suspend fun saveSession(
        session: StabilitySessionEntity,
        samples: List<StabilitySampleEntity>,
    ): Long = stabilityDao.insertSessionWithSamples(session, samples)

    override suspend fun deleteSession(sessionId: Long) =
        stabilityDao.deleteSession(sessionId)

    override suspend fun deleteAll() = stabilityDao.deleteAll()

    private fun StabilitySessionWithSamples.sorted(): StabilitySessionWithSamples =
        copy(samples = samples.sortedBy { sample -> sample.timestamp })
}
