package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.alexandersv010.asvtools.data.local.entity.WolDeviceEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a los equipos guardados de Wake-on-LAN. */
@Dao
interface WolDeviceDao {

    @Query("SELECT * FROM wol_devices ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<WolDeviceEntity>>

    @Insert
    suspend fun insert(device: WolDeviceEntity): Long

    @Update
    suspend fun update(device: WolDeviceEntity)

    @Query("DELETE FROM wol_devices WHERE id = :deviceId")
    suspend fun delete(deviceId: Long)
}
