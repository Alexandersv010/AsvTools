package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.ChargingSessionDao
import com.alexandersv010.asvtools.data.local.entity.ChargingSessionEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Historial local de sesiones de carga. */
interface ChargingHistoryRepository {

    fun observeAll(): Flow<List<ChargingSessionEntity>>

    suspend fun insert(session: ChargingSessionEntity): Long

    suspend fun delete(sessionId: Long)

    suspend fun deleteAll()
}

/** Implementación Room: solo la base local, sin red ni cuentas. */
@Singleton
class RoomChargingHistoryRepository @Inject constructor(
    private val dao: ChargingSessionDao,
) : ChargingHistoryRepository {

    override fun observeAll(): Flow<List<ChargingSessionEntity>> = dao.observeAll()

    override suspend fun insert(session: ChargingSessionEntity): Long = dao.insert(session)

    override suspend fun delete(sessionId: Long) = dao.deleteById(sessionId)

    override suspend fun deleteAll() = dao.deleteAll()
}
