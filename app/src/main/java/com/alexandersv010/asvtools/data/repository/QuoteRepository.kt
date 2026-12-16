package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.QuoteDao
import com.alexandersv010.asvtools.data.local.entity.QuoteClientEntity
import com.alexandersv010.asvtools.data.local.entity.QuoteDocumentEntity
import com.alexandersv010.asvtools.feature.clients.quotes.QuoteClient
import com.alexandersv010.asvtools.feature.clients.quotes.QuoteDocument
import com.alexandersv010.asvtools.feature.clients.quotes.QuoteLine
import com.alexandersv010.asvtools.feature.clients.quotes.QuoteMath
import com.alexandersv010.asvtools.feature.clients.quotes.QuoteStatus
import com.alexandersv010.asvtools.feature.clients.quotes.QuoteType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Acceso a presupuestos, recibos y clientes guardados en Room. */
@Singleton
class QuoteRepository @Inject constructor(
    private val dao: QuoteDao,
) {

    private val json = Json { ignoreUnknownKeys = true }

    fun observeDocuments(): Flow<List<QuoteDocument>> =
        dao.observeDocuments().map { rows -> rows.map { row -> row.toModel() } }

    fun observeClients(): Flow<List<QuoteClient>> =
        dao.observeClients().map { rows ->
            rows.map { row -> QuoteClient(row.id, row.name, row.nif, row.address) }
        }

    suspend fun getDocument(documentId: Long): QuoteDocument? = withContext(Dispatchers.IO) {
        dao.getDocument(documentId)?.toModel()
    }

    suspend fun nextNumber(type: QuoteType): Int = withContext(Dispatchers.IO) {
        QuoteMath.nextNumber(listOfNotNull(dao.maxNumber(type.token)))
    }

    /** Inserta o actualiza; devuelve el id guardado. */
    suspend fun saveDocument(document: QuoteDocument): Long = withContext(Dispatchers.IO) {
        val entity = document.toEntity()
        if (document.id > 0L) {
            dao.updateDocument(entity)
            document.id
        } else {
            dao.insertDocument(entity)
        }
    }

    suspend fun deleteDocument(documentId: Long) = withContext(Dispatchers.IO) {
        dao.deleteDocument(documentId)
    }

    /**
     * Duplica un documento existente como borrador nuevo, con el siguiente
     * número de su tipo y la fecha actual. Devuelve el id nuevo o null.
     */
    suspend fun duplicateDocument(documentId: Long, now: Long = System.currentTimeMillis()): Long? =
        withContext(Dispatchers.IO) {
            val source = dao.getDocument(documentId) ?: return@withContext null
            val model = source.toModel()
            val newNumber = nextNumber(model.type)
            val copy = model.copy(
                id = 0L,
                series = model.type.defaultSeries,
                number = newNumber,
                dateMillis = QuoteMath.todayUtcMillis(),
                status = QuoteStatus.DRAFT,
                createdAt = now,
                updatedAt = now,
            )
            dao.insertDocument(copy.toEntity())
        }

    suspend fun saveClient(name: String, nif: String, address: String): Long =
        withContext(Dispatchers.IO) {
            val cleanName = name.trim()
            if (cleanName.isEmpty()) return@withContext -1L
            val cleanNif = nif.trim()
            val cleanAddress = address.trim()
            val existing = dao.getClients().firstOrNull { client ->
                client.name.equals(cleanName, ignoreCase = true) &&
                    client.nif.equals(cleanNif, ignoreCase = true)
            }
            if (existing != null) {
                existing.id
            } else {
                dao.insertClient(
                    QuoteClientEntity(
                        name = cleanName.take(120),
                        nif = cleanNif.take(40),
                        address = cleanAddress.take(240),
                        createdAt = System.currentTimeMillis(),
                    ),
                )
            }
        }

    suspend fun deleteClient(clientId: Long) = withContext(Dispatchers.IO) {
        dao.deleteClient(clientId)
    }

    private fun QuoteDocumentEntity.toModel(): QuoteDocument = QuoteDocument(
        id = id,
        type = QuoteType.fromToken(docType),
        series = series,
        number = number,
        dateMillis = dateMillis,
        status = QuoteStatus.fromToken(status),
        clientName = clientName,
        clientNif = clientNif,
        clientAddress = clientAddress,
        notes = notes,
        lines = decodeLines(linesJson),
        discountPercent = discountPercent,
        vatPercent = vatPercent,
        subtotalCents = subtotalCents,
        discountCents = discountCents,
        taxCents = taxCents,
        totalCents = totalCents,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun QuoteDocument.toEntity(): QuoteDocumentEntity = QuoteDocumentEntity(
        id = id,
        docType = type.token,
        series = series,
        number = number,
        dateMillis = dateMillis,
        status = status.token,
        clientName = clientName,
        clientNif = clientNif,
        clientAddress = clientAddress,
        notes = notes,
        linesJson = encodeLines(lines),
        discountPercent = discountPercent,
        vatPercent = vatPercent,
        subtotalCents = subtotalCents,
        discountCents = discountCents,
        taxCents = taxCents,
        totalCents = totalCents,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun encodeLines(lines: List<QuoteLine>): String =
        json.encodeToString(lines.map { line -> QuoteLineRecord(line.concept, line.quantity, line.unitPriceCents) })

    private fun decodeLines(raw: String): List<QuoteLine> = runCatching {
        json.decodeFromString<List<QuoteLineRecord>>(raw).map { record ->
            QuoteLine(record.concept, record.quantity, record.unitPriceCents)
        }
    }.getOrDefault(emptyList())

    @Serializable
    private data class QuoteLineRecord(
        val concept: String,
        val quantity: String,
        val unitPriceCents: Long,
    )
}
