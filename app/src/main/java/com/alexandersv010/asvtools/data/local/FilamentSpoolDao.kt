package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.alexandersv010.asvtools.data.local.entity.FilamentSpoolEntity
import kotlinx.coroutines.flow.Flow

/** Acceso al inventario de bobinas: las editadas más recientemente primero. */
@Dao
interface FilamentSpoolDao {

    @Insert
    suspend fun insert(spool: FilamentSpoolEntity): Long

    @Update
    suspend fun update(spool: FilamentSpoolEntity)

    @Delete
    suspend fun delete(spool: FilamentSpoolEntity)

    @Query("SELECT * FROM filament_spools ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<FilamentSpoolEntity>>

    @Query("SELECT * FROM filament_spools WHERE id = :spoolId")
    suspend fun getById(spoolId: Long): FilamentSpoolEntity?
}
