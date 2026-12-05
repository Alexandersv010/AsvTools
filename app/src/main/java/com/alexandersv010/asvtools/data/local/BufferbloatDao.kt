package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity
import kotlinx.coroutines.flow.Flow

/** Acceso al historial de tests de bufferbloat. */
@Dao
interface BufferbloatDao {

    @Insert
    suspend fun insert(result: BufferbloatResultEntity): Long

    /** Resultados del más reciente al más antiguo. */
    @Query("SELECT * FROM bufferbloat_results ORDER BY timestamp DESC")
    fun observeResults(): Flow<List<BufferbloatResultEntity>>

    /** Un resultado concreto, o null si ya no existe. */
    @Query("SELECT * FROM bufferbloat_results WHERE id = :resultId")
    suspend fun getResult(resultId: Long): BufferbloatResultEntity?

    /** Borra un resultado concreto. */
    @Query("DELETE FROM bufferbloat_results WHERE id = :resultId")
    suspend fun deleteResult(resultId: Long)

    /** Borra todo el historial. */
    @Query("DELETE FROM bufferbloat_results")
    suspend fun deleteAll()
}
