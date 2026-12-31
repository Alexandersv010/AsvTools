package com.alexandersv010.asvtools.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.theme.ThemeMode
import com.alexandersv010.asvtools.data.local.ToolHistoryDao
import com.alexandersv010.asvtools.data.repository.GlobalHistoryRepository
import com.alexandersv010.asvtools.feature.hub.HubPreferencesRepository
import com.alexandersv010.asvtools.feature.updates.UpdateManager
import com.alexandersv010.asvtools.feature.updates.UpdateUiState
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
    private val globalHistory: GlobalHistoryRepository,
    private val toolHistoryDao: ToolHistoryDao,
    private val updateManager: UpdateManager,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    /** Estado de la actualización: comprobación, descarga e instalación. */
    val updateState: StateFlow<UpdateUiState> = updateManager.uiState

    val themeMode: StateFlow<ThemeMode> = themeRepository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.DEFAULT,
    )

    val fontScale: StateFlow<Float> = themeRepository.fontScale.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsMath.MIN_FONT_SCALE,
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

    fun setUpdateCheckEnabled(enabled: Boolean) = updateManager.setCheckEnabled(enabled)

    fun setUpdateWifiOnly(enabled: Boolean) = updateManager.setWifiOnly(enabled)

    fun checkUpdateNow() = updateManager.checkNow()

    fun downloadUpdate() = updateManager.download()

    fun cancelUpdateDownload() = updateManager.cancelDownload()

    fun installUpdate() = updateManager.install()

    fun ignoreUpdate() = updateManager.ignoreAvailable()

    fun clearIgnoredUpdate() = updateManager.clearIgnored()

    fun openUpdateInstallSettings() = updateManager.openInstallSettings()

    fun refreshUpdatePermission() = updateManager.refreshInstallPermission()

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
