package com.alexandersv010.asvtools.feature.printers.gcode

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.PrinterKeyResult
import com.alexandersv010.asvtools.data.repository.PrinterRepository
import com.alexandersv010.asvtools.feature.printers.PrinterApiClient
import com.alexandersv010.asvtools.feature.printers.PrinterApiException
import com.alexandersv010.asvtools.feature.printers.PrinterFailure
import com.alexandersv010.asvtools.feature.printers.PrinterGcodeFile
import com.alexandersv010.asvtools.feature.printers.PrinterPreferences
import com.alexandersv010.asvtools.feature.printers.PrinterProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** De dónde sale el G-code analizado: del móvil o de una impresora guardada. */
sealed interface GcodeSource {
    data class Phone(val uri: Uri, val displayName: String, val sizeBytes: Long?) : GcodeSource
    data class Printer(
        val profile: PrinterProfile,
        val path: String,
        val displayName: String,
        val sizeBytes: Long?,
    ) : GcodeSource
}

data class GcodeAnalyzerUiState(
    val material: FilamentMaterial = FilamentMaterial.PLA,
    val diameterMm: Double = PrinterPreferences.DEFAULT_DIAMETER,
    val volume: PrinterVolume = PrinterVolume(),
    val checkVolume: Boolean = true,
    val analyzing: Boolean = false,
    val analysis: GcodeAnalysis? = null,
    val gcodeError: GcodeError? = null,
    val printerError: PrinterFailure? = null,
    val printers: List<PrinterProfile> = emptyList(),
    val showSettings: Boolean = false,
    val showPrinterPicker: Boolean = false,
    val filesPrinter: PrinterProfile? = null,
    val loadingFiles: Boolean = false,
    val files: List<PrinterGcodeFile> = emptyList(),
    val filesError: PrinterFailure? = null,
)

