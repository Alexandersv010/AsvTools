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

    /** Secciones del hub más usadas, para los accesos rápidos del cuadro de mando. */
    @Query(
        """
        SELECT toolId AS toolId, COUNT(*) AS uses
        FROM tool_history
        WHERE toolId IS NOT NULL
        GROUP BY toolId
        ORDER BY uses DESC, MAX(timestamp) DESC
        LIMIT :limit
        """,
    )
    suspend fun mostUsedSections(limit: Int = 4): List<ToolUsage>
}

/** Cuántas veces se usó una sección del hub. */
data class ToolUsage(
    val toolId: String?,
    val uses: Int,
)
