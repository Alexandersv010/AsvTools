package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import kotlinx.coroutines.flow.Flow

/** Repositorio del historial de tests de velocidad. */
interface SpeedTestResultRepository {

    /** Resultados guardados, del más reciente al más antiguo. */
    fun observeResults(): Flow<List<SpeedTestResultEntity>>

    /** Guarda un resultado y devuelve su id. */
    suspend fun saveResult(result: SpeedTestResultEntity): Long

    /** Borra todo el historial de velocidad. */
    suspend fun deleteAll()
}
