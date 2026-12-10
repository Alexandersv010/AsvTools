package com.alexandersv010.asvtools.feature.networktools.scheduledspeed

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
import com.alexandersv010.asvtools.MainActivity
import com.alexandersv010.asvtools.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Aviso del monitor de velocidad programado.
 *
 * Solo se publica cuando se cruza un umbral o la prueba falla. Usa el canal
 * propio, con prioridad normal, y respeta el permiso de notificaciones: si no
 * lo hay, el resultado queda igualmente en el historial.
 */
@Singleton
class SpeedMonitorNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        createChannel()
    }

    /** Aviso de umbral cruzado. */
    fun notifyThreshold(scheduleName: String, text: String): Boolean = notify(
        title = context.getString(R.string.speed_monitor_notification_threshold, scheduleName),
        text = text,
    )

    /** Aviso de prueba fallida. */
    fun notifyFailure(scheduleName: String, error: String): Boolean = notify(
        title = context.getString(R.string.speed_monitor_notification_failed, scheduleName),
        text = error,
    )

    fun canNotify(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun notify(title: String, text: String): Boolean {
        if (!canNotify()) return false

        val openIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }.isSuccess
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.speed_monitor_notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.speed_monitor_notification_channel_description)
            setShowBadge(true)
        }
        manager?.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "speed_monitor"
        const val NOTIFICATION_ID = 4801
        const val REQUEST_OPEN_APP = 4802
    }
}
