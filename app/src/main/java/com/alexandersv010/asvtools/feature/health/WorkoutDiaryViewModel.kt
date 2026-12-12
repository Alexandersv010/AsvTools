package com.alexandersv010.asvtools.feature.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.WorkoutRepository
import com.alexandersv010.asvtools.data.repository.WorkoutSession
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Estado de la lista del diario. */
data class WorkoutDiaryUiState(
    val isLoading: Boolean = true,
    val sessions: List<WorkoutSession> = emptyList(),
    val records: List<ExerciseRecord> = emptyList(),
    val query: String = "",
    val totalVolumeKg: Double = 0.0,
)

/** Lista del diario: sesiones por fecha, buscador y récords por ejercicio. */
@HiltViewModel
class WorkoutDiaryViewModel @Inject constructor(
    repository: WorkoutRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<WorkoutDiaryUiState> = combine(
        repository.observeSessions().catch { emit(emptyList()) },
        repository.observeEntryRows().catch { emit(emptyList()) },
        query,
    ) { sessions, rows, search ->
        val records = WorkoutMath.records(rows.map { row -> row.entry to row.fecha })
        val entriesByDate = rows.groupBy { row -> row.fecha }
        val term = normalize(search)
        val filtered = if (term.isEmpty()) {
            sessions
        } else {
            sessions.filter { session ->
                normalize(session.notas).contains(term) ||
                    entriesByDate[session.fecha].orEmpty().any { row ->
                        normalize(row.entry.ejercicio).contains(term)
                    }
            }
        }

        WorkoutDiaryUiState(
            isLoading = false,
            sessions = filtered,
            records = records,
            query = search,
            totalVolumeKg = rows.sumOf { row -> WorkoutMath.volumeKg(row.entry) },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WorkoutDiaryUiState(),
    )

    fun onQueryChanged(value: String) {
        query.value = value
    }

    private fun normalize(text: String): String = Normalizer
        .normalize(text, Normalizer.Form.NFD)
        .replace(Regex("[\\u0300-\\u036f]"), "")
        .lowercase(Locale.ROOT)
        .trim()
}
