package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.BtDeviceEntity
import com.alexandersv010.asvtools.data.local.entity.BtIgnoredEntity
import com.alexandersv010.asvtools.data.local.entity.BtSightingEntity
import com.alexandersv010.asvtools.data.local.entity.BtWatchSessionEntity
import kotlinx.coroutines.flow.Flow

/** Acceso al historial de dispositivos BLE y sus avistamientos. */
@Dao
interface BtDao {

    @Query("SELECT * FROM bt_devices ORDER BY isFavorite DESC, lastSeen DESC")
    fun observeDevices(): Flow<List<BtDeviceEntity>>

    @Query("SELECT * FROM bt_devices WHERE address = :address LIMIT 1")
    suspend fun getDevice(address: String): BtDeviceEntity?

    @Query("SELECT * FROM bt_devices")
    suspend fun getDevices(): List<BtDeviceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevices(devices: List<BtDeviceEntity>)

    @Insert
    suspend fun insertSightings(sightings: List<BtSightingEntity>)

    @Query("UPDATE bt_devices SET isFavorite = :favorite WHERE address = :address")
    suspend fun setFavorite(address: String, favorite: Boolean)

    /** Recalcula la media con todos los avistamientos que quedan en Room. */
    @Query(
        """
        UPDATE bt_devices
        SET avgRssi = COALESCE(
            (SELECT AVG(rssi) FROM bt_sightings WHERE address = :address),
            avgRssi
        )
        WHERE address = :address
        """,
    )
    suspend fun refreshAverageRssi(address: String)

    @Query("DELETE FROM bt_sightings WHERE timestamp < :cutoff")
    suspend fun deleteSightingsBefore(cutoff: Long)

    @Query("DELETE FROM bt_sightings")
    suspend fun deleteAllSightings()

    @Query("DELETE FROM bt_devices WHERE isFavorite = 0")
    suspend fun deleteNonFavoriteDevices()

    @Query("SELECT COUNT(*) FROM bt_sightings WHERE address = :address")
    suspend fun countSightings(address: String): Int

    // Detector de rastreadores.

    @Query("SELECT * FROM bt_ignored ORDER BY createdAt DESC")
    fun observeIgnored(): Flow<List<BtIgnoredEntity>>

    @Query("SELECT address FROM bt_ignored")
    suspend fun getIgnoredAddresses(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIgnored(device: BtIgnoredEntity)

    @Query("DELETE FROM bt_ignored WHERE address = :address")
    suspend fun deleteIgnored(address: String)

    @Insert
    suspend fun insertWatchSessions(sessions: List<BtWatchSessionEntity>)
}
