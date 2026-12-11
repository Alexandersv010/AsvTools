package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.ScannedDocumentDao
import com.alexandersv010.asvtools.data.local.entity.ScannedDocumentEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Metadatos de los PDF guardados por el escáner. */
interface DocumentRepository {

    fun observeDocuments(): Flow<List<ScannedDocumentEntity>>

    suspend fun get(id: Long): ScannedDocumentEntity?

    suspend fun insert(document: ScannedDocumentEntity): Long

    suspend fun rename(id: Long, name: String, filePath: String)

    suspend fun delete(id: Long)

    suspend fun count(): Int
}

/** Implementación Room: la lista se observa en vivo y se ordena por fecha. */
@Singleton
class RoomDocumentRepository @Inject constructor(
    private val dao: ScannedDocumentDao,
) : DocumentRepository {

    override fun observeDocuments(): Flow<List<ScannedDocumentEntity>> = dao.observeAll()

    override suspend fun get(id: Long): ScannedDocumentEntity? = dao.getById(id)

    override suspend fun insert(document: ScannedDocumentEntity): Long = dao.insert(document)

    override suspend fun rename(id: Long, name: String, filePath: String) =
        dao.rename(id, name, filePath)

    override suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun count(): Int = dao.count()
}
