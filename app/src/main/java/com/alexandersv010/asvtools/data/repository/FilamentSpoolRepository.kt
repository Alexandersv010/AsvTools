package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.FilamentSpoolDao
import com.alexandersv010.asvtools.data.local.entity.FilamentSpoolEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Inventario local de bobinas de filamento. */
interface FilamentSpoolRepository {

    fun observeAll(): Flow<List<FilamentSpoolEntity>>

    suspend fun get(id: Long): FilamentSpoolEntity?

    suspend fun insert(spool: FilamentSpoolEntity): Long

    suspend fun update(spool: FilamentSpoolEntity)

    suspend fun delete(spool: FilamentSpoolEntity)
}

/** Implementación Room: sin red ni cuentas, solo la base local. */
@Singleton
class RoomFilamentSpoolRepository @Inject constructor(
    private val dao: FilamentSpoolDao,
) : FilamentSpoolRepository {

    override fun observeAll(): Flow<List<FilamentSpoolEntity>> = dao.observeAll()

    override suspend fun get(id: Long): FilamentSpoolEntity? = dao.getById(id)

    override suspend fun insert(spool: FilamentSpoolEntity): Long = dao.insert(spool)

    override suspend fun update(spool: FilamentSpoolEntity) = dao.update(spool)

    override suspend fun delete(spool: FilamentSpoolEntity) = dao.delete(spool)
}
