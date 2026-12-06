package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.NfcTagDao
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Implementación de [NfcTagRepository] sobre Room. */
@Singleton
class RoomNfcTagRepository @Inject constructor(
    private val nfcTagDao: NfcTagDao,
) : NfcTagRepository {

    override fun observeTags(): Flow<List<NfcTagEntity>> = nfcTagDao.observeTags()

    override fun observeLatestTag(): Flow<NfcTagEntity?> = nfcTagDao.observeLatestTag()

    override suspend fun getTag(tagId: Long): NfcTagEntity? = nfcTagDao.getTag(tagId)

    override suspend fun saveTag(tag: NfcTagEntity): Long = nfcTagDao.insert(tag)

    override suspend fun markNotWritable(tagId: Long) = nfcTagDao.markNotWritable(tagId)

    override suspend fun deleteTag(tagId: Long) = nfcTagDao.deleteTag(tagId)

    override suspend fun deleteAll() = nfcTagDao.deleteAll()
}
