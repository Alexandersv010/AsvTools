package com.alexandersv010.asvtools.feature.health.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FastingUiState(
    val active: FastingSession? = null,
    val sessions: List<FastingSession> = emptyList(),
    val targetHours: Int = 16,
    val now: Long = System.currentTimeMillis(),
    val streak: Int = 0,
    val progress: Float = 0f,
    val elapsedHours: Double = 0.0,
)

@HiltViewModel
class FastingViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val preferences: NutritionPreferences,
) : ViewModel() {

    private val now = MutableStateFlow(System.currentTimeMillis())

    init {
        viewModelScope.launch {
            while (true) {
                now.value = System.currentTimeMillis()
                delay(1_000)
            }
        }
    }

    val uiState = combine(
        repository.observeFasts(),
        preferences.fastingHours,
        now,
    ) { sessions, hours, current ->
        val active = sessions.firstOrNull { session -> session.fin == null }
        val target = active?.horasObjetivo ?: hours
        FastingUiState(
            active = active,
            sessions = sessions.filter { session -> session.fin != null },
            targetHours = target,
            now = current,
            streak = FastingMath.streak(sessions),
            progress = active?.let { session ->
                FastingMath.progress(session.inicio, current, target)
            } ?: 0f,
            elapsedHours = active?.let { session ->
                FastingMath.elapsedHours(session.inicio, current)
            } ?: 0.0,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FastingUiState(),
    )

    fun setHours(hours: Int) {
        viewModelScope.launch { preferences.saveFastingHours(hours) }
    }

    fun start() {
        if (uiState.value.active != null) return
        val hours = uiState.value.targetHours
        viewModelScope.launch {
            repository.startFast(System.currentTimeMillis(), hours)
        }
    }

    fun stop() {
        val active = uiState.value.active ?: return
        val end = System.currentTimeMillis()
        val done = FastingMath.elapsedHours(active.inicio, end) >= active.horasObjetivo
        viewModelScope.launch { repository.endFast(active.id, end, done) }
    }

    fun elapsedText(hours: Double): String {
        val totalMinutes = (hours * 60).toInt()
        return "%02d:%02d".format(totalMinutes / 60, totalMinutes % 60)
    }
}
