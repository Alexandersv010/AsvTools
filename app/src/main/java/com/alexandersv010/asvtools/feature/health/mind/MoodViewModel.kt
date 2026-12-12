package com.alexandersv010.asvtools.feature.health.mind

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.MindRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MoodUiState(
    val entries: List<MoodEntry> = emptyList(),
    val week: List<Int?> = List(7) { null },
    val month: List<Int?> = List(30) { null },
    val weekAverage: Double = 0.0,
    val monthAverage: Double = 0.0,
    val topTag: MoodTag? = null,
)

@HiltViewModel
class MoodViewModel @Inject constructor(
    private val repository: MindRepository,
) : ViewModel() {

    val uiState = repository.observeMood()
        .map { entries ->
            MoodUiState(
                entries = entries,
                week = MindMath.weekMood(entries),
                month = MindMath.monthMood(entries),
                weekAverage = MindMath.moodAverage(entries, 7),
                monthAverage = MindMath.moodAverage(entries, 30),
                topTag = MindMath.topTag(entries),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MoodUiState(),
        )

    fun add(animo: Int, tag: MoodTag, nota: String) {
        viewModelScope.launch {
            repository.addMood(
                MoodEntry(
                    fecha = LocalDate.now().toEpochDay(),
                    animo = animo,
                    etiqueta = tag,
                    nota = nota,
                ),
            )
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteMood(id) }
    }
}
