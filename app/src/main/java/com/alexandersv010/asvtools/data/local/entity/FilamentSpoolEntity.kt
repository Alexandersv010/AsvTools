package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Una bobina de filamento del inventario local.
 *
 * Guarda los datos que pide el usuario (marca, material, color, diámetro, pesos,
 * precio y fecha de compra) y las temperaturas de boquilla para la etiqueta
 * OpenSpool. La fecha de compra es texto ISO `AAAA-MM-DD` o vacío. Nada de esto
 * sale del móvil.
 */
@Entity(
    tableName = "filament_spools",
    indices = [Index(value = ["updatedAt"])],
)
data class FilamentSpoolEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val brand: String,
    val material: String,
    val colorName: String,
    val colorHex: String,
    val diameterMm: Double,
    val initialGrams: Double,
    val remainingGrams: Double,
    val price: Double,
    val purchaseDate: String,
    val minTempC: Int,
    val maxTempC: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
