package com.alexandersv010.asvtools.feature.audio.emergency

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.audio.AudioOutput
import com.alexandersv010.asvtools.feature.audio.TorchController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ViewModel de «Silbato y sirena».
 *
 * Genera el sonido al máximo en un hilo de corrutinas con [AudioOutput],
 * pide foco de audio y lo abandona al parar. La antorcha parpadea en un
 * trabajo hijo si el usuario lo pide, hay flash y permiso de cámara. Al
 * salir de la pantalla se cancela todo y la linterna se apaga.
 */
@HiltViewModel
class EmergencyViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val torch = TorchController(context)
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private var focusRequest: AudioFocusRequest? = null
    private var audioJob: Job? = null

    private val _uiState = MutableStateFlow(EmergencyUiState(hasTorch = torch.hasTorch))
    val uiState: StateFlow<EmergencyUiState> = _uiState.asStateFlow()

    fun onSoundSelected(sound: EmergencySound) {
        // El sonido cambia en el bloque siguiente, sin parar el audio.
        _uiState.update { state -> state.copy(sound = sound) }
    }

    fun onTorchChanged(enabled: Boolean) {
        val allowed = !enabled || hasCameraPermission()
        _uiState.update { state ->
            state.copy(torchEnabled = enabled, needsCameraPermission = !allowed)
        }
        if (!enabled) torch.release()
    }

    fun onCameraPermissionResult(granted: Boolean) {
        _uiState.update { state ->
            state.copy(needsCameraPermission = !granted && state.torchEnabled)
        }
    }

    fun onDismissCameraNotice() {
        _uiState.update { state -> state.copy(needsCameraPermission = false) }
    }

    fun onStartStop() {
        if (_uiState.value.isPlaying) {
            stop()
            return
        }
        start()
    }

    /** La pantalla deja de estar visible: se para el sonido y la linterna. */
    fun onScreenHidden() {
        stop()
    }

    private fun start() {
        if (!requestAudioFocus()) {
            _uiState.update { state -> state.copy(audioError = true) }
            return
        }

        val state = _uiState.value
        val useTorch = state.torchEnabled && torch.hasTorch
        val cameraGranted = hasCameraPermission()
        _uiState.update { current ->
            current.copy(
                isPlaying = true,
                audioError = false,
                needsCameraPermission = useTorch && !cameraGranted,
            )
        }

        audioJob = viewModelScope.launch(Dispatchers.Default) {
            val output = AudioOutput()
            if (!output.open()) {
                _uiState.update { current ->
                    current.copy(isPlaying = false, audioError = true)
                }
                abandonAudioFocus()
                return@launch
            }

            val source = EmergencySignalSource()
            val buffer = ShortArray(AudioOutput.BLOCK_FRAMES)
            val torchJob = if (useTorch && cameraGranted) {
                launch { blinkTorch() }
            } else {
                null
            }

            try {
                while (isActive) {
                    source.render(buffer, _uiState.value.sound, EMERGENCY_VOLUME)
                    if (!output.write(buffer)) {
                        _uiState.update { current ->
                            current.copy(isPlaying = false, audioError = true)
                        }
                        abandonAudioFocus()
                        break
                    }
                }
            } finally {
                torchJob?.cancel()
                torch.release()
                output.release()
            }
        }
    }

    private suspend fun blinkTorch() {
        while (true) {
            torch.set(true)
            delay(TORCH_ON_MS)
            torch.set(false)
            delay(TORCH_OFF_MS)
        }
    }

    private fun stop() {
        audioJob?.cancel()
        audioJob = null
        torch.release()
        _uiState.update { state -> state.copy(isPlaying = false) }
        abandonAudioFocus()
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    private fun requestAudioFocus(): Boolean {
        val manager = audioManager ?: return true
        abandonAudioFocus()

        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(audioAttributes)
            .setOnAudioFocusChangeListener { change ->
                if (change != AudioManager.AUDIOFOCUS_GAIN && _uiState.value.isPlaying) {
                    stop()
                }
            }
            .build()
        focusRequest = request

        val granted = manager.requestAudioFocus(request) ==
            AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!granted) {
            manager.abandonAudioFocusRequest(request)
            focusRequest = null
        }
        return granted
    }

    private fun abandonAudioFocus() {
        val request = focusRequest ?: return
        focusRequest = null
        audioManager?.abandonAudioFocusRequest(request)
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }

    private companion object {
        /** Volumen propio al máximo; el volumen del sistema puede limitarlo. */
        const val EMERGENCY_VOLUME = 1.0
        const val TORCH_ON_MS = 350L
        const val TORCH_OFF_MS = 250L
    }
}
