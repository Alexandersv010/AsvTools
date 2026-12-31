package com.alexandersv010.asvtools.feature.images.eyedropper

import android.content.Context
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel del cuentagotas.
 *
 * La cámara entrega el color medio del centro de cada fotograma; el usuario
 * pulsa «Fijar color» para quedarse con uno y «Guardar» para añadirlo a la
 * lista de la sesión. Nada se guarda en disco ni sale del móvil.
 */
@HiltViewModel
class EyedropperViewModel @Inject constructor(
    @ApplicationContext context: Context,
) : ViewModel() {

    private val hasCamera = context.packageManager.hasSystemFeature(
        PackageManager.FEATURE_CAMERA_ANY,
    )

    private val _uiState = MutableStateFlow(EyedropperUiState(hasCamera = hasCamera))
    val uiState: StateFlow<EyedropperUiState> = _uiState.asStateFlow()

    fun onColorSampled(r: Int, g: Int, b: Int) {
        val color = RgbColor(
            r = ColorMath.clampChannel(r),
            g = ColorMath.clampChannel(g),
            b = ColorMath.clampChannel(b),
        )
        _uiState.update { state -> state.copy(liveColor = color, cameraError = false) }
    }

    /** Fija el último color leído como resultado actual. */
    fun pinColor() {
        val live = _uiState.value.liveColor ?: return
        _uiState.update { state -> state.copy(pinned = live) }
    }

    /** Guarda el color fijado en la lista de la sesión. */
    fun savePinned() {
        val pinned = _uiState.value.pinned ?: return
        _uiState.update { state ->
            if (state.saved.contains(pinned)) {
                state
            } else {
                state.copy(saved = listOf(pinned) + state.saved)
            }
        }
    }

    fun removeSaved(color: RgbColor) {
        _uiState.update { state ->
            state.copy(saved = state.saved.filterNot { item -> item == color })
        }
    }

    fun clearSaved() {
        _uiState.update { state -> state.copy(saved = emptyList()) }
    }

    fun onCameraError() {
        _uiState.update { state -> state.copy(cameraError = true) }
    }
}
