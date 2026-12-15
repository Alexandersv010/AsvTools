package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.PrintCostEstimateEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a los cálculos de coste guardados: el más reciente primero. */
@Dao
interface PrintCostEstimateDao {

    @Insert
    suspend fun insert(estimate: PrintCostEstimateEntity): Long

    @Query("SELECT * FROM print_cost_estimates ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<PrintCostEstimateEntity>>

    @Query("SELECT * FROM print_cost_estimates ORDER BY createdAt DESC, id DESC")
    suspend fun getAll(): List<PrintCostEstimateEntity>

    @Query("DELETE FROM print_cost_estimates WHERE id = :estimateId")
    suspend fun deleteById(estimateId: Long)

    @Query("DELETE FROM print_cost_estimates")
    suspend fun deleteAll()
}
