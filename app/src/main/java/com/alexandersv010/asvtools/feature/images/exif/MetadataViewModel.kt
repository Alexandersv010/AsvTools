package com.alexandersv010.asvtools.feature.images.exif

import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.images.ImageFileNames
import com.alexandersv010.asvtools.feature.images.ImageFileStore
import com.alexandersv010.asvtools.feature.images.ImageLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Avisos de la pantalla de limpieza. */
enum class MetadataNotice {
    SAVED,
    SHARE_READY,
    SHARE_FAILED,
    FAILED,
    NO_IMAGE,
    LOAD_FAILED,
    PERMISSION_DENIED,
}

/** Copia generada, para enseñar el tamaño después. */
data class CleanedCopy(
    val fileName: String,
    val sizeBytes: Long,
)

/** Estado de «Limpiar metadatos». */
data class MetadataUiState(
    val isLoading: Boolean = false,
    val isWorking: Boolean = false,
    val hasImage: Boolean = false,
    val preview: ImageBitmap? = null,
    val snapshot: ExifSnapshot? = null,
    val selectedFields: Set<ExifField> = setOf(ExifField.LOCATION),
    val removeAll: Boolean = false,
    val cleaned: CleanedCopy? = null,
    val shareUri: Uri? = null,
    val notice: MetadataNotice? = null,
)

/**
 * ViewModel de «Limpiar metadatos».
 *
 * Carga la foto elegida (o la compartida por otra app), guarda qué grupos se
 * quitan y genera la copia en `Pictures/AsvTools` o en la caché de compartir.
 * La ubicación viene marcada por defecto.
 */
@HiltViewModel
class MetadataViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val loader: ImageLoader,
    private val cleaner: MetadataCleaner,
    private val fileStore: ImageFileStore,
) : ViewModel() {

    private val sharedImageUri: String =
        savedStateHandle.get<String>("sharedImageUri").orEmpty()

    private val mutableUiState = MutableStateFlow(MetadataUiState())
    val uiState: StateFlow<MetadataUiState> = mutableUiState.asStateFlow()

    private var sourceUri: Uri? = null

    init {
        if (sharedImageUri.isNotBlank()) {
            load(Uri.parse(sharedImageUri))
        }
    }

    /** Carga una imagen nueva y reinicia la selección de metadatos. */
    fun load(uri: Uri) {
        sourceUri = uri
        mutableUiState.update { state ->
            state.copy(isLoading = true, notice = null, cleaned = null, shareUri = null)
        }

        viewModelScope.launch {
            val loaded = loader.load(uri)
            if (loaded == null) {
                mutableUiState.update { state ->
                    state.copy(isLoading = false, notice = MetadataNotice.LOAD_FAILED)
                }
                return@launch
            }

            mutableUiState.update { state ->
                state.copy(
                    isLoading = false,
                    hasImage = true,
                    preview = loaded.preview?.asImageBitmap(),
                    snapshot = loaded.snapshot,
                    selectedFields = setOf(ExifField.LOCATION),
                    removeAll = false,
                    cleaned = null,
                    shareUri = null,
                )
            }
        }
    }

    /** Marca o desmarca un grupo de metadatos. */
    fun toggleField(field: ExifField) {
        if (mutableUiState.value.isWorking) return
        mutableUiState.update { state ->
            val next = if (field in state.selectedFields) {
                state.selectedFields - field
            } else {
                state.selectedFields + field
            }
            state.copy(selectedFields = next, cleaned = null, notice = null)
        }
    }

    /** «Quitar todo el EXIF» tiene prioridad sobre los grupos sueltos. */
    fun setRemoveAll(enabled: Boolean) {
        if (mutableUiState.value.isWorking) return
        mutableUiState.update { state ->
            state.copy(removeAll = enabled, cleaned = null, notice = null)
        }
    }

    /** Genera la copia y la guarda en Pictures/AsvTools. */
    fun save() = process(share = false)

    /** Genera la copia y la deja lista para compartir. */
    fun share() = process(share = true)

    fun onShareHandled() {
        mutableUiState.update { state -> state.copy(shareUri = null) }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }

    fun onPermissionDenied() {
        mutableUiState.update { state -> state.copy(notice = MetadataNotice.PERMISSION_DENIED) }
    }

    private fun process(share: Boolean) {
        val uri = sourceUri
        if (uri == null || !mutableUiState.value.hasImage) {
            mutableUiState.update { state -> state.copy(notice = MetadataNotice.NO_IMAGE) }
            return
        }
        if (mutableUiState.value.isWorking) return

        val state = mutableUiState.value
        mutableUiState.update { current -> current.copy(isWorking = true, notice = null) }

        viewModelScope.launch {
            val bytes = cleaner.clean(
                uri = uri,
                fields = state.selectedFields,
                removeAll = state.removeAll,
            )

            if (bytes == null) {
                mutableUiState.update { current ->
                    current.copy(isWorking = false, notice = MetadataNotice.FAILED)
                }
                return@launch
            }

            val fileName = ImageFileNames.cleanJpeg()
            val cleaned = CleanedCopy(fileName = fileName, sizeBytes = bytes.size.toLong())

            if (share) {
                val uriToShare = fileStore.cacheForShare(bytes, fileName, JPEG_MIME_TYPE)
                mutableUiState.update { current ->
                    current.copy(
                        isWorking = false,
                        cleaned = cleaned,
                        shareUri = uriToShare,
                        notice = if (uriToShare != null) {
                            MetadataNotice.SHARE_READY
                        } else {
                            MetadataNotice.SHARE_FAILED
                        },
                    )
                }
            } else {
                val saved = fileStore.saveToPictures(bytes, fileName, JPEG_MIME_TYPE)
                mutableUiState.update { current ->
                    current.copy(
                        isWorking = false,
                        cleaned = if (saved) cleaned else current.cleaned,
                        notice = if (saved) MetadataNotice.SAVED else MetadataNotice.FAILED,
                    )
                }
            }
        }
    }

    private companion object {
        const val JPEG_MIME_TYPE = "image/jpeg"
    }
}
