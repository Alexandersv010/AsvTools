package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import kotlinx.coroutines.flow.Flow

/** Repositorio del historial de velocidad con su red. */
interface SpeedHistoryRepository {

    /** Tests guardados, del más reciente al más antiguo. */
    fun observeAll(): Flow<List<SpeedTestRecordEntity>>

    /** El último test guardado, para el informe de red. */
    suspend fun latest(): SpeedTestRecordEntity?

    /** Guarda un test y devuelve su id. */
    suspend fun save(record: SpeedTestRecordEntity): Long

    /** Borra un test concreto. */
    suspend fun delete(id: Long)

    /** Borra todo el historial. */
    suspend fun deleteAll()
}
