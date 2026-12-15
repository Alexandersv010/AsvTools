package com.alexandersv010.asvtools.feature.printers

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.PrinterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PrinterListUiState(
    val printers: List<PrinterProfile> = emptyList(),
    val loaded: Boolean = false,
    val discovering: Boolean = false,
    val discoveryProgress: Float = 0f,
    val discovered: List<DiscoveredPrinter> = emptyList(),
    val discoveryFinished: Boolean = false,
    val discoveryError: Boolean = false,
    val pollIntervalSeconds: Int = PrinterPreferences.DEFAULT_INTERVAL,
    val showSettings: Boolean = false,
    val deleteTarget: PrinterProfile? = null,
)

@HiltViewModel
class PrinterListViewModel @Inject constructor(
    private val repository: PrinterRepository,
    private val preferences: PrinterPreferences,
    private val discoveryEngine: PrinterDiscoveryEngine,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrinterListUiState())
    val uiState = _uiState.asStateFlow()
    private var discoveryJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observePrinters().collect { printers ->
                _uiState.update { state -> state.copy(printers = printers, loaded = true) }
            }
        }
        viewModelScope.launch {
            preferences.pollIntervalSeconds.collect { seconds ->
                _uiState.update { state -> state.copy(pollIntervalSeconds = seconds) }
            }
        }
    }

    fun startDiscovery() {
        if (_uiState.value.discovering) return
        discoveryJob?.cancel()
        _uiState.update { state ->
            state.copy(
                discovering = true,
                discoveryProgress = 0f,
                discovered = emptyList(),
                discoveryFinished = false,
                discoveryError = false,
            )
        }
        discoveryJob = viewModelScope.launch {
            try {
                val result = discoveryEngine.discover { progress ->
                    _uiState.update { state ->
                        state.copy(discoveryProgress = progress.coerceIn(0f, 1f))
                    }
                }
                _uiState.update { state ->
                    state.copy(
                        discovering = false,
                        discovered = result.printers,
                        discoveryFinished = true,
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { state -> state.copy(discovering = false, discoveryProgress = 0f) }
                throw e
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(discovering = false, discoveryFinished = true, discoveryError = true)
                }
            }
        }
    }

    fun cancelDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        _uiState.update { state ->
            state.copy(discovering = false, discoveryProgress = 0f, discoveryFinished = false)
        }
    }

    fun dismissDiscovery() {
        _uiState.update { state ->
            state.copy(discovered = emptyList(), discoveryFinished = false, discoveryError = false)
        }
    }

    fun setShowSettings(show: Boolean) {
        _uiState.update { state -> state.copy(showSettings = show) }
    }

    fun setPollInterval(seconds: Int) {
        viewModelScope.launch {
            preferences.setPollInterval(seconds)
        }
    }

    fun requestDelete(printer: PrinterProfile) {
        _uiState.update { state -> state.copy(deleteTarget = printer) }
    }

    fun dismissDelete() {
        _uiState.update { state -> state.copy(deleteTarget = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        _uiState.update { state -> state.copy(deleteTarget = null) }
        viewModelScope.launch {
            repository.deletePrinter(target.id)
            if (preferences.watchedPrinterId.first() == target.id) {
                preferences.setWatchedPrinterId(null)
                runCatching { appContext.stopService(PrinterWatchService.stopIntent(appContext)) }
            }
        }
    }
}
