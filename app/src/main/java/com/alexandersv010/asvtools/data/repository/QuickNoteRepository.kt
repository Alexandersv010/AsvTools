package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.QuickNoteDao
import com.alexandersv010.asvtools.data.local.entity.QuickNoteEntity
import com.alexandersv010.asvtools.feature.utilities.notes.QuickNote
import com.alexandersv010.asvtools.feature.utilities.notes.QuickNoteMath
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Repositorio de las notas rápidas. */
interface QuickNoteRepository {

    fun observeAll(): Flow<List<QuickNote>>

    suspend fun add(title: String, body: String, tags: String, pinned: Boolean): Long

    suspend fun update(noteId: Long, title: String, body: String, tags: String, pinned: Boolean)

    suspend fun togglePinned(noteId: Long)

    suspend fun delete(noteId: Long)
}

/** Implementación sobre Room; todo se queda en el móvil. */
@Singleton
class RoomQuickNoteRepository @Inject constructor(
    private val dao: QuickNoteDao,
) : QuickNoteRepository {

    override fun observeAll(): Flow<List<QuickNote>> = dao.observeAll().map { rows ->
        rows.map { row -> row.toModel() }
    }

    override suspend fun add(title: String, body: String, tags: String, pinned: Boolean): Long =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            dao.insert(
                QuickNoteEntity(
                    title = title.trim(),
                    body = body.trim(),
                    tags = QuickNoteMath.joinTags(QuickNoteMath.parseTags(tags)),
                    pinned = pinned,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }

    override suspend fun update(
        noteId: Long,
        title: String,
        body: String,
        tags: String,
        pinned: Boolean,
    ) = withContext(Dispatchers.IO) {
        val current = dao.getById(noteId) ?: return@withContext
        dao.update(
            current.copy(
                title = title.trim(),
                body = body.trim(),
                tags = QuickNoteMath.joinTags(QuickNoteMath.parseTags(tags)),
                pinned = pinned,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun togglePinned(noteId: Long) = withContext(Dispatchers.IO) {
        val current = dao.getById(noteId) ?: return@withContext
        dao.update(
            current.copy(
                pinned = !current.pinned,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun delete(noteId: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(noteId)
    }

    private fun QuickNoteEntity.toModel(): QuickNote = QuickNote(
        id = id,
        title = title,
        body = body,
        tags = QuickNoteMath.parseTags(tags),
        pinned = pinned,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
