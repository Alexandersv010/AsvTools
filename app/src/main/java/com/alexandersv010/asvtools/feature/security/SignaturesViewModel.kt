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

/** Estado de la búsqueda de firmas repetidas. */
data class SignaturesUiState(
    val loading: Boolean = true,
    val groups: List<SignatureGroup> = emptyList(),
    val pairs: List<SimilarPair> = emptyList(),
    val appsCount: Int = 0,
    val failed: Boolean = false,
)

/**
 * Firmas repetidas y nombres parecidos.
 *
 * Lee las apps una vez, agrupa por certificado y busca nombres muy parecidos
 * con firma distinta. Deja un resumen en Room y no señala fraude: solo «revisar».
 */
@HiltViewModel
class SignaturesViewModel @Inject constructor(
    private val repository: PackageAuditRepository,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(SignaturesUiState())
    val uiState: StateFlow<SignaturesUiState> = mutableUiState.asStateFlow()

    init {
        load(force = false)
    }

    fun load(force: Boolean = true) {
        mutableUiState.update { state -> state.copy(loading = true, failed = false) }
        viewModelScope.launch {
            val apps = repository.apps(force)
            val groups = repeatedSignatures(apps)
            val pairs = similarNamePairs(apps)
            if (apps.isEmpty()) {
                mutableUiState.update { state ->
                    state.copy(loading = false, failed = true)
                }
                return@launch
            }
            repository.recordQuery(
                tipo = PackageAuditRepository.TIPO_APP,
                objetivo = "Firmas y nombres parecidos",
                resumen = "${groups.size} certificados repetidos · ${pairs.size} pares para revisar",
            )
            mutableUiState.update { state ->
                state.copy(
                    loading = false,
                    groups = groups,
                    pairs = pairs,
                    appsCount = apps.size,
                )
            }
        }
    }
}
