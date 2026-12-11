package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.QrGeneratedEntity
import kotlinx.coroutines.flow.Flow

/** Acceso al historial de QR generados. */
@Dao
interface QrGeneratedDao {

    @Insert
    suspend fun insert(generated: QrGeneratedEntity): Long

    /** Codigos generados del mas reciente al mas antiguo. */
    @Query("SELECT * FROM qr_generated ORDER BY timestamp DESC")
    fun observeGenerated(): Flow<List<QrGeneratedEntity>>

    @Query("SELECT * FROM qr_generated WHERE id = :generatedId LIMIT 1")
    suspend fun getById(generatedId: Long): QrGeneratedEntity?

    @Query("DELETE FROM qr_generated WHERE id = :generatedId")
    suspend fun deleteById(generatedId: Long)

    @Query("DELETE FROM qr_generated")
    suspend fun deleteAllGenerated()
}
