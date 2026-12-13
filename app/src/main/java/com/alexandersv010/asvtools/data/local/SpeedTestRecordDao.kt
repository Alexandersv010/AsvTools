package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import kotlinx.coroutines.flow.Flow

/** Acceso al historial de velocidad con la red de cada test. */
@Dao
interface SpeedTestRecordDao {

    @Insert
    suspend fun insert(record: SpeedTestRecordEntity): Long

    /** Todos los tests, del más reciente al más antiguo. */
    @Query("SELECT * FROM speed_tests ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<SpeedTestRecordEntity>>

    /** El test más reciente, o null si todavía no hay ninguno. */
    @Query("SELECT * FROM speed_tests ORDER BY timestamp DESC LIMIT 1")
    suspend fun latest(): SpeedTestRecordEntity?

    @Query("DELETE FROM speed_tests WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM speed_tests")
    suspend fun deleteAll()
}
