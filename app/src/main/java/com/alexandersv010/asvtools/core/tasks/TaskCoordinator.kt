package com.alexandersv010.asvtools.core.tasks

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enlaza el gestor con Android: mantiene el servicio en primer plano mientras
 * hay tareas y publica notificaciones de progreso y de resultado.
 */
@Singleton
class TaskCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notifier: TaskNotifier,
) : TaskHost {

    @Volatile
    private var serviceStarted = false

    override fun onTasksChanged(tasks: List<RunningTask>) {
        notifier.ensureChannels()
        notifier.sync(tasks)
        if (tasks.isNotEmpty()) {
            if (!serviceStarted) {
                val started = runCatching {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, TaskService::class.java),
                    )
                }.isSuccess
                serviceStarted = started
            }
        } else {
            serviceStarted = false
            runCatching { context.stopService(Intent(context, TaskService::class.java)) }
        }
    }

    override fun onResult(result: TaskResult) {
        notifier.notifyResult(result)
    }
}
