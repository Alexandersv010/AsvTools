package com.alexandersv010.asvtools.feature.codes.history

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.local.entity.QrGeneratedEntity
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import com.alexandersv010.asvtools.data.repository.QrGeneratedRepository
import com.alexandersv010.asvtools.data.repository.QrScanRepository
import com.alexandersv010.asvtools.feature.codes.generator.QrContentBuilder
import com.alexandersv010.asvtools.feature.codes.generator.QrEncoder
import com.alexandersv010.asvtools.feature.codes.generator.QrErrorCorrection
import com.alexandersv010.asvtools.feature.codes.generator.QrImageStore
import com.alexandersv010.asvtools.feature.codes.scanner.QrContentType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado del historial de códigos: lecturas y generados. */
data class CodesHistoryUiState(
    val isLoading: Boolean = true,
    /** Lecturas que pasan el filtro actual. */
    val scans: List<QrScanEntity> = emptyList(),
    /** Tipos presentes en todo el historial, para pintar los filtros. */
    val availableTypes: List<QrContentType> = emptyList(),
    /** Total de lecturas guardadas, independiente del filtro. */
    val totalCount: Int = 0,
    val filter: QrContentType? = null,
    val generated: List<QrGeneratedEntity> = emptyList(),
    val isError: Boolean = false,
)

/** Preparación del PNG de un generado para volver a compartirlo. */
data class QrGeneratedShareState(
    val isPreparing: Boolean = false,
    val uri: Uri? = null,
    val hasError: Boolean = false,
)

/**
 * ViewModel del historial de códigos.
 *
 * Room emite las dos listas; el filtro solo se aplica a las lecturas. El CSV
 * sigue exportando todas las lecturas. Compartir un generado reconstruye su
 * PNG con el contenido y la corrección guardados.
 */
@HiltViewModel
class CodesHistoryViewModel @Inject constructor(
    private val repository: QrScanRepository,
    private val generatedRepository: QrGeneratedRepository,
    private val csvShareManager: CsvShareManager,
    private val imageStore: QrImageStore,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow<QrContentType?>(null)

    val uiState: StateFlow<CodesHistoryUiState> = combine(
        repository.observeScans(),
        generatedRepository.observeGenerated(),
        selectedFilter,
    ) { scans, generated, filter ->
        val availableTypes = QrContentType.entries.filter { type ->
            scans.any { scan -> scan.detectedType == type.name }
        }
        CodesHistoryUiState(
            isLoading = false,
            scans = scans.filter { scan ->
                filter == null || scan.detectedType == filter.name
            },
            availableTypes = availableTypes,
            totalCount = scans.size,
            filter = filter,
            generated = generated,
        )
    }.catch {
        emit(CodesHistoryUiState(isLoading = false, isError = true))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CodesHistoryUiState(),
    )

    private val mutableExportState = MutableStateFlow(CsvExportUiState())
    val exportState: StateFlow<CsvExportUiState> = mutableExportState.asStateFlow()

    private val mutableShareState = MutableStateFlow(QrGeneratedShareState())
    val shareState: StateFlow<QrGeneratedShareState> = mutableShareState.asStateFlow()

    fun onFilterSelected(filter: QrContentType?) {
        selectedFilter.value = filter
    }

    fun exportCsv() {
        if (mutableExportState.value.isExporting) return
        mutableExportState.value = CsvExportUiState(isExporting = true)

        viewModelScope.launch {
            val scans = try {
                repository.observeScans().first()
            } catch (_: Exception) {
                mutableExportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            if (scans.isEmpty()) {
                mutableExportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            val uri = csvShareManager.writeCsv(
                prefix = "codigos",
                header = QrCsv.header,
                rows = QrCsv.rows(scans),
            )
            mutableExportState.value = CsvExportUiState(
                exportUri = uri,
                hasError = uri == null,
            )
        }
    }

    fun onExportHandled() {
        mutableExportState.value = CsvExportUiState()
    }

    fun deleteAll() {
        viewModelScope.launch {
            runCatching { repository.deleteAll() }
        }
    }

    fun deleteGenerated(generatedId: Long) {
        viewModelScope.launch {
            runCatching { generatedRepository.deleteById(generatedId) }
        }
    }

    fun shareGenerated(entity: QrGeneratedEntity) {
        if (mutableShareState.value.isPreparing) return
        mutableShareState.value = QrGeneratedShareState(isPreparing = true)

        viewModelScope.launch {
            val level = runCatching { QrErrorCorrection.valueOf(entity.errorCorrection) }
                .getOrDefault(QrErrorCorrection.M)

            val bitmap = withContext(Dispatchers.Default) {
                runCatching { QrEncoder.bitmap(entity.value, level, SHARE_SIZE_PX) }.getOrNull()
            }
            if (bitmap == null) {
                mutableShareState.value = QrGeneratedShareState(hasError = true)
                return@launch
            }

            val uri = imageStore.cacheForShare(
                bitmap,
                QrContentBuilder.fileName(entity.label, entity.timestamp),
            )
            bitmap.recycle()
            mutableShareState.value = QrGeneratedShareState(
                uri = uri,
                hasError = uri == null,
            )
        }
    }

    fun onShareHandled() {
        mutableShareState.value = QrGeneratedShareState()
    }

    private companion object {
        const val SHARE_SIZE_PX = 1024
    }
}
