package com.alexandersv010.asvtools.feature.networktools.alerts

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
 * Aviso local de dispositivo nuevo en la red.
 *
 * Usa el sonido estándar del sistema y solo avisa si la app tiene permiso de
 * notificaciones. La marca en pantalla funciona aunque no lo tenga.
 */
@Singleton
class NetworkAlertsNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        createChannel()
    }

    /** Publica el aviso; devuelve false si no se pudo o faltan permisos. */
    fun notifyNewDevices(names: List<String>): Boolean {
        val text = NetworkAlertsMath.notificationText(names)
        if (text.isEmpty() || !canNotify()) return false

        val openIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_ALERTS,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(context.getString(R.string.network_alerts_notification_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }.isSuccess
    }

    /** Si el sistema deja publicar notificaciones a esta app. */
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

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.network_alerts_notification_channel),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description =
                context.getString(R.string.network_alerts_notification_channel_description)
            enableVibration(true)
            setShowBadge(true)
        }
        manager?.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "network_alerts"
        const val NOTIFICATION_ID = 4701
        const val REQUEST_OPEN_ALERTS = 4702
    }
}
