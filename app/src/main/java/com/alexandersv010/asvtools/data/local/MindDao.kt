package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.ActiveBreakEntity
import com.alexandersv010.asvtools.data.local.entity.MeditationSessionEntity
import com.alexandersv010.asvtools.data.local.entity.MoodEntryEntity
import com.alexandersv010.asvtools.data.local.entity.SleepCheckEntity
import kotlinx.coroutines.flow.Flow

/** Ánimo, meditación, sueño y pausas activas. */
@Dao
interface MindDao {

    @Insert
    suspend fun insertMood(entry: MoodEntryEntity): Long

    @Query("SELECT * FROM mood_entries ORDER BY fecha DESC, creadoEn DESC")
    fun observeMood(): Flow<List<MoodEntryEntity>>

    @Query("DELETE FROM mood_entries WHERE id = :id")
    suspend fun deleteMood(id: Long)

    @Insert
    suspend fun insertMeditation(session: MeditationSessionEntity): Long

    @Query("SELECT * FROM meditation_sessions ORDER BY inicio DESC")
    fun observeMeditation(): Flow<List<MeditationSessionEntity>>

    @Query("SELECT * FROM sleep_check WHERE fecha = :fecha")
    suspend fun sleepCheck(fecha: Long): SleepCheckEntity?

    @Query("SELECT * FROM sleep_check ORDER BY fecha DESC LIMIT 14")
    fun observeSleepChecks(): Flow<List<SleepCheckEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSleepCheck(check: SleepCheckEntity)

    @Insert
    suspend fun insertBreak(entry: ActiveBreakEntity): Long

    @Query("SELECT * FROM active_breaks ORDER BY creadoEn DESC")
    fun observeBreaks(): Flow<List<ActiveBreakEntity>>

    @Query("SELECT COUNT(*) FROM active_breaks WHERE fecha = :fecha")
    suspend fun breakCount(fecha: Long): Int
}
