package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.alexandersv010.asvtools.data.local.entity.SpeedScheduleEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedScheduleResultEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a las programaciones del test de velocidad y su historial. */
@Dao
interface SpeedScheduleDao {

    @Query("SELECT * FROM speed_schedules ORDER BY createdAt ASC")
    fun observeSchedules(): Flow<List<SpeedScheduleEntity>>

    @Query("SELECT * FROM speed_schedules WHERE id = :scheduleId")
    suspend fun findSchedule(scheduleId: Long): SpeedScheduleEntity?

    @Insert
    suspend fun insertSchedule(schedule: SpeedScheduleEntity): Long

    @Update
    suspend fun updateSchedule(schedule: SpeedScheduleEntity)

    @Query("DELETE FROM speed_schedules WHERE id = :scheduleId")
    suspend fun deleteSchedule(scheduleId: Long)

    /** Todos los resultados, del más reciente al más antiguo. */
    @Query("SELECT * FROM speed_schedule_results ORDER BY timestamp DESC")
    fun observeResults(): Flow<List<SpeedScheduleResultEntity>>

    @Insert
    suspend fun insertResult(result: SpeedScheduleResultEntity): Long
}
