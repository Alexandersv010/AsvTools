package com.alexandersv010.asvtools.feature.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.local.entity.SecurityQueryEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la auditoría de apps. */
data class SecurityAuditUiState(
    val loading: Boolean = true,
    val apps: List<InstalledAppInfo> = emptyList(),
    val query: String = "",
    val filter: RiskFilter = RiskFilter.ALL,
    val summary: AuditSummary = AuditSummary(0, 0, 0),
    val lastQuery: SecurityQueryEntity? = null,
    val failed: Boolean = false,
)

/**
 * Auditoría de apps instaladas.
 *
 * Carga con el repositorio, filtra en memoria y guarda un resumen en Room al
 * terminar. La exportación CSV usa el compartidor que ya tiene la app.
 */
@HiltViewModel
class SecurityAuditViewModel @Inject constructor(
    private val repository: PackageAuditRepository,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(SecurityAuditUiState())
    val uiState: StateFlow<SecurityAuditUiState> = mutableUiState.asStateFlow()

    private val mutableExportState = MutableStateFlow(CsvExportUiState())
    val exportState: StateFlow<CsvExportUiState> = mutableExportState.asStateFlow()

    private var allApps: List<InstalledAppInfo> = emptyList()

    init {
        load(force = false)
    }

    fun load(force: Boolean = true) {
        mutableUiState.update { state -> state.copy(loading = true, failed = false) }
        viewModelScope.launch {
            val apps = repository.apps(force)
            allApps = apps
            val summary = auditSummary(apps)
            val last = repository.lastQuery()
            if (apps.isEmpty()) {
                mutableUiState.update { state ->
                    state.copy(loading = false, failed = true, lastQuery = last)
                }
                return@launch
            }
            repository.recordQuery(
                tipo = PackageAuditRepository.TIPO_APP,
                objetivo = "Auditoría de apps",
                resumen = "${summary.total} apps · ${summary.highRisk} de riesgo alto · " +
                    "${summary.sideloaded} fuera de tienda",
            )
            mutableUiState.update { state ->
                state.copy(
                    loading = false,
                    summary = summary,
                    lastQuery = last,
                    apps = filterAuditApps(apps, state.query, state.filter),
                )
            }
        }
    }

    fun setQuery(value: String) {
        mutableUiState.update { state ->
            state.copy(
                query = value,
                apps = filterAuditApps(allApps, value, state.filter),
            )
        }
    }

    fun setFilter(filter: RiskFilter) {
        mutableUiState.update { state ->
            state.copy(
                filter = filter,
                apps = filterAuditApps(allApps, state.query, filter),
            )
        }
    }

    /** CSV con la tabla completa, sin filtros ni búsqueda. */
    fun exportCsv() {
        val rows = auditCsvRows(allApps)
        viewModelScope.launch {
            mutableExportState.value = CsvExportUiState(isExporting = true)
            val uri = csvShareManager.writeCsv("seguridad_apps", AUDIT_CSV_HEADER, rows)
            mutableExportState.value = CsvExportUiState(
                exportUri = uri,
                hasError = uri == null,
            )
        }
    }

    fun onExportHandled() {
        mutableExportState.value = CsvExportUiState()
    }
}
