package com.alexandersv010.asvtools.feature.codes.barcode

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.codes.generator.QrImageSize
import com.alexandersv010.asvtools.feature.codes.generator.QrImageSizeRules
import com.alexandersv010.asvtools.feature.codes.generator.QrImageStore
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Aviso efímero tras guardar o compartir. */
enum class BarcodeNotice {
    SAVED,
    SAVE_FAILED,
    SHARE_FAILED,
    PERMISSION_DENIED,
}

/** Estado del generador de códigos de barras. */
data class BarcodeUiState(
    val type: BarcodeType = BarcodeType.CODE_128,
    val content: String = "",
    val showText: Boolean = true,
    val imageSize: QrImageSize = QrImageSize.MEDIUM,
    val customImageSizeText: String = "",
    val customImageSizePx: Int? = null,
    val validation: BarcodeError? = null,
    val encoded: String? = null,
    val notice: BarcodeNotice? = null,
    val isSaving: Boolean = false,
    val isSharing: Boolean = false,
    val shareUri: Uri? = null,
) {
    val imageSizePx: Int get() = customImageSizePx ?: imageSize.pixels

    val customImageSizeInvalid: Boolean
        get() = customImageSizeText.isNotBlank() && customImageSizePx == null
}

/** Genera el PNG de un código de barras y lo guarda o lo comparte. */
@HiltViewModel
class BarcodeGeneratorViewModel @Inject constructor(
    private val imageStore: QrImageStore,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(BarcodeUiState())
    val uiState: StateFlow<BarcodeUiState> = mutableUiState.asStateFlow()

    fun setType(type: BarcodeType) {
        mutableUiState.update { state ->
            state.copy(type = type, notice = null).withDerivedContent()
        }
    }

    fun setContent(value: String) {
        mutableUiState.update { state ->
            state.copy(content = value, notice = null).withDerivedContent()
        }
    }

    fun setShowText(show: Boolean) {
        mutableUiState.update { state -> state.copy(showText = show, notice = null) }
    }

    fun setImageSize(size: QrImageSize) {
        mutableUiState.update { state ->
            state.copy(
                imageSize = size,
                customImageSizeText = "",
                customImageSizePx = null,
                notice = null,
            )
        }
    }

    fun onCustomImageSizeChanged(raw: String) {
        val parsed = QrImageSizeRules.parse(raw)
        mutableUiState.update { state ->
            state.copy(customImageSizeText = raw, customImageSizePx = parsed, notice = null)
        }
    }

    fun savePng() {
        val state = mutableUiState.value
        val encoded = state.encoded ?: return
        if (state.isSaving || state.isSharing) return
        mutableUiState.update { current -> current.copy(isSaving = true, notice = null) }

        viewModelScope.launch {
            val fileName = fileName(state.type)
            val bitmap = render(encoded, state)
            if (bitmap == null) {
                mutableUiState.update { current ->
                    current.copy(isSaving = false, notice = BarcodeNotice.SAVE_FAILED)
                }
                return@launch
            }
            val saved = imageStore.saveToPictures(bitmap, fileName)
            bitmap.recycle()
            mutableUiState.update { current ->
                current.copy(
                    isSaving = false,
                    notice = if (saved) BarcodeNotice.SAVED else BarcodeNotice.SAVE_FAILED,
                )
            }
        }
    }

    fun share() {
        val state = mutableUiState.value
        val encoded = state.encoded ?: return
        if (state.isSaving || state.isSharing) return
        mutableUiState.update { current -> current.copy(isSharing = true, notice = null) }

        viewModelScope.launch {
            val fileName = fileName(state.type)
            val bitmap = render(encoded, state)
            if (bitmap == null) {
                mutableUiState.update { current ->
                    current.copy(isSharing = false, notice = BarcodeNotice.SHARE_FAILED)
                }
                return@launch
            }
            val uri = imageStore.cacheForShare(bitmap, fileName)
            bitmap.recycle()
            mutableUiState.update { current ->
                current.copy(
                    isSharing = false,
                    shareUri = uri,
                    notice = if (uri == null) BarcodeNotice.SHARE_FAILED else null,
                )
            }
        }
    }

    fun onShareHandled() {
        mutableUiState.update { state -> state.copy(shareUri = null) }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }

    fun onPermissionDenied() {
        mutableUiState.update { state -> state.copy(notice = BarcodeNotice.PERMISSION_DENIED) }
    }

    private suspend fun render(encoded: String, state: BarcodeUiState): Bitmap? =
        withContext(Dispatchers.Default) {
            runCatching {
                BarcodeEncoder.bitmap(
                    content = encoded,
                    type = state.type,
                    widthPx = state.imageSizePx,
                    caption = if (state.showText) encoded else null,
                )
            }.getOrNull()
        }

    private fun fileName(type: BarcodeType): String =
        "barcode_${type.name.lowercase(Locale.ROOT)}_${System.currentTimeMillis()}.png"

    private fun BarcodeUiState.withDerivedContent(): BarcodeUiState {
        if (content.isBlank()) return copy(validation = null, encoded = null)
        val validation = BarcodeRules.validate(type, content)
        return copy(
            validation = validation,
            encoded = if (validation == null) BarcodeRules.content(type, content) else null,
        )
    }
}
