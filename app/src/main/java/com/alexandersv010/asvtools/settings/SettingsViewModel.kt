package com.alexandersv010.asvtools.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.theme.ThemeMode
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestTargets
import com.alexandersv010.asvtools.feature.speedtest.data.SpeedTestTargetsRepository
import com.alexandersv010.asvtools.settings.data.ThemeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel de Ajustes.
 *
 * Expone el modo de tema y los servidores del test de velocidad. El tema se
 * aplica en toda la app; los servidores los usa el analizador de velocidad al
 * empezar un test.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val themeRepository: ThemeRepository,
    private val speedTestTargetsRepository: SpeedTestTargetsRepository,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = themeRepository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.SYSTEM,
    )

    val speedTestTargets: StateFlow<SpeedTestTargets> = speedTestTargetsRepository.targets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SpeedTestTargets(),
        )

    /** Guarda el nuevo modo de tema; el tema se aplica al recibir el cambio. */
    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            themeRepository.setThemeMode(mode)
        }
    }

    /** Guarda los servidores del test de velocidad. */
    fun onSpeedTestTargetsChanged(targets: SpeedTestTargets) {
        viewModelScope.launch {
            speedTestTargetsRepository.saveTargets(targets)
        }
    }
}
