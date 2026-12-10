package com.alexandersv010.asvtools.feature.networktools.scheduledspeed

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Programa y cancela las pruebas de velocidad con WorkManager.
 *
 * Cada programación es un trabajo único con su id en el nombre, así activar,
 * desactivar o editar no duplica ejecuciones. WorkManager guarda el trabajo en
 * disco: sobrevive a cerrar la app y a reiniciar el móvil (no a que el dueño
 * fuerce la parada ni a que la app se desinstale).
 */
@Singleton
class SpeedTestScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    /** Aplica el estado actual de una programación. */
    fun apply(schedule: SpeedSchedule) {
        if (!schedule.enabled || schedule.id <= 0L) {
            cancel(schedule.id)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val data = workDataOf(SpeedScheduleWorker.KEY_SCHEDULE_ID to schedule.id)

        if (schedule.mode == ScheduleMode.INTERVAL) {
            val hours = schedule.intervalHours.coerceIn(1, 24).toLong()
            val request = PeriodicWorkRequestBuilder<SpeedScheduleWorker>(hours, TimeUnit.HOURS)
                .setInitialDelay(hours, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setInputData(data)
                .build()
            workManager.enqueueUniquePeriodicWork(
                workName(schedule.id),
                ExistingPeriodicWorkPolicy.REPLACE,
                request,
            )
        } else {
            val delay = SpeedScheduleMath.nextRunDelayMillis(
                nowMillis = System.currentTimeMillis(),
                hour = schedule.hour,
                minute = schedule.minute,
            )
            val request = OneTimeWorkRequestBuilder<SpeedScheduleWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .setInputData(data)
                .build()
            workManager.enqueueUniqueWork(workName(schedule.id), ExistingWorkPolicy.REPLACE, request)
        }
    }

    fun cancel(scheduleId: Long) {
        if (scheduleId <= 0L) return
        workManager.cancelUniqueWork(workName(scheduleId))
    }

    private fun workName(scheduleId: Long): String = "speed_schedule_$scheduleId"
}
