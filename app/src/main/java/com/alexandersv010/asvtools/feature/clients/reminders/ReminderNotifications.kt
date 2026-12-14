package com.alexandersv010.asvtools.feature.clients.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.alexandersv010.asvtools.MainActivity
import com.alexandersv010.asvtools.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Programa el aviso local de un recordatorio con WorkManager.
 *
 * No usa alarmas exactas ni permisos especiales: un trabajo de una sola vez
 * con el retraso hasta la hora elegida. WorkManager lo conserva si el móvil se
 * reinicia. Cada recordatorio tiene su trabajo con nombre propio, así editarlo
 * o borrarlo no toca a los demás.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun schedule(reminderId: Long, note: String, dueAt: Long) {
        ReminderNotifier.ensureChannel(context)
        val delay = (dueAt - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_NOTE to note,
                    ReminderWorker.KEY_ID to reminderId,
                ),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(reminderId),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancel(reminderId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(reminderId))
    }

    private fun workName(reminderId: Long): String = "reminder-$reminderId"
}

/** Trabajo que publica el aviso cuando llega la hora. */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val note = inputData.getString(KEY_NOTE)?.trim().orEmpty()
        if (note.isEmpty()) return Result.success()
        val reminderId = inputData.getLong(KEY_ID, 0L)
        ReminderNotifier.show(applicationContext, reminderId, note)
        return Result.success()
    }

    companion object {
        const val KEY_NOTE = "note"
        const val KEY_ID = "reminderId"
    }
}

/** Canal y notificación del recordatorio; si no hay permiso, no publica. */
object ReminderNotifier {

    const val CHANNEL_ID = "client_reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminders_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.reminders_channel_description)
            },
        )
    }

    fun show(context: Context, reminderId: Long, note: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openApp = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(context.getString(R.string.reminders_notification_title))
            .setContentText(note)
            .setStyle(NotificationCompat.BigTextStyle().bigText(note))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_OFFSET + reminderId.toInt(), notification)
        }
    }

    private const val NOTIFICATION_OFFSET = 7_200
}
