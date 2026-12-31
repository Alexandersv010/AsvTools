package com.alexandersv010.asvtools.core.tasks

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Recibe el botón «Cancelar» de la notificación de una tarea. */
@AndroidEntryPoint
class TaskActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var taskManager: TaskManager

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TaskNotifier.ACTION_CANCEL_TASK) return
        val taskId = intent.getStringExtra(TaskNotifier.EXTRA_TASK_ID) ?: return
        taskManager.cancel(taskId)
    }
}
