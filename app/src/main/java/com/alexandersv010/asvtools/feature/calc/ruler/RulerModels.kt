package com.alexandersv010.asvtools.feature.calc.ruler

import android.content.Context
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Pestaña visible de la herramienta. */
enum class RulerTab {
    RULER,
    PROTRACTOR,
}

/** Cómo se obtiene el DPI de la regla. */
enum class RulerCalibrationMode {
    SYSTEM_DPI,
    CARD,
}

/** Estado de la regla y el transportador. */
data class RulerUiState(
    val tab: RulerTab = RulerTab.RULER,
    val systemDpi: Float = 160f,
    val calibrationMode: RulerCalibrationMode = RulerCalibrationMode.SYSTEM_DPI,
    val calibrationScale: Float = 1f,
    val protractorAngle: Float = 90f,
) {
    /** DPI efectivo que usa la regla para dibujar cm y pulgadas. */
    val effectiveDpi: Float
        get() = RulerMath.calibratedDpi(
            systemDpi = systemDpi,
            scale = if (calibrationMode == RulerCalibrationMode.CARD) calibrationScale else 1f,
        )
}

/** ViewModel de la regla y el transportador; no usa sensores. */
@HiltViewModel
class RulerViewModel @Inject constructor(
    @ApplicationContext context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RulerUiState(systemDpi = resolveSystemDpi(context)),
    )
    val uiState: StateFlow<RulerUiState> = _uiState.asStateFlow()

    fun setTab(tab: RulerTab) {
        _uiState.update { state -> state.copy(tab = tab) }
    }

    fun setProtractorAngle(angle: Float) {
        val safe = if (angle.isFinite()) angle.coerceIn(0f, 180f) else 90f
        _uiState.update { state -> state.copy(protractorAngle = safe) }
    }

    fun setCalibrationMode(mode: RulerCalibrationMode) {
        _uiState.update { state -> state.copy(calibrationMode = mode) }
    }

    fun setCalibrationScale(scale: Float) {
        val safe = if (scale.isFinite()) {
            scale.coerceIn(RulerMath.MIN_SCALE, RulerMath.MAX_SCALE)
        } else {
            1f
        }
        _uiState.update { state ->
            state.copy(calibrationMode = RulerCalibrationMode.CARD, calibrationScale = safe)
        }
    }

    fun resetCalibration() {
        _uiState.update { state ->
            state.copy(calibrationMode = RulerCalibrationMode.SYSTEM_DPI, calibrationScale = 1f)
        }
    }

    private fun resolveSystemDpi(context: Context): Float {
        val metrics = context.resources.displayMetrics
        val xdpi = metrics.xdpi
        return if (xdpi.isFinite() && xdpi > 0f) xdpi else RulerMath.dpiFromDensity(metrics.density)
    }
}
