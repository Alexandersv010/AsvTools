package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity
import kotlinx.coroutines.flow.Flow

/** Repositorio del historial de bufferbloat. */
interface BufferbloatRepository {

    /** Resultados del más reciente al más antiguo. */
    fun observeResults(): Flow<List<BufferbloatResultEntity>>

    /** Un resultado concreto, o null si no existe. */
    suspend fun getResult(resultId: Long): BufferbloatResultEntity?

    /** Guarda un resultado y devuelve su id. */
    suspend fun saveResult(result: BufferbloatResultEntity): Long

    /** Borra un resultado concreto. */
    suspend fun deleteResult(resultId: Long)

    /** Borra todo el historial. */
    suspend fun deleteAll()
}
