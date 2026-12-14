package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.ReminderDao
import com.alexandersv010.asvtools.data.local.entity.ReminderEntity
import com.alexandersv010.asvtools.feature.clients.reminders.Reminder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Repositorio de los recordatorios sueltos. */
interface ReminderRepository {

    fun observeAll(): Flow<List<Reminder>>

    suspend fun get(reminderId: Long): Reminder?

    suspend fun add(note: String, dueAt: Long): Long

    suspend fun update(reminderId: Long, note: String, dueAt: Long)

    suspend fun delete(reminderId: Long)
}

/** Implementación sobre Room; el aviso local va aparte, con WorkManager. */
@Singleton
class RoomReminderRepository @Inject constructor(
    private val dao: ReminderDao,
) : ReminderRepository {

    override fun observeAll(): Flow<List<Reminder>> = dao.observeAll().map { rows ->
        rows.map { row -> row.toModel() }
    }

    override suspend fun get(reminderId: Long): Reminder? = withContext(Dispatchers.IO) {
        dao.getById(reminderId)?.toModel()
    }

    override suspend fun add(note: String, dueAt: Long): Long = withContext(Dispatchers.IO) {
        dao.insert(
            ReminderEntity(
                note = note.trim(),
                dueAt = dueAt,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun update(reminderId: Long, note: String, dueAt: Long) =
        withContext(Dispatchers.IO) {
            val current = dao.getById(reminderId) ?: return@withContext
            dao.update(
                current.copy(
                    note = note.trim(),
                    dueAt = dueAt,
                ),
            )
        }

    override suspend fun delete(reminderId: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(reminderId)
    }

    private fun ReminderEntity.toModel(): Reminder = Reminder(
        id = id,
        note = note,
        dueAt = dueAt,
        createdAt = createdAt,
    )
}
