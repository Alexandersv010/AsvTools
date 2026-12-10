package com.alexandersv010.asvtools.feature.networktools.scheduledspeed

import kotlinx.coroutines.flow.Flow

/** Una programación ya guardada. */
data class SpeedSchedule(
    val id: Long,
    val label: String,
    val mode: ScheduleMode,
    val intervalHours: Int,
    val hour: Int,
    val minute: Int,
    val thresholds: SpeedThresholds,
    val enabled: Boolean,
)

/** Un resultado guardado de una prueba programada. */
data class SpeedScheduleResult(
    val id: Long,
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

/** Repositorio de programaciones y resultados. */
interface SpeedScheduleRepository {

    fun observeSchedules(): Flow<List<SpeedSchedule>>

    fun observeResults(): Flow<List<SpeedScheduleResult>>

    suspend fun findSchedule(scheduleId: Long): SpeedSchedule?

    /** Inserta si [SpeedSchedule.id] es 0; devuelve el id usado. */
    suspend fun saveSchedule(schedule: SpeedSchedule): Long

    /** Activa o desactiva sin tocar el historial. */
    suspend fun setEnabled(scheduleId: Long, enabled: Boolean)

    /** Borra la programación; sus resultados se conservan. */
    suspend fun deleteSchedule(scheduleId: Long)

    suspend fun saveResult(result: SpeedScheduleResult): Long
}
