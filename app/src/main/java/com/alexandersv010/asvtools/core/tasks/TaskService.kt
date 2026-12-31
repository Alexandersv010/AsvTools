package com.alexandersv010.asvtools.core.tasks

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano mientras hay tareas activas.
 *
 * La corrutina de la tarea vive en el proceso de la Application; este servicio
 * evita que Android lo congele o lo mate con la app en segundo plano. Se apaga
 * solo en cuanto la lista de tareas queda vacía.
 */
@AndroidEntryPoint
class TaskService : Service() {

    @Inject
    lateinit var taskManager: TaskManager

    @Inject
    lateinit var notifier: TaskNotifier

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            taskManager.tasks.collect { tasks ->
                notifier.sync(tasks)
                if (tasks.isEmpty()) {
                    ServiceCompat.stopForeground(this@TaskService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val tasks = taskManager.currentSnapshot()
        if (tasks.isEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(
                this,
                SERVICE_NOTIFICATION_ID,
                notifier.serviceNotification(tasks),
                type,
            )
        }
        notifier.sync(tasks)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        private const val SERVICE_NOTIFICATION_ID = 6001
    }
}
