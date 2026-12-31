package com.alexandersv010.asvtools.feature.security.stego

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.images.ImageFileNames
import com.alexandersv010.asvtools.feature.images.ImageFileStore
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

/** Aviso efímero de «Ocultar texto en una imagen». */
enum class StegoNotice {
    SAVED,
    FAILED,
    LOAD_FAILED,
    TOO_LARGE,
    EMPTY_MESSAGE,
    PASSWORD_REQUIRED,
    IMAGE_TOO_LARGE,
    MESSAGE_TOO_LONG,
    PERMISSION_DENIED,
}

/** Copia PNG ya guardada en Pictures/AsvTools. */
data class SavedStegoCopy(
    val fileName: String,
    val sizeBytes: Long,
)

/** Estado de la pantalla para ocultar un mensaje. */
data class StegoHideUiState(
    val hasImage: Boolean = false,
    val preview: Bitmap? = null,
    val width: Int = 0,
    val height: Int = 0,
    val message: String = "",
    val encrypt: Boolean = false,
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saved: SavedStegoCopy? = null,
    val notice: StegoNotice? = null,
) {
    val maxMessageBytes: Int
        get() = StegoCodec.maxMessageBytes(width, height, encrypt)

    val maxPayloadBytes: Int
        get() = StegoCodec.maxPayloadBytes(width, height)

    val payloadSize: Int
        get() = StegoCodec.payloadSizeFor(message, encrypt)

    /** Bytes UTF-8 del mensaje, sin contar la cabecera ni el cifrado. */
    val messageBytes: Int
        get() = message.toByteArray(Charsets.UTF_8).size

    val tooLarge: Boolean
        get() = hasImage && message.isNotEmpty() && messageBytes > maxMessageBytes

    val canSave: Boolean
        get() = hasImage &&
            message.isNotEmpty() &&
            !tooLarge &&
            message.length <= StegoCodec.MAX_MESSAGE_CHARS &&
            (!encrypt || password.isNotEmpty()) &&
            !isSaving &&
            !isLoading
}

/**
 * ViewModel de la esteganografía (ocultar).
 *
 * Carga la imagen elegida con el selector del sistema, calcula la capacidad,
 * valida que el texto quepa y guarda una copia PNG en Pictures/AsvTools. Si se
 * activa el cifrado, el mensaje se protege con PBKDF2 + AES-GCM antes de
 * esconderse en los píxeles.
 */
