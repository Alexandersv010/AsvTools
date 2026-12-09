package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.alexandersv010.asvtools.data.local.entity.WaypointEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a los waypoints guardados. */
@Dao
interface WaypointDao {

    @Query("SELECT * FROM waypoints ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WaypointEntity>>

    @Query("SELECT * FROM waypoints WHERE id = :waypointId")
    suspend fun getById(waypointId: Long): WaypointEntity?

    @Insert
    suspend fun insert(waypoint: WaypointEntity): Long

    @Update
    suspend fun update(waypoint: WaypointEntity)

    @Query("DELETE FROM waypoints WHERE id = :waypointId")
    suspend fun delete(waypointId: Long)
}
