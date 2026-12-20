package com.alexandersv010.asvtools.feature.health.food

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * Recordatorios de agua con WorkManager.
 *
 * Un trabajo periódico cada 1 a 24 horas; al sonar, comprueba que la hora
 * actual está dentro de la franja y publica una notificación normal. No usa
 * alarmas exactas ni permisos especiales.
 */
object WaterReminders {

    private const val WORK_NAME = "water_reminders"

    fun schedule(context: Context, intervalHours: Int) {
        val request = PeriodicWorkRequestBuilder<WaterReminderWorker>(
            intervalHours.coerceIn(
                WaterMath.MIN_INTERVAL_HOURS,
                WaterMath.MAX_INTERVAL_HOURS,
            ).toLong(),
            TimeUnit.HOURS,
        ).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}

/** Trabajo periódico que avisa de beber agua dentro de la franja. */
class WaterReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferences = applicationContext.settingsDataStore.data.first()
        val start = preferences[WATER_START] ?: 8
        val end = preferences[WATER_END] ?: 22
        val hour = LocalTime.now().hour
        if (hour < start || hour > end) return Result.success()

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.food_water_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(applicationContext.getString(R.string.food_water_notification_title))
            .setContentText(applicationContext.getString(R.string.food_water_notification_text))
            .setAutoCancel(true)
            .build()

        val allowed = NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()
        if (allowed) {
            runCatching {
                NotificationManagerCompat.from(applicationContext)
                    .notify(NOTIFICATION_ID, notification)
            }
        }
        return Result.success()
    }

    private companion object {
        const val CHANNEL_ID = "water_reminders"
        const val NOTIFICATION_ID = 4_101

        val WATER_START = androidx.datastore.preferences.core.intPreferencesKey(
            "nutrition_water_start",
        )
        val WATER_END = androidx.datastore.preferences.core.intPreferencesKey("nutrition_water_end")
    }
}
