package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.DevicePresence
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.ScanWithDevices
import kotlinx.coroutines.flow.Flow

/**
 * Acceso a los escaneos guardados.
 *
 * Un escaneo y sus dispositivos se escriben siempre juntos en una transacción
 * para no dejar escaneos a medias.
 */
@Dao
interface ScanDao {

    /** Inserta un escaneo con todos sus dispositivos y devuelve el id del escaneo. */
    @Transaction
    suspend fun insertScanWithDevices(scan: ScanEntity, devices: List<DeviceEntity>): Long {
        val scanId = insertScan(scan)
        insertDevices(devices.map { device -> device.copy(scanId = scanId) })
        return scanId
    }

    @Insert
    suspend fun insertScan(scan: ScanEntity): Long

    @Insert
    suspend fun insertDevices(devices: List<DeviceEntity>)

    /** Todos los escaneos, del más reciente al más antiguo, con sus dispositivos. */
    @Transaction
    @Query("SELECT * FROM scans ORDER BY timestamp DESC")
    fun observeScans(): Flow<List<ScanWithDevices>>

    /** El escaneo más reciente (sin dispositivos), para el estado del hub. */
    @Query("SELECT * FROM scans ORDER BY timestamp DESC LIMIT 1")
    fun observeLatestScan(): Flow<List<ScanEntity>>

    /** Últimos escaneos sin cargar dispositivos, para el historial global. */
    @Query("SELECT * FROM scans ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentScans(limit: Int = 20): Flow<List<ScanEntity>>

    /** Borra un escaneo y, en cascada, sus dispositivos. */
    @Query("DELETE FROM scans WHERE id = :scanId")
    suspend fun deleteScan(scanId: Long)

    @Query("DELETE FROM scans")
    suspend fun deleteAllScans()

    /** Un escaneo concreto con sus dispositivos. */
    @Transaction
    @Query("SELECT * FROM scans WHERE id = :scanId")
    suspend fun getScanWithDevices(scanId: Long): ScanWithDevices?

    /**
     * Primer registro conocido de una MAC, para conservar su "visto por primera
     * vez" entre escaneos. No cambia el esquema ni requiere migración.
     */
    @Query("SELECT * FROM devices WHERE mac = :mac ORDER BY firstSeen ASC LIMIT 1")
    suspend fun findFirstDeviceSeenByMac(mac: String): DeviceEntity?

    /**
     * Compara los dispositivos de dos escaneos por IP.
     *
     * Devuelve una fila por IP con su presencia en cada escaneo: solo en el
     * primero (desaparecido), solo en el segundo (nuevo) o en ambos.
     */
    @Query(
        """
        SELECT d1.ip AS ip,
               1 AS inFirst,
               CASE WHEN d2.id IS NULL THEN 0 ELSE 1 END AS inSecond
        FROM devices d1
        LEFT JOIN devices d2
               ON d2.scanId = :secondScanId AND d2.ip = d1.ip
        WHERE d1.scanId = :firstScanId
        UNION ALL
        SELECT d2.ip AS ip,
               0 AS inFirst,
               1 AS inSecond
        FROM devices d2
        WHERE d2.scanId = :secondScanId
          AND d2.ip NOT IN (SELECT ip FROM devices WHERE scanId = :firstScanId)
        """,
    )
    suspend fun compareDevices(firstScanId: Long, secondScanId: Long): List<DevicePresence>
}
