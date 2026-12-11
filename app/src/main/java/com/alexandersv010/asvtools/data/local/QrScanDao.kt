package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import kotlinx.coroutines.flow.Flow

/** Acceso al historial de códigos leídos. */
@Dao
interface QrScanDao {

    @Insert
    suspend fun insert(scan: QrScanEntity): Long

    /** Lecturas de la más reciente a la más antigua. */
    @Query("SELECT * FROM qr_scans ORDER BY timestamp DESC")
    fun observeScans(): Flow<List<QrScanEntity>>

    /** Últimas lecturas, para el historial global. */
    @Query("SELECT * FROM qr_scans ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 20): Flow<List<QrScanEntity>>

    @Query("DELETE FROM qr_scans WHERE id = :scanId")
    suspend fun deleteById(scanId: Long)

    /** Borra todo el historial. */
    @Query("DELETE FROM qr_scans")
    suspend fun deleteAll()
}
