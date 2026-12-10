package com.alexandersv010.asvtools.feature.audio.morse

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
import com.alexandersv010.asvtools.feature.audio.tonegen.TONE_SAMPLE_RATE
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ViewModel de «Morse con luz y sonido».
 *
 * Calcula los pasos con [morseSteps] y los transmite con la antorcha, con
 * tonos o con los dos. En modo de tono el reloj del audio marca el ritmo; en
 * modo de solo luz se usan esperas. Al salir se cancela todo y la linterna
 * queda apagada.
 */
@HiltViewModel
class MorseViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val torch = TorchController(context)
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private var focusRequest: AudioFocusRequest? = null
    private var job: Job? = null

    private val _uiState = MutableStateFlow(MorseUiState())
    val uiState: StateFlow<MorseUiState> = _uiState.asStateFlow()

    fun onTextChanged(raw: String) {
        if (_uiState.value.isPlaying) return
        val text = raw.take(MAX_TEXT_LENGTH)
        _uiState.update { state ->
            state.copy(
                text = text,
                preview = textToMorse(text),
                emptyText = false,
                finished = false,
            )
        }
    }

    fun onModeSelected(mode: MorseMode) {
        if (_uiState.value.isPlaying) return
        _uiState.update { state ->
            state.copy(mode = mode, needsCameraPermission = false, finished = false)
        }
    }

    fun onWpmChanged(wpm: Int) {
        if (_uiState.value.isPlaying) return
        _uiState.update { state -> state.copy(wpm = clampMorseWpm(wpm), finished = false) }
    }

    fun onToneChanged(hz: Float) {
        _uiState.update { state ->
            state.copy(toneHz = clampMorseTone(hz.toDouble()))
        }
    }

    /** SOS a un toque: rellena el texto y empieza a transmitir. */
    fun onSos() {
        if (_uiState.value.isPlaying) {
            stop()
            return
        }
        _uiState.update { state ->
            state.copy(
                text = SOS_TEXT,
                preview = textToMorse(SOS_TEXT),
                emptyText = false,
                finished = false,
            )
        }
        start()
    }

    fun onStartStop() {
        if (_uiState.value.isPlaying) stop() else start()
    }

    fun onCameraPermissionResult(granted: Boolean) {
        _uiState.update { state ->
            state.copy(needsCameraPermission = !granted && state.mode != MorseMode.TONE)
        }
    }

    /** La pantalla deja de estar visible: se corta la transmisión. */
    fun onScreenHidden() {
        stop()
    }

    private fun start() {
        val state = _uiState.value
        val steps = morseSteps(state.text, state.wpm)
        if (steps.isEmpty()) {
            _uiState.update { current -> current.copy(emptyText = true) }
            return
        }

        val mode = state.mode
        val lightPossible = torch.hasTorch && hasCameraPermission()
        if (mode != MorseMode.LIGHT && !requestAudioFocus()) {
            _uiState.update { current -> current.copy(audioError = true) }
            return
        }

        _uiState.update { current ->
            current.copy(
                isPlaying = true,
                progress = 0f,
                currentChar = null,
                stepsDone = 0,
                stepsTotal = steps.size,
                needsCameraPermission = mode != MorseMode.TONE && !lightPossible,
                audioError = false,
                emptyText = false,
                finished = false,
            )
        }

        val useLight = mode != MorseMode.TONE && lightPossible
        job = viewModelScope.launch(Dispatchers.Default) {
            if (mode == MorseMode.LIGHT) {
                playLightOnly(steps, useLight)
            } else {
                playWithTone(steps, useLight)
            }
        }
    }

    private suspend fun playLightOnly(steps: List<MorseStep>, useLight: Boolean) {
        try {
            steps.forEachIndexed { index, step ->
                if (!currentCoroutineContext().isActive) return
                publishStep(index, steps)
                torch.set(step.on && useLight)
                delay(step.millis.toLong())
            }
            finish(steps.size, steps.size)
        } finally {
            torch.release()
            playEnded()
        }
    }

    private suspend fun playWithTone(steps: List<MorseStep>, useLight: Boolean) {
        val output = AudioOutput()
        if (!output.open()) {
            _uiState.update { state -> state.copy(isPlaying = false, audioError = true) }
            abandonAudioFocus()
            return
        }

        val source = MorseSignalSource()
        val buffer = ShortArray(AudioOutput.BLOCK_FRAMES)
        var completed = 0

        try {
            steps.forEachIndexed { index, step ->
                if (!currentCoroutineContext().isActive) return
                publishStep(index, steps)
                torch.set(step.on && useLight)

                var remaining = (step.millis * TONE_SAMPLE_RATE / 1_000).coerceAtLeast(1)
                while (remaining > 0 && currentCoroutineContext().isActive) {
                    val chunk = minOf(remaining, buffer.size)
                    source.render(
                        buffer = buffer,
                        length = chunk,
                        toneHz = _uiState.value.toneHz,
                        on = step.on,
                        volume = MORSE_VOLUME,
                    )
                    if (!output.write(buffer, chunk)) {
                        _uiState.update { state -> state.copy(audioError = true) }
                        return
                    }
                    remaining -= chunk
                }
                completed = index + 1
            }
            finish(completed, steps.size)
        } finally {
            torch.release()
            output.release()
            playEnded()
        }
    }

    private fun publishStep(index: Int, steps: List<MorseStep>) {
        val symbols = morseSymbols(_uiState.value.text)
        val charIndex = steps[index].charIndex
        _uiState.update { state ->
            state.copy(
                progress = (index + 1f) / steps.size,
                currentChar = symbols.getOrNull(charIndex)?.char,
                stepsDone = index + 1,
            )
        }
    }

    private fun finish(done: Int, total: Int) {
        _uiState.update { state ->
            state.copy(
                isPlaying = false,
                progress = if (total == 0) 0f else 1f,
                currentChar = null,
                stepsDone = done,
                finished = true,
            )
        }
    }

    private fun playEnded() {
        abandonAudioFocus()
        _uiState.update { state -> state.copy(isPlaying = false) }
    }

    private fun stop() {
        job?.cancel()
        job = null
        torch.release()
        abandonAudioFocus()
        _uiState.update { state ->
            state.copy(
                isPlaying = false,
                progress = 0f,
                currentChar = null,
                stepsDone = 0,
            )
        }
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
        job?.cancel()
        torch.release()
        abandonAudioFocus()
        super.onCleared()
    }

    private companion object {
        const val MAX_TEXT_LENGTH = 240
        const val MORSE_VOLUME = 0.7
    }
}
