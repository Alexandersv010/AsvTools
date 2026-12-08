package com.alexandersv010.asvtools.feature.images.resize

import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.images.ImageFileNames
import com.alexandersv010.asvtools.feature.images.ImageFileStore
import com.alexandersv010.asvtools.feature.images.ImageLoader
import com.alexandersv010.asvtools.feature.images.exif.ExifSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Avisos de «Redimensionar y comprimir». */
enum class CompressNotice {
    SAVED,
    SHARE_READY,
    SHARE_FAILED,
    FAILED,
    NO_IMAGE,
    LOAD_FAILED,
    PREVIEW_FAILED,
    PERMISSION_DENIED,
}

/** Copia guardada, para enseñar nombre y peso. */
data class SavedCopy(
    val fileName: String,
    val sizeBytes: Long,
)

/** Estado de «Redimensionar y comprimir». */
data class CompressUiState(
    val isLoading: Boolean = false,
    val isWorking: Boolean = false,
    val isPreviewing: Boolean = false,
    val hasImage: Boolean = false,
    val preview: ImageBitmap? = null,
    val snapshot: ExifSnapshot? = null,
    val settings: CompressSettings = CompressSettings(),
    val formats: List<OutputFormat> = emptyList(),
    val maxWidthText: String = "1080",
    val widthText: String = "",
    val heightText: String = "",
    val resultThumbnail: ImageBitmap? = null,
    val resultSizeBytes: Long? = null,
    val resultWidth: Int = 0,
    val resultHeight: Int = 0,
    val saved: SavedCopy? = null,
    val shareUri: Uri? = null,
    val notice: CompressNotice? = null,
)

/**
 * ViewModel de «Redimensionar y comprimir».
 *
 * Cada cambio de tamaño, formato o calidad relanza (con un pequeño retardo) el
 * cálculo en memoria del resultado: miniatura, dimensiones y peso real. El
 * guardado repite el mismo proceso y escribe la copia con nombre nuevo.
 */
