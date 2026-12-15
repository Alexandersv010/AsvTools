package com.alexandersv010.asvtools.feature.printers

import android.app.Notification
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
import com.alexandersv010.asvtools.data.repository.PrinterKeyResult
import com.alexandersv010.asvtools.data.repository.PrinterRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano que sigue el estado de una impresión.
 *
 * Sondea la impresora cada pocos segundos mientras la app no está abierta y
 * avisa cuando la impresión vigilada termina (READY) o falla (ERROR). Si la
 * impresora deja de responder durante un rato, también avisa y deja de
 * vigilar. La notificación fija tiene la acción «Dejar de vigilar».
 */
@AndroidEntryPoint
class PrinterWatchService : Service() {

    @Inject lateinit var repository: PrinterRepository
    @Inject lateinit var apiClient: PrinterApiClient
    @Inject lateinit var preferences: PrinterPreferences
    @Inject lateinit var notifier: PrinterNotifier

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watchJob: Job? = null
    private var printerId: Long = NO_PRINTER
    private var isForeground = false
    private var notificationManager: NotificationManager? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                finishWatch(clearWatch = true)
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val id = intent.getLongExtra(EXTRA_PRINTER_ID, NO_PRINTER)
                if (id == NO_PRINTER) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                if (!isForeground) {
                    startInForeground(
                        title = getString(R.string.printer_watch_notification_title_generic),
                        text = getString(R.string.printer_watch_notification_starting),
                    )
                }
                if (watchJob == null || printerId != id) {
                    watchJob?.cancel()
                    printerId = id
                    watchJob = serviceScope.launch { watch(id) }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        watchJob?.cancel()
        serviceScope.cancel()
        isForeground = false
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        clearWatchedPrinter()
        super.onDestroy()
    }

    private suspend fun watch(id: Long) {
        val profile = repository.getPrinter(id)
        if (profile == null) {
            finishWatch(clearWatch = true)
            return
        }
        val apiKey = when (val keyResult = repository.loadApiKey(id)) {
            is PrinterKeyResult.Available -> keyResult.apiKey
            else -> {
                notifier.notifyFailed(profile.name)
                finishWatch(clearWatch = true)
                return
            }
        }
        updateOngoing(
            title = getString(R.string.printer_watch_notification_title, profile.name),
            text = getString(R.string.printer_watch_notification_starting),
        )

        var previousStatus: PrinterStatus? = null
        var lastFile: String? = null
        var consecutiveFailures = 0
        while (currentCoroutineContext().isActive) {
            val snapshot = try {
                apiClient.fetchSnapshot(profile, apiKey)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (snapshot == null) {
                consecutiveFailures++
                updateOngoing(
                    title = getString(R.string.printer_watch_notification_title, profile.name),
                    text = getString(R.string.printer_watch_notification_offline),
                )
                if (consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
                    finishWatch(clearWatch = true)
                    return
                }
            } else {
                consecutiveFailures = 0
                if (!snapshot.fileName.isNullOrBlank()) lastFile = snapshot.fileName
                val event = PrinterWatchDecider.evaluate(previousStatus, snapshot.status)
                previousStatus = snapshot.status
                updateOngoing(
                    title = getString(R.string.printer_watch_notification_title, profile.name),
                    text = ongoingText(snapshot),
                )
                if (event != null) {
                    when (event) {
                        PrinterWatchEvent.FINISHED -> notifier.notifyFinished(profile.name, lastFile)
                        PrinterWatchEvent.FAILED -> notifier.notifyFailed(profile.name)
                    }
                    finishWatch(clearWatch = true)
                    return
                }
            }
            val interval = preferences.pollIntervalSeconds.first()
            delay(interval * 1000L)
        }
    }

    private fun ongoingText(snapshot: PrinterSnapshot): String {
        val statusRes = when (snapshot.status) {
            PrinterStatus.PRINTING -> R.string.printer_status_printing
            PrinterStatus.PAUSED -> R.string.printer_status_paused
            PrinterStatus.READY -> R.string.printer_status_ready
            PrinterStatus.ERROR -> R.string.printer_status_error
            PrinterStatus.UNKNOWN -> R.string.printer_status_unknown
        }
        val status = getString(statusRes)
        val file = snapshot.fileName?.takeIf { it.isNotBlank() }
        val progress = snapshot.progress?.let { value ->
            getString(R.string.printer_watch_notification_progress, value.toInt().coerceIn(0, 100))
        }
        return listOfNotNull(status, progress, file).joinToString(" · ")
    }

    private fun finishWatch(clearWatch: Boolean) {
        watchJob?.cancel()
        watchJob = null
        if (clearWatch) clearWatchedPrinter()
        isForeground = false
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun clearWatchedPrinter() {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { preferences.setWatchedPrinterId(null) }
        }
    }

    private fun startInForeground(title: String, text: String) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, PrinterNotifier.ONGOING_ID, buildNotification(title, text), type)
        isForeground = true
    }

    private fun updateOngoing(title: String, text: String) {
        if (!isForeground) return
        runCatching {
            notificationManager?.notify(PrinterNotifier.ONGOING_ID, buildNotification(title, text))
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            REQUEST_STOP,
            Intent(this, PrinterWatchService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, PrinterNotifier.CHANNEL_WATCH)
            .setSmallIcon(R.drawable.ic_printer)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                getString(R.string.printer_watch_notification_stop),
                stopIntent,
            )
            .build()
    }

    companion object {
        const val ACTION_START = "com.alexandersv010.asvtools.action.PRINTER_WATCH_START"
        const val ACTION_STOP = "com.alexandersv010.asvtools.action.PRINTER_WATCH_STOP"
        private const val EXTRA_PRINTER_ID = "printerId"
        private const val NO_PRINTER = -1L
        private const val MAX_CONSECUTIVE_FAILURES = 12
        private const val REQUEST_OPEN_APP = 4920
        private const val REQUEST_STOP = 4921

        fun startIntent(context: Context, printerId: Long): Intent =
            Intent(context, PrinterWatchService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PRINTER_ID, printerId)
            }

        fun stopIntent(context: Context): Intent =
            Intent(context, PrinterWatchService::class.java).apply {
                action = ACTION_STOP
            }
    }
}
