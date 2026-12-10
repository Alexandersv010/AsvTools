package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.alexandersv010.asvtools.data.local.entity.KnownNetworkDeviceEntity
import com.alexandersv010.asvtools.data.local.entity.NetworkSightingEntity
import kotlinx.coroutines.flow.Flow

/**
 * Acceso a los dispositivos conocidos de la red y a sus avistamientos.
 *
 * Se usa `@Upsert` y no `REPLACE`: un borrado e inserción de la fila padre
 * eliminaría en cascada el historial del dispositivo.
 */
@Dao
interface NetworkAlertsDao {

    @Query("SELECT * FROM network_known_devices")
    fun observeDevices(): Flow<List<KnownNetworkDeviceEntity>>

    @Query("SELECT * FROM network_known_devices")
    suspend fun getDevices(): List<KnownNetworkDeviceEntity>

    /** Guarda los dispositivos y sus apariciones en una sola transacción. */
    @Transaction
    suspend fun record(
        devices: List<KnownNetworkDeviceEntity>,
        sightings: List<NetworkSightingEntity>,
    ) {
        if (devices.isNotEmpty()) upsertDevices(devices)
        if (sightings.isNotEmpty()) insertSightings(sightings)
    }

    @Upsert
    suspend fun upsertDevices(devices: List<KnownNetworkDeviceEntity>)

    @Insert
    suspend fun insertSightings(sightings: List<NetworkSightingEntity>)

    @Query("UPDATE network_known_devices SET isKnown = 1")
    suspend fun markAllKnown()

    @Query("UPDATE network_known_devices SET isKnown = 1 WHERE deviceKey = :deviceKey")
    suspend fun markKnown(deviceKey: String)

    @Query("DELETE FROM network_known_devices WHERE deviceKey = :deviceKey")
    suspend fun forget(deviceKey: String)

    @Query("DELETE FROM network_known_devices")
    suspend fun forgetAll()

    /** Avistamientos de un dispositivo, del más reciente al más antiguo. */
    @Query(
        "SELECT * FROM network_sightings WHERE deviceKey = :deviceKey ORDER BY seenAt DESC",
    )
    fun observeSightings(deviceKey: String): Flow<List<NetworkSightingEntity>>
}
