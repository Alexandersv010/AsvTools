package com.alexandersv010.asvtools.core.tasks

import kotlinx.coroutines.ensureActive

/** Estado de una tarea del gestor central. */
enum class TaskState {
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

/**
 * Tarea en curso visible en el hub y en la notificación.
 *
 * [progress] va de 0 a 1; null significa progreso indeterminado. [toolId] es
 * la clave de [TaskTool] y sirve para abrir la herramienta desde la tarjeta o
 * la notificación.
 */
data class RunningTask(
    val id: String,
    val toolId: String,
    val title: String,
    val state: TaskState = TaskState.RUNNING,
    val progress: Float? = null,
    val phase: String = "",
    val cancelable: Boolean = true,
    val startedAt: Long = System.currentTimeMillis(),
)

/** Resultado breve que se avisa al terminar una tarea. */
data class TaskResult(
    val taskId: String,
    val toolId: String,
    val title: String,
    val success: Boolean,
    val cancelled: Boolean = false,
    val error: String? = null,
)

/** Quien recibe los cambios del gestor: notificación, servicio y avisos. */
interface TaskHost {
    fun onTasksChanged(tasks: List<RunningTask>)
    fun onResult(result: TaskResult)
}

/** Permite a la tarea publicar progreso, fase y comprobar la cancelación. */
class TaskReporter internal constructor(
    private val manager: TaskManager,
    val taskId: String,
) {
    /** Actualiza la barra (0..1 o null si es indeterminada) y la fase visible. */
    fun update(progress: Float?, phase: String) {
        manager.update(taskId, progress, phase)
    }

    /** Lanza CancellationException si la tarea ya no está activa. */
    suspend fun ensureActive() {
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
    }
}
