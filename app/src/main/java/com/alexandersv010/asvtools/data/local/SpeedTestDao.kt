package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a los resultados guardados del test de velocidad. */
@Dao
interface SpeedTestDao {

    @Insert
    suspend fun insert(result: SpeedTestResultEntity): Long

    /** Resultados del más reciente al más antiguo. */
    @Query("SELECT * FROM speed_test_results ORDER BY timestamp DESC")
    fun observeResults(): Flow<List<SpeedTestResultEntity>>

    /** Últimos resultados, para el historial global. */
    @Query("SELECT * FROM speed_test_results ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 20): Flow<List<SpeedTestResultEntity>>

    @Query("DELETE FROM speed_test_results WHERE id = :resultId")
    suspend fun deleteById(resultId: Long)

    /** Borra todo el historial de velocidad. */
    @Query("DELETE FROM speed_test_results")
    suspend fun deleteAll()
}
