package com.alexandersv010.asvtools.feature.clients.reminders

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.alexandersv010.asvtools.core.navigation.ReminderFormRoute
import com.alexandersv010.asvtools.data.repository.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del formulario de un recordatorio. */
data class ReminderFormUiState(
    val isLoading: Boolean = true,
    val isEditing: Boolean = false,
    val note: String = "",
    val dayMillis: Long = ReminderMath.todayPickerMillis(),
    val noteError: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
)

/**
 * Alta o edición de un recordatorio.
 *
 * Guarda la nota y la fecha, y programa el aviso local. Si la hora de hoy ya
 * pasó, el aviso suena al minuto.
 */
@HiltViewModel
class ReminderFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ReminderRepository,
    private val scheduler: ReminderScheduler,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ReminderFormRoute>()
    private val reminderId: Long = route.reminderId

    private val _uiState = MutableStateFlow(
        ReminderFormUiState(isEditing = reminderId > 0),
    )
    val uiState: StateFlow<ReminderFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            if (reminderId <= 0) {
                _uiState.update { state -> state.copy(isLoading = false) }
                return@launch
            }
            val reminder = repository.get(reminderId)
            if (reminder == null) {
                _uiState.update { state -> state.copy(isLoading = false, isEditing = false) }
                return@launch
            }
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    note = reminder.note,
                    dayMillis = ReminderMath.pickerMillisFor(reminder.dueAt),
                )
            }
        }
    }

    fun setNote(value: String) {
        _uiState.update { state -> state.copy(note = value, noteError = false) }
    }

    fun setDay(millis: Long) {
        _uiState.update { state -> state.copy(dayMillis = millis) }
    }

    /** Guarda y programa el aviso; no hace nada si la nota está vacía. */
    fun save() {
        val current = _uiState.value
        if (current.isSaving) return
        if (current.note.isBlank()) {
            _uiState.update { state -> state.copy(noteError = true) }
            return
        }

        val note = current.note.trim()
        _uiState.update { state -> state.copy(isSaving = true) }
        viewModelScope.launch {
            val dueAt = ReminderMath.scheduleAt(current.dayMillis, System.currentTimeMillis())
            runCatching {
                val id = if (reminderId > 0) {
                    repository.update(reminderId, note, dueAt)
                    reminderId
                } else {
                    repository.add(note, dueAt)
                }
                scheduler.schedule(id, note, dueAt)
            }
            _uiState.update { state -> state.copy(isSaving = false, saved = true) }
        }
    }
}
