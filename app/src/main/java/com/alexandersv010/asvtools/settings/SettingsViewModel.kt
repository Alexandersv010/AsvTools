package com.alexandersv010.asvtools.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.theme.ThemeMode
import com.alexandersv010.asvtools.data.local.ToolHistoryDao
import com.alexandersv010.asvtools.data.repository.GlobalHistoryRepository
import com.alexandersv010.asvtools.feature.dashboard.DashboardPreferencesRepository
import com.alexandersv010.asvtools.feature.hub.HubPreferencesRepository
import com.alexandersv010.asvtools.settings.data.ThemeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * ViewModel de Ajustes generales.
 *
 * Solo expone lo que afecta a toda la app: tema y tamaño de letra, orden del
 * hub, borrado de recientes, tamaño de la caché e historial global. Los
 * ajustes de una herramienta viven en su propia pantalla.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val themeRepository: ThemeRepository,
    private val hubPreferences: HubPreferencesRepository,
    private val dashboardPreferences: DashboardPreferencesRepository,
    private val globalHistory: GlobalHistoryRepository,
    private val toolHistoryDao: ToolHistoryDao,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = themeRepository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.SYSTEM,
    )

    val fontScale: StateFlow<Float> = themeRepository.fontScale.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsMath.MIN_FONT_SCALE,
    )

    /**
     * Si el cuadro de mando abre al arrancar. Empieza en null para que la
     * navegación espere el valor guardado y no enseñe la pantalla equivocada.
     */
    val dashboardEnabled: StateFlow<Boolean?> = dashboardPreferences.enabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    private val _cacheBytes = MutableStateFlow(0L)
    val cacheBytes: StateFlow<Long> = _cacheBytes.asStateFlow()

    init {
        refreshCacheSize()
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch { themeRepository.setThemeMode(mode) }
    }

    fun onFontScaleSelected(scale: Float) {
        viewModelScope.launch { themeRepository.setFontScale(scale) }
    }

    /** Activa o desactiva el cuadro de mando como pantalla de inicio. */
    fun setDashboardEnabled(enabled: Boolean) {
        viewModelScope.launch { dashboardPreferences.setEnabled(enabled) }
    }

    /** Devuelve el orden de las secciones del hub al de fábrica. */
    fun resetSectionOrder() {
        viewModelScope.launch { hubPreferences.resetOrder() }
    }

    /** Borra solo las acciones recientes del hub (`tool_history`). */
    fun clearRecent() {
        viewModelScope.launch { toolHistoryDao.deleteAll() }
    }

    /** Borra todo el historial global, con confirmación en la pantalla. */
    fun clearHistory() {
        viewModelScope.launch { globalHistory.clearAll() }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheBytes.value = withContext(Dispatchers.IO) { cacheSize(context.cacheDir) }
        }
    }

    /** Borra la caché y vuelve a medirla. */
    fun clearCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                context.cacheDir?.listFiles()?.forEach { file -> file.deleteRecursively() }
            }
            refreshCacheSize()
        }
    }

    private fun cacheSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return dir.walkTopDown()
            .filter { file -> file.isFile }
            .sumOf { file -> file.length() }
    }
}
