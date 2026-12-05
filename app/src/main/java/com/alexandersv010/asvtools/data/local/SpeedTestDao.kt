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

    /** Borra todo el historial de velocidad. */
    @Query("DELETE FROM speed_test_results")
    suspend fun deleteAll()
}
