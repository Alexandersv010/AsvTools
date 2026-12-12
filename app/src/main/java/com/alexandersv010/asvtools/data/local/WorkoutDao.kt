package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.alexandersv010.asvtools.data.local.entity.WorkoutSessionEntity
import com.alexandersv010.asvtools.data.local.entity.WorkoutSetEntity
import com.alexandersv010.asvtools.data.local.entity.WorkoutSetWithDate
import kotlinx.coroutines.flow.Flow

/** Acceso al diario de entrenamiento. */
@Dao
interface WorkoutDao {

    @Insert
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Insert
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Query("SELECT * FROM workout_sessions ORDER BY fecha DESC, id DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId")
    suspend fun getSession(sessionId: Long): WorkoutSessionEntity?

    @Query(
        "SELECT workout_sets.*, workout_sessions.fecha AS fecha " +
            "FROM workout_sets INNER JOIN workout_sessions " +
            "ON workout_sessions.id = workout_sets.sessionId " +
            "ORDER BY workout_sets.orden ASC, workout_sets.id ASC",
    )
    fun observeSets(): Flow<List<WorkoutSetWithDate>>

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY orden ASC, id ASC")
    suspend fun getSets(sessionId: Long): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets ORDER BY orden ASC, id ASC")
    suspend fun getAllSets(): List<WorkoutSetEntity>

    @Query("DELETE FROM workout_sets WHERE sessionId = :sessionId")
    suspend fun deleteSets(sessionId: Long)

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    /** Borra la sesión; los ejercicios caen por la clave foránea en cascada. */
    @Transaction
    suspend fun deleteWithSets(sessionId: Long) {
        deleteSets(sessionId)
        deleteSession(sessionId)
    }
}
