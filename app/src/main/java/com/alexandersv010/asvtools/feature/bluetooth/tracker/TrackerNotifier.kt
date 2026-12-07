package com.alexandersv010.asvtools.feature.bluetooth.tracker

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
import com.alexandersv010.asvtools.feature.bluetooth.UNKNOWN_BLE_NAME
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Aviso local de posible rastreador.
 *
 * Usa el sonido estándar del sistema (sin tonos personalizados) y solo avisa
 * si la app tiene permiso de notificaciones. La alerta en pantalla sigue
 * funcionando aunque no lo tenga.
 */
@Singleton
class TrackerNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        createChannel()
    }

    fun notifyProbable(address: String, name: String): Boolean {
        if (!canNotify()) return false
        val displayName = name.takeUnless { it == UNKNOWN_BLE_NAME }.orEmpty()
            .ifBlank { address }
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
            .setContentTitle(context.getString(R.string.bt_tracker_notification_title))
            .setContentText(
                context.getString(R.string.bt_tracker_notification_text, displayName),
            )
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(
                NOTIFICATION_ID + address.hashCode(),
                notification,
            )
        }.isSuccess
    }

    private fun canNotify(): Boolean {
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
            context.getString(R.string.bt_tracker_notification_channel),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.bt_tracker_notification_channel_description)
            enableVibration(true)
            setShowBadge(true)
        }
        manager?.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "bt_tracker_alerts"
        const val NOTIFICATION_ID = 4501
        const val REQUEST_OPEN_APP = 4502
    }
}
