package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.ChargingSessionEntity
import kotlinx.coroutines.flow.Flow

/** Acceso al historial de sesiones de carga: las más recientes primero. */
@Dao
interface ChargingSessionDao {

    @Insert
    suspend fun insert(session: ChargingSessionEntity): Long

    @Query("DELETE FROM charging_sessions WHERE id = :sessionId")
    suspend fun deleteById(sessionId: Long)

    @Query("DELETE FROM charging_sessions")
    suspend fun deleteAll()

    @Query("SELECT * FROM charging_sessions ORDER BY startedAt DESC, id DESC")
    fun observeAll(): Flow<List<ChargingSessionEntity>>
}
