package com.alexandersv010.asvtools.feature.utilities.alarm

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.codes.generator.QrImageStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la pantalla de la alarma con reto. */
data class AlarmUiState(
    val loaded: Boolean = false,
    val stored: AlarmConfig = AlarmConfig(),
    val error: AlarmFormError? = null,
    val notice: AlarmNotice? = null,
    val challengeFailed: Boolean = false,
)

/**
 * ViewModel de la alarma con QR o frase.
 *
 * Guarda la configuración en DataStore, programa la hora con AlarmManager y
 * comprueba el código o la frase para quitar la alarma. Mientras suena llama
 * al servicio en primer plano, que es quien mantiene el sonido.
 */
@HiltViewModel
class AlarmChallengeViewModel @Inject constructor(
    private val preferences: AlarmPreferences,
    private val scheduler: AlarmScheduler,
    private val imageStore: QrImageStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlarmUiState())
    val uiState: StateFlow<AlarmUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val first = preferences.config.first()
            val prepared = if (first.codeText.isBlank()) {
                first.copy(codeText = AlarmChallengeMath.generateCode())
            } else {
                first
            }
            if (prepared != first) preferences.saveConfig(prepared)
            _uiState.update { state -> state.copy(loaded = true, stored = prepared) }
            preferences.config.collect { stored ->
                _uiState.update { state -> state.copy(loaded = true, stored = stored) }
            }
        }
    }

    /** Guarda el formulario y programa la alarma o el temporizador. */
    fun schedule(form: AlarmConfig) {
        val validation = AlarmChallengeMath.validate(form)
        if (validation != null) {
            _uiState.update { state -> state.copy(error = validation, notice = null) }
            return
        }
        val now = System.currentTimeMillis()
        val trigger = AlarmChallengeMath.nextTriggerAt(form, now)
        if (trigger == null) {
            _uiState.update { state -> state.copy(error = AlarmFormError.INVALID_TIME) }
            return
        }
        val prepared = form.copy(
            label = AlarmChallengeMath.normalizeLabel(form.label),
            codeText = form.codeText.trim(),
            phrase = form.phrase.trim(),
            triggerAtMillis = trigger,
            scheduled = true,
            ringing = false,
        )
        viewModelScope.launch {
            preferences.saveConfig(prepared)
            scheduler.schedule(trigger)
            _uiState.update { state ->
                state.copy(
                    error = null,
                    challengeFailed = false,
                    notice = AlarmNotice.SCHEDULED,
                )
            }
        }
    }

    /** Cancela la alarma programada; no se puede cancelar mientras suena. */
    fun cancel() {
        if (_uiState.value.stored.ringing) return
        scheduler.cancel()
        viewModelScope.launch {
            preferences.markCancelled()
            _uiState.update { state ->
                state.copy(
                    error = null,
                    challengeFailed = false,
                    notice = AlarmNotice.CANCELLED,
                )
            }
        }
    }

    /** Código nuevo para reescoger el reto. */
    fun generateNewCode(): String = AlarmChallengeMath.generateCode()

    /** Comprueba el código escaneado; si coincide, para la alarma. */
    fun verifyCode(scanned: String): Boolean {
        val stored = _uiState.value.stored
        if (AlarmChallengeMath.matchesChallenge(stored, scannedCode = scanned)) {
            completeChallenge()
            return true
        }
        _uiState.update { state -> state.copy(challengeFailed = true) }
        return false
    }

    /** Comprueba la frase escrita; si coincide, para la alarma. */
    fun verifyPhrase(input: String): Boolean {
        val stored = _uiState.value.stored
        if (AlarmChallengeMath.matchesChallenge(stored, phraseInput = input)) {
            completeChallenge()
            return true
        }
        _uiState.update { state -> state.copy(challengeFailed = true) }
        return false
    }

    fun clearChallengeError() {
        if (_uiState.value.challengeFailed) {
            _uiState.update { state -> state.copy(challengeFailed = false) }
        }
    }

    private fun completeChallenge() {
        AlarmRingService.stop(context)
        scheduler.cancel()
        viewModelScope.launch {
            preferences.markCancelled()
            _uiState.update { state ->
                state.copy(
                    challengeFailed = false,
                    notice = AlarmNotice.STOPPED,
                )
            }
        }
    }

    fun dismissError() {
        _uiState.update { state -> state.copy(error = null) }
    }

    fun onNoticeShown() {
        _uiState.update { state -> state.copy(notice = null) }
    }

    val needsLegacyStoragePermission: Boolean
        get() = imageStore.needsLegacyStoragePermission

    suspend fun saveImage(bitmap: Bitmap, fileName: String): Boolean {
        val saved = imageStore.saveToPictures(bitmap, fileName)
        _uiState.update { state ->
            state.copy(
                notice = if (saved) AlarmNotice.CODE_SAVED else AlarmNotice.CODE_SAVE_ERROR,
            )
        }
        return saved
    }

    suspend fun shareImage(bitmap: Bitmap, fileName: String): Uri? =
        imageStore.cacheForShare(bitmap, fileName)
}
