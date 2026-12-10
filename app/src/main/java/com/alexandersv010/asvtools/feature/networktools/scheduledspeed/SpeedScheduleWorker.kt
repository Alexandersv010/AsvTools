package com.alexandersv010.asvtools.feature.networktools.scheduledspeed

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestEngine
import com.alexandersv010.asvtools.feature.speedtest.data.SpeedTestTargetsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * Ejecuta una prueba de velocidad programada.
 *
 * Lee la programación de Room (si ya no existe o está desactivada, no hace
 * nada), mide latencia, descarga y subida con el motor del test de velocidad,
 * guarda el resultado y avisa solo si se cruza un umbral o si la prueba falla.
 */
class SpeedScheduleWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val scheduleId = inputData.getLong(KEY_SCHEDULE_ID, 0L)
        if (scheduleId <= 0L) return Result.success()

        val entry = EntryPointAccessors.fromApplication(
            applicationContext,
            SpeedScheduleWorkerEntryPoint::class.java,
        )
        val repository = entry.speedScheduleRepository()
        val schedule = repository.findSchedule(scheduleId) ?: return Result.success()
        if (!schedule.enabled) return Result.success()

        val startedAt = System.currentTimeMillis()

        return try {
            val targets = entry.speedTestTargetsRepository().targets.first()
            val engine = entry.speedTestEngine()

            val latency = engine.measureLatency(targets) { }
            val download = engine.measureDownload(targets) { }
            val upload = engine.measureUpload(targets) { }

            val breaches = SpeedScheduleMath.breaches(
                downloadMbps = download.averageMbps,
                uploadMbps = upload.averageMbps,
                pingMs = latency.pingMs,
                thresholds = schedule.thresholds,
            )
            val breachText = SpeedScheduleMath.breachText(breaches)

            repository.saveResult(
                SpeedScheduleResult(
                    id = 0L,
                    scheduleId = schedule.id,
                    scheduleName = schedule.label,
                    timestamp = startedAt,
                    downloadMbps = download.averageMbps,
                    uploadMbps = upload.averageMbps,
                    pingMs = latency.pingMs,
                    jitterMs = latency.jitterMs,
                    failed = false,
                    errorText = null,
                    thresholdCrossed = breaches.isNotEmpty(),
                    thresholdText = breachText,
                ),
            )

            if (breachText != null) {
                entry.speedMonitorNotifier().notifyThreshold(schedule.label, breachText)
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            val message = error.message ?: error.javaClass.simpleName
            repository.saveResult(
                SpeedScheduleResult(
                    id = 0L,
                    scheduleId = schedule.id,
                    scheduleName = schedule.label,
                    timestamp = startedAt,
                    downloadMbps = 0.0,
                    uploadMbps = 0.0,
                    pingMs = 0L,
                    jitterMs = 0L,
                    failed = true,
                    errorText = message,
                    thresholdCrossed = false,
                    thresholdText = null,
                ),
            )
            entry.speedMonitorNotifier().notifyFailure(schedule.label, message)
            // Sin reintento: cada reintento gastaría datos y repetiría el aviso.
            Result.success()
        }
    }

    /** Dependencias que el Worker pide a Hilt sin usar HiltWorker. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SpeedScheduleWorkerEntryPoint {
        fun speedTestEngine(): SpeedTestEngine
        fun speedScheduleRepository(): SpeedScheduleRepository
        fun speedTestTargetsRepository(): SpeedTestTargetsRepository
        fun speedMonitorNotifier(): SpeedMonitorNotifier
    }

    companion object {
        const val KEY_SCHEDULE_ID = "schedule_id"
    }
}
