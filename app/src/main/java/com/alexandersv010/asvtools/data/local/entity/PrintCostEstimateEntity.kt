package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Cálculo de coste de impresión guardado en el móvil. */
@Entity(
    tableName = "print_cost_estimates",
    indices = [Index(value = ["createdAt"])],
)
data class PrintCostEstimateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val grams: Double,
    val pricePerKg: Double,
    val hours: Double,
    val watts: Double,
    val pricePerKwh: Double,
    val machineCostPerHour: Double,
    val marginPercent: Double,
    val units: Int,
    val materialCost: Double,
    val energyCost: Double,
    val machineCost: Double,
    val totalCost: Double,
    val salePriceWithMargin: Double,
    val costPerUnit: Double,
    val pricePerUnit: Double,
    val profitTotal: Double,
    val createdAt: Long,
)
