package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.alexandersv010.asvtools.data.local.entity.PrinterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrinterDao {

    @Insert
    suspend fun insert(printer: PrinterEntity): Long

    @Update
    suspend fun update(printer: PrinterEntity)

    @Query("SELECT * FROM printers ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeAll(): Flow<List<PrinterEntity>>

    @Query("SELECT * FROM printers WHERE id = :printerId")
    suspend fun getById(printerId: Long): PrinterEntity?

    @Query("DELETE FROM printers WHERE id = :printerId")
    suspend fun deleteById(printerId: Long)
}
