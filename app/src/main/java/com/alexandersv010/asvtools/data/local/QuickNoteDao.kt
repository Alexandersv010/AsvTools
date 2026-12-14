package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.alexandersv010.asvtools.data.local.entity.QuickNoteEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a las notas rápidas: fijadas primero y luego por edición. */
@Dao
interface QuickNoteDao {

    @Insert
    suspend fun insert(note: QuickNoteEntity): Long

    @Update
    suspend fun update(note: QuickNoteEntity)

    @Query("SELECT * FROM quick_notes ORDER BY pinned DESC, updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<QuickNoteEntity>>

    @Query("SELECT * FROM quick_notes WHERE id = :noteId")
    suspend fun getById(noteId: Long): QuickNoteEntity?

    @Query("DELETE FROM quick_notes WHERE id = :noteId")
    suspend fun deleteById(noteId: Long)
}
