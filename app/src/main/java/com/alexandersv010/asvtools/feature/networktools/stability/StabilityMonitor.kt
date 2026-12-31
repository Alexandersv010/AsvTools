package com.alexandersv010.asvtools.feature.networktools.stability

import android.content.Context
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskTool
import com.alexandersv010.asvtools.data.local.entity.StabilitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity
import com.alexandersv010.asvtools.data.repository.StabilityRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Motor y estado compartido del monitor de estabilidad.
 *
 * Lo usa igual el servicio en primer plano y la medición local con la app
 * abierta. El estado vivo se publica en un `StateFlow`; al parar se calculan
 * las estadísticas y se guarda la sesión con sus muestras en Room.
 */
@Singleton
class StabilityMonitor @Inject constructor(
    private val repository: StabilityRepository,
    private val probe: StabilityProbe,
    private val taskManager: TaskManager,
    @ApplicationContext private val appContext: Context,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutableState = MutableStateFlow(StabilityLiveState())
    val state: StateFlow<StabilityLiveState> = mutableState.asStateFlow()

    private var job: Job? = null
    private var activeHost = ""
    private var activeIntervalMs = 1_000L
    private var startedAt = 0L
    private var runId = 0L
    @Volatile
    private var acceptingSamples = false
    private val samples = mutableListOf<StabilitySample>()

    /**
     * Empieza a medir. Si ya hay una sesión activa no hace nada: la UI
     * deshabilita el botón, y así no se mezclan dos sesiones.
     */
    @Synchronized
    fun start(host: String, intervalMs: Long, mode: StabilityRunMode) {
        val trimmedHost = host.trim()
        if (trimmedHost.isEmpty() || job != null) return

        runId++
        activeHost = trimmedHost
        activeIntervalMs = intervalMs.coerceAtLeast(500L)
        startedAt = System.currentTimeMillis()
        acceptingSamples = true
        synchronized(samples) { samples.clear() }

        mutableState.value = StabilityLiveState(
            phase = StabilityPhase.MONITORING,
            host = activeHost,
            intervalMs = activeIntervalMs,
            mode = mode,
            samples = emptyList(),
            currentLatencyMs = null,
            currentMethod = null,
            metrics = StabilityMetrics(),
            sessionMethod = null,
            sessionId = null,
        )

        taskManager.registerExternal(
            id = TASK_ID,
            toolId = TaskTool.STABILITY.key,
            title = appContext.getString(R.string.task_tool_stability),
            phase = appContext.getString(R.string.task_phase_testing),
            onCancel = { stopAndSave() },
        )

        val generation = runId
        job = scope.launch { runMonitoring(generation) }
    }

    /**
     * Para la sesión activa y la guarda.
     *
     * La muestra que ya estaba en curso se descarta y se guarda la foto de las
     * muestras completas. La escritura en Room se hace fuera del hilo de UI.
     */
    @Synchronized
    fun stopAndSave() {
        val activeJob = job ?: return
        val generation = runId
        job = null
        acceptingSamples = false
        activeJob.cancel()
        taskManager.finishExternal(TASK_ID, success = true)

        val snapshot = synchronized(samples) { samples.toList() }
        val snapshotHost = activeHost
        val snapshotInterval = activeIntervalMs
        val snapshotMode = mutableState.value.mode
        val snapshotStartedAt = startedAt
        val snapshotEndedAt = System.currentTimeMillis()

        if (snapshot.isEmpty()) {
            if (runId == generation) {
                mutableState.value = StabilityLiveState()
            }
            return
        }

        val metrics = StabilityMetrics.from(snapshot)
        val method = StabilityMetrics.methodOf(snapshot)

        if (runId == generation) {
            mutableState.value = StabilityLiveState(
                phase = StabilityPhase.STOPPED,
                host = snapshotHost,
                intervalMs = snapshotInterval,
                mode = snapshotMode,
                samples = snapshot,
                currentLatencyMs = null,
                currentMethod = null,
                metrics = metrics,
                sessionMethod = method,
                sessionId = null,
            )
        }

        scope.launch {
            activeJob.join()

            val session = StabilitySessionEntity(
                startedAt = snapshotStartedAt,
                endedAt = snapshotEndedAt,
                host = snapshotHost,
                method = method.name,
                intervalMs = snapshotInterval,
                sampleCount = metrics.sampleCount,
                lostCount = metrics.lostCount,
                lossPercent = metrics.lossPercent,
                averageMs = metrics.averageMs,
                minMs = metrics.minMs,
                maxMs = metrics.maxMs,
                jitterMs = metrics.jitterMs,
                quality = (metrics.quality ?: StabilityQuality.BAD).name,
            )
            val sampleRows = snapshot.map { sample ->
                StabilitySampleEntity(
                    sessionId = 0L,
                    timestamp = sample.timestamp,
                    latencyMs = sample.latencyMs,
                    method = sample.method.name,
                )
            }

            val savedId = runCatching {
                repository.saveSession(session, sampleRows)
            }.getOrNull()

            if (runId == generation) {
                mutableState.update { current ->
                    if (current.phase == StabilityPhase.STOPPED) {
                        current.copy(
                            sessionId = savedId,
                            saveError = savedId == null,
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }

    private suspend fun runMonitoring(generation: Long) {
        var nextSampleAt = System.currentTimeMillis()

        while (currentCoroutineContext().isActive && runId == generation) {
            val result = probe.measure(activeHost)
            if (runId != generation || !acceptingSamples) return

            val sample = StabilitySample(
                timestamp = System.currentTimeMillis(),
                latencyMs = result.latencyMs,
                method = result.method,
            )
            val snapshot = synchronized(samples) {
                if (!acceptingSamples || runId != generation) return
                samples.add(sample)
                samples.toList()
            }
            publishLive(sample = sample, snapshot = snapshot, generation = generation)

            nextSampleAt += activeIntervalMs
            val wait = nextSampleAt - System.currentTimeMillis()
            if (wait > 0) {
                delay(wait)
            } else {
                nextSampleAt = System.currentTimeMillis()
            }
        }
    }

    private fun publishLive(
        sample: StabilitySample,
        snapshot: List<StabilitySample>,
        generation: Long,
    ) {
        if (runId != generation) return

        mutableState.update { current ->
            if (current.phase != StabilityPhase.MONITORING) {
                current
            } else {
                current.copy(
                    samples = snapshot,
                    currentLatencyMs = sample.latencyMs,
                    currentMethod = sample.method,
                    metrics = StabilityMetrics.from(snapshot),
                    sessionMethod = StabilityMetrics.methodOf(snapshot),
                )
            }
        }
    }

    private companion object {
        const val TASK_ID = "stability"
    }
}