@HiltViewModel
class GcodeAnalyzerViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val preferences: PrinterPreferences,
    private val repository: PrinterRepository,
    private val apiClient: PrinterApiClient,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GcodeAnalyzerUiState())
    val uiState = _uiState.asStateFlow()

    private var lastSource: GcodeSource? = null
    private var analyzeJob: Job? = null
    private var filesJob: Job? = null

    init {
        viewModelScope.launch {
            preferences.analyzerMaterial.collect { value ->
                _uiState.update { state -> state.copy(material = value) }
            }
        }
        viewModelScope.launch {
            preferences.analyzerDiameter.collect { value ->
                _uiState.update { state -> state.copy(diameterMm = value) }
            }
        }
        viewModelScope.launch {
            preferences.analyzerVolume.collect { value ->
                _uiState.update { state -> state.copy(volume = value) }
            }
        }
        viewModelScope.launch {
            preferences.analyzerVolumeCheck.collect { value ->
                _uiState.update { state -> state.copy(checkVolume = value) }
            }
        }
        viewModelScope.launch {
            repository.observePrinters().collect { list ->
                _uiState.update { state -> state.copy(printers = list) }
            }
        }
    }

    fun onFilePicked(uri: Uri) {
        viewModelScope.launch {
            val source = withContext(Dispatchers.IO) {
                resolveDocument(uri)
            }
            lastSource = source
            runAnalysis(source)
        }
    }

    fun openPrinterPicker() {
        _uiState.update { state -> state.copy(showPrinterPicker = true) }
    }

    fun dismissPrinterPicker() {
        _uiState.update { state -> state.copy(showPrinterPicker = false) }
    }

    fun choosePrinter(printer: PrinterProfile) {
        _uiState.update { state ->
            state.copy(
                showPrinterPicker = false,
                filesPrinter = printer,
                loadingFiles = true,
                files = emptyList(),
                filesError = null,
            )
        }
        filesJob?.cancel()
        filesJob = viewModelScope.launch {
            try {
                val key = loadKey(printer.id)
                val files = apiClient.listGcodeFiles(printer, key)
                _uiState.update { state -> state.copy(loadingFiles = false, files = files) }
            } catch (e: CancellationException) {
                _uiState.update { state -> state.copy(loadingFiles = false) }
                throw e
            } catch (e: PrinterApiException) {
                _uiState.update { state ->
                    state.copy(loadingFiles = false, filesError = e.failure)
                }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(loadingFiles = false, filesError = PrinterFailure.UNREACHABLE)
                }
            }
        }
    }

    fun dismissFiles() {
        filesJob?.cancel()
        filesJob = null
        _uiState.update { state ->
            state.copy(filesPrinter = null, loadingFiles = false, files = emptyList(), filesError = null)
        }
    }

    fun analyzePrinterFile(file: PrinterGcodeFile) {
        val printer = _uiState.value.filesPrinter ?: return
        _uiState.update { state ->
            state.copy(filesPrinter = null, files = emptyList(), filesError = null)
        }
        val source = GcodeSource.Printer(printer, file.path, file.displayName, file.sizeBytes)
        lastSource = source
        runAnalysis(source)
    }

    fun showSettings(show: Boolean) {
        _uiState.update { state -> state.copy(showSettings = show) }
    }

    fun setMaterial(material: FilamentMaterial) {
        _uiState.update { state -> state.copy(material = material) }
        viewModelScope.launch { preferences.setAnalyzerMaterial(material) }
        reanalyze()
    }

    fun setDiameter(diameterMm: Double) {
        _uiState.update { state -> state.copy(diameterMm = diameterMm) }
        viewModelScope.launch { preferences.setAnalyzerDiameter(diameterMm) }
        reanalyze()
    }

    fun saveVolume(xMm: Double, yMm: Double, zMm: Double, checkVolume: Boolean) {
        val volume = PrinterVolume(xMm = xMm, yMm = yMm, zMm = zMm)
        _uiState.update { state -> state.copy(volume = volume, checkVolume = checkVolume) }
        viewModelScope.launch {
            preferences.setAnalyzerVolume(volume)
            preferences.setAnalyzerVolumeCheck(checkVolume)
        }
        reanalyze()
    }

    private fun reanalyze() {
        val source = lastSource ?: return
        runAnalysis(source)
    }

    private fun options(): GcodeAnalysisOptions = GcodeAnalysisOptions(
        filamentDiameterMm = _uiState.value.diameterMm,
        material = _uiState.value.material,
        buildVolume = _uiState.value.volume,
        checkVolume = _uiState.value.checkVolume,
    )

    private fun runAnalysis(source: GcodeSource) {
        analyzeJob?.cancel()
        analyzeJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    analyzing = true,
                    analysis = null,
                    gcodeError = null,
                    printerError = null,
                )
            }
            try {
                val analysis = when (source) {
                    is GcodeSource.Phone -> analyzePhone(source)
                    is GcodeSource.Printer -> analyzePrinter(source)
                }
                _uiState.update { state -> state.copy(analyzing = false, analysis = analysis) }
            } catch (e: CancellationException) {
                _uiState.update { state -> state.copy(analyzing = false) }
                throw e
            } catch (e: GcodeException) {
                _uiState.update { state -> state.copy(analyzing = false, gcodeError = e.error) }
            } catch (e: PrinterApiException) {
                _uiState.update { state -> state.copy(analyzing = false, printerError = e.failure) }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(analyzing = false, gcodeError = GcodeError.UNREADABLE)
                }
            }
        }
    }

    private suspend fun analyzePhone(source: GcodeSource.Phone): GcodeAnalysis =
        withContext(Dispatchers.IO) {
            val input = try {
                appContext.contentResolver.openInputStream(source.uri)
            } catch (e: Exception) {
                throw GcodeException(GcodeError.UNREADABLE, e)
            } ?: throw GcodeException(GcodeError.UNREADABLE)
            input.use { stream ->
                GcodeAnalyzer.analyzeBlocking(
                    input = stream,
                    fileName = source.displayName,
                    fileSizeBytes = source.sizeBytes,
                    options = options(),
                )
            }
        }

    private suspend fun analyzePrinter(source: GcodeSource.Printer): GcodeAnalysis {
        val key = loadKey(source.profile.id)
        val opened = apiClient.openFileStream(source.profile, key, source.path)
        return withContext(Dispatchers.IO) {
            opened.use { stream ->
                GcodeAnalyzer.analyzeBlocking(
                    input = stream.input,
                    fileName = source.displayName,
                    fileSizeBytes = source.sizeBytes,
                    options = options(),
                )
            }
        }
    }

    private suspend fun loadKey(printerId: Long): String = when (val result = repository.loadApiKey(printerId)) {
        is PrinterKeyResult.Available -> result.apiKey
        PrinterKeyResult.Missing -> throw PrinterApiException(PrinterFailure.KEY_MISSING)
        PrinterKeyResult.Unreadable -> throw PrinterApiException(PrinterFailure.KEY_UNREADABLE)
    }

    private fun resolveDocument(uri: Uri): GcodeSource.Phone {
        var name: String? = null
        var size: Long? = null
        runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                        name = cursor.getString(nameIndex)
                    }
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        size = cursor.getLong(sizeIndex)
                    }
                }
            }
        }
        val displayName = name
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "archivo.gcode"
        return GcodeSource.Phone(uri = uri, displayName = displayName, sizeBytes = size)
    }

    override fun onCleared() {
        analyzeJob?.cancel()
        filesJob?.cancel()
        super.onCleared()
    }
}
