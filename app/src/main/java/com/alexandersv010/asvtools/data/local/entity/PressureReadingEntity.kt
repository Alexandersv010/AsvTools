package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Lectura guardada del barómetro: presión, altitud calculada, nota y hora. */
@Entity(tableName = "pressure_readings")
data class PressureReadingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val pressureHpa: Double,
    val altitudeM: Double,
    val note: String,
    val recordedAt: Long,
)
