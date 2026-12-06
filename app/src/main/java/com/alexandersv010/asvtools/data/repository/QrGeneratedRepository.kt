package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.QrGeneratedEntity
import kotlinx.coroutines.flow.Flow

/** Repositorio del historial de QR generados. */
interface QrGeneratedRepository {

    fun observeGenerated(): Flow<List<QrGeneratedEntity>>

    suspend fun getById(generatedId: Long): QrGeneratedEntity?

    suspend fun save(generated: QrGeneratedEntity): Long

    suspend fun deleteById(generatedId: Long)
}
