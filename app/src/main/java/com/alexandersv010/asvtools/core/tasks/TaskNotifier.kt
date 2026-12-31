package com.alexandersv010.asvtools.core.tasks

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.alexandersv010.asvtools.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Notificaciones de tareas: una persistente por tarea con progreso, fase y
 * botón Cancelar, y un aviso breve al terminar que desaparece al tocarlo.
 */
@Singleton
class TaskNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)
    private val shown = mutableSetOf<String>()

    init {
        ensureChannels()
    }

    fun ensureChannels() {
        val system = context.getSystemService(NotificationManager::class.java) ?: return
        val activeChannel = NotificationChannel(
            CHANNEL_ACTIVE,
            context.getString(R.string.task_notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.task_notification_channel_description)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        val resultChannel = NotificationChannel(
            CHANNEL_RESULTS,
            context.getString(R.string.task_notification_results_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.task_notification_results_description)
            setShowBadge(false)
        }
        system.createNotificationChannel(activeChannel)
        system.createNotificationChannel(resultChannel)
    }

    /** Notificación base que exige el servicio en primer plano. */
    fun serviceNotification(tasks: List<RunningTask>): Notification {
        val first = tasks.firstOrNull()
        val text = if (tasks.size > 1) {
            context.getString(R.string.task_summary_text, tasks.size)
        } else {
            first?.phase?.takeIf { it.isNotBlank() } ?: context.getString(R.string.task_phase_starting)
        }
        val openIntent = first?.let { task -> TaskToolLaunch.intentFor(context, task.toolId) }
            ?: Intent(context, com.alexandersv010.asvtools.MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context,
            REQUEST_SUMMARY,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_ACTIVE)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(context.getString(R.string.task_summary_title))
            .setContentText(text)
            .setContentIntent(pending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /** Sincroniza una notificación por cada tarea activa. */
    fun sync(tasks: List<RunningTask>) {
        if (!manager.areNotificationsEnabled()) return
        val ids = tasks.map { task -> task.id }.toSet()
        val stale = synchronized(shown) { shown.filterNot { id -> id in ids } }
        stale.forEach { id ->
            manager.cancel(notificationId(id))
            synchronized(shown) { shown.remove(id) }
        }
        tasks.forEach { task ->
            runCatching { manager.notify(notificationId(task.id), buildTaskNotification(task)) }
            synchronized(shown) { shown.add(task.id) }
        }
    }

    /** Aviso breve de resultado; si se canceló no se muestra nada. */
    fun notifyResult(result: TaskResult) {
        if (result.cancelled) return
        val id = notificationId(result.taskId)
        manager.cancel(id)
        synchronized(shown) { shown.remove(result.taskId) }
        if (!manager.areNotificationsEnabled()) return
        val text = if (result.success) {
            context.getString(R.string.task_result_done)
        } else {
            context.getString(R.string.task_result_error)
        }
        val pending = PendingIntent.getActivity(
            context,
            RESULT_REQUEST + result.taskId.hashCode(),
            TaskToolLaunch.intentFor(context, result.toolId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_RESULTS)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(result.title)
            .setContentText(text)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(RESULT_TIMEOUT_MS)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
        runCatching { manager.notify(resultNotificationId(result.taskId), notification) }
    }

    private fun buildTaskNotification(task: RunningTask): Notification {
        val openPending = PendingIntent.getActivity(
            context,
            REQUEST_OPEN + task.id.hashCode(),
            TaskToolLaunch.intentFor(context, task.toolId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ACTIVE)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(task.title)
            .setContentText(
                task.phase.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.task_phase_starting),
            )
            .setContentIntent(openPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setGroup(GROUP_ACTIVE)
        val progress = task.progress
        if (progress == null) {
            builder.setProgress(0, 0, true)
        } else {
            builder.setProgress(100, (progress.coerceIn(0f, 1f) * 100f).toInt(), false)
        }
        if (task.cancelable) {
            val cancelIntent = Intent(context, TaskActionReceiver::class.java).apply {
                action = ACTION_CANCEL_TASK
                putExtra(EXTRA_TASK_ID, task.id)
            }
            val cancelPending = PendingIntent.getBroadcast(
                context,
                REQUEST_CANCEL + task.id.hashCode(),
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(
                0,
                context.getString(R.string.task_notification_cancel),
                cancelPending,
            )
        }
        return builder.build()
    }

    /** Quita todas las notificaciones activas (por ejemplo al parar el servicio). */
    fun clearActive() {
        val ids = synchronized(shown) { shown.toList() }
        ids.forEach { id ->
            manager.cancel(notificationId(id))
            synchronized(shown) { shown.remove(id) }
        }
    }

    private fun notificationId(taskId: String): Int = ACTIVE_BASE + (taskId.hashCode() and 0x0FFF)

    private fun resultNotificationId(taskId: String): Int =
        RESULT_BASE + (taskId.hashCode() and 0x0FFF)

    companion object {
        const val CHANNEL_ACTIVE = "active_tasks"
        const val CHANNEL_RESULTS = "task_results"
        const val ACTION_CANCEL_TASK = "com.alexandersv010.asvtools.action.CANCEL_TASK"
        const val EXTRA_TASK_ID = "com.alexandersv010.asvtools.extra.TASK_ID"

        private const val GROUP_ACTIVE = "asvtools_active_tasks"
        private const val ACTIVE_BASE = 6100
        private const val RESULT_BASE = 7100
        private const val REQUEST_SUMMARY = 6000
        private const val REQUEST_OPEN = 6010
        private const val REQUEST_CANCEL = 6020
        private const val RESULT_REQUEST = 61000
        private const val RESULT_TIMEOUT_MS = 8_000L
    }
}
