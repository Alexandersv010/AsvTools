package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.ClientVisitDao
import com.alexandersv010.asvtools.data.local.entity.ClientVisitEntity
import com.alexandersv010.asvtools.feature.clients.ClientVisit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Repositorio de visitas a clientes.
 *
 * La lista global une cada visita con el nombre de su cliente; la ficha filtra
 * esa misma lista por su cuenta, así no hay dos consultas que se contradigan.
 */
interface ClientVisitRepository {

    fun observeAll(): Flow<List<ClientVisit>>

    fun observeForClient(clientId: Long): Flow<List<ClientVisit>>

    suspend fun add(clientId: Long, visitAt: Long, work: String, device: String)

    suspend fun delete(visitId: Long)
}

/** Implementación sobre Room. */
@Singleton
class RoomClientVisitRepository @Inject constructor(
    private val dao: ClientVisitDao,
) : ClientVisitRepository {

    override fun observeAll(): Flow<List<ClientVisit>> = dao.observeAll().map { rows ->
        rows.map { row ->
            ClientVisit(
                id = row.id,
                clientId = row.clientId,
                clientName = row.clientName,
                visitAt = row.visitAt,
                work = row.work,
                device = row.device,
            )
        }
    }

    override fun observeForClient(clientId: Long): Flow<List<ClientVisit>> =
        observeAll().map { visits -> visits.filter { visit -> visit.clientId == clientId } }

    override suspend fun add(clientId: Long, visitAt: Long, work: String, device: String) {
        withContext(Dispatchers.IO) {
            dao.insert(
                ClientVisitEntity(
                    clientId = clientId,
                    visitAt = visitAt,
                    work = work.trim(),
                    device = device.trim(),
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun delete(visitId: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(visitId)
    }
}
