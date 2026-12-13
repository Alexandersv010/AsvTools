package com.alexandersv010.asvtools.feature.networktools.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la vista previa del informe. */
data class NetworkReportUiState(
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val data: NetworkReportData? = null,
    val title: String = "",
    val sections: ReportSections = ReportSections(),
    val isGenerating: Boolean = false,
    val generated: GeneratedReport? = null,
    val generateFailed: Boolean = false,
    val lastFilePath: String? = null,
) {
    /** Título del encabezado; vacío usa «Informe de red». */
    val displayTitle: String get() = title.trim().ifBlank { DEFAULT_TITLE }

    /** Lo que verá el PDF, exactamente igual que la vista previa. */
    val entries: List<ReportEntry>
        get() = data?.let { current ->
            NetworkReportText.entries(current.copy(title = displayTitle), sections)
        }.orEmpty()

    companion object {
        const val DEFAULT_TITLE = "Informe de red"
    }
}

/**
 * ViewModel del informe de red.
 *
 * Reúne los datos una vez al abrir, deja elegir el título y las secciones, y
 * escribe el PDF en la caché al pulsar «Crear informe». Compartir lo hace la
 * pantalla con el selector de Android.
 */
@HiltViewModel
class NetworkReportViewModel @Inject constructor(
    private val dataProvider: NetworkReportDataProvider,
    private val pdfWriter: NetworkReportPdfWriter,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NetworkReportUiState())
    val uiState: StateFlow<NetworkReportUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /** Vuelve a leer la red y los datos guardados. */
    fun load() {
        if (_uiState.value.isGenerating) return
        _uiState.update { state -> state.copy(isLoading = true, isError = false) }

        viewModelScope.launch {
            val data = try {
                dataProvider.collect(title = "")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }

            _uiState.update { state ->
                if (data == null) {
                    state.copy(isLoading = false, isError = true)
                } else {
                    state.copy(isLoading = false, isError = false, data = data)
                }
            }
        }
    }

    fun onTitleChange(title: String) {
        _uiState.update { state -> state.copy(title = title.take(60)) }
    }

    /** Quita o pone una sección en el PDF. */
    fun onSectionToggled(section: ReportSection) {
        _uiState.update { state ->
            val sections = state.sections
            state.copy(
                sections = when (section) {
                    ReportSection.DEVICES ->
                        sections.copy(devices = !sections.devices)
                    ReportSection.PORTS -> sections.copy(ports = !sections.ports)
                    ReportSection.DNS -> sections.copy(dns = !sections.dns)
                    ReportSection.SPEED -> sections.copy(speed = !sections.speed)
                },
            )
        }
    }

    /** Escribe el PDF con lo que hay en la vista previa. */
    fun generatePdf() {
        val state = _uiState.value
        if (state.isGenerating || state.data == null) return

        _uiState.update { current -> current.copy(isGenerating = true, generateFailed = false) }

        viewModelScope.launch {
            val report = pdfWriter.write(
                entries = state.entries,
                title = state.displayTitle,
            )

            _uiState.update { current ->
                current.copy(
                    isGenerating = false,
                    generated = report,
                    generateFailed = report == null,
                    lastFilePath = report?.filePath ?: current.lastFilePath,
                )
            }
        }
    }

    /** La pantalla ya abrió el selector de compartir. */
    fun onShareHandled() {
        _uiState.update { state -> state.copy(generated = null) }
    }

    /** Borra el último PDF de la caché. */
    fun deleteLastReport() {
        val path = _uiState.value.lastFilePath ?: return
        viewModelScope.launch {
            pdfWriter.delete(path)
            _uiState.update { state -> state.copy(lastFilePath = null) }
        }
    }

    fun onGenerateErrorShown() {
        _uiState.update { state -> state.copy(generateFailed = false) }
    }
}
