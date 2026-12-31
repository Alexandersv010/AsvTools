package com.alexandersv010.asvtools.feature.system.battery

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
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Publica los avisos de carga como notificación con sonido y vibración.
 *
 * Usa un canal de importancia alta y solo avisa si la app tiene permiso de
 * notificaciones. Cada aviso tiene su propia notificación para no tapar a los
 * demás.
 */
@Singleton
class BatteryAlertNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        createChannel()
    }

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

    fun notifyAlert(alert: BatteryAlert, snapshot: BatterySnapshot): Boolean {
        if (!canNotify()) return false
        val threshold = BatteryAlertMath.formatThreshold(alert.kind, alert.threshold)
        val title: String
        val text: String
        when (alert.kind) {
            BatteryAlertKind.HIGH_LEVEL -> {
                title = context.getString(R.string.battery_alert_notif_high_title, threshold)
                text = context.getString(
                    R.string.battery_alert_notif_high_text,
                    snapshot.level,
                    threshold,
                )
            }

            BatteryAlertKind.LOW_LEVEL -> {
                title = context.getString(R.string.battery_alert_notif_low_title, threshold)
                text = context.getString(
                    R.string.battery_alert_notif_low_text,
                    snapshot.level,
                    threshold,
                )
            }

            BatteryAlertKind.HIGH_TEMP -> {
                title = context.getString(R.string.battery_alert_notif_temp_title, threshold)
                text = context.getString(
                    R.string.battery_alert_notif_temp_text,
                    String.format(Locale.US, "%.1f", snapshot.temperatureC),
                    threshold,
                )
            }
        }

        val openIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVibrate(longArrayOf(0L, 250L))
            .build()

        val notificationId = NOTIFICATION_BASE + (alert.id % 1000).toInt()
        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }.isSuccess
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.battery_alert_notif_channel),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.battery_alert_notif_channel_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 250L)
            setShowBadge(true)
        }
        manager?.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "battery_alerts"
        const val NOTIFICATION_BASE = 4_810
        const val REQUEST_OPEN = 4_809
    }
}
