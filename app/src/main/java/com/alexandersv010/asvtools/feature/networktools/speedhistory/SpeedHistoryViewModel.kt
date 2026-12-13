package com.alexandersv010.asvtools.feature.networktools.speedhistory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import com.alexandersv010.asvtools.data.repository.SpeedHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado de la pantalla del historial de velocidad. */
data class SpeedHistoryUiState(
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val allTests: List<SpeedTestRecordEntity> = emptyList(),
    val selectedNetwork: String? = null,
    val visibleTests: List<SpeedTestRecordEntity> = emptyList(),
    val networks: List<String> = emptyList(),
    val days: List<SpeedDay> = emptyList(),
    val week: SpeedAverages = SpeedAverages(),
    val month: SpeedAverages = SpeedAverages(),
    val comparison: SpeedComparison? = null,
    val chart: List<SpeedChartPoint> = emptyList(),
) {
    val isEmpty: Boolean get() = !isLoading && !isError && visibleTests.isEmpty()
    val hasAnyTest: Boolean get() = allTests.isNotEmpty()
}

/**
 * ViewModel del historial de velocidad.
 *
 * Observa la tabla `speed_tests`, filtra por red y calcula medias, días,
 * gráfica y comparación. Borrar un test o todos afecta solo a esta tabla: el
 * historial antiguo de `speed_test_results` no se toca.
 */
@HiltViewModel
class SpeedHistoryViewModel @Inject constructor(
    private val repository: SpeedHistoryRepository,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    private val selectedNetwork = MutableStateFlow<String?>(null)

    private val _exportState = MutableStateFlow(CsvExportUiState())
    val exportState: StateFlow<CsvExportUiState> = _exportState.asStateFlow()

    val uiState: StateFlow<SpeedHistoryUiState> = combine(
        repository.observeAll(),
        selectedNetwork,
    ) { tests, network ->
        val visible = SpeedHistoryMath.filterByNetwork(tests, network)
        val now = System.currentTimeMillis()
        SpeedHistoryUiState(
            isLoading = false,
            allTests = tests,
            selectedNetwork = network,
            visibleTests = visible,
            networks = SpeedHistoryMath.networks(tests),
            days = SpeedHistoryMath.groupByDay(visible),
            week = SpeedHistoryMath.weekAverage(visible, now),
            month = SpeedHistoryMath.monthAverage(visible, now),
            comparison = SpeedHistoryMath.comparison(visible),
            chart = SpeedHistoryMath.chartPoints(visible),
        )
    }
        .catch { emit(SpeedHistoryUiState(isLoading = false, isError = true)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SpeedHistoryUiState(),
        )

    /** Filtro por red; null muestra todas. */
    fun onNetworkSelected(network: String?) {
        selectedNetwork.value = network
    }

    /** Borra un test concreto. */
    fun deleteTest(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    /** Borra todo el historial de la tabla nueva. */
    fun deleteAll() {
        viewModelScope.launch { repository.deleteAll() }
    }

    /** Escribe el CSV del historial completo y deja el URI para compartir. */
    fun exportCsv() {
        if (_exportState.value.isExporting) return
        _exportState.value = CsvExportUiState(isExporting = true)

        viewModelScope.launch {
            val tests = uiState.value.allTests
            if (tests.isEmpty()) {
                _exportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            val uri = csvShareManager.writeCsv(
                prefix = "historial_velocidad",
                header = SpeedHistoryCsv.header,
                rows = SpeedHistoryCsv.rows(tests),
            )
            _exportState.value = CsvExportUiState(
                exportUri = uri,
                hasError = uri == null,
            )
        }
    }

    /** La UI ya compartió el CSV o mostró el error. */
    fun onExportHandled() {
        _exportState.value = CsvExportUiState()
    }

    /** Fecha del día, para la cabecera de la lista. */
    fun dayLabel(date: LocalDate): String = date.toString()
}
