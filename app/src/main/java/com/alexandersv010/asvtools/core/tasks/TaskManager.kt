package com.alexandersv010.asvtools.core.tasks

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Gestor central de tareas en curso.
 *
 * Las tareas corren en un scope ligado a la Application (no al ViewModel), así
 * que siguen aunque el usuario salga de la herramienta. Publica la lista en
 * [tasks], avisa a [TaskHost] para notificar y guarda una única instancia por
 * id: lanzar dos veces la misma tarea devuelve false.
 */
@Singleton
class TaskManager internal constructor(
    private val dispatcher: CoroutineDispatcher,
) {
    @Inject
    constructor() : this(Dispatchers.Default)

    private class Entry(
        var task: RunningTask,
        val onCancel: (() -> Unit)? = null,
        val external: Boolean = false,
        var cancelled: Boolean = false,
    )

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val lock = Any()
    private val active = LinkedHashMap<String, Entry>()
    private val jobs = HashMap<String, Job>()

    private val _tasks = MutableStateFlow<List<RunningTask>>(emptyList())
    val tasks: StateFlow<List<RunningTask>> = _tasks.asStateFlow()

    private val _results = MutableSharedFlow<TaskResult>(extraBufferCapacity = 16)
    val results: SharedFlow<TaskResult> = _results.asSharedFlow()

    @Volatile
    private var host: TaskHost? = null

    /** Engancha la notificación y el servicio. Se llama una vez al arrancar. */
    fun attach(taskHost: TaskHost) {
        host = taskHost
        taskHost.onTasksChanged(snapshot())
    }

    /**
     * Lanza una tarea si no hay otra activa con el mismo [id].
     *
     * [block] recibe un [TaskReporter] para publicar progreso y fase. Si se
     * cancela, la corrutina recibe CancellationException; [onCancel] permite
     * avisar al motor de la herramienta (por ejemplo, cortar una descarga).
     */
    fun launch(
        id: String,
        toolId: String,
        title: String,
        phase: String = "",
        cancelable: Boolean = true,
        indeterminate: Boolean = false,
        onCancel: (() -> Unit)? = null,
        block: suspend TaskReporter.() -> Unit,
    ): Boolean {
        val entry = Entry(
            task = RunningTask(
                id = id,
                toolId = toolId,
                title = title,
                progress = if (indeterminate) null else 0f,
                phase = phase,
                cancelable = cancelable,
            ),
            onCancel = onCancel,
        )
        synchronized(lock) {
            if (active.containsKey(id)) return false
            active[id] = entry
            publishLocked()
        }
        notifyTasks()

        val job = scope.launch {
            val reporter = TaskReporter(this@TaskManager, id)
            try {
                reporter.block()
                finish(id, success = true)
            } catch (cancelled: CancellationException) {
                finish(id, success = false, cancelled = true)
            } catch (error: Throwable) {
                finish(id, success = false, error = error.message)
            }
        }
        synchronized(lock) {
            if (active[id] === entry) {
                jobs[id] = job
                if (entry.cancelled) job.cancel()
            }
        }
        return true
    }

    /**
     * Registra una tarea gestionada fuera del gestor (servicio o singleton con
     * su propio scope). Se actualiza con [update] y termina con [finishExternal].
     */
    fun registerExternal(
        id: String,
        toolId: String,
        title: String,
        phase: String = "",
        cancelable: Boolean = true,
        indeterminate: Boolean = true,
        onCancel: (() -> Unit)? = null,
    ): Boolean {
        synchronized(lock) {
            if (active.containsKey(id)) return false
            active[id] = Entry(
                task = RunningTask(
                    id = id,
                    toolId = toolId,
                    title = title,
                    progress = if (indeterminate) null else 0f,
                    phase = phase,
                    cancelable = cancelable,
                ),
                onCancel = onCancel,
                external = true,
            )
            publishLocked()
        }
        notifyTasks()
        return true
    }

    /** Cambia el progreso y la fase de una tarea activa. */
    fun update(id: String, progress: Float?, phase: String) {
        var changed = false
        synchronized(lock) {
            val entry = active[id] ?: return
            val clamped = progress?.coerceIn(0f, 1f)
            if (entry.task.progress == clamped && entry.task.phase == phase) return
            entry.task = entry.task.copy(progress = clamped, phase = phase)
            publishLocked()
            changed = true
        }
        if (changed) notifyTasks()
    }

    /** Termina una tarea externa y avisa de su resultado. */
    fun finishExternal(id: String, success: Boolean = true, error: String? = null) {
        finish(id, success = success, error = error)
    }

    /**
     * Cancela una tarea activa. Avisa primero a [Entry.onCancel] para que el
     * motor corte lo que esté haciendo; las tareas externas terminan aquí.
     */
    fun cancel(id: String): Boolean {
        val entry: Entry
        val job: Job?
        synchronized(lock) {
            entry = active[id] ?: return false
            entry.cancelled = true
            job = jobs[id]
        }
        runCatching { entry.onCancel?.invoke() }
        if (entry.external) {
            finish(id, success = false, cancelled = true)
            return true
        }
        if (job != null) {
            job.cancel()
        }
        return true
    }

    /** Cancela todas las tareas activas. */
    fun cancelAll() {
        val ids = snapshot().map { task -> task.id }
        ids.forEach { id -> cancel(id) }
    }

    fun isActive(id: String): Boolean = synchronized(lock) { active.containsKey(id) }

    fun task(id: String): RunningTask? = synchronized(lock) { active[id]?.task }

    fun currentSnapshot(): List<RunningTask> = snapshot()

    private fun finish(id: String, success: Boolean, cancelled: Boolean = false, error: String? = null) {
        val removed: Entry?
        synchronized(lock) {
            removed = active.remove(id)
            jobs.remove(id)
            if (removed != null) publishLocked()
        }
        val entry = removed ?: return
        if (cancelled || entry.cancelled) {
            notifyTasks()
            return
        }
        notifyTasks()
        val result = TaskResult(
            taskId = id,
            toolId = entry.task.toolId,
            title = entry.task.title,
            success = success,
            cancelled = cancelled,
            error = error,
        )
        _results.tryEmit(result)
        host?.onResult(result)
    }

    private fun publishLocked() {
        _tasks.value = active.values.map { entry -> entry.task }
    }

    private fun snapshot(): List<RunningTask> =
        synchronized(lock) { active.values.map { entry -> entry.task } }

    private fun notifyTasks() {
        host?.onTasksChanged(snapshot())
    }
}
