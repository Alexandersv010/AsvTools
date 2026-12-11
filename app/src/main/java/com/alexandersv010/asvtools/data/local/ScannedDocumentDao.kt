package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.ScannedDocumentEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a los documentos escaneados. El PDF nunca se guarda en la base. */
@Dao
interface ScannedDocumentDao {

    @Insert
    suspend fun insert(document: ScannedDocumentEntity): Long

    /** Documentos del más nuevo al más antiguo. */
    @Query("SELECT * FROM scanned_documents ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ScannedDocumentEntity>>

    @Query("SELECT * FROM scanned_documents WHERE id = :id")
    suspend fun getById(id: Long): ScannedDocumentEntity?

    @Query("UPDATE scanned_documents SET name = :name, filePath = :filePath WHERE id = :id")
    suspend fun rename(id: Long, name: String, filePath: String)

    @Query("DELETE FROM scanned_documents WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM scanned_documents")
    suspend fun count(): Int
}
