package com.alexandersv010.asvtools.feature.security.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la pantalla «Detección de root». */
data class RootDetectionUiState(
    val checking: Boolean = true,
    val report: RootReport? = null,
)

/** ViewModel de la detección de root. */
@HiltViewModel
class RootDetectionViewModel @Inject constructor(
    private val detector: RootDetector,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(RootDetectionUiState())
    val uiState: StateFlow<RootDetectionUiState> = mutableUiState.asStateFlow()

    init {
        runDetection()
    }

    fun runDetection() {
        mutableUiState.update { state -> state.copy(checking = true) }
        viewModelScope.launch {
            val report = runCatching { detector.detect() }.getOrNull()
            mutableUiState.update { state ->
                state.copy(checking = false, report = report)
            }
        }
    }
}
