package com.alexandersv010.asvtools.feature.security.stego

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.images.ImageIo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Motivo por el que no se pudo leer un mensaje. */
enum class StegoReadError {
    NO_MESSAGE,
    UNSUPPORTED,
    CORRUPT,
    EMPTY,
    PASSWORD_REQUIRED,
    WRONG_PASSWORD,
    IMAGE_TOO_LARGE,
    LOAD_FAILED,
    INVALID_IMAGE,
}

/** Estado de la pantalla para leer un mensaje oculto. */
data class StegoReadUiState(
    val hasImage: Boolean = false,
    val preview: Bitmap? = null,
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isWorking: Boolean = false,
    val hasTried: Boolean = false,
    val result: String? = null,
    val encrypted: Boolean = false,
    val error: StegoReadError? = null,
)

/**
 * ViewModel de la esteganografía (leer).
 *
 * Carga la imagen elegida como ARGB_8888 y busca la cabecera y el mensaje en
 * los bits menos significativos. Si el mensaje está cifrado, prueba con la
 * contraseña escrita; no se guarda nada ni se sale a internet.
 */
@HiltViewModel
class StegoReadViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StegoReadUiState())
    val uiState: StateFlow<StegoReadUiState> = _uiState.asStateFlow()

    private var pickedUri: Uri? = null

    fun onImagePicked(uri: Uri) {
        pickedUri = uri
        _uiState.update { state ->
            state.copy(
                hasImage = true,
                preview = null,
                isWorking = true,
                hasTried = false,
                result = null,
                error = null,
                encrypted = false,
            )
        }

        viewModelScope.launch {
            val preview = withContext(Dispatchers.IO) {
                ImageIo.decodePreview(
                    context = context,
                    uri = uri,
                    maxPx = 1024,
                    orientation = ImageIo.readOrientation(context, uri),
                )
            }
            _uiState.update { state -> state.copy(preview = preview) }
            decodeInternal(uri, _uiState.value.password)
        }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { state -> state.copy(password = password) }
    }

    fun togglePasswordVisible() {
        _uiState.update { state -> state.copy(passwordVisible = !state.passwordVisible) }
    }

    fun read() {
        val uri = pickedUri ?: return
        if (_uiState.value.isWorking) return
        viewModelScope.launch {
            decodeInternal(uri, _uiState.value.password)
        }
    }

    private suspend fun decodeInternal(uri: Uri, password: String) {
        _uiState.update { state -> state.copy(isWorking = true, hasTried = true) }

        val outcome = withContext(Dispatchers.IO) {
            when (val loaded = StegoBitmap.load(context, uri)) {
                StegoBitmap.LoadResult.TooLarge -> ReadOutcome.Failure(StegoReadError.IMAGE_TOO_LARGE)
                StegoBitmap.LoadResult.Failed -> ReadOutcome.Failure(StegoReadError.LOAD_FAILED)
                is StegoBitmap.LoadResult.Success -> {
                    val image = loaded.image
                    val decoded = StegoCodec.decode(
                        pixels = image.pixels,
                        width = image.width,
                        height = image.height,
                        password = password.ifBlank { null },
                    )
                    when (decoded) {
                        is StegoDecodeResult.Success -> ReadOutcome.Success(
                            message = decoded.message,
                            encrypted = decoded.encrypted,
                        )

                        StegoDecodeResult.NoMessage -> ReadOutcome.Failure(StegoReadError.NO_MESSAGE)
                        StegoDecodeResult.UnsupportedVersion -> ReadOutcome.Failure(StegoReadError.UNSUPPORTED)
                        StegoDecodeResult.Corrupt -> ReadOutcome.Failure(StegoReadError.CORRUPT)
                        StegoDecodeResult.EmptyPayload -> ReadOutcome.Failure(StegoReadError.EMPTY)
                        StegoDecodeResult.PasswordRequired -> ReadOutcome.Failure(StegoReadError.PASSWORD_REQUIRED)
                        StegoDecodeResult.WrongPassword -> ReadOutcome.Failure(StegoReadError.WRONG_PASSWORD)
                        StegoDecodeResult.InvalidImage -> ReadOutcome.Failure(StegoReadError.INVALID_IMAGE)
                    }
                }
            }
        }

        _uiState.update { state ->
            when (outcome) {
                is ReadOutcome.Success -> state.copy(
                    isWorking = false,
                    result = outcome.message,
                    encrypted = outcome.encrypted,
                    error = null,
                )

                is ReadOutcome.Failure -> state.copy(
                    isWorking = false,
                    result = null,
                    encrypted = false,
                    error = outcome.error,
                )
            }
        }
    }

    private sealed interface ReadOutcome {
        data class Success(val message: String, val encrypted: Boolean) : ReadOutcome
        data class Failure(val error: StegoReadError) : ReadOutcome
    }
}
