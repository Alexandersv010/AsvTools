package com.alexandersv010.asvtools.feature.health.mind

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
 * Avisos de «Mente» con WorkManager: recordatorio de sueño y pausas activas.
 *
 * Sin alarmas exactas ni permisos nuevos. El trabajador de pausas comprueba la
 * franja antes de avisar.
 */
object MindReminders {

    private const val SLEEP_WORK = "mind_sleep_reminder"
    private const val BREAK_WORK = "mind_active_breaks"

    /** Aviso diario a la hora de acostarse; la primera vez al día siguiente. */
    fun scheduleSleep(context: Context, bedtimeMinute: Int) {
        val now = LocalTime.now()
        val nowMinute = now.hour * 60 + now.minute
        val delayMinutes = ((bedtimeMinute - nowMinute) % 1_440 + 1_440) % 1_440
        val request = PeriodicWorkRequestBuilder<SleepReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMinutes.coerceAtLeast(1).toLong(), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            SLEEP_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancelSleep(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(SLEEP_WORK)
    }

    fun scheduleBreaks(context: Context, intervalMinutes: Int) {
        val request = PeriodicWorkRequestBuilder<ActiveBreakWorker>(
            intervalMinutes.coerceIn(
                MindRules.MIN_BREAK_INTERVAL,
                MindRules.MAX_BREAK_INTERVAL,
            ).toLong(),
            TimeUnit.MINUTES,
        ).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            BREAK_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancelBreaks(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(BREAK_WORK)
    }
}

/** Publica una notificación normal en el canal de «Mente». */
internal object MindNotifications {

    const val CHANNEL = "mind_reminders"

    fun notify(context: Context, title: String, text: String, id: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.mind_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            runCatching {
                NotificationManagerCompat.from(context).notify(id, notification)
            }
        }
    }
}

/** Aviso diario para ir a dormir. */
class SleepReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        MindNotifications.notify(
            context = applicationContext,
            title = applicationContext.getString(R.string.mind_sleep_notification_title),
            text = applicationContext.getString(R.string.mind_sleep_notification_text),
            id = 4_201,
        )
        return Result.success()
    }
}

/** Aviso de pausa activa dentro de la franja. */
class ActiveBreakWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferences = applicationContext.settingsDataStore.data.first()
        val start = preferences[BREAK_START] ?: 8
        val end = preferences[BREAK_END] ?: 22
        val hour = LocalTime.now().hour
        if (hour < start || hour > end) return Result.success()

        MindNotifications.notify(
            context = applicationContext,
            title = applicationContext.getString(R.string.mind_break_notification_title),
            text = applicationContext.getString(R.string.mind_break_notification_text),
            id = 4_202,
        )
        return Result.success()
    }

    private companion object {
        val BREAK_START = androidx.datastore.preferences.core.intPreferencesKey(
            "mind_breaks_start",
        )
        val BREAK_END = androidx.datastore.preferences.core.intPreferencesKey("mind_breaks_end")
    }
}
