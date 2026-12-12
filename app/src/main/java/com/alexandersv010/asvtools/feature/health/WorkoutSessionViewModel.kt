package com.alexandersv010.asvtools.feature.health

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.alexandersv010.asvtools.core.navigation.WorkoutSessionRoute
import com.alexandersv010.asvtools.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del alta o edición de una sesión. */
data class WorkoutSessionUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = true,
    val fecha: Long = System.currentTimeMillis(),
    val tipo: WorkoutType = WorkoutType.STRENGTH,
    val duracionText: String = "",
    val notas: String = "",
    val entries: List<WorkoutEntry> = emptyList(),
    val draftName: String = "",
    val draftSeries: String = "3",
    val draftWeight: String = "",
    val draftReps: String = "10",
    val draftDistance: String = "",
    val draftTime: String = "",
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val deleted: Boolean = false,
    val notFound: Boolean = false,
    val showDelete: Boolean = false,
)

/** Alta y edición de una sesión con sus ejercicios. */
@HiltViewModel
class WorkoutSessionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WorkoutRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<WorkoutSessionRoute>()
    private val sessionId: Long = route.sessionId

    private val _uiState = MutableStateFlow(
        WorkoutSessionUiState(isEditing = sessionId > 0),
    )
    val uiState: StateFlow<WorkoutSessionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            if (sessionId <= 0) {
                _uiState.update { state -> state.copy(isLoading = false) }
                return@launch
            }
            val session = repository.getSession(sessionId)
            if (session == null) {
                _uiState.update { state -> state.copy(isLoading = false, notFound = true) }
                return@launch
            }
            val entries = repository.getEntries(sessionId)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    fecha = session.fecha,
                    tipo = session.tipo,
                    duracionText = session.duracionMin.takeIf { it > 0 }?.toString().orEmpty(),
                    notas = session.notas,
                    entries = entries,
                )
            }
        }
    }

    fun setTipo(tipo: WorkoutType) {
        _uiState.update { state -> state.copy(tipo = tipo) }
    }

    fun setDuration(value: String) {
        _uiState.update { state ->
            state.copy(duracionText = value.filter { it.isDigit() }.take(4))
        }
    }

    fun setNotes(value: String) {
        _uiState.update { state -> state.copy(notas = value) }
    }

    fun setDraftName(value: String) = updateDraft { it.copy(draftName = value) }

    fun setDraftSeries(value: String) = updateDraft { it.copy(draftSeries = digits(value)) }

    fun setDraftWeight(value: String) = updateDraft { it.copy(draftWeight = decimal(value)) }

    fun setDraftReps(value: String) = updateDraft { it.copy(draftReps = digits(value)) }

    fun setDraftDistance(value: String) = updateDraft { it.copy(draftDistance = decimal(value)) }

    fun setDraftTime(value: String) = updateDraft { it.copy(draftTime = digits(value)) }

    fun addEntry() {
        val state = _uiState.value
        val name = state.draftName.trim()
        if (name.isEmpty()) return

        val entry = WorkoutEntry(
            ejercicio = name,
            series = state.draftSeries.toIntOrNull() ?: 0,
            pesoKg = state.draftWeight.replace(',', '.').toDoubleOrNull() ?: 0.0,
            repeticiones = state.draftReps.toIntOrNull() ?: 0,
            distanciaKm = state.draftDistance.replace(',', '.').toDoubleOrNull() ?: 0.0,
            tiempoMin = state.draftTime.toIntOrNull() ?: 0,
        )
        _uiState.update { current ->
            current.copy(
                entries = current.entries + entry,
                draftName = "",
                draftWeight = "",
                draftDistance = "",
                draftTime = "",
            )
        }
    }

    fun removeEntry(index: Int) {
        _uiState.update { state ->
            state.copy(entries = state.entries.filterIndexed { position, _ -> position != index })
        }
    }

    fun askDelete(show: Boolean) {
        _uiState.update { state -> state.copy(showDelete = show) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        _uiState.update { current -> current.copy(isSaving = true) }
        viewModelScope.launch {
            val ok = runCatching {
                repository.save(
                    sessionId = sessionId.takeIf { it > 0 },
                    fecha = state.fecha,
                    tipo = state.tipo,
                    duracionMin = state.duracionText.toIntOrNull() ?: 0,
                    notas = state.notas,
                    entries = state.entries,
                )
            }.isSuccess
            _uiState.update { current ->
                current.copy(isSaving = false, saved = ok)
            }
        }
    }

    fun delete() {
        viewModelScope.launch {
            val ok = runCatching { repository.delete(sessionId) }.isSuccess
            _uiState.update { state -> state.copy(deleted = ok) }
        }
    }

    private fun updateDraft(transform: (WorkoutSessionUiState) -> WorkoutSessionUiState) {
        _uiState.update(transform)
    }

    private fun digits(value: String): String = value.filter { it.isDigit() }.take(4)

    private fun decimal(value: String): String =
        value.filter { it.isDigit() || it == ',' || it == '.' }.take(6)
}
