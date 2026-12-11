package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.ToolHistoryEntity
import kotlinx.coroutines.flow.Flow

/** Acceso al registro ligero de acciones sin tabla propia. */
@Dao
interface ToolHistoryDao {

    @Insert
    suspend fun insert(entry: ToolHistoryEntity): Long

    /** Entradas del historial, de la más reciente a la más antigua. */
    @Query("SELECT * FROM tool_history ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<ToolHistoryEntity>>

    @Query("DELETE FROM tool_history WHERE id = :entryId")
    suspend fun deleteById(entryId: Long)

    @Query("DELETE FROM tool_history")
    suspend fun deleteAll()
}
