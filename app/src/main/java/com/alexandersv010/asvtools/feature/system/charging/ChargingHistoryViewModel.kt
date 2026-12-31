package com.alexandersv010.asvtools.feature.system.charging

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.local.entity.ChargingSessionEntity
import com.alexandersv010.asvtools.data.repository.ChargingHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Sesión que se está grabando ahora mismo. */
data class ActiveChargingSession(
    val startedAt: Long,
    val startLevel: Int,
    val sampleCount: Int,
    val maxTempC: Double,
    val plugType: PlugType,
)

/** Estado de la pantalla del historial de carga. */
data class ChargingHistoryUiState(
    val isLoading: Boolean = true,
    val sessions: List<ChargingSessionEntity> = emptyList(),
    val totalCount: Int = 0,
    val range: ChargingRange = ChargingRange.WEEK,
    val reading: BatteryReading? = null,
    val active: ActiveChargingSession? = null,
)

/**
 * ViewModel del historial de carga.
 *
 * Mientras la pantalla está visible lee la batería cada 2 s con el mismo
 * [BatteryReader] del diagnóstico, empieza una sesión al enchufar, recoge las
 * muestras de nivel y temperatura y la guarda al desenchufar o al salir. No
 * crea servicios ni canales de notificación: todo ocurre con la pantalla
 * abierta. El historial se guarda en Room y se exporta a CSV.
 */
@HiltViewModel
class ChargingHistoryViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val repository: ChargingHistoryRepository,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    private val reader = BatteryReader(context)
    private val range = MutableStateFlow(ChargingRange.WEEK)
    private val live = MutableStateFlow(LiveState())

    private val samples = mutableListOf<ChargingPoint>()
    private var activePlug: PlugType? = null
    private var pollJob: Job? = null

    private val _exportState = MutableStateFlow(CsvExportUiState())
    val exportState: StateFlow<CsvExportUiState> = _exportState.asStateFlow()

    val uiState: StateFlow<ChargingHistoryUiState> = combine(
        repository.observeAll(),
        range,
        live,
    ) { all, selectedRange, liveState ->
        ChargingHistoryUiState(
            isLoading = false,
            sessions = ChargingHistoryMath.filterByRange(
                all,
                selectedRange,
                System.currentTimeMillis(),
            ),
            totalCount = all.size,
            range = selectedRange,
            reading = liveState.reading,
            active = liveState.active,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChargingHistoryUiState(),
    )

    /** La pantalla entra en primer plano: empieza a leer la batería. */
    fun onScreenVisible() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                val raw = reader.read()
                val plugged = raw.plugType != PlugType.NONE || raw.plugged
                val timestamp = System.currentTimeMillis()
                if (plugged) {
                    if (activePlug == null) {
                        activePlug = raw.plugType
                        samples.clear()
                    }
                    samples += ChargingPoint(
                        timestamp = timestamp,
                        level = raw.level,
                        temperatureC = raw.temperatureC,
                    )
                    live.update { state ->
                        state.copy(
                            reading = raw,
                            active = ActiveChargingSession(
                                startedAt = samples.first().timestamp,
                                startLevel = samples.first().level,
                                sampleCount = samples.size,
                                maxTempC = samples.maxOf { point -> point.temperatureC },
                                plugType = activePlug ?: PlugType.OTHER,
                            ),
                        )
                    }
                } else {
                    if (activePlug != null) finishSession()
                    live.update { state -> state.copy(reading = raw, active = null) }
                }
                delay(POLL_MS)
            }
        }
    }

    /** La pantalla deja de estar visible: guarda la sesión si estaba abierta. */
    fun onScreenHidden() {
        pollJob?.cancel()
        pollJob = null
        if (activePlug != null) {
            viewModelScope.launch {
                finishSession()
                live.update { state -> state.copy(active = null) }
            }
        }
    }

    /** Guarda la sesión actual sin esperar a desenchufar. */
    fun finishActiveSession() {
        if (activePlug == null) return
        viewModelScope.launch {
            finishSession()
            live.update { state -> state.copy(active = null) }
        }
    }

    fun onRangeSelected(next: ChargingRange) {
        range.value = next
    }

    /** Escribe el CSV de las sesiones visibles y lo deja listo para compartir. */
    fun exportCsv() {
        if (_exportState.value.isExporting) return
        _exportState.value = CsvExportUiState(isExporting = true)
        viewModelScope.launch {
            val sessions = uiState.value.sessions
            if (sessions.isEmpty()) {
                _exportState.value = CsvExportUiState(hasError = true)
                return@launch
            }
            val uri = csvShareManager.writeCsv(
                prefix = "historial_carga",
                header = ChargingHistoryMath.csvHeader,
                rows = ChargingHistoryMath.csvRows(sessions),
            )
            _exportState.value = CsvExportUiState(
                exportUri = uri,
                hasError = uri == null,
            )
        }
    }

    fun onExportHandled() {
        _exportState.value = CsvExportUiState()
    }

    private suspend fun finishSession() {
        val plug = activePlug ?: return
        val snapshot = samples.toList()
        samples.clear()
        activePlug = null
        val entity = ChargingHistoryMath.sessionFromSamples(plug, snapshot) ?: return
        repository.insert(entity)
    }

    override fun onCleared() {
        pollJob?.cancel()
        pollJob = null
        super.onCleared()
    }

    private data class LiveState(
        val reading: BatteryReading? = null,
        val active: ActiveChargingSession? = null,
    )

    private companion object {
        const val POLL_MS = 2_000L
    }
}
