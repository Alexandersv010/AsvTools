package com.alexandersv010.asvtools.feature.codes.generator

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.QrGeneratedEntity
import com.alexandersv010.asvtools.data.repository.QrGeneratedRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del generador de QR.
 *
 * Mantiene el borrador, valida y calcula el contenido exacto en cada cambio.
 * Guardar y compartir generan el PNG en IO, lo escriben en Pictures/AsvTools o
 * en la caché del FileProvider y registran el código en el historial.
 */
@HiltViewModel
class QrGeneratorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: QrGeneratedRepository,
    private val imageStore: QrImageStore,
) : ViewModel() {

    private val generatedId: Long = savedStateHandle.get<Long>("generatedId") ?: -1L

    private val mutableUiState = MutableStateFlow(QrGeneratorUiState())
    val uiState: StateFlow<QrGeneratorUiState> = mutableUiState.asStateFlow()

    init {
        refresh()
        if (generatedId >= 0) loadGenerated(generatedId)
    }

    fun updateDraft(draft: QrDraft) {
        if (mutableUiState.value.isSaving || mutableUiState.value.isSharing) return
        mutableUiState.update { state ->
            state.copy(draft = draft, validation = null, notice = null)
        }
        refresh()
    }

    fun setErrorCorrection(level: QrErrorCorrection) {
        mutableUiState.update { state -> state.copy(errorCorrection = level, notice = null) }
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
        val payload = state.payload ?: return
        if (state.isSaving) return

        mutableUiState.update { current -> current.copy(isSaving = true, notice = null) }
        viewModelScope.launch {
            val fileName = QrContentBuilder.fileName(state.label)
            val bitmap = render(payload, state.errorCorrection, state.imageSizePx)
            if (bitmap == null) {
                mutableUiState.update { current ->
                    current.copy(isSaving = false, notice = QrGeneratorNotice.TOO_LARGE)
                }
                return@launch
            }

            val saved = imageStore.saveToPictures(bitmap, fileName)
            bitmap.recycle()

            if (saved) {
                saveHistory(payload, state)
                mutableUiState.update { current ->
                    current.copy(isSaving = false, notice = QrGeneratorNotice.SAVED)
                }
            } else {
                mutableUiState.update { current ->
                    current.copy(isSaving = false, notice = QrGeneratorNotice.SAVE_FAILED)
                }
            }
        }
    }

    fun share() {
        val state = mutableUiState.value
        val payload = state.payload ?: return
        if (state.isSharing) return

        mutableUiState.update { current -> current.copy(isSharing = true, notice = null) }
        viewModelScope.launch {
            val fileName = QrContentBuilder.fileName(state.label)
            val bitmap = render(payload, state.errorCorrection, state.imageSizePx)
            if (bitmap == null) {
                mutableUiState.update { current ->
                    current.copy(isSharing = false, notice = QrGeneratorNotice.TOO_LARGE)
                }
                return@launch
            }

            val uri = imageStore.cacheForShare(bitmap, fileName)
            bitmap.recycle()

            if (uri != null) {
                saveHistory(payload, state)
                mutableUiState.update { current ->
                    current.copy(
                        isSharing = false,
                        shareUri = uri,
                        notice = QrGeneratorNotice.SHARED,
                    )
                }
            } else {
                mutableUiState.update { current ->
                    current.copy(isSharing = false, notice = QrGeneratorNotice.SHARE_FAILED)
                }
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
        mutableUiState.update { state -> state.copy(notice = QrGeneratorNotice.PERMISSION_DENIED) }
    }

    private fun loadGenerated(id: Long) {
        viewModelScope.launch {
            val entity = runCatching { repository.getById(id) }.getOrNull() ?: return@launch
            val level = runCatching { QrErrorCorrection.valueOf(entity.errorCorrection) }
                .getOrDefault(QrErrorCorrection.M)

            mutableUiState.update { state ->
                state.copy(
                    draft = QrDraftParser.draftFrom(entity.type, entity.value),
                    errorCorrection = level,
                    fromHistory = true,
                    notice = null,
                )
            }
            refresh()
        }
    }

    private fun refresh() {
        val draft = mutableUiState.value.draft
        val validation = QrDraftValidator.validate(draft)
        val payload = if (validation == null) {
            runCatching { QrContentBuilder.payload(draft) }.getOrNull()
        } else {
            null
        }

        mutableUiState.update { state ->
            state.copy(
                validation = validation,
                payload = payload,
                label = QrContentBuilder.label(draft),
            )
        }
    }

    private fun saveHistory(payload: String, state: QrGeneratorUiState) {
        viewModelScope.launch {
            runCatching {
                repository.save(
                    QrGeneratedEntity(
                        timestamp = System.currentTimeMillis(),
                        type = state.draft.type.name,
                        label = state.label,
                        value = payload,
                        errorCorrection = state.errorCorrection.name,
                    ),
                )
            }
        }
    }

    private suspend fun render(
        payload: String,
        level: QrErrorCorrection,
        sizePx: Int,
    ): Bitmap? = withContext(Dispatchers.Default) {
        runCatching { QrEncoder.bitmap(payload, level, sizePx) }.getOrNull()
    }
}
