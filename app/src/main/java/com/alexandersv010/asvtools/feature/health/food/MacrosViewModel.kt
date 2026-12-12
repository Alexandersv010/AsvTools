package com.alexandersv010.asvtools.feature.health.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MacrosUiState(
    val profile: BodyProfile = BodyProfile(),
    val imc: Double = 0.0,
    val imcLevel: ImcLevel? = null,
    val bmr: Int = 0,
    val tdee: Int = 0,
    val macros: MacroSplit = NutritionMath.macros(0, MacroGoal.MAINTAIN),
    val saved: Boolean = false,
)

@HiltViewModel
class MacrosViewModel @Inject constructor(
    private val preferences: NutritionPreferences,
) : ViewModel() {

    private val draft = MutableStateFlow<BodyProfile?>(null)
    private val saved = MutableStateFlow(false)

    val uiState = combine(preferences.profile, draft, saved) { stored, editing, savedOnce ->
        val profile = editing ?: stored
        MacrosUiState(
            profile = profile,
            imc = NutritionMath.imc(profile.pesoKg, profile.alturaCm),
            imcLevel = NutritionMath.imcLevel(NutritionMath.imc(profile.pesoKg, profile.alturaCm)),
            bmr = NutritionMath.bmr(profile),
            tdee = NutritionMath.tdee(profile),
            macros = NutritionMath.macros(
                NutritionMath.goalCalories(profile),
                profile.objetivo,
            ),
            saved = savedOnce,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MacrosUiState(),
    )

    fun update(transform: (BodyProfile) -> BodyProfile) {
        draft.value = transform(draft.value ?: uiState.value.profile)
        saved.value = false
    }

    fun save() {
        val profile = draft.value ?: return
        viewModelScope.launch {
            preferences.saveProfile(profile)
            draft.value = null
            saved.value = true
        }
    }

    fun useAsTarget() {
        val profile = draft.value ?: uiState.value.profile
        viewModelScope.launch {
            preferences.saveCalorieTarget(NutritionMath.goalCalories(profile))
            saved.value = true
        }
    }
}
