package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.WifiRoomEntity
import com.alexandersv010.asvtools.data.local.entity.WifiRoomScanEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a las habitaciones del mapa WiFi y sus medidas. */
@Dao
interface WifiCoverageDao {

    @Query("SELECT * FROM wifi_rooms ORDER BY createdAt ASC")
    fun observeRooms(): Flow<List<WifiRoomEntity>>

    @Insert
    suspend fun insertRoom(room: WifiRoomEntity): Long

    @Query("DELETE FROM wifi_rooms WHERE id = :roomId")
    suspend fun deleteRoom(roomId: Long)

    @Query("SELECT * FROM wifi_room_scans ORDER BY createdAt DESC")
    fun observeScans(): Flow<List<WifiRoomScanEntity>>

    /** Reemplaza las medidas de una habitación al volver a medir. */
    @Query("DELETE FROM wifi_room_scans WHERE roomId = :roomId")
    suspend fun deleteScansForRoom(roomId: Long)

    @Insert
    suspend fun insertScans(scans: List<WifiRoomScanEntity>)
}
