package com.alexandersv010.asvtools.feature.networktools.cameras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel de «Cámaras en la red». */
@HiltViewModel
class CameraDiscoveryViewModel @Inject constructor(
    private val discovery: CameraDiscovery,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(CameraDiscoveryUiState())
    val uiState: StateFlow<CameraDiscoveryUiState> = mutableUiState.asStateFlow()

    private var searchJob: Job? = null
    private var generation = 0

    fun startSearch() {
        cancelSearch(keepPhase = false)
        val currentGeneration = ++generation
        mutableUiState.value = CameraDiscoveryUiState(
            phase = CameraPhase.SEARCHING,
            progress = 0f,
        )
        val job = viewModelScope.launch {
            try {
                val result = discovery.discover { progress ->
                    if (currentGeneration == generation) {
                        mutableUiState.update { state ->
                            if (state.phase == CameraPhase.SEARCHING) {
                                state.copy(progress = progress.coerceIn(0f, 1f))
                            } else {
                                state
                            }
                        }
                    }
                }
                if (currentGeneration != generation) return@launch
                mutableUiState.update { state ->
                    state.copy(
                        phase = CameraPhase.FINISHED,
                        progress = 1f,
                        cameras = result.cameras,
                    )
                }
            } catch (cancelled: CancellationException) {
                if (currentGeneration == generation) {
                    mutableUiState.update { state -> state.copy(phase = CameraPhase.CANCELLED) }
                }
                throw cancelled
            } catch (_: Exception) {
                if (currentGeneration == generation) {
                    mutableUiState.update { state ->
                        state.copy(
                            phase = CameraPhase.FAILED,
                            progress = 1f,
                            cameras = emptyList(),
                        )
                    }
                }
            }
        }
        searchJob = job
        job.invokeOnCompletion { if (searchJob === job) searchJob = null }
    }

    fun cancelSearch() = cancelSearch(keepPhase = true)

    private fun cancelSearch(keepPhase: Boolean) {
        generation++
        searchJob?.cancel()
        searchJob = null
        if (keepPhase) {
            mutableUiState.update { state ->
                if (state.phase == CameraPhase.SEARCHING) {
                    state.copy(phase = CameraPhase.CANCELLED)
                } else {
                    state
                }
            }
        }
    }

    override fun onCleared() {
        generation++
        searchJob?.cancel()
        super.onCleared()
    }
}
