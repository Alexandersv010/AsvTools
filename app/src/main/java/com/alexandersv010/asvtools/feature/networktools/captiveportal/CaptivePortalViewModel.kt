package com.alexandersv010.asvtools.feature.networktools.captiveportal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la pantalla del comprobador de portal cautivo. */
data class CaptivePortalUiState(
    val isLoading: Boolean = false,
    val system: SystemPortalInfo? = null,
    val analysis: PortalAnalysis? = null,
    val hasChecked: Boolean = false,
)

/**
 * ViewModel del comprobador de portal cautivo.
 *
 * Lee la URL de detección del sistema y hace una sola petición GET. Solo
 * lectura: no cambia ajustes de red, DNS ni Wi-Fi.
 */
@HiltViewModel
class CaptivePortalViewModel @Inject constructor(
    private val system: CaptivePortalSystem,
    private val client: CaptivePortalClient,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptivePortalUiState())
    val uiState: StateFlow<CaptivePortalUiState> = _uiState.asStateFlow()

    private var started = false

    /** Al abrir la herramienta se lee la URL y se lanza la primera prueba. */
    fun onScreenVisible() {
        if (started) return
        started = true
        check()
    }

    /** Lanza la petición a la URL de detección del sistema. */
    fun check() {
        if (_uiState.value.isLoading) return
        val info = system.read()
        _uiState.update { state ->
            state.copy(isLoading = true, system = info, analysis = null, hasChecked = false)
        }
        viewModelScope.launch {
            val response = client.fetch(info.url)
            val analysis = CaptivePortalMath.analyze(response)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    system = info,
                    analysis = analysis,
                    hasChecked = true,
                )
            }
        }
    }
}
