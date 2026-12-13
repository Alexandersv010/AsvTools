package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.NetworkDeviceEntity
import kotlinx.coroutines.flow.Flow

/** Dispositivos recordados del analizador de red, por red. */
@Dao
interface NetworkDeviceDao {

    /** Dispositivos de una red, del visto más recientemente al más antiguo. */
    @Query("SELECT * FROM network_devices WHERE network = :network ORDER BY lastSeen DESC")
    fun observeDevices(network: String): Flow<List<NetworkDeviceEntity>>

    /** Dispositivos guardados de una red, para comparar con el escaneo nuevo. */
    @Query("SELECT * FROM network_devices WHERE network = :network")
    suspend fun devicesOf(network: String): List<NetworkDeviceEntity>

    /** Guarda o actualiza filas; con el mismo id se conserva el nombre a mano. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(devices: List<NetworkDeviceEntity>)

    /** Pone el nombre que ha escrito el usuario. */
    @Query("UPDATE network_devices SET customName = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String?)

    /** Quita la marca de «nuevo» a toda la red antes de guardar un escaneo. */
    @Query("UPDATE network_devices SET isNew = 0 WHERE network = :network")
    suspend fun clearNewFlags(network: String)

    /** Borra los dispositivos recordados de una red. */
    @Query("DELETE FROM network_devices WHERE network = :network")
    suspend fun clearNetwork(network: String)
}
