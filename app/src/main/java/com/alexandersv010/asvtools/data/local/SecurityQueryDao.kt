package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.SecurityQueryEntity
import kotlinx.coroutines.flow.Flow

/** Últimas consultas de «Seguridad práctica». */
@Dao
interface SecurityQueryDao {

    @Insert
    suspend fun insert(query: SecurityQueryEntity): Long

    @Query("SELECT * FROM security_queries ORDER BY creadoEn DESC, id DESC LIMIT 1")
    suspend fun last(): SecurityQueryEntity?

    /** Las últimas 100 consultas, de la más nueva a la más vieja. */
    @Query("SELECT * FROM security_queries ORDER BY creadoEn DESC, id DESC LIMIT 100")
    fun observeRecent(): Flow<List<SecurityQueryEntity>>

    @Query("SELECT * FROM security_queries ORDER BY creadoEn DESC, id DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<SecurityQueryEntity>

    @Query("DELETE FROM security_queries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM security_queries")
    suspend fun clear()
}
