package com.alexandersv010.asvtools.feature.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado de la pantalla de copia de seguridad. */
sealed interface BackupOperation {
    data object Idle : BackupOperation

    /** Trabajando en segundo plano; [progress] va de 0 a 1. */
    data class Working(val progress: Float = 0f, val importing: Boolean = false) :
        BackupOperation

    data class Done(val summary: BackupSummary, val imported: Boolean) : BackupOperation

    data class Failed(val error: BackupError) : BackupOperation
}

/** ViewModel de la copia de seguridad cifrada. */
@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupManager: BackupManager,
) : ViewModel() {

    private val _operation = MutableStateFlow<BackupOperation>(BackupOperation.Idle)
    val operation: StateFlow<BackupOperation> = _operation.asStateFlow()

    fun suggestedFileName(): String = backupManager.suggestedFileName()

    /** Crea la copia; el trabajo pesado va en Dispatchers.IO dentro del manager. */
    fun export(uri: Uri, password: String) {
        if (_operation.value is BackupOperation.Working) return
        viewModelScope.launch {
            _operation.value = BackupOperation.Working(progress = 0f, importing = false)
            val outcome = backupManager.export(uri, password) { progress ->
                _operation.value = BackupOperation.Working(progress = progress, importing = false)
            }
            _operation.value = when (outcome) {
                is BackupOutcome.Success -> BackupOperation.Done(outcome.summary, imported = false)
                is BackupOutcome.Failure -> BackupOperation.Failed(outcome.error)
            }
        }
    }

    /** Restaura la copia; la pantalla pide confirmación antes. */
    fun import(uri: Uri, password: String) {
        if (_operation.value is BackupOperation.Working) return
        viewModelScope.launch {
            _operation.value = BackupOperation.Working(progress = 0f, importing = true)
            val outcome = backupManager.import(uri, password) { progress ->
                _operation.value = BackupOperation.Working(progress = progress, importing = true)
            }
            _operation.value = when (outcome) {
                is BackupOutcome.Success -> BackupOperation.Done(outcome.summary, imported = true)
                is BackupOutcome.Failure -> BackupOperation.Failed(outcome.error)
            }
        }
    }

    fun reset() {
        if (_operation.value !is BackupOperation.Working) {
            _operation.value = BackupOperation.Idle
        }
    }
}
