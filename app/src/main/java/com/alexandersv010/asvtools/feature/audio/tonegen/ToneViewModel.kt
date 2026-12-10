package com.alexandersv010.asvtools.feature.audio.tonegen

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.audio.AudioOutput
import com.alexandersv010.asvtools.feature.calc.formatNumber
import com.alexandersv010.asvtools.feature.calc.parseNumber
import com.alexandersv010.asvtools.feature.calc.sanitizeDecimalInput
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ViewModel del generador de tonos, ruido y barrido.
 *
 * La reproducción corre en un trabajo de corrutinas: genera bloques PCM en
 * segundo plano y los escribe con [AudioOutput]. Pide foco de audio y lo
 * abandona al parar; si otra app toma el audio, pausa y avisa. Al pausar la
 * pantalla o salir se cancela el trabajo y se libera AudioTrack.
 */
@HiltViewModel
class ToneViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: TonePreferences,
) : ViewModel() {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private var focusRequest: AudioFocusRequest? = null
    private var audioJob: Job? = null

    private val _uiState = MutableStateFlow(ToneUiState())
    val uiState: StateFlow<ToneUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = preferences.values.first()
            _uiState.update { state ->
                state.copy(
                    frequencyText = formatNumber(clampFrequency(saved.frequency), 0),
                    volume = saved.volume.toFloat().coerceIn(0f, 1f),
                    sweepStartText = formatNumber(clampFrequency(saved.sweepStart), 0),
                    sweepEndText = formatNumber(clampFrequency(saved.sweepEnd), 0),
                    sweepDurationSeconds = saved.sweepDuration
                        .coerceIn(MIN_SWEEP_SECONDS, MAX_SWEEP_SECONDS),
                    sweepLogarithmic = saved.sweepLogarithmic,
                    sweepLoop = saved.sweepLoop,
                )
            }
        }
    }

    fun onTabSelected(tab: ToneTab) {
        if (tab == _uiState.value.tab && !_uiState.value.isPlaying) return
        stopPlayback(abandonFocus = true)
        _uiState.update { state ->
            state.copy(tab = tab, error = null, focusLost = false)
        }
    }

    fun onStartStop() {
        if (_uiState.value.isPlaying) {
            stopPlayback(abandonFocus = true)
            return
        }
        val mode = when (_uiState.value.tab) {
            ToneTab.TONE -> ToneMode.TONE
            ToneTab.NOISE -> if (_uiState.value.noiseKind == NoiseKind.PINK) {
                ToneMode.PINK_NOISE
            } else {
                ToneMode.WHITE_NOISE
            }

            ToneTab.SWEEP -> ToneMode.SWEEP
        }
        startPlayback(mode)
    }

    fun onFrequencyTextChanged(raw: String) {
        val text = sanitizeDecimalInput(raw)
        _uiState.update { state -> state.copy(frequencyText = text) }
        parseNumber(text)?.let { value -> saveFrequency(clampFrequency(value)) }
    }

    fun onFrequencySliderChanged(position: Float) {
        val frequency = sliderPositionToFrequency(position)
        _uiState.update { state ->
            state.copy(frequencyText = formatNumber(frequency, 0))
        }
    }

    fun onFrequencySliderFinished() {
        saveFrequency(_uiState.value.frequency)
    }

    fun onVolumeChanged(value: Float) {
        _uiState.update { state -> state.copy(volume = value.coerceIn(0f, 1f)) }
    }

    fun onVolumeChangedFinished() {
        val volume = _uiState.value.volume.toDouble()
        viewModelScope.launch { preferences.setVolume(volume) }
    }

    fun onNoiseKindChanged(kind: NoiseKind) {
        _uiState.update { state ->
            val noisePlaying = state.playingMode == ToneMode.WHITE_NOISE ||
                state.playingMode == ToneMode.PINK_NOISE
            state.copy(
                noiseKind = kind,
                // Si ya suena ruido, el cambio se aplica al bloque siguiente.
                playingMode = if (noisePlaying) {
                    if (kind == NoiseKind.PINK) ToneMode.PINK_NOISE else ToneMode.WHITE_NOISE
                } else {
                    state.playingMode
                },
            )
        }
    }

    fun onSweepStartChanged(raw: String) {
        val text = sanitizeDecimalInput(raw)
        _uiState.update { state -> state.copy(sweepStartText = text) }
        saveSweep()
    }

    fun onSweepEndChanged(raw: String) {
        val text = sanitizeDecimalInput(raw)
        _uiState.update { state -> state.copy(sweepEndText = text) }
        saveSweep()
    }

    fun onSweepDurationChanged(seconds: Int) {
        val safe = seconds.coerceIn(MIN_SWEEP_SECONDS, MAX_SWEEP_SECONDS)
        _uiState.update { state -> state.copy(sweepDurationSeconds = safe) }
        saveSweep()
    }

    fun onSweepLogarithmicChanged(logarithmic: Boolean) {
        _uiState.update { state -> state.copy(sweepLogarithmic = logarithmic) }
        saveSweep()
    }

    fun onSweepLoopChanged(loop: Boolean) {
        _uiState.update { state -> state.copy(sweepLoop = loop) }
        saveSweep()
    }

    fun onDismissFocusNotice() {
        _uiState.update { state -> state.copy(focusLost = false) }
    }

    /** La pantalla deja de estar visible: se para el audio y se libera el foco. */
    fun onScreenHidden() {
        stopPlayback(abandonFocus = true)
    }

    private fun startPlayback(mode: ToneMode) {
        if (!requestAudioFocus()) {
            _uiState.update { state -> state.copy(error = ToneError.FOCUS_DENIED) }
            return
        }

        _uiState.update { state ->
            state.copy(
                playingMode = mode,
                error = null,
                focusLost = false,
                sweepCurrentHz = if (mode == ToneMode.SWEEP) {
                    state.sweepConfig.startHz
                } else {
                    null
                },
            )
        }

        audioJob = viewModelScope.launch(Dispatchers.Default) {
            val engine = AudioOutput()
            if (!engine.open()) {
                _uiState.update { state ->
                    state.copy(playingMode = null, error = ToneError.AUDIO_OPEN_FAILED)
                }
                abandonAudioFocus()
                return@launch
            }

            val source = SignalSource()
            val buffer = ShortArray(AudioOutput.BLOCK_FRAMES)
            var lastPublished = 0L

            try {
                while (isActive) {
                    val result = source.render(buffer, audioSettings())
                    if (!engine.write(buffer)) {
                        _uiState.update { state ->
                            state.copy(
                                playingMode = null,
                                sweepCurrentHz = null,
                                error = ToneError.AUDIO_WRITE_FAILED,
                            )
                        }
                        abandonAudioFocus()
                        break
                    }

                    if (mode == ToneMode.SWEEP && result.sweepHz != null) {
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastPublished >= SWEEP_PUBLISH_MS) {
                            lastPublished = now
                            _uiState.update { state ->
                                state.copy(sweepCurrentHz = result.sweepHz)
                            }
                        }
                    }

                    if (result.finished) {
                        _uiState.update { state ->
                            state.copy(playingMode = null, sweepCurrentHz = null)
                        }
                        abandonAudioFocus()
                        break
                    }
                }
            } finally {
                engine.release()
            }
        }
    }

    private fun stopPlayback(abandonFocus: Boolean) {
        audioJob?.cancel()
        audioJob = null
        _uiState.update { state ->
            state.copy(playingMode = null, sweepCurrentHz = null)
        }
        if (abandonFocus) abandonAudioFocus()
    }

    private fun audioSettings(): AudioSettings {
        val state = _uiState.value
        return AudioSettings(
            mode = state.playingMode ?: ToneMode.TONE,
            frequency = state.frequency,
            volume = state.volume.toDouble(),
            sweep = state.sweepConfig,
        )
    }

    private fun requestAudioFocus(): Boolean {
        val manager = audioManager ?: return true
        abandonAudioFocus()

        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(audioAttributes)
            .setOnAudioFocusChangeListener { change -> onAudioFocusChanged(change) }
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

    private fun onAudioFocusChanged(change: Int) {
        if (change == AudioManager.AUDIOFOCUS_GAIN) return
        if (!_uiState.value.isPlaying) return
        stopPlayback(abandonFocus = change == AudioManager.AUDIOFOCUS_LOSS)
        _uiState.update { state -> state.copy(focusLost = true) }
    }

    private fun saveFrequency(frequency: Double) {
        viewModelScope.launch { preferences.setFrequency(frequency) }
    }

    private fun saveSweep() {
        val state = _uiState.value
        val config = state.sweepConfig
        viewModelScope.launch {
            preferences.setSweep(
                startHz = config.startHz,
                endHz = config.endHz,
                durationSeconds = state.sweepDurationSeconds,
                logarithmic = state.sweepLogarithmic,
                loop = state.sweepLoop,
            )
        }
    }

    override fun onCleared() {
        stopPlayback(abandonFocus = true)
        super.onCleared()
    }

    private companion object {
        const val SWEEP_PUBLISH_MS = 100L
    }
}
