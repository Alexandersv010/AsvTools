package com.alexandersv010.asvtools.feature.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de «Analizar enlace». */
data class LinkUiState(
    val url: String = "",
    val report: LinkReport? = null,
    val reputation: ReputationOutcome? = null,
    val checkingReputation: Boolean = false,
    val reputationEnabled: Boolean = false,
    val hasKey: Boolean = false,
)

/**
 * Analiza un enlace sin abrirlo.
 *
 * Las reglas locales siempre funcionan. La reputación es opcional: sin clave se
 * consulta URLhaus y con clave, VirusTotal.
 */
@HiltViewModel
class LinkViewModel @Inject constructor(
    private val repository: PackageAuditRepository,
    private val settings: SecuritySettingsStore,
    private val reputationClient: ReputationClient,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(
        LinkUiState(
            reputationEnabled = settings.isReputationEnabled(),
            hasKey = settings.hasKey(),
        ),
    )
    val uiState: StateFlow<LinkUiState> = mutableUiState.asStateFlow()

    fun setUrl(value: String) {
        mutableUiState.update { state -> state.copy(url = value, report = null) }
    }

    /** Analiza el enlace con las reglas locales y guarda el resumen. */
    fun analyze() {
        val state = mutableUiState.value
        if (state.url.isBlank()) return
        val report = analyzeLink(state.url)
        mutableUiState.update { current ->
            current.copy(
                report = report,
                reputation = null,
                reputationEnabled = settings.isReputationEnabled(),
                hasKey = settings.hasKey(),
            )
        }
        viewModelScope.launch {
            repository.recordQuery(
                tipo = PackageAuditRepository.TIPO_LINK,
                objetivo = report.raw,
                resumen = "${report.findings.size} avisos locales · " +
                    (report.host ?: "sin dominio"),
                puntuacion = report.score,
            )
        }
    }

    /** Consulta la reputación, si el interruptor está encendido. */
    fun checkReputation() {
        val state = mutableUiState.value
        val report = state.report ?: return
        if (!settings.isReputationEnabled()) return
        val hasKey = settings.hasKey()
        mutableUiState.update { current -> current.copy(checkingReputation = true, hasKey = hasKey) }
        viewModelScope.launch {
            val outcome = if (hasKey) {
                reputationClient.checkUrl(report.raw)
            } else {
                reputationClient.checkUrlhaus(report.raw)
            }
            mutableUiState.update { current ->
                current.copy(checkingReputation = false, reputation = outcome)
            }
        }
    }

    /** Actualiza el interruptor si cambió en los ajustes. */
    fun refreshSettings() {
        mutableUiState.update { state ->
            state.copy(
                reputationEnabled = settings.isReputationEnabled(),
                hasKey = settings.hasKey(),
            )
        }
    }
}
