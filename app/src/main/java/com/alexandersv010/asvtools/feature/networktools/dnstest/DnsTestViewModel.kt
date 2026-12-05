package com.alexandersv010.asvtools.feature.networktools.dnstest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del comprobador de DNS.
 *
 * Lee el DNS actual, consulta en paralelo a cada resolutor y calcula el
 * diagnóstico. No guarda en Room: el resultado es de un momento y se comparte
 * como texto. Cancelar descarta los resultados parciales.
 */
@HiltViewModel
class DnsTestViewModel @Inject constructor(
    private val networkInfoProvider: NetworkInfoProvider,
    private val systemProvider: DnsSystemProvider,
    private val resolverCatalog: DnsResolverCatalog,
    private val probe: DnsProbe,
    private val diagnosisEngine: DnsDiagnosisEngine,
    private val hijackChecker: DnsHijackChecker,
    private val shareManager: DnsShareManager,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(DnsTestUiState())
    val uiState: StateFlow<DnsTestUiState> = mutableUiState.asStateFlow()

    private var testJob: Job? = null
    private var generation = 0

    init {
        loadSystemInfo()
    }

    fun startTest() {
        if (mutableUiState.value.isRunning) return

        val currentGeneration = ++generation
        testJob?.cancel()
        mutableUiState.update { state ->
            state.copy(
                phase = DnsTestPhase.ANALYZING,
                progress = DnsProgress(),
                results = emptyList(),
                diagnosis = null,
                summary = null,
                hijack = DnsHijackCheck.Unknown,
                error = null,
                shareText = null,
            )
        }

        testJob = viewModelScope.launch {
            try {
                val lookup = withContext(Dispatchers.IO) { networkInfoProvider.lookup() }
                if (lookup is NetworkLookupResult.NoNetwork) {
                    throw DnsTestException(DnsTestError.NO_NETWORK)
                }

                val systemInfo = withContext(Dispatchers.IO) { systemProvider.read() }
                if (generation != currentGeneration) return@launch

                val resolvers = systemInfo.servers + resolverCatalog.publicResolvers()
                val domains = resolverCatalog.randomDomains()

                mutableUiState.update { state ->
                    state.copy(
                        phase = DnsTestPhase.ANALYZING,
                        systemInfo = systemInfo,
                        isLoadingSystem = false,
                        progress = DnsProgress(completed = 0, total = resolvers.size),
                    )
                }

                val results = coroutineScope {
                    resolvers.map { resolver ->
                        async(Dispatchers.IO) {
                            val result = probe.probe(resolver = resolver, domains = domains)
                            currentCoroutineContext().ensureActive()

                            if (generation == currentGeneration) {
                                mutableUiState.update { state ->
                                    val completed = (state.progress.completed + 1)
                                        .coerceAtMost(state.progress.total)
                                    state.copy(
                                        progress = state.progress.copy(completed = completed),
                                    )
                                }
                            }
                            result
                        }
                    }.awaitAll()
                }

                if (generation != currentGeneration) return@launch

                if (results.none { result -> result.averageMs != null }) {
                    throw DnsTestException(DnsTestError.NO_RESPONSE)
                }

                val diagnosis = diagnosisEngine.diagnose(
                    results = results,
                    systemServers = systemInfo.servers,
                )
                val hijack = hijackChecker.check(
                    system = diagnosis.current?.resolver,
                    control = resolverCatalog.controlCloudflare(),
                )
                if (generation != currentGeneration) return@launch

                val summary = shareManager.buildSummary(diagnosis)
                mutableUiState.update { state ->
                    state.copy(
                        phase = DnsTestPhase.FINISHED,
                        isLoadingSystem = false,
                        progress = DnsProgress(
                            completed = results.size,
                            total = results.size,
                        ),
                        results = diagnosis.results,
                        diagnosis = diagnosis,
                        summary = summary,
                        hijack = hijack,
                        error = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                if (generation == currentGeneration) {
                    mutableUiState.update { state ->
                        state.copy(
                            phase = DnsTestPhase.CANCELLED,
                            isLoadingSystem = false,
                            progress = DnsProgress(),
                            results = emptyList(),
                            diagnosis = null,
                            summary = null,
                            hijack = DnsHijackCheck.Unknown,
                            error = null,
                            shareText = null,
                        )
                    }
                }
                throw cancelled
            } catch (error: DnsTestException) {
                if (generation == currentGeneration) {
                    mutableUiState.update { state ->
                        state.copy(
                            phase = DnsTestPhase.FAILED,
                            isLoadingSystem = false,
                            progress = DnsProgress(),
                            results = emptyList(),
                            diagnosis = null,
                            summary = null,
                            hijack = DnsHijackCheck.Unknown,
                            error = error.error,
                            shareText = null,
                        )
                    }
                }
            } catch (_: Exception) {
                if (generation == currentGeneration) {
                    mutableUiState.update { state ->
                        state.copy(
                            phase = DnsTestPhase.FAILED,
                            isLoadingSystem = false,
                            progress = DnsProgress(),
                            results = emptyList(),
                            diagnosis = null,
                            summary = null,
                            hijack = DnsHijackCheck.Unknown,
                            error = DnsTestError.UNEXPECTED,
                            shareText = null,
                        )
                    }
                }
            }
        }
    }

    /** Cancela el análisis; ningún resultado parcial pasa a la lista. */
    fun cancelTest() {
        if (!mutableUiState.value.isRunning) return

        generation++
        testJob?.cancel()
        testJob = null
        mutableUiState.update { state ->
            state.copy(
                phase = DnsTestPhase.CANCELLED,
                isLoadingSystem = false,
                progress = DnsProgress(),
                results = emptyList(),
                diagnosis = null,
                summary = null,
                hijack = DnsHijackCheck.Unknown,
                error = null,
                shareText = null,
            )
        }
    }

    /** Prepara el texto solo cuando el usuario pulsa compartir. */
    fun shareResult() {
        val state = mutableUiState.value
        if (state.diagnosis == null || state.phase != DnsTestPhase.FINISHED) return
        val text = shareManager.buildText(state)
        if (text.isBlank()) return
        mutableUiState.update { current -> current.copy(shareText = text) }
    }

    fun onShareHandled() {
        mutableUiState.update { state -> state.copy(shareText = null) }
    }

    private fun loadSystemInfo() {
        viewModelScope.launch {
            val info = try {
                withContext(Dispatchers.IO) { systemProvider.read() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                DnsSystemInfo()
            }

            mutableUiState.update { state ->
                if (state.isRunning) {
                    state
                } else {
                    state.copy(
                        systemInfo = info,
                        isLoadingSystem = false,
                    )
                }
            }
        }
    }
}
