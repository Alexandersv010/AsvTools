package com.alexandersv010.asvtools.feature.networktools.datausage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del consumo de datos por app.
 *
 * Lee las estadísticas del sistema en segundo plano y guarda el periodo
 * elegido en memoria; no se guarda nada en Room. Si el dueño concede el
 * permiso en Ajustes y vuelve, [onScreenVisible] lo detecta y carga la lista.
 */
@HiltViewModel
class DataUsageViewModel @Inject constructor(
    private val reader: DataUsageReader,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DataUsageUiState())
    val uiState: StateFlow<DataUsageUiState> = _uiState.asStateFlow()

    private var customStart: LocalDate = LocalDate.now().minusDays(6)
    private var customEnd: LocalDate = LocalDate.now()
    private var hasLoaded = false

    /** La pantalla vuelve a estar visible: se revisa el permiso. */
    fun onScreenVisible() {
        val access = reader.hasUsageAccess()
        _uiState.update { state -> state.copy(hasUsageAccess = access) }
        if (access && !hasLoaded) load()
    }

    /** Botón de actualizar: vuelve a leer aunque ya hubiera datos. */
    fun refresh() {
        val access = reader.hasUsageAccess()
        _uiState.update { state -> state.copy(hasUsageAccess = access) }
        if (access) load() else hasLoaded = false
    }

    /** Cambia el periodo y recarga. */
    fun selectPeriod(period: UsagePeriod) {
        _uiState.update { state ->
            state.copy(
                period = period,
                customStart = customStart.toString(),
                customEnd = customEnd.toString(),
            )
        }
        if (_uiState.value.hasUsageAccess) load()
    }

    /** Aplica un rango propio; si el fin es anterior al inicio, no cambia nada. */
    fun applyCustomRange(start: LocalDate, end: LocalDate): Boolean {
        if (end.isBefore(start)) return false
        customStart = start
        customEnd = end
        _uiState.update { state ->
            state.copy(
                period = UsagePeriod.CUSTOM,
                customStart = start.toString(),
                customEnd = end.toString(),
            )
        }
        if (_uiState.value.hasUsageAccess) load()
        return true
    }

    fun selectApp(app: AppUsage?) {
        _uiState.update { state -> state.copy(selectedApp = app) }
    }

    private fun load() {
        val now = System.currentTimeMillis()
        val range = DataUsageMath.rangeFor(
            period = _uiState.value.period,
            now = now,
            zone = ZoneId.systemDefault(),
            customStart = customStart,
            customEnd = customEnd,
        )
        if (range == null) {
            _uiState.update { state -> state.copy(error = DataUsageError.UNEXPECTED) }
            return
        }

        _uiState.update { state -> state.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            val outcome = runCatching {
                withContext(Dispatchers.IO) { reader.read(range) }
            }

            outcome.fold(
                onSuccess = { apps ->
                    hasLoaded = true
                    _uiState.update { state ->
                        state.copy(
                            apps = apps,
                            totals = DataUsageMath.totals(apps),
                            isLoading = false,
                            readAt = System.currentTimeMillis(),
                            // La app abierta en el detalle se refresca con la lista.
                            selectedApp = state.selectedApp?.let { selected ->
                                apps.firstOrNull { app -> app.packageName == selected.packageName }
                            },
                        )
                    }
                },
                onFailure = { error ->
                    val missing = !reader.hasUsageAccess()
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            hasUsageAccess = !missing,
                            error = when {
                                missing -> DataUsageError.MISSING_PERMISSION
                                error is SecurityException -> DataUsageError.MISSING_PERMISSION
                                else -> DataUsageError.UNEXPECTED
                            },
                        )
                    }
                },
            )
        }
    }
}
