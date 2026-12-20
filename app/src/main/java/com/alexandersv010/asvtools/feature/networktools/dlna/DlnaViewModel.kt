package com.alexandersv010.asvtools.feature.networktools.dlna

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

/** ViewModel de «Dispositivos DLNA/UPnP». */
@HiltViewModel
class DlnaViewModel @Inject constructor(
    private val discovery: DlnaDiscovery,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(DlnaUiState())
    val uiState: StateFlow<DlnaUiState> = mutableUiState.asStateFlow()

    private var searchJob: Job? = null
    private var generation = 0

    fun startSearch() {
        cancelSearch(keepPhase = false)
        val currentGeneration = ++generation
        mutableUiState.update { state ->
            state.copy(
                phase = DlnaPhase.SEARCHING,
                progress = 0f,
                devices = emptyList(),
                notice = null,
                noticeDetail = null,
            )
        }
        val job = viewModelScope.launch {
            try {
                val result = discovery.discover { progress ->
                    if (currentGeneration == generation) {
                        mutableUiState.update { state ->
                            if (state.phase == DlnaPhase.SEARCHING) {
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
                        phase = DlnaPhase.FINISHED,
                        progress = 1f,
                        devices = result.devices,
                    )
                }
            } catch (cancelled: CancellationException) {
                if (currentGeneration == generation) {
                    mutableUiState.update { state -> state.copy(phase = DlnaPhase.CANCELLED) }
                }
                throw cancelled
            } catch (_: Exception) {
                if (currentGeneration == generation) {
                    mutableUiState.update { state ->
                        state.copy(phase = DlnaPhase.FAILED, progress = 1f)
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
                if (state.phase == DlnaPhase.SEARCHING) {
                    state.copy(phase = DlnaPhase.CANCELLED)
                } else {
                    state
                }
            }
        }
    }

    fun onMediaUrlChange(value: String) {
        mutableUiState.update { state -> state.copy(mediaUrl = value) }
    }

    fun sendMedia(device: DlnaDevice) {
        val state = mutableUiState.value
        if (state.busyKey != null) return
        if (!device.hasAvTransport) {
            showNotice(DlnaNotice.NO_TRANSPORT)
            return
        }
        val url = state.mediaUrl.trim()
        if (url.isEmpty()) {
            showNotice(DlnaNotice.EMPTY_URL)
            return
        }
        if (!url.startsWith("http://", ignoreCase = true) &&
            !url.startsWith("https://", ignoreCase = true)
        ) {
            showNotice(DlnaNotice.INVALID_URL)
            return
        }
        mutableUiState.update { current -> current.copy(busyKey = device.key) }
        viewModelScope.launch {
            val result = discovery.sendMedia(device, url)
            mutableUiState.update { current ->
                current.copy(
                    busyKey = null,
                    notice = if (result.ok) DlnaNotice.SENT else DlnaNotice.FAILED,
                    noticeDetail = if (result.ok) null else result.error,
                )
            }
        }
    }

    fun stopMedia(device: DlnaDevice) {
        val state = mutableUiState.value
        if (state.busyKey != null) return
        if (!device.hasAvTransport) {
            showNotice(DlnaNotice.NO_TRANSPORT)
            return
        }
        mutableUiState.update { current -> current.copy(busyKey = device.key) }
        viewModelScope.launch {
            val result = discovery.stopMedia(device)
            mutableUiState.update { current ->
                current.copy(
                    busyKey = null,
                    notice = if (result.ok) DlnaNotice.STOPPED else DlnaNotice.FAILED,
                    noticeDetail = if (result.ok) null else result.error,
                )
            }
        }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null, noticeDetail = null) }
    }

    private fun showNotice(notice: DlnaNotice) {
        mutableUiState.update { state -> state.copy(notice = notice, noticeDetail = null) }
    }

    override fun onCleared() {
        generation++
        searchJob?.cancel()
        super.onCleared()
    }
}
