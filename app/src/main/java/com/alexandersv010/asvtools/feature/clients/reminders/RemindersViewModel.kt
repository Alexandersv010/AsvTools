package com.alexandersv010.asvtools.feature.clients.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado de la lista de recordatorios. */
data class RemindersUiState(
    val isLoading: Boolean = true,
    val reminders: List<Reminder> = emptyList(),
)

/** Lista de recordatorios sueltos y su borrado. */
@HiltViewModel
class RemindersViewModel @Inject constructor(
    private val repository: ReminderRepository,
    private val scheduler: ReminderScheduler,
) : ViewModel() {

    val uiState: StateFlow<RemindersUiState> = repository.observeAll()
        .catch { emit(emptyList()) }
        .map { reminders ->
            RemindersUiState(isLoading = false, reminders = reminders)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RemindersUiState(),
        )

    /** Borra el aviso y cancela su notificación programada. */
    fun delete(reminder: Reminder) {
        viewModelScope.launch {
            runCatching {
                repository.delete(reminder.id)
                scheduler.cancel(reminder.id)
            }
        }
    }
}