@HiltViewModel
class StegoHideViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileStore: ImageFileStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StegoHideUiState())
    val uiState: StateFlow<StegoHideUiState> = _uiState.asStateFlow()

    private var pickedUri: Uri? = null

    fun onImagePicked(uri: Uri) {
        pickedUri = uri
        _uiState.update { state ->
            state.copy(
                isLoading = true,
                notice = null,
                saved = null,
                preview = null,
                hasImage = false,
                width = 0,
                height = 0,
            )
        }

        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { StegoBitmap.load(context, uri) }
            val preview = withContext(Dispatchers.IO) {
                ImageIo.decodePreview(
                    context = context,
                    uri = uri,
                    maxPx = 1024,
                    orientation = ImageIo.readOrientation(context, uri),
                )
            }

            when (loaded) {
                is StegoBitmap.LoadResult.Success -> _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        hasImage = true,
                        preview = preview,
                        width = loaded.image.width,
                        height = loaded.image.height,
                        notice = null,
                    )
                }

                StegoBitmap.LoadResult.TooLarge -> _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        hasImage = false,
                        width = 0,
                        height = 0,
                        notice = StegoNotice.IMAGE_TOO_LARGE,
                    )
                }

                StegoBitmap.LoadResult.Failed -> _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        hasImage = false,
                        width = 0,
                        height = 0,
                        notice = StegoNotice.LOAD_FAILED,
                    )
                }
            }
        }
    }

    fun onMessageChanged(message: String) {
        _uiState.update { state ->
            state.copy(
                message = message.take(StegoCodec.MAX_MESSAGE_CHARS + 1),
                saved = null,
            )
        }
    }

    fun onEncryptChanged(enabled: Boolean) {
        _uiState.update { state -> state.copy(encrypt = enabled, saved = null) }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { state -> state.copy(password = password, saved = null) }
    }

    fun togglePasswordVisible() {
        _uiState.update { state -> state.copy(passwordVisible = !state.passwordVisible) }
    }

    fun onPermissionDenied() {
        _uiState.update { state -> state.copy(notice = StegoNotice.PERMISSION_DENIED) }
    }

    fun onNoticeShown() {
        _uiState.update { state -> state.copy(notice = null) }
    }

    /** Valida y guarda la copia PNG con el mensaje oculto. */
    fun save() {
        val state = _uiState.value
        val uri = pickedUri ?: return

        val validation = when {
            !state.hasImage -> return
            state.message.isEmpty() -> StegoNotice.EMPTY_MESSAGE
            state.message.length > StegoCodec.MAX_MESSAGE_CHARS -> StegoNotice.MESSAGE_TOO_LONG
            state.tooLarge -> StegoNotice.TOO_LARGE
            state.encrypt && state.password.isEmpty() -> StegoNotice.PASSWORD_REQUIRED
            else -> null
        }
        if (validation != null) {
            _uiState.update { current -> current.copy(notice = validation) }
            return
        }

        val message = state.message
        val password = if (state.encrypt) state.password else null
        _uiState.update { current -> current.copy(isSaving = true, notice = null, saved = null) }

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                val loaded = StegoBitmap.load(context, uri)
                val image = (loaded as? StegoBitmap.LoadResult.Success)?.image
                    ?: return@withContext SaveOutcome(notice = if (loaded == StegoBitmap.LoadResult.TooLarge) {
                        StegoNotice.IMAGE_TOO_LARGE
                    } else {
                        StegoNotice.LOAD_FAILED
                    })

                val encoded = StegoCodec.encode(
                    pixels = image.pixels,
                    width = image.width,
                    height = image.height,
                    message = message,
                    password = password,
                )

                val success = encoded as? StegoEncodeResult.Success
                    ?: return@withContext SaveOutcome(
                        notice = when (encoded) {
                            is StegoEncodeResult.TooLarge -> StegoNotice.TOO_LARGE
                            is StegoEncodeResult.EmptyMessage -> StegoNotice.EMPTY_MESSAGE
                            is StegoEncodeResult.MessageTooLong -> StegoNotice.MESSAGE_TOO_LONG
                            else -> StegoNotice.FAILED
                        },
                    )

                val bitmap = runCatching {
                    StegoBitmap.toBitmap(success.pixels, image.width, image.height)
                }.getOrNull() ?: return@withContext SaveOutcome(notice = StegoNotice.FAILED)

                val pngBytes = runCatching { StegoBitmap.compressPng(bitmap) }.getOrNull()
                bitmap.recycle()
                if (pngBytes == null) return@withContext SaveOutcome(notice = StegoNotice.FAILED)

                val fileName = ImageFileNames.withTimestamp(
                    prefix = ESTEGO_PREFIX,
                    extension = "png",
                    timestamp = System.currentTimeMillis(),
                )
                val saved = fileStore.saveToPictures(pngBytes, fileName, "image/png")
                if (saved) {
                    SaveOutcome(
                        notice = StegoNotice.SAVED,
                        saved = SavedStegoCopy(fileName, pngBytes.size.toLong()),
                    )
                } else {
                    SaveOutcome(notice = StegoNotice.FAILED)
                }
            }

            _uiState.update { current ->
                current.copy(
                    isSaving = false,
                    saved = outcome.saved,
                    notice = outcome.notice,
                )
            }
        }
    }

    private data class SaveOutcome(
        val notice: StegoNotice,
        val saved: SavedStegoCopy? = null,
    )

    private companion object {
        const val ESTEGO_PREFIX = "AsvTools-estego"
    }
}
