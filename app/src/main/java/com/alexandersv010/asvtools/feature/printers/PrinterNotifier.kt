package com.alexandersv010.asvtools.feature.printers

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

/** Canales y avisos locales de las impresoras 3D. */
@Singleton
class PrinterNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    init {
        runCatching { createChannels() }
    }

    fun canNotify(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
        }
        val manager = NotificationManagerCompat.from(context)
        return runCatching { manager.areNotificationsEnabled() }.getOrDefault(false)
    }

    fun notifyFinished(printerName: String, fileName: String?): Boolean {
        val text = if (!fileName.isNullOrBlank()) {
            context.getString(R.string.printer_alert_finished_file, printerName, fileName)
        } else {
            context.getString(R.string.printer_alert_finished_text, printerName)
        }
        return post(
            id = ALERT_FINISHED_ID,
            title = context.getString(R.string.printer_alert_finished_title),
            text = text,
            channelId = CHANNEL_ALERTS,
        )
    }

    fun notifyFailed(printerName: String): Boolean = post(
        id = ALERT_FAILED_ID,
        title = context.getString(R.string.printer_alert_failed_title),
        text = context.getString(R.string.printer_alert_failed_text, printerName),
        channelId = CHANNEL_ALERTS,
    )

    private fun post(id: Int, title: String, text: String, channelId: String): Boolean {
        if (!canNotify()) return false
        val openIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_printer)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val watch = NotificationChannel(
            CHANNEL_WATCH,
            context.getString(R.string.printer_watch_notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.printer_watch_notification_channel_description)
            setShowBadge(false)
        }
        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            context.getString(R.string.printer_alert_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.printer_alert_channel_description)
        }
        manager.createNotificationChannel(watch)
        manager.createNotificationChannel(alerts)
    }

    companion object {
        const val CHANNEL_WATCH = "printer_watch"
        const val CHANNEL_ALERTS = "printer_alerts"
        const val ONGOING_ID = 4910
        private const val ALERT_FINISHED_ID = 4911
        private const val ALERT_FAILED_ID = 4912
        private const val REQUEST_OPEN = 4913
    }
}
