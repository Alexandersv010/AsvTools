package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.CarrierQualitySampleEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a las muestras de calidad de la red móvil. */
@Dao
interface CarrierQualityDao {

    @Query("SELECT * FROM carrier_quality_samples ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CarrierQualitySampleEntity>>

    @Insert
    suspend fun insert(sample: CarrierQualitySampleEntity): Long

    @Query("DELETE FROM carrier_quality_samples")
    suspend fun deleteAll()

    @Query("DELETE FROM carrier_quality_samples WHERE operator = :operator AND roaming = :roaming")
    suspend fun deleteGroup(operator: String, roaming: Boolean)
}
