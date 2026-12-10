package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Una muestra de calidad de la red móvil.
 *
 * `operator` puede ser el texto de desconocido si no se pudo leer;
 * `downMbps` es null cuando no se midió la descarga.
 */
@Entity(tableName = "carrier_quality_samples")
data class CarrierQualitySampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val operator: String,
    val roaming: Boolean,
    val networkType: String,
    val latencyMs: Long,
    val jitterMs: Long,
    val lossPercent: Double,
    val downMbps: Double?,
    val createdAt: Long,
)
