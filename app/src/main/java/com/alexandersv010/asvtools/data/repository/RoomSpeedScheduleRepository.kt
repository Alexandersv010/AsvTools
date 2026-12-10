package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.SpeedScheduleDao
import com.alexandersv010.asvtools.data.local.entity.SpeedScheduleEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedScheduleResultEntity
import com.alexandersv010.asvtools.feature.networktools.scheduledspeed.ScheduleMode
import com.alexandersv010.asvtools.feature.networktools.scheduledspeed.SpeedSchedule
import com.alexandersv010.asvtools.feature.networktools.scheduledspeed.SpeedScheduleRepository
import com.alexandersv010.asvtools.feature.networktools.scheduledspeed.SpeedScheduleResult
import com.alexandersv010.asvtools.feature.networktools.scheduledspeed.SpeedThresholds
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Implementación de [SpeedScheduleRepository] sobre Room. */
@Singleton
class RoomSpeedScheduleRepository @Inject constructor(
    private val dao: SpeedScheduleDao,
) : SpeedScheduleRepository {

    override fun observeSchedules(): Flow<List<SpeedSchedule>> =
        dao.observeSchedules().map { entities -> entities.map { entity -> entity.toSchedule() } }

    override fun observeResults(): Flow<List<SpeedScheduleResult>> =
        dao.observeResults().map { entities -> entities.map { entity -> entity.toResult() } }

    override suspend fun findSchedule(scheduleId: Long): SpeedSchedule? =
        dao.findSchedule(scheduleId)?.toSchedule()

    override suspend fun saveSchedule(schedule: SpeedSchedule): Long {
        val entity = SpeedScheduleEntity(
            id = schedule.id,
            label = schedule.label,
            mode = schedule.mode.name,
            intervalHours = schedule.intervalHours,
            hourOfDay = schedule.hour,
            minuteOfHour = schedule.minute,
            thresholdDownloadMbps = schedule.thresholds.downloadMbps,
            thresholdUploadMbps = schedule.thresholds.uploadMbps,
            thresholdPingMs = schedule.thresholds.pingMs,
            enabled = schedule.enabled,
            createdAt = System.currentTimeMillis(),
        )

        return if (schedule.id == 0L) {
            dao.insertSchedule(entity)
        } else {
            val existing = dao.findSchedule(schedule.id)
            dao.updateSchedule(entity.copy(createdAt = existing?.createdAt ?: entity.createdAt))
            schedule.id
        }
    }

    override suspend fun setEnabled(scheduleId: Long, enabled: Boolean) {
        val existing = dao.findSchedule(scheduleId) ?: return
        dao.updateSchedule(existing.copy(enabled = enabled))
    }

    override suspend fun deleteSchedule(scheduleId: Long) = dao.deleteSchedule(scheduleId)

    override suspend fun saveResult(result: SpeedScheduleResult): Long = dao.insertResult(
        SpeedScheduleResultEntity(
            id = result.id,
            scheduleId = result.scheduleId,
            scheduleName = result.scheduleName,
            timestamp = result.timestamp,
            downloadMbps = result.downloadMbps,
            uploadMbps = result.uploadMbps,
            pingMs = result.pingMs,
            jitterMs = result.jitterMs,
            failed = result.failed,
            errorText = result.errorText,
            thresholdCrossed = result.thresholdCrossed,
            thresholdText = result.thresholdText,
        ),
    )

    private fun SpeedScheduleEntity.toSchedule(): SpeedSchedule = SpeedSchedule(
        id = id,
        label = label,
        mode = runCatching { ScheduleMode.valueOf(mode) }.getOrDefault(ScheduleMode.INTERVAL),
        intervalHours = intervalHours,
        hour = hourOfDay,
        minute = minuteOfHour,
        thresholds = SpeedThresholds(
            downloadMbps = thresholdDownloadMbps,
            uploadMbps = thresholdUploadMbps,
            pingMs = thresholdPingMs,
        ),
        enabled = enabled,
    )

    private fun SpeedScheduleResultEntity.toResult(): SpeedScheduleResult = SpeedScheduleResult(
        id = id,
        scheduleId = scheduleId,
        scheduleName = scheduleName,
        timestamp = timestamp,
        downloadMbps = downloadMbps,
        uploadMbps = uploadMbps,
        pingMs = pingMs,
        jitterMs = jitterMs,
        failed = failed,
        errorText = errorText,
        thresholdCrossed = thresholdCrossed,
        thresholdText = thresholdText,
    )
}
