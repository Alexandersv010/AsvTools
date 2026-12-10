package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Una programación del test de velocidad.
 *
 * [mode] es "INTERVAL" o "ONCE"; [thresholdDownloadMbps],
 * [thresholdUploadMbps] y [thresholdPingMs] son opcionales (null = sin umbral).
 */
@Entity(tableName = "speed_schedules")
data class SpeedScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val mode: String,
    val intervalHours: Int,
    val hourOfDay: Int,
    val minuteOfHour: Int,
    val thresholdDownloadMbps: Double?,
    val thresholdUploadMbps: Double?,
    val thresholdPingMs: Long?,
    val enabled: Boolean,
    val createdAt: Long,
)
