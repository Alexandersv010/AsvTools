package com.alexandersv010.asvtools.feature.speedtest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import com.alexandersv010.asvtools.data.repository.SpeedHistoryRepository
import com.alexandersv010.asvtools.data.repository.SpeedTestResultRepository
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import com.alexandersv010.asvtools.feature.speedtest.data.SpeedTestTargetsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
 * - El test usa el servidor elegido para descarga y subida; si el servidor no
 *   admite subida, esa fase se omite con un aviso.
 * - El resultado se guarda en Room con nombre y host del servidor.
 */
@HiltViewModel
class SpeedTestViewModel @Inject constructor(
    private val engine: SpeedTestEngine,
    private val targetsRepository: SpeedTestTargetsRepository,
    private val resultRepository: SpeedTestResultRepository,
    private val historyRepository: SpeedHistoryRepository,
    private val networkInfoProvider: NetworkInfoProvider,
    private val pingMeasurer: SpeedTestPingMeasurer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SpeedTestUiState())
    val uiState: StateFlow<SpeedTestUiState> = _uiState.asStateFlow()

    private val _serverSelection = MutableStateFlow(SpeedTestServerSelectionUiState())
    val serverSelection: StateFlow<SpeedTestServerSelectionUiState> =
        _serverSelection.asStateFlow()

    /** Servidores configurados en Ajustes (se usan al empezar el test). */
    val targets: StateFlow<SpeedTestTargets> = targetsRepository.targets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpeedTestTargets(),
    )

    private var testJob: Job? = null
    private var cancelledByBackground = false

    private var currentTargets = SpeedTestTargets()
    private var currentCatalog: List<SpeedTestServer> = SpeedTestServerCatalog.servers
    private var savedServerId = SpeedTestServerCatalog.AUTO_ID
    private var lastCustomKey: String? = null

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
    }

    /** Guarda los servidores propios desde la hoja de ajustes de la herramienta. */
    fun saveTargets(targets: SpeedTestTargets) {
        viewModelScope.launch { targetsRepository.saveTargets(targets) }
    }

    /** El usuario elige «auto» o un servidor concreto del desplegable. */
    fun onServerSelected(serverId: String) {
        if (_uiState.value.isRunning) return
        if (serverId != SpeedTestServerCatalog.AUTO_ID &&
            currentCatalog.none { server -> server.id == serverId }
        ) {
            return
        }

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

    /** Lanza un test completo; si ya hay uno en marcha, no hace nada. */
    fun startTest() {
        if (testJob?.isActive == true) return

        val server = _serverSelection.value.effectiveServer ?: return
        val serverTargets = SpeedTestTargets(
            downloadUrl = server.downloadUrl,
            uploadUrl = server.uploadUrl.orEmpty(),
            latencyHost = server.latencyHost,
            latencyPort = server.latencyPort,
        )
        val uploadSupported = server.supportsUpload
        cancelledByBackground = false

        _uiState.value = SpeedTestUiState(
            phase = SpeedTestPhase.LATENCY,
            phaseProgress = 0f,
            serverUrl = server.hostLabel,
            serverName = server.name,
            serverHost = server.hostLabel,
        )

        testJob = viewModelScope.launch {
            val startedAt = System.currentTimeMillis()

            try {
                val latency = engine.measureLatency(serverTargets) { progress ->
                    _uiState.update { state ->
                        state.copy(
                            phase = SpeedTestPhase.LATENCY,
                            phaseProgress = progress.fraction,
                            instantMbps = 0.0,
                            peakMbps = 0.0,
                        )
                    }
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
            } catch (cancelled: CancellationException) {
                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.CANCELLED,
                        cancelledByBackground = cancelledByBackground,
                        instantMbps = 0.0,
                    )
                }
            } catch (error: SpeedTestException) {
                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.FAILED,
                        error = error.error,
                        instantMbps = 0.0,
                    )
                }
            } catch (error: Exception) {
                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.FAILED,
                        error = SpeedTestError.UNEXPECTED,
                        instantMbps = 0.0,
                    )
                }
            }
        }
    }

    /** Cancela el test en marcha (botón "Cancelar"). */
    fun cancelTest() {
        if (!_uiState.value.isRunning) return
        cancelledByBackground = false
        // Primero cancelar el job y luego cerrar la E/S: así la IOException
        // resultante se detecta como cancelación y no como error de red.
        testJob?.cancel()
        engine.cancelActiveTransfer()
    }

    /** La app pasa a segundo plano: se cancela y se avisa. */
    fun onAppMovedToBackground() {
        if (!_uiState.value.isRunning) return
        cancelledByBackground = true
        testJob?.cancel()
        engine.cancelActiveTransfer()
    }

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
        val hasSaved = savedServerId != SpeedTestServerCatalog.AUTO_ID &&
            ordered.any { item -> item.server.id == savedServerId }
        val resolvedId = if (hasSaved) savedServerId else SpeedTestServerCatalog.AUTO_ID
        val effective = SpeedTestServerResolver.resolve(
            selectedServerId = resolvedId,
            catalog = currentCatalog,
            pingByServerId = pingCache,
            fallback = SpeedTestServerCatalog.servers.first(),
        )

        _serverSelection.value = SpeedTestServerSelectionUiState(
            servers = ordered,
            selectedServerId = resolvedId,
            effectiveServer = effective,
            bestServer = best,
            isPinging = pingingIds.isNotEmpty(),
        )
    }
}
