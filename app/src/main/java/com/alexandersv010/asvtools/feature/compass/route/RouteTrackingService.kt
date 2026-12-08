package com.alexandersv010.asvtools.feature.compass.route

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
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano de tipo `location`.
 *
 * Mantiene la grabación con la pantalla apagada. La notificación muestra la
 * distancia y el tiempo, y su acción «Terminar» cierra y guarda la ruta. Los
 * controles de pausa y reanudación están en la pantalla.
 */
@AndroidEntryPoint
class RouteTrackingService : Service() {

    @Inject
    lateinit var recorder: RouteRecorder

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var notificationManager: NotificationManager
    private var isForeground = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        createChannel()
        serviceScope.launch {
            recorder.state.collect { state ->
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
                startInForeground()
                recorder.setServiceActive(true)
                val routeName = intent.getStringExtra(EXTRA_ROUTE_NAME).orEmpty()
                serviceScope.launch {
                    val started = recorder.start(routeName)
                    if (!started) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        isForeground = false
                        recorder.setServiceActive(false)
                        stopSelf()
                    }
                }
                return START_NOT_STICKY
            }

            ACTION_PAUSE -> {
                recorder.pause()
                return START_NOT_STICKY
            }

            ACTION_RESUME -> {
                startInForeground()
                recorder.setServiceActive(true)
                recorder.resume()
                return START_NOT_STICKY
            }

            ACTION_STOP -> {
                serviceScope.launch {
                    recorder.finish()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    isForeground = false
                    stopSelf()
                }
                return START_NOT_STICKY
            }
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        recorder.onServiceDestroyed()
        isForeground = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun startInForeground() {
        val notification = buildNotification(recorder.state.value)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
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

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.route_notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.route_notification_channel_description)
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(state: RouteTrackingState): Notification {
        val contentText = when (state.status) {
            RouteTrackingStatus.RECORDING,
            RouteTrackingStatus.PAUSED,
            -> getString(
                R.string.route_notification_text,
                formatRouteDistance(state.distanceMeters),
                formatRouteDuration(state.durationMs),
            )

            else -> getString(R.string.route_notification_starting)
        }
        val title = when (state.status) {
            RouteTrackingStatus.PAUSED -> getString(R.string.route_notification_paused)
            RouteTrackingStatus.FINISHED -> getString(R.string.route_notification_finished)
            else -> getString(R.string.route_notification_title)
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
            stopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_route)
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                getString(R.string.route_notification_stop),
                stopPendingIntent,
            )
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "route_tracking"
        private const val NOTIFICATION_ID = 4401
        private const val REQUEST_OPEN_APP = 4402
        private const val REQUEST_STOP = 4403
        private const val EXTRA_ROUTE_NAME = "extra_route_name"
        private const val ACTION_START = "com.alexandersv010.asvtools.route.START"
        private const val ACTION_PAUSE = "com.alexandersv010.asvtools.route.PAUSE"
        private const val ACTION_RESUME = "com.alexandersv010.asvtools.route.RESUME"
        private const val ACTION_STOP = "com.alexandersv010.asvtools.route.STOP"

        fun startIntent(context: Context, routeName: String): Intent =
            Intent(context, RouteTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ROUTE_NAME, routeName)
            }

        fun pauseIntent(context: Context): Intent =
            Intent(context, RouteTrackingService::class.java).apply {
                action = ACTION_PAUSE
            }

        fun resumeIntent(context: Context): Intent =
            Intent(context, RouteTrackingService::class.java).apply {
                action = ACTION_RESUME
            }

        fun stopIntent(context: Context): Intent =
            Intent(context, RouteTrackingService::class.java).apply {
                action = ACTION_STOP
            }
    }
}