@HiltViewModel
class CompressViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val loader: ImageLoader,
    private val compressor: ImageCompressor,
    private val fileStore: ImageFileStore,
) : ViewModel() {

    private val sharedImageUri: String =
        savedStateHandle.get<String>("sharedImageUri").orEmpty()

    private val mutableUiState = MutableStateFlow(
        CompressUiState(
            formats = OutputFormat.availableOn(Build.VERSION.SDK_INT),
        ),
    )
    val uiState: StateFlow<CompressUiState> = mutableUiState.asStateFlow()

    private var sourceUri: Uri? = null
    private var previewJob: Job? = null

    init {
        if (sharedImageUri.isNotBlank()) {
            load(Uri.parse(sharedImageUri))
        }
    }

    /** Carga la foto y prepara una vista previa con los ajustes actuales. */
    fun load(uri: Uri) {
        sourceUri = uri
        previewJob?.cancel()
        mutableUiState.update { state ->
            state.copy(isLoading = true, notice = null, saved = null, shareUri = null)
        }

        viewModelScope.launch {
            val loaded = loader.load(uri, previewMaxPx = 900)
            if (loaded == null) {
                mutableUiState.update { state ->
                    state.copy(isLoading = false, notice = CompressNotice.LOAD_FAILED)
                }
                return@launch
            }

            val snapshot = loaded.snapshot
            val oriented = ResizeMath.applyOrientation(
                ImageDimensions(snapshot.width, snapshot.height),
                snapshot.orientation,
            )

            mutableUiState.update { state ->
                state.copy(
                    isLoading = false,
                    hasImage = true,
                    preview = loaded.preview?.asImageBitmap(),
                    snapshot = snapshot,
                    settings = state.settings.copy(
                        targetWidth = oriented.width,
                        targetHeight = oriented.height,
                        maxWidth = state.settings.maxWidth.coerceAtMost(oriented.width),
                    ),
                    maxWidthText = state.settings.maxWidth.coerceAtMost(oriented.width).toString(),
                    widthText = oriented.width.toString(),
                    heightText = oriented.height.toString(),
                    resultThumbnail = null,
                    resultSizeBytes = null,
                )
            }
            schedulePreview(immediate = true)
        }
    }

    fun setMode(mode: SizeMode) {
        updateSettings { settings -> settings.copy(mode = mode) }
    }

    fun setPercent(percent: Int) {
        updateSettings { settings -> settings.copy(percent = percent.coerceIn(1, 100)) }
    }

    fun setMaxWidth(text: String) {
        val sanitized = sanitizeNumber(text)
        val value = sanitized.toIntOrNull()?.coerceIn(1, 20_000) ?: return
        mutableUiState.update { state ->
            state.copy(
                maxWidthText = sanitized,
                settings = state.settings.copy(maxWidth = value),
                saved = null,
            )
        }
        schedulePreview()
    }

    fun setWidth(text: String) {
        val sanitized = sanitizeNumber(text)
        val value = sanitized.toIntOrNull()?.coerceIn(1, 20_000) ?: return
        mutableUiState.update { state ->
            val next = state.settings.copy(targetWidth = value)
            state.copy(
                widthText = sanitized,
                heightText = if (next.keepAspect) {
                    ResizeMath.heightForWidth(sourceDimensions(), value).toString()
                } else {
                    state.heightText
                },
                settings = if (next.keepAspect) {
                    next.copy(
                        targetHeight = ResizeMath.heightForWidth(sourceDimensions(), value),
                    )
                } else {
                    next
                },
                saved = null,
            )
        }
        schedulePreview()
    }

    fun setHeight(text: String) {
        val sanitized = sanitizeNumber(text)
        val value = sanitized.toIntOrNull()?.coerceIn(1, 20_000) ?: return
        mutableUiState.update { state ->
            state.copy(
                heightText = sanitized,
                settings = state.settings.copy(targetHeight = value),
                saved = null,
            )
        }
        schedulePreview()
    }

    fun setKeepAspect(keep: Boolean) {
        mutableUiState.update { state ->
            val settings = state.settings.copy(keepAspect = keep)
            state.copy(
                settings = settings,
                heightText = if (keep) {
                    ResizeMath.heightForWidth(sourceDimensions(), settings.targetWidth).toString()
                } else {
                    state.heightText
                },
                saved = null,
            )
        }
        if (keep) {
            mutableUiState.update { state ->
                state.copy(
                    settings = state.settings.copy(
                        targetHeight = ResizeMath.heightForWidth(
                            sourceDimensions(),
                            state.settings.targetWidth,
                        ),
                    ),
                )
            }
        }
        schedulePreview()
    }

    fun setFormat(format: OutputFormat) {
        if (!format.isAvailableOn(Build.VERSION.SDK_INT)) return
        updateSettings { settings -> settings.copy(format = format) }
    }

    fun setQuality(quality: Int) {
        updateSettings { settings -> settings.copy(quality = quality.coerceIn(40, 100)) }
    }

    fun setStripMetadata(strip: Boolean) {
        updateSettings { settings -> settings.copy(stripMetadata = strip) }
    }

    /** Guarda la copia en Pictures/AsvTools, con nombre nuevo. */
    fun save() = process(share = false)

    /** Deja la copia en la caché y la comparte con el FileProvider. */
    fun share() = process(share = true)

    fun onShareHandled() {
        mutableUiState.update { state -> state.copy(shareUri = null) }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }

    fun onPermissionDenied() {
        mutableUiState.update { state -> state.copy(notice = CompressNotice.PERMISSION_DENIED) }
    }

    private fun process(share: Boolean) {
        val uri = sourceUri
        if (uri == null || !mutableUiState.value.hasImage) {
            mutableUiState.update { state -> state.copy(notice = CompressNotice.NO_IMAGE) }
            return
        }
        if (mutableUiState.value.isWorking) return

        val settings = mutableUiState.value.settings
        mutableUiState.update { current -> current.copy(isWorking = true, notice = null) }

        viewModelScope.launch {
            val rendered = compressor.prepareForSave(uri, settings)
            if (rendered == null) {
                mutableUiState.update { current ->
                    current.copy(isWorking = false, notice = CompressNotice.FAILED)
                }
                return@launch
            }

            val fileName = ImageFileNames.compressed(settings.format.extension)
            val saved = SavedCopy(fileName = fileName, sizeBytes = rendered.sizeBytes)

            if (share) {
                val uriToShare = fileStore.cacheForShare(
                    bytes = rendered.bytes,
                    fileName = fileName,
                    mimeType = settings.format.mimeType,
                )
                mutableUiState.update { current ->
                    current.copy(
                        isWorking = false,
                        saved = saved,
                        shareUri = uriToShare,
                        notice = if (uriToShare != null) {
                            CompressNotice.SHARE_READY
                        } else {
                            CompressNotice.SHARE_FAILED
                        },
                    )
                }
            } else {
                val written = fileStore.saveToPictures(
                    bytes = rendered.bytes,
                    fileName = fileName,
                    mimeType = settings.format.mimeType,
                )
                mutableUiState.update { current ->
                    current.copy(
                        isWorking = false,
                        saved = if (written) saved else current.saved,
                        notice = if (written) CompressNotice.SAVED else CompressNotice.FAILED,
                    )
                }
            }
        }
    }

    private fun updateSettings(transform: (CompressSettings) -> CompressSettings) {
        if (mutableUiState.value.isWorking) return
        mutableUiState.update { state ->
            state.copy(settings = transform(state.settings), saved = null, notice = null)
        }
        schedulePreview()
    }

    private fun sourceDimensions(): ImageDimensions {
        val snapshot = mutableUiState.value.snapshot ?: return ImageDimensions(1, 1)
        return ResizeMath.applyOrientation(
            ImageDimensions(snapshot.width, snapshot.height),
            snapshot.orientation,
        )
    }

    /** Relanza el cálculo del resultado; descarta el anterior si sigue vivo. */
    private fun schedulePreview(immediate: Boolean = false) {
        val uri = sourceUri ?: return
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            if (!immediate) delay(PREVIEW_DEBOUNCE_MS)
            mutableUiState.update { state -> state.copy(isPreviewing = true) }

            val settings = mutableUiState.value.settings
            val rendered = compressor.render(uri, settings)
            if (rendered == null) {
                mutableUiState.update { state ->
                    state.copy(isPreviewing = false, notice = CompressNotice.PREVIEW_FAILED)
                }
                return@launch
            }

            mutableUiState.update { state ->
                state.copy(
                    isPreviewing = false,
                    resultThumbnail = rendered.thumbnail?.asImageBitmap(),
                    resultSizeBytes = rendered.sizeBytes,
                    resultWidth = rendered.width,
                    resultHeight = rendered.height,
                )
            }
        }
    }

    private fun sanitizeNumber(text: String): String =
        text.filter { character -> character.isDigit() }.take(5)

    private companion object {
        const val PREVIEW_DEBOUNCE_MS = 300L
    }
}
