package com.alexandersv010.asvtools.core.tasks

import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.runBlocking

/** Pruebas del gestor central de tareas: estado, progreso, cancelación y dos a la vez. */
class TaskManagerTest {

    private class RecordingHost : TaskHost {
        val snapshots = CopyOnWriteArrayList<List<RunningTask>>()
        val results = CopyOnWriteArrayList<TaskResult>()

        override fun onTasksChanged(tasks: List<RunningTask>) {
            snapshots.add(tasks.toList())
        }

        override fun onResult(result: TaskResult) {
            results.add(result)
        }
    }

    private fun managerWithHost(): Pair<TaskManager, RecordingHost> {
        val manager = TaskManager(Dispatchers.Default)
        val host = RecordingHost()
        manager.attach(host)
        return manager to host
    }

    private fun waitUntil(message: String, timeoutMs: Long = 3_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(10)
        }
        throw AssertionError("Tiempo agotado: $message")
    }

    @Test
    fun `la tarea aparece en estado con progreso y termina con aviso`() = runBlocking {
        val (manager, host) = managerWithHost()
        val gate = CompletableDeferred<Unit>()
        val started = AtomicBoolean(false)

        val launched = manager.launch(
            id = "demo",
            toolId = "PORT_SCAN",
            title = "Escáner de puertos",
            phase = "Preparando…",
        ) {
            started.set(true)
            update(0.25f, "Cuarto")
            gate.await()
            update(1f, "Listo")
        }

        assertTrue(launched)
        waitUntil("la tarea arranca") { started.get() && manager.tasks.value.isNotEmpty() }
        assertEquals("demo", manager.tasks.value.single().id)
        assertEquals(TaskState.RUNNING, manager.tasks.value.single().state)
        waitUntil("llega el progreso parcial") { manager.task("demo")?.progress == 0.25f }
        assertEquals("Cuarto", manager.task("demo")?.phase)

        // No se duplica la misma tarea mientras sigue activa.
        assertFalse(
            manager.launch(id = "demo", toolId = "PORT_SCAN", title = "Otra") {},
        )

        gate.complete(Unit)
        waitUntil("la tarea desaparece de activas") { manager.tasks.value.isEmpty() }
        waitUntil("llega el resultado") { host.results.isNotEmpty() }
        val result = host.results.single()
        assertEquals("demo", result.taskId)
        assertEquals("PORT_SCAN", result.toolId)
        assertTrue(result.success)
        assertFalse(result.cancelled)
        assertTrue(host.snapshots.any { list -> list.any { task -> task.id == "demo" } })
        assertTrue(host.snapshots.any { list -> list.isEmpty() })
    }

    @Test
    fun `cancelar avisa al motor y no deja resultado de exito`() = runBlocking {
        val (manager, host) = managerWithHost()
        val cancelledCallback = AtomicBoolean(false)
        val started = CompletableDeferred<Unit>()

        manager.launch(
            id = "largo",
            toolId = "SPEED_TEST",
            title = "Test de velocidad",
            phase = "Midiendo…",
            onCancel = { cancelledCallback.set(true) },
        ) {
            update(0.4f, "Descarga")
            started.complete(Unit)
            awaitCancellation()
        }

        waitUntil("arranca la tarea") { started.isCompleted && manager.task("largo") != null }
        assertTrue(manager.cancel("largo"))
        waitUntil("se cancela y desaparece") { manager.tasks.value.isEmpty() }
        assertTrue(cancelledCallback.get())
        waitUntil("sin resultado de exito") { host.results.none { it.success } }
        // Cancelar una tarea que ya no existe no hace nada.
        assertFalse(manager.cancel("largo"))
        assertFalse(manager.isActive("largo"))
    }

    @Test
    fun `dos tareas distintas avanzan a la vez`() = runBlocking {
        val (manager, host) = managerWithHost()
        val gateA = CompletableDeferred<Unit>()
        val gateB = CompletableDeferred<Unit>()
        val startedA = CompletableDeferred<Unit>()
        val startedB = CompletableDeferred<Unit>()

        manager.launch(id = "puertos", toolId = "PORT_SCAN", title = "Puertos") {
            update(0.2f, "Puertos")
            startedA.complete(Unit)
            gateA.await()
            update(1f, "Puertos")
        }
        manager.launch(id = "velocidad", toolId = "SPEED_TEST", title = "Velocidad") {
            update(0.6f, "Descarga")
            startedB.complete(Unit)
            gateB.await()
            update(1f, "Subida")
        }

        startedA.await()
        startedB.await()
        waitUntil("las dos tareas estan activas") { manager.tasks.value.size == 2 }
        val ids = manager.tasks.value.map { task -> task.id }.toSet()
        assertEquals(setOf("puertos", "velocidad"), ids)
        waitUntil("cada tarea conserva su progreso") {
            manager.task("puertos")?.progress == 0.2f &&
                manager.task("velocidad")?.progress == 0.6f
        }
        assertEquals("Puertos", manager.task("puertos")?.phase)
        assertEquals("Descarga", manager.task("velocidad")?.phase)

        gateA.complete(Unit)
        waitUntil("termina solo la primera") {
            manager.isActive("puertos").not() && manager.isActive("velocidad")
        }
        gateB.complete(Unit)
        waitUntil("terminan las dos") { manager.tasks.value.isEmpty() }
        waitUntil("llegan los dos resultados") { host.results.size == 2 }
        assertTrue(host.results.all { result -> result.success })
        assertEquals(setOf("puertos", "velocidad"), host.results.map { it.taskId }.toSet())
    }

    @Test
    fun `las tareas externas se registran actualizan y cancelan`() = runBlocking {
        val (manager, host) = managerWithHost()
        val cancelled = AtomicBoolean(false)

        assertTrue(
            manager.registerExternal(
                id = "update",
                toolId = "UPDATE",
                title = "Actualización",
                phase = "Descargando…",
                indeterminate = false,
                onCancel = { cancelled.set(true) },
            ),
        )
        manager.update("update", 0.5f, "Verificando…")
        assertEquals(0.5f, manager.task("update")?.progress)
        assertEquals("Verificando…", manager.task("update")?.phase)

        assertTrue(manager.cancel("update"))
        assertTrue(cancelled.get())
        waitUntil("la tarea externa desaparece") { manager.tasks.value.isEmpty() }
        // Al cancelar no se publica aviso de exito ni de error.
        assertTrue(host.results.isEmpty())

        manager.registerExternal(id = "estabilidad", toolId = "STABILITY", title = "Estabilidad")
        manager.finishExternal("estabilidad", success = true)
        waitUntil("llega el resultado externo") { host.results.size == 1 }
        assertTrue(manager.tasks.value.isEmpty())
    }
}
