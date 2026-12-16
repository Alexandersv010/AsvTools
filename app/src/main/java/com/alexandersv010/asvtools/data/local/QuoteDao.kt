package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.alexandersv010.asvtools.data.local.entity.QuoteClientEntity
import com.alexandersv010.asvtools.data.local.entity.QuoteDocumentEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a presupuestos, recibos y clientes guardados. */
@Dao
interface QuoteDao {

    @Insert
    suspend fun insertDocument(document: QuoteDocumentEntity): Long

    @Update
    suspend fun updateDocument(document: QuoteDocumentEntity)

    @Query("SELECT * FROM quote_documents ORDER BY dateMillis DESC, id DESC")
    fun observeDocuments(): Flow<List<QuoteDocumentEntity>>

    @Query("SELECT * FROM quote_documents ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllDocuments(): List<QuoteDocumentEntity>

    @Query("SELECT * FROM quote_documents WHERE id = :documentId")
    suspend fun getDocument(documentId: Long): QuoteDocumentEntity?

    @Query("SELECT MAX(number) FROM quote_documents WHERE docType = :docType")
    suspend fun maxNumber(docType: String): Int?

    @Query("DELETE FROM quote_documents WHERE id = :documentId")
    suspend fun deleteDocument(documentId: Long)

    @Insert
    suspend fun insertClient(client: QuoteClientEntity): Long

    @Query("SELECT * FROM quote_clients ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeClients(): Flow<List<QuoteClientEntity>>

    @Query("SELECT * FROM quote_clients ORDER BY name COLLATE NOCASE ASC, id ASC")
    suspend fun getClients(): List<QuoteClientEntity>

    @Query("DELETE FROM quote_clients WHERE id = :clientId")
    suspend fun deleteClient(clientId: Long)
}
