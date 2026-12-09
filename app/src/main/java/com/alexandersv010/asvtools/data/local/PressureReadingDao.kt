package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.PressureReadingEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a las lecturas guardadas del altímetro. */
@Dao
interface PressureReadingDao {

    @Query("SELECT * FROM pressure_readings ORDER BY recordedAt DESC")
    fun observeAll(): Flow<List<PressureReadingEntity>>

    @Insert
    suspend fun insert(reading: PressureReadingEntity): Long

    @Query("DELETE FROM pressure_readings WHERE id = :readingId")
    suspend fun delete(readingId: Long)

    @Query("DELETE FROM pressure_readings")
    suspend fun deleteAll()
}
