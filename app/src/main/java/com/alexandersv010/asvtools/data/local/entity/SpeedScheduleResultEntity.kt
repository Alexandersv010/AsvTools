package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Resultado de una prueba programada.
 *
 * No tiene clave foránea a `speed_schedules`: así borrar la programación no
 * borra su historial. Se guarda una copia del nombre para poder mostrarlo.
 */
@Entity(tableName = "speed_schedule_results")
data class SpeedScheduleResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val scheduleId: Long,
    val scheduleName: String,
    val timestamp: Long,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Long,
    val jitterMs: Long,
    val failed: Boolean,
    val errorText: String?,
    val thresholdCrossed: Boolean,
    val thresholdText: String?,
)
