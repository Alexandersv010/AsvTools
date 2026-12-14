package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.WifiHeatPointEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a los puntos medidos del mapa de calor WiFi. */
@Dao
interface WifiHeatPointDao {

    @Insert
    suspend fun insert(point: WifiHeatPointEntity): Long

    @Query("SELECT * FROM wifi_heat_points ORDER BY measuredAt ASC, id ASC")
    fun observeAll(): Flow<List<WifiHeatPointEntity>>

    @Query("DELETE FROM wifi_heat_points WHERE id = :pointId")
    suspend fun deleteById(pointId: Long)

    @Query("DELETE FROM wifi_heat_points")
    suspend fun deleteAll()
}
