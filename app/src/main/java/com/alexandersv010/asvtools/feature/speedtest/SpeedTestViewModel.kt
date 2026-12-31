package com.alexandersv010.asvtools.feature.speedtest

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskReporter
import com.alexandersv010.asvtools.core.tasks.TaskTool
import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import com.alexandersv010.asvtools.data.repository.SpeedHistoryRepository
import com.alexandersv010.asvtools.data.repository.SpeedTestResultRepository
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import com.alexandersv010.asvtools.feature.speedtest.data.SpeedTestNearbyServersRepository
import com.alexandersv010.asvtools.feature.speedtest.data.SpeedTestTargetsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del test de velocidad.
 *
 * - Mantiene el catálogo de servidores y el ping de cada uno en segundo plano.
 * - «Automático» usa el servidor con menor ping; si el usuario fija uno, se
 *   respeta y se guarda en DataStore.
 * - «Cercano» usa la lista propia descargada del repositorio: al iniciar el
 *   test sondea sus servidores, elige el de menor latencia y, si ninguno
 *   responde a tiempo, sigue con Cloudflare y lo indica en pantalla.
 * - Si el servidor cercano falla durante el test, se repite con Cloudflare.
 * - El resultado se guarda en Room con nombre y host del servidor.
 */
@HiltViewModel
class SpeedTestViewModel @Inject constructor(
    private val engine: SpeedTestEngine,
    private val targetsRepository: SpeedTestTargetsRepository,
    private val nearbyRepository: SpeedTestNearbyServersRepository,
    private val nearbyProber: SpeedTestNearbyProber,
    private val resultRepository: SpeedTestResultRepository,
    private val historyRepository: SpeedHistoryRepository,
    private val networkInfoProvider: NetworkInfoProvider,
    private val pingMeasurer: SpeedTestPingMeasurer,
    private val taskManager: TaskManager,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState: MutableStateFlow<SpeedTestUiState> get() = sharedState
    val uiState: StateFlow<SpeedTestUiState> = sharedState.asStateFlow()

    private val _serverSelection = MutableStateFlow(SpeedTestServerSelectionUiState())
    val serverSelection: StateFlow<SpeedTestServerSelectionUiState> =
        _serverSelection.asStateFlow()

    /** Servidores configurados en Ajustes (se usan al empezar el test). */
    val targets: StateFlow<SpeedTestTargets> = targetsRepository.targets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpeedTestTargets(),
    )

    private var cancelledByBackground = false

    private var currentTargets = SpeedTestTargets()
    private var currentCatalog: List<SpeedTestServer> = SpeedTestServerCatalog.servers
    private var savedServerId = SpeedTestServerCatalog.AUTO_ID
    private var lastCustomKey: String? = null

    private var currentNearbyServers: List<SpeedTestNearbyServer> = emptyList()
    private var nearbyUpdatedAt: Long? = null
    private var isRefreshingNearby = false
    private var nearbyRefreshResult: SpeedTestNearbyRefreshResult? = null

    /** Ping de cada servidor intentado; null si no respondió. */
    private val pingCache = mutableMapOf<String, Long?>()
    private val pingJobs = mutableMapOf<String, Job>()
    private val pingingIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            combine(
                targetsRepository.targets,
                targetsRepository.selectedServerId,
            ) { targets, serverId -> targets to serverId }
                .collect { (targets, serverId) ->
                    currentTargets = targets
                    savedServerId = serverId
                    rebuildServers(targets)
                }
        }

        viewModelScope.launch {
            combine(
                nearbyRepository.servers,
                nearbyRepository.lastUpdatedAt,
            ) { servers, updatedAt -> servers to updatedAt }
                .collect { (servers, updatedAt) ->
                    currentNearbyServers = servers
                    nearbyUpdatedAt = updatedAt
                    publishSelection()
                }
        }

        viewModelScope.launch {
            // Primera vez sin caché ni descarga previa: se intenta una descarga silenciosa.
            val cached = nearbyRepository.servers.first()
            val updatedAt = nearbyRepository.lastUpdatedAt.first()
            if (cached.isEmpty() && updatedAt == null) {
                refreshNearbyInternal(showResult = false)
            }
        }
    }

    /** Guarda los servidores propios desde la hoja de ajustes de la herramienta. */
    fun saveTargets(targets: SpeedTestTargets) {
        viewModelScope.launch { targetsRepository.saveTargets(targets) }
    }

    /** El usuario elige «auto», «cercano» o un servidor concreto del desplegable. */
    fun onServerSelected(serverId: String) {
        if (_uiState.value.isRunning) return
        val isValid = serverId == SpeedTestServerCatalog.AUTO_ID ||
            currentCatalog.any { server -> server.id == serverId } ||
            (serverId == SpeedTestServerCatalog.NEARBY_ID && currentNearbyServers.isNotEmpty())
        if (!isValid) return

        savedServerId = serverId
        viewModelScope.launch {
            targetsRepository.saveSelectedServerId(serverId)
        }
        publishSelection()

        if (_uiState.value.phase == SpeedTestPhase.FAILED ||
            _uiState.value.phase == SpeedTestPhase.CANCELLED
        ) {
            _uiState.value = SpeedTestUiState()
        }
    }

    /** Vuelve al estado inicial para elegir otro servidor tras un fallo. */
    fun chooseAnotherServer() {
        if (_uiState.value.isRunning) return
        _uiState.value = SpeedTestUiState()
    }

    /** Vuelve a medir el ping de todos los servidores (botón de refrescar). */
    fun refreshServerPings() {
        if (_uiState.value.isRunning) return

        pingJobs.values.forEach { job -> job.cancel() }
        pingJobs.clear()
        pingingIds.clear()
        pingCache.clear()
        rebuildServers(currentTargets)
    }

    /** Descarga la lista de servidores cercanos de la URL fija del repositorio. */
    fun refreshNearbyServers() {
        if (isRefreshingNearby) return
        viewModelScope.launch { refreshNearbyInternal(showResult = true) }
    }

    private suspend fun refreshNearbyInternal(showResult: Boolean) {
        isRefreshingNearby = true
        if (showResult) nearbyRefreshResult = null
        publishSelection()

        val result = try {
            nearbyRepository.refresh()
        } catch (cancelled: CancellationException) {
            isRefreshingNearby = false
            publishSelection()
            throw cancelled
        } catch (_: Exception) {
            SpeedTestNearbyRefreshResult.Failed(cachedCount = currentNearbyServers.size)
        }

        isRefreshingNearby = false
        currentNearbyServers = nearbyRepository.servers.first()
        nearbyUpdatedAt = nearbyRepository.lastUpdatedAt.first()
        if (showResult) nearbyRefreshResult = result
        publishSelection()
    }

    /** Lanza un test completo; si ya hay uno en marcha, no hace nada. */
    fun startTest() {
        if (taskManager.isActive(TASK_ID) || _uiState.value.isRunning) return

        val selection = _serverSelection.value
        val selectedServer = selection.effectiveServer ?: return
        val useNearby = selection.selectedServerId == SpeedTestServerCatalog.NEARBY_ID
        cancelledByBackground = false
        val initialPhase = if (useNearby) {
            context.getString(R.string.speed_test_phase_selecting)
        } else {
            context.getString(R.string.speed_test_phase_latency)
        }

        _uiState.value = SpeedTestUiState(
            phase = if (useNearby) SpeedTestPhase.SELECTING else SpeedTestPhase.LATENCY,
            phaseProgress = 0f,
            serverUrl = if (useNearby) null else selectedServer.hostLabel,
            serverName = if (useNearby) null else selectedServer.name,
            serverHost = if (useNearby) null else selectedServer.hostLabel,
        )

        taskManager.launch(
            id = TASK_ID,
            toolId = TaskTool.SPEED_TEST.key,
            title = context.getString(R.string.task_tool_speed_test),
            phase = initialPhase,
            onCancel = { engine.cancelActiveTransfer() },
        ) {
            val startedAt = System.currentTimeMillis()

            try {
                val server = if (useNearby) {
                    val chosen = selectNearbyServer()
                    if (chosen != null) {
                        _uiState.update { state ->
                            state.copy(
                                serverName = chosen.name,
                                serverUrl = chosen.hostLabel,
                                serverHost = chosen.hostLabel,
                            )
                        }
                        chosen
                    } else {
                        // La lista no respondió o tardó demasiado: Cloudflare.
                        val fallback = SpeedTestServerCatalog.cloudflare
                        _uiState.update { state ->
                            state.copy(
                                serverName = fallback.name,
                                serverUrl = fallback.hostLabel,
                                serverHost = fallback.hostLabel,
                                usedCloudflareFallback = true,
                            )
                        }
                        fallback
                    }
                } else {
                    selectedServer
                }

                try {
                    runMeasurement(server = server, startedAt = startedAt, reporter = this)
                } catch (error: SpeedTestException) {
                    if (!server.isNearby || error.error == SpeedTestError.NO_NETWORK) throw error
                    // El servidor cercano falló: se repite el test con Cloudflare y se avisa.
                    val fallback = SpeedTestServerCatalog.cloudflare
                    _uiState.value = SpeedTestUiState(
                        phase = SpeedTestPhase.LATENCY,
                        phaseProgress = 0f,
                        serverName = fallback.name,
                        serverUrl = fallback.hostLabel,
                        serverHost = fallback.hostLabel,
                        usedCloudflareFallback = true,
                    )
                    runMeasurement(
                        server = fallback,
                        startedAt = System.currentTimeMillis(),
                        reporter = this,
                    )
                }
            } catch (cancelled: CancellationException) {
                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.CANCELLED,
                        cancelledByBackground = cancelledByBackground,
                        instantMbps = 0.0,
                    )
                }
                throw cancelled
            } catch (error: SpeedTestException) {
                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.FAILED,
                        error = error.error,
                        instantMbps = 0.0,
                        // Sin red no se llegó a usar Cloudflare: solo se avisa del error.
                        usedCloudflareFallback = state.usedCloudflareFallback &&
                            error.error != SpeedTestError.NO_NETWORK,
                    )
                }
                throw error
            } catch (error: Exception) {
                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.FAILED,
                        error = SpeedTestError.UNEXPECTED,
                        instantMbps = 0.0,
                    )
                }
                throw error
            }
        }
    }

    /** Elige el servidor cercano de menor latencia; null si ninguno sirve a tiempo. */
    private suspend fun selectNearbyServer(): SpeedTestServer? {
        val candidates = currentNearbyServers
        if (candidates.isEmpty()) return null
        return SpeedTestNearbySelection.select(
            servers = candidates,
            probe = { host, port, timeoutMs -> nearbyProber.probeLatency(host, port, timeoutMs) },
            verify = { server, timeoutMs -> nearbyProber.verifyHttps(server, timeoutMs) },
        )?.toSpeedTestServer()
    }

    /** Mide latencia, descarga y subida con [server] y guarda el resultado. */
    private suspend fun runMeasurement(
        server: SpeedTestServer,
        startedAt: Long,
        reporter: TaskReporter,
    ) {
        val serverTargets = SpeedTestTargets(
            downloadUrl = server.downloadUrl,
            uploadUrl = server.uploadUrl.orEmpty(),
            latencyHost = server.latencyHost,
            latencyPort = server.latencyPort,
        )
        val uploadSupported = server.supportsUpload

        _uiState.update { state ->
            state.copy(
                phase = SpeedTestPhase.LATENCY,
                phaseProgress = 0f,
                instantMbps = 0.0,
                peakMbps = 0.0,
                pingMs = null,
                jitterMs = null,
                downloadMbps = null,
                downloadPeakMbps = null,
                uploadMbps = null,
                uploadPeakMbps = null,
                uploadSkipped = false,
                error = null,
                savedResultId = null,
                completedAt = null,
                serverUrl = server.hostLabel,
                serverName = server.name,
                serverHost = server.hostLabel,
            )
        }

        val latency = engine.measureLatency(serverTargets) { progress ->
            _uiState.update { state ->
                state.copy(
                    phase = SpeedTestPhase.LATENCY,
                    phaseProgress = progress.fraction,
                    instantMbps = 0.0,
                    peakMbps = 0.0,
                )
            }
            reporter.update(
                progress.fraction * 0.15f,
                context.getString(R.string.speed_test_phase_latency),
            )
        }

        _uiState.update { state ->
            state.copy(
                phase = SpeedTestPhase.DOWNLOAD,
                phaseProgress = 0f,
                pingMs = latency.pingMs,
                jitterMs = latency.jitterMs,
                instantMbps = 0.0,
                peakMbps = 0.0,
            )
        }

        val download = engine.measureDownload(serverTargets) { progress ->
            _uiState.update { state ->
                state.copy(
                    phase = SpeedTestPhase.DOWNLOAD,
                    phaseProgress = progress.fraction,
                    instantMbps = progress.instantMbps,
                    peakMbps = progress.peakMbps,
                )
            }
            reporter.update(
                0.15f + progress.fraction * 0.50f,
                context.getString(R.string.speed_test_phase_download),
            )
        }

        val upload = if (uploadSupported) {
            _uiState.update { state ->
                state.copy(
                    phase = SpeedTestPhase.UPLOAD,
                    phaseProgress = 0f,
                    downloadMbps = download.averageMbps,
                    downloadPeakMbps = download.peakMbps,
                    instantMbps = 0.0,
                    peakMbps = 0.0,
                )
            }

            engine.measureUpload(serverTargets) { progress ->
                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.UPLOAD,
                        phaseProgress = progress.fraction,
                        instantMbps = progress.instantMbps,
                        peakMbps = progress.peakMbps,
                    )
                }
                reporter.update(
                    0.65f + progress.fraction * 0.35f,
                    context.getString(R.string.speed_test_phase_upload),
                )
            }
        } else {
            // Servidor de solo descarga: no se lanza la fase de subida.
            null
        }

        val uploadMbps = upload?.averageMbps ?: 0.0
        val uploadPeakMbps = upload?.peakMbps ?: 0.0

        val result = SpeedTestResultEntity(
            timestamp = startedAt,
            pingMs = latency.pingMs,
            jitterMs = latency.jitterMs,
            downloadMbps = download.averageMbps,
            downloadPeakMbps = download.peakMbps,
            uploadMbps = uploadMbps,
            uploadPeakMbps = uploadPeakMbps,
            serverUrl = server.hostLabel,
            error = null,
            serverName = server.name,
            serverHost = server.hostLabel,
        )

        val savedId = withContext(Dispatchers.IO) {
            resultRepository.saveResult(result)
        }

        // Historial nuevo con la red del test; si falla, el test sigue bien.
        withContext(Dispatchers.IO) {
            runCatching {
                val snapshot = (networkInfoProvider.lookup() as?
                    NetworkLookupResult.Available)?.snapshot
                val isMobile = networkInfoProvider.isMobileNetwork()
                val networkName = when {
                    snapshot?.networkName != null -> snapshot.networkName
                    snapshot != null -> "Ethernet"
                    isMobile -> "Datos móviles"
                    else -> "Red sin nombre"
                }
                historyRepository.save(
                    SpeedTestRecordEntity(
                        timestamp = startedAt,
                        network = networkName,
                        downloadMbps = download.averageMbps,
                        uploadMbps = uploadMbps,
                        pingMs = latency.pingMs,
                        jitterMs = latency.jitterMs,
                        serverName = server.name,
                        serverHost = server.hostLabel,
                        isMobile = isMobile,
                    ),
                )
            }
        }

        _uiState.update { state ->
            state.copy(
                phase = SpeedTestPhase.FINISHED,
                instantMbps = uploadMbps,
                peakMbps = uploadPeakMbps,
                phaseProgress = 1f,
                uploadMbps = uploadMbps,
                uploadPeakMbps = uploadPeakMbps,
                uploadSkipped = !uploadSupported,
                savedResultId = savedId,
                completedAt = System.currentTimeMillis(),
            )
        }
        reporter.update(1f, context.getString(R.string.speed_test_phase_finished))
    }

    /** Cancela el test en marcha (botón "Cancelar"). */
    fun cancelTest() {
        if (!_uiState.value.isRunning) return
        cancelledByBackground = false
        engine.cancelActiveTransfer()
        taskManager.cancel(TASK_ID)
    }

    /** La app pasa a segundo plano: el test sigue con su notificación. */
    fun onAppMovedToBackground() = Unit

    private fun rebuildServers(targets: SpeedTestTargets) {
        val custom = SpeedTestServerCatalog.customServer(targets)
        val customKey = listOf(
            custom.downloadUrl,
            custom.uploadUrl.orEmpty(),
            custom.latencyHost,
            custom.latencyPort.toString(),
        ).joinToString(separator = "|")
        if (customKey != lastCustomKey) {
            lastCustomKey = customKey
            pingCache.remove(SpeedTestServerCatalog.CUSTOM_ID)
            pingJobs.remove(SpeedTestServerCatalog.CUSTOM_ID)?.cancel()
            pingingIds.remove(SpeedTestServerCatalog.CUSTOM_ID)
        }

        currentCatalog = SpeedTestServerCatalog.servers + custom

        val knownIds = currentCatalog.map { server -> server.id }.toSet()
        pingCache.keys.retainAll(knownIds)
        pingingIds.retainAll(knownIds)
        publishSelection()

        currentCatalog.forEach { server ->
            if (!pingCache.containsKey(server.id)) startPing(server)
        }
    }

    private fun startPing(server: SpeedTestServer) {
        if (pingJobs[server.id]?.isActive == true) return

        pingingIds.add(server.id)
        publishSelection()

        val job = viewModelScope.launch {
            try {
                val ping = pingMeasurer.measure(server)
                pingCache[server.id] = ping
            } finally {
                pingingIds.remove(server.id)
                pingJobs.remove(server.id)
                publishSelection()
            }
        }
        pingJobs[server.id] = job
    }

    private fun publishSelection() {
        val items = currentCatalog.map { server ->
            SpeedTestServerItem(server = server, pingMs = pingCache[server.id])
        }
        val ordered = items.sortedWith(
            compareBy<SpeedTestServerItem> { item -> item.pingMs == null }
                .thenBy { item -> item.pingMs ?: Long.MAX_VALUE }
                .thenBy { item -> item.server.name.lowercase() },
        )

        val best = ordered.firstOrNull { item -> item.pingMs != null }?.server
        val hasNearbySaved = savedServerId == SpeedTestServerCatalog.NEARBY_ID &&
            currentNearbyServers.isNotEmpty()
        val hasCatalogSaved = savedServerId != SpeedTestServerCatalog.AUTO_ID &&
            savedServerId != SpeedTestServerCatalog.NEARBY_ID &&
            ordered.any { item -> item.server.id == savedServerId }
        val resolvedId = when {
            hasNearbySaved -> SpeedTestServerCatalog.NEARBY_ID
            hasCatalogSaved -> savedServerId
            else -> SpeedTestServerCatalog.AUTO_ID
        }
        val effective = if (resolvedId == SpeedTestServerCatalog.NEARBY_ID) {
            SpeedTestServerCatalog.nearbyServer()
        } else {
            SpeedTestServerResolver.resolve(
                selectedServerId = resolvedId,
                catalog = currentCatalog,
                pingByServerId = pingCache,
                fallback = SpeedTestServerCatalog.cloudflare,
            )
        }

        _serverSelection.value = SpeedTestServerSelectionUiState(
            servers = ordered,
            selectedServerId = resolvedId,
            effectiveServer = effective,
            bestServer = best,
            isPinging = pingingIds.isNotEmpty(),
            nearbyServers = currentNearbyServers,
            nearbyUpdatedAt = nearbyUpdatedAt,
            isRefreshingNearby = isRefreshingNearby,
            nearbyRefreshResult = nearbyRefreshResult,
        )
    }

    private companion object {
        const val TASK_ID = "speed_test"
        val sharedState = MutableStateFlow(SpeedTestUiState())
    }
}
