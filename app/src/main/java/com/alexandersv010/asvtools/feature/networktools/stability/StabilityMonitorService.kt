package com.alexandersv010.asvtools.feature.networktools.stability

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.alexandersv010.asvtools.MainActivity
import com.alexandersv010.asvtools.R
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano del monitor de estabilidad.
 *
 * Mantiene la medición mientras la app está en segundo plano. La notificación
 * persistente muestra la latencia y la pérdida actuales, y su acción «Parar»
 * detiene la medición, guarda la sesión y cierra el servicio.
 */
@AndroidEntryPoint
class StabilityMonitorService : Service() {

    @Inject
    lateinit var monitor: StabilityMonitor

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var notificationManager: NotificationManager
    private var isForeground = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        createChannel()

        serviceScope.launch {
            monitor.state.collect { state ->
                if (!isForeground) return@collect
                runCatching {
                    notificationManager.notify(NOTIFICATION_ID, buildNotification(state))
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val host = intent.getStringExtra(EXTRA_HOST).orEmpty()
                val intervalMs = intent.getLongExtra(EXTRA_INTERVAL, DEFAULT_INTERVAL_MS)
                if (host.isBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                startInForeground()
                monitor.start(host = host, intervalMs = intervalMs, mode = StabilityRunMode.SERVICE)
                return START_NOT_STICKY
            }

            ACTION_STOP -> {
                stopMonitoring()
                return START_NOT_STICKY
            }
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        monitor.stopAndSave()
        isForeground = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun startInForeground() {
        val notification = buildNotification(monitor.state.value)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            type,
        )
        isForeground = true
    }

    private fun stopMonitoring() {
        monitor.stopAndSave()
        isForeground = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.stability_notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.stability_notification_channel_description)
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(state: StabilityLiveState): Notification {
        val latency = state.currentLatencyMs?.let { value -> "$value ms" }
            ?: getString(R.string.stability_value_unknown)
        val loss = String.format(Locale.getDefault(), "%.0f", state.metrics.lossPercent)
        val text = if (state.phase == StabilityPhase.MONITORING) {
            getString(R.string.stability_notification_text, latency, loss)
        } else {
            getString(R.string.stability_notification_starting)
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopPendingIntent = PendingIntent.getService(
            this,
            REQUEST_STOP,
            StabilityMonitorService.stopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(getString(R.string.stability_notification_title))
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                getString(R.string.stability_notification_stop),
                stopPendingIntent,
            )
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "stability_monitor"
        private const val NOTIFICATION_ID = 4301
        private const val REQUEST_OPEN_APP = 4302
        private const val REQUEST_STOP = 4303
        private const val EXTRA_HOST = "extra_host"
        private const val EXTRA_INTERVAL = "extra_interval"
        private const val ACTION_START = "com.alexandersv010.asvtools.stability.START"
        private const val ACTION_STOP = "com.alexandersv010.asvtools.stability.STOP"
        private const val DEFAULT_INTERVAL_MS = 1_000L

        /** Intent para iniciar el servicio con el host y el intervalo elegidos. */
        fun startIntent(context: Context, host: String, intervalMs: Long): Intent =
            Intent(context, StabilityMonitorService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_HOST, host)
                putExtra(EXTRA_INTERVAL, intervalMs)
            }

        /** Intent para pedir al servicio que pare y guarde la sesión. */
        fun stopIntent(context: Context): Intent =
            Intent(context, StabilityMonitorService::class.java).apply {
                action = ACTION_STOP
            }
    }
}
