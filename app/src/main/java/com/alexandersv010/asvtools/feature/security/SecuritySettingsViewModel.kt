package com.alexandersv010.asvtools.feature.security

import androidx.lifecycle.ViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import dagger.hilt.android.lifecycle.HiltViewModel

/** Estado de los ajustes de «Seguridad práctica». */
data class SecuritySettingsUiState(
    val settings: SecuritySettings = SecuritySettings(),
    val keyDraft: String = "",
    val keySaved: Boolean = false,
)

/**
 * Ajustes de la sección: clave de VirusTotal, interruptor y consumo.
 *
 * La clave se guarda en las preferencias privadas y después solo se indica si
 * existe; nunca se vuelve a mostrar en claro.
 */
@HiltViewModel
class SecuritySettingsViewModel @Inject constructor(
    private val store: SecuritySettingsStore,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(
        SecuritySettingsUiState(settings = store.settings()),
    )
    val uiState: StateFlow<SecuritySettingsUiState> = mutableUiState.asStateFlow()

    fun refresh() {
        mutableUiState.update { state -> state.copy(settings = store.settings()) }
    }

    fun setKeyDraft(value: String) {
        mutableUiState.update { state -> state.copy(keyDraft = value, keySaved = false) }
    }

    fun saveKey() {
        val draft = mutableUiState.value.keyDraft.trim()
        if (draft.isEmpty()) return
        store.saveKey(draft)
        mutableUiState.update { state ->
            state.copy(keyDraft = "", keySaved = true, settings = store.settings())
        }
    }

    fun clearKey() {
        store.clearKey()
        mutableUiState.update { state ->
            state.copy(keySaved = false, settings = store.settings())
        }
    }

    fun setReputationEnabled(enabled: Boolean) {
        store.setReputationEnabled(enabled)
        mutableUiState.update { state -> state.copy(settings = store.settings()) }
    }
}
