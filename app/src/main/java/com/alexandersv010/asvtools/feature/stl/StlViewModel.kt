package com.alexandersv010.asvtools.feature.stl

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskTool
import com.alexandersv010.asvtools.feature.printers.PrinterPreferences
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import com.alexandersv010.asvtools.feature.printers.gcode.PrinterVolume
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedInputStream
import java.io.IOException
import java.io.OutputStream
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class StlViewMode { SOLID, WIREFRAME }

enum class StlScaleMode { PERCENT, DIMENSION }

enum class StlDimension { X, Y, Z }

enum class StlCutChoice { NEGATIVE, POSITIVE, BOTH }

enum class StlTransformError { INVALID_VALUES }

enum class StlCutError { INVALID_VALUE, OUTSIDE_MODEL }

/** Archivo pendiente de guardar con el selector del sistema. */
data class PendingExport(
    val id: Long,
    val fileName: String,
    val write: (OutputStream) -> Unit,
)

data class StlUiState(
    val material: FilamentMaterial = FilamentMaterial.PLA,
    val diameterMm: Double = PrinterPreferences.DEFAULT_DIAMETER,
    val volume: PrinterVolume = PrinterVolume(),
    val showSettings: Boolean = false,
    val loading: Boolean = false,
    val loadProgress: Float = 0f,
    val fileName: String? = null,
    val fileSizeBytes: Long? = null,
    val sourceLabel: String? = null,
    val is3mf: Boolean = false,
    val partCount: Int = 1,
    val mesh: TriangleMesh? = null,
    val preview: PreviewMesh? = null,
    val stats: MeshStats? = null,
    val error: MeshError? = null,
    val notice: String? = null,
    val viewMode: StlViewMode = StlViewMode.SOLID,
    val showGrid: Boolean = true,
    val showAxes: Boolean = true,
    val frameRequest: Int = 0,
    val repairing: Boolean = false,
    val repairMesh: TriangleMesh? = null,
    val repairReport: RepairReport? = null,
    val repairStats: MeshStats? = null,
    val repairPreview: PreviewMesh? = null,
    val scaleMode: StlScaleMode = StlScaleMode.PERCENT,
    val scalePercent: String = "100",
    val scaleDimension: StlDimension = StlDimension.X,
    val scaleTarget: String = "",
    val lockProportions: Boolean = true,
    val rotX: String = "0",
    val rotY: String = "0",
    val rotZ: String = "0",
    val dropToBed: Boolean = false,
    val centerXY: Boolean = false,
    val transformError: StlTransformError? = null,
    val transformMesh: TriangleMesh? = null,
    val transformPreview: PreviewMesh? = null,
    val transformBounds: MeshBounds? = null,
    val transformVolumeCm3: Double = 0.0,
    val cutAxis: CutAxis = CutAxis.X,
    val cutValue: String = "",
    val cutCap: Boolean = true,
    val cutChoice: StlCutChoice = StlCutChoice.BOTH,
    val cutError: StlCutError? = null,
    val cutResult: CutResult? = null,
    val cutPreview: PreviewMesh? = null,
    val cutNegStats: MeshStats? = null,
    val cutPosStats: MeshStats? = null,
    val parts: List<MeshPart> = emptyList(),
    val convertFormat: ConvertFormat = ConvertFormat.THREE_MF,
    val joinParts: Boolean = true,
    val exportQueue: List<PendingExport> = emptyList(),
    val saving: Boolean = false,
)

@HiltViewModel
class StlViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val preferences: PrinterPreferences,
    private val taskManager: TaskManager,
) : ViewModel() {

    private val _uiState: MutableStateFlow<StlUiState> get() = sharedState
    val uiState = sharedState.asStateFlow()

    private var loadJob: Job? = null
    private var transformJob: Job? = null
    private var cutJob: Job? = null
    private var nextExportId = 1L
    private var pendingSaveTool: TaskTool = TaskTool.STL_CONVERT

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
        // Si venimos de un generador con «Abrir en Reparar STL», se carga en memoria.
        StlHandoff.take()?.let { handoff ->
            if (!handoff.mesh.isEmpty) {
                viewModelScope.launch {
                    try {
                        val mesh = handoff.mesh
                        val stats = withContext(Dispatchers.Default) { MeshAnalysis.analyze(mesh) }
                        val preview = withContext(Dispatchers.Default) { MeshPreview.build(mesh) }
                        _uiState.update { state ->
                            state.copy(
                                loading = false,
                                loadProgress = 1f,
                                fileName = handoff.fileName,
                                fileSizeBytes = null,
                                sourceLabel = handoff.label,
                                is3mf = false,
                                partCount = 1,
                                parts = emptyList(),
                                mesh = mesh,
                                preview = preview,
                                stats = stats,
                                error = null,
                                repairMesh = null,
                                repairReport = null,
                                repairStats = null,
                                repairPreview = null,
                                transformMesh = null,
                                transformPreview = null,
                                transformBounds = null,
                                transformError = null,
                                cutResult = null,
                                cutPreview = null,
                                cutNegStats = null,
                                cutPosStats = null,
                                cutError = null,
                                exportQueue = emptyList(),
                                cutValue = formatNumber(stats.bounds.centerAxis(state.cutAxis)),
                            )
                        }
                        scheduleTransformPreview()
                        scheduleCut()
                    } catch (_: Exception) {
                        _uiState.update { state ->
                            state.copy(notice = appContext.getString(R.string.stl_error_unreadable))
                        }
                    }
                }
            }
        }
    }

    fun showSettings(show: Boolean) {
        _uiState.update { state -> state.copy(showSettings = show) }
    }

    fun setMaterial(material: FilamentMaterial) {
        _uiState.update { state -> state.copy(material = material) }
        viewModelScope.launch { preferences.setAnalyzerMaterial(material) }
    }

    fun setDiameter(diameterMm: Double) {
        _uiState.update { state -> state.copy(diameterMm = diameterMm) }
        viewModelScope.launch { preferences.setAnalyzerDiameter(diameterMm) }
    }

    fun saveVolume(xMm: Double, yMm: Double, zMm: Double) {
        val volume = PrinterVolume(xMm = xMm, yMm = yMm, zMm = zMm)
        _uiState.update { state -> state.copy(volume = volume) }
        viewModelScope.launch { preferences.setAnalyzerVolume(volume) }
    }

    fun setViewMode(mode: StlViewMode) {
        _uiState.update { state -> state.copy(viewMode = mode) }
    }

    fun setShowGrid(show: Boolean) {
        _uiState.update { state -> state.copy(showGrid = show) }
    }

    fun setShowAxes(show: Boolean) {
        _uiState.update { state -> state.copy(showAxes = show) }
    }

    fun resetView() {
        _uiState.update { state -> state.copy(frameRequest = state.frameRequest + 1) }
    }

    fun clearNotice() {
        _uiState.update { state -> state.copy(notice = null) }
    }

    fun loadFromUri(uri: Uri) {
        loadJob?.cancel()
        transformJob?.cancel()
        cutJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    loading = true,
                    loadProgress = 0f,
                    fileName = null,
                    fileSizeBytes = null,
                    sourceLabel = null,
                    is3mf = false,
                    partCount = 1,
                    parts = emptyList(),
                    mesh = null,
                    preview = null,
                    stats = null,
                    error = null,
                    notice = null,
                    repairMesh = null,
                    repairReport = null,
                    repairStats = null,
                    repairPreview = null,
                    transformMesh = null,
                    transformPreview = null,
                    transformBounds = null,
                    transformError = null,
                    cutResult = null,
                    cutPreview = null,
                    cutNegStats = null,
                    cutPosStats = null,
                    cutError = null,
                    exportQueue = emptyList(),
                )
            }
            try {
                val document = withContext(Dispatchers.IO) { resolveDocument(uri) }
                val loaded = withContext(Dispatchers.IO) { readModel(uri, document.name, document.size) }
                val mesh = loaded.mesh
                val stats = withContext(Dispatchers.Default) {
                    MeshAnalysis.analyze(mesh) { progress ->
                        _uiState.update { state ->
                            state.copy(loadProgress = 0.75f + progress * 0.2f)
                        }
                    }
                }
                val preview = withContext(Dispatchers.Default) { MeshPreview.build(mesh) }
                val bounds = stats.bounds
                _uiState.update { state ->
                    state.copy(
                        loading = false,
                        loadProgress = 1f,
                        fileName = document.name,
                        fileSizeBytes = document.size,
                        sourceLabel = loaded.label,
                        is3mf = loaded.is3mf,
                        partCount = loaded.parts.size.coerceAtLeast(1),
                        parts = loaded.parts,
                        mesh = mesh,
                        preview = preview,
                        stats = stats,
                        convertFormat = if (loaded.is3mf && state.convertFormat == ConvertFormat.THREE_MF) {
                            ConvertFormat.STL_BINARY
                        } else {
                            state.convertFormat
                        },
                        cutValue = formatNumber(bounds.centerAxis(state.cutAxis)),
                        cutError = null,
                        cutResult = null,
                        cutPreview = null,
                    )
                }
                scheduleTransformPreview()
                scheduleCut()
            } catch (e: CancellationException) {
                throw e
            } catch (e: MeshException) {
                _uiState.update { state ->
                    state.copy(loading = false, loadProgress = 0f, error = e.error)
                }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(loading = false, loadProgress = 0f, error = MeshError.UNREADABLE)
                }
            }
        }
    }

    private data class DocumentInfo(val name: String, val size: Long?)

    private data class LoadedModel(
        val mesh: TriangleMesh,
        val parts: List<MeshPart>,
        val is3mf: Boolean,
        val label: String,
    )

    private fun resolveDocument(uri: Uri): DocumentInfo {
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
            ?: "modelo.stl"
        return DocumentInfo(displayName, size)
    }

    private fun readModel(uri: Uri, fileName: String, sizeBytes: Long?): LoadedModel {
        val input = try {
            appContext.contentResolver.openInputStream(uri)
        } catch (e: Exception) {
            throw MeshException(MeshError.UNREADABLE, e)
        } ?: throw MeshException(MeshError.UNREADABLE)
        val stream = if (input is BufferedInputStream) input else BufferedInputStream(input, 64 * 1024)
        stream.mark(4)
        val magic = ByteArray(4)
        val magicRead = stream.read(magic)
        stream.reset()
        val isZip = magicRead >= 2 && magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte()
        val extension3mf = fileName.lowercase(Locale.ROOT).endsWith(".3mf")
        val useThreeMf = isZip || extension3mf
        stream.use { source ->
            if (useThreeMf) {
                val model = ThreeMfCodec.read(source)
                val label = if (model.parts.size > 1) {
                    appContext.getString(R.string.stl_source_3mf_parts, model.parts.size)
                } else {
                    appContext.getString(R.string.stl_source_3mf)
                }
                _uiState.update { state -> state.copy(loadProgress = 0.75f) }
                return LoadedModel(
                    mesh = model.mesh,
                    parts = model.parts,
                    is3mf = true,
                    label = label,
                )
            }
            val result = StlCodec.read(
                input = source,
                sizeBytes = sizeBytes,
                onProgress = { progress ->
                    _uiState.update { state -> state.copy(loadProgress = progress * 0.75f) }
                },
            )
            val label = appContext.getString(
                if (result.binary) R.string.stl_source_stl_binary else R.string.stl_source_stl_ascii,
            )
            return LoadedModel(
                mesh = result.mesh,
                parts = emptyList(),
                is3mf = false,
                label = label,
            )
        }
    }

    private fun MeshBounds.centerAxis(axis: CutAxis): Double = when (axis) {
        CutAxis.X -> centerX.toDouble()
        CutAxis.Y -> centerY.toDouble()
        CutAxis.Z -> centerZ.toDouble()
    }

    private fun baseName(): String {
        val raw = _uiState.value.fileName ?: "modelo"
        val withoutExtension = raw.substringBeforeLast('.', raw)
        val clean = withoutExtension.trim().ifEmpty { "modelo" }
        return clean
    }

    // --- Reparación ---

    fun runRepair() {
        val mesh = _uiState.value.mesh ?: return
        if (_uiState.value.repairing || taskManager.isActive(REPAIR_TASK_ID)) return
        val phase = appContext.getString(R.string.task_phase_repairing)
        _uiState.update { state -> state.copy(repairing = true, repairReport = null, repairMesh = null) }
        taskManager.launch(
            id = REPAIR_TASK_ID,
            toolId = TaskTool.STL_REPAIR.key,
            title = appContext.getString(R.string.task_tool_stl_repair),
            phase = phase,
            indeterminate = true,
        ) {
            try {
                val result = withContext(Dispatchers.Default) {
                    val repaired = MeshRepair.repair(mesh)
                    val stats = MeshAnalysis.analyze(repaired.mesh)
                    val preview = MeshPreview.build(repaired.mesh)
                    Triple(repaired, stats, preview)
                }
                _uiState.update { state ->
                    state.copy(
                        repairing = false,
                        repairMesh = result.first.mesh,
                        repairReport = result.first.report,
                        repairStats = result.second,
                        repairPreview = result.third,
                    )
                }
                update(1f, phase)
            } catch (e: CancellationException) {
                _uiState.update { state -> state.copy(repairing = false) }
                throw e
            } catch (error: Exception) {
                _uiState.update { state ->
                    state.copy(repairing = false, notice = appContext.getString(R.string.stl_error_repair))
                }
                throw error
            }
        }
    }

    // --- Transformar ---

    fun setScaleMode(mode: StlScaleMode) {
        _uiState.update { state -> state.copy(scaleMode = mode) }
        scheduleTransformPreview()
    }

    fun setScalePercent(value: String) {
        _uiState.update { state -> state.copy(scalePercent = value) }
        scheduleTransformPreview()
    }

    fun setScaleDimension(dimension: StlDimension) {
        _uiState.update { state -> state.copy(scaleDimension = dimension) }
        scheduleTransformPreview()
    }

    fun setScaleTarget(value: String) {
        _uiState.update { state -> state.copy(scaleTarget = value) }
        scheduleTransformPreview()
    }

    fun setLockProportions(lock: Boolean) {
        _uiState.update { state -> state.copy(lockProportions = lock) }
        scheduleTransformPreview()
    }

    fun setRotX(value: String) {
        _uiState.update { state -> state.copy(rotX = value) }
        scheduleTransformPreview()
    }

    fun setRotY(value: String) {
        _uiState.update { state -> state.copy(rotY = value) }
        scheduleTransformPreview()
    }

    fun setRotZ(value: String) {
        _uiState.update { state -> state.copy(rotZ = value) }
        scheduleTransformPreview()
    }

    fun setDropToBed(enabled: Boolean) {
        _uiState.update { state -> state.copy(dropToBed = enabled) }
        scheduleTransformPreview()
    }

    fun setCenterXY(enabled: Boolean) {
        _uiState.update { state -> state.copy(centerXY = enabled) }
        scheduleTransformPreview()
    }

    private fun scheduleTransformPreview() {
        transformJob?.cancel()
        transformJob = viewModelScope.launch {
            delay(180)
            computeTransformPreview()
        }
    }

    private suspend fun computeTransformPreview() {
        val state = _uiState.value
        val mesh = state.mesh ?: return
        val bounds = mesh.bounds()
        val percent = parseNumber(state.scalePercent)
        var factorX = 1.0
        var factorY = 1.0
        var factorZ = 1.0
        when (state.scaleMode) {
            StlScaleMode.PERCENT -> {
                if (percent == null || percent <= 0.0) {
                    _uiState.update { current -> current.copy(transformError = StlTransformError.INVALID_VALUES, transformMesh = null, transformPreview = null, transformBounds = null) }
                    return
                }
                val factor = percent / 100.0
                factorX = factor
                factorY = factor
                factorZ = factor
            }

            StlScaleMode.DIMENSION -> {
                val target = parseNumber(state.scaleTarget)
                val sourceSize = when (state.scaleDimension) {
                    StlDimension.X -> bounds.sizeX.toDouble()
                    StlDimension.Y -> bounds.sizeY.toDouble()
                    StlDimension.Z -> bounds.sizeZ.toDouble()
                }
                if (target == null || target <= 0.0 || sourceSize <= 0.0) {
                    _uiState.update { current -> current.copy(transformError = StlTransformError.INVALID_VALUES, transformMesh = null, transformPreview = null, transformBounds = null) }
                    return
                }
                val factor = target / sourceSize
                if (state.lockProportions) {
                    factorX = factor
                    factorY = factor
                    factorZ = factor
                } else {
                    when (state.scaleDimension) {
                        StlDimension.X -> factorX = factor
                        StlDimension.Y -> factorY = factor
                        StlDimension.Z -> factorZ = factor
                    }
                }
            }
        }
        val scaleX = if (state.scaleMode == StlScaleMode.DIMENSION) factorX else factorX
        val rotateX = parseDegrees(state.rotX)
        val rotateY = parseDegrees(state.rotY)
        val rotateZ = parseDegrees(state.rotZ)
        if (rotateX == null || rotateY == null || rotateZ == null) {
            _uiState.update { current -> current.copy(transformError = StlTransformError.INVALID_VALUES, transformMesh = null, transformPreview = null, transformBounds = null) }
            return
        }
        val result = withContext(Dispatchers.Default) {
            val transformed = MeshTransform.apply(
                mesh = mesh,
                factorX = scaleX,
                factorY = factorY,
                factorZ = factorZ,
                rotateX = rotateX,
                rotateY = rotateY,
                rotateZ = rotateZ,
                dropToBed = state.dropToBed,
                centerXY = state.centerXY,
            )
            val preview = MeshPreview.build(transformed)
            val resultBounds = transformed.bounds()
            val volume = MeshAnalysis.analyze(transformed).volumeCm3
            TransformOutcome(transformed, preview, resultBounds, volume)
        }
        // Solo aplica si los campos no cambiaron mientras se calculaba.
        val latest = _uiState.value
        if (latest.mesh !== mesh || latest.scalePercent != state.scalePercent ||
            latest.scaleTarget != state.scaleTarget ||
            latest.scaleDimension != state.scaleDimension ||
            latest.scaleMode != state.scaleMode ||
            latest.lockProportions != state.lockProportions ||
            latest.rotX != state.rotX || latest.rotY != state.rotY || latest.rotZ != state.rotZ ||
            latest.dropToBed != state.dropToBed || latest.centerXY != state.centerXY
        ) {
            return
        }
        lastTransformMesh = result.mesh
        _uiState.update { current ->
            current.copy(
                transformError = null,
                transformMesh = result.mesh,
                transformPreview = result.preview,
                transformBounds = result.bounds,
                transformVolumeCm3 = result.volumeCm3,
            )
        }
    }

    private data class TransformOutcome(
        val mesh: TriangleMesh,
        val preview: PreviewMesh,
        val bounds: MeshBounds,
        val volumeCm3: Double,
    )

    private var lastTransformMesh: TriangleMesh? = null

    // --- Cortar ---

    fun setCutAxis(axis: CutAxis) {
        val bounds = _uiState.value.mesh?.bounds()
        _uiState.update { state ->
            state.copy(
                cutAxis = axis,
                cutValue = if (bounds != null) formatNumber(bounds.centerAxis(axis)) else state.cutValue,
            )
        }
        scheduleCut()
    }

    fun setCutValue(value: String) {
        _uiState.update { state -> state.copy(cutValue = value) }
        scheduleCut()
    }

    fun setCutCap(enabled: Boolean) {
        _uiState.update { state -> state.copy(cutCap = enabled) }
        scheduleCut()
    }

    fun setCutChoice(choice: StlCutChoice) {
        _uiState.update { state -> state.copy(cutChoice = choice) }
        scheduleCut()
    }

    private fun scheduleCut() {
        cutJob?.cancel()
        cutJob = viewModelScope.launch {
            delay(160)
            computeCutPreview()
        }
    }

    private suspend fun computeCutPreview() {
        val state = _uiState.value
        val mesh = state.mesh ?: return
        val value = parseNumber(state.cutValue)
        if (value == null) {
            _uiState.update { current ->
                current.copy(
                    cutError = StlCutError.INVALID_VALUE,
                    cutResult = null,
                    cutPreview = null,
                    cutNegStats = null,
                    cutPosStats = null,
                )
            }
            return
        }
        val outcome = withContext(Dispatchers.Default) {
            val result = MeshCutter.cut(mesh, state.cutAxis, value, state.cutCap)
            val negStats = result.negative?.let { half -> MeshAnalysis.analyze(half) }
            val posStats = result.positive?.let { half -> MeshAnalysis.analyze(half) }
            val negPreview = result.negative?.let { half -> MeshPreview.build(half) }
            val posPreview = result.positive?.let { half -> MeshPreview.build(half) }
            CutOutcome(result, negStats, posStats, negPreview, posPreview)
        }
        val outside = outcome.result.negative == null || outcome.result.positive == null
        val preview = when (state.cutChoice) {
            StlCutChoice.NEGATIVE -> outcome.negPreview
            StlCutChoice.POSITIVE -> outcome.posPreview
            StlCutChoice.BOTH -> MeshPreview.merge(listOfNotNull(outcome.negPreview, outcome.posPreview))
        }
        _uiState.update { current ->
            if (current.mesh !== mesh || current.cutAxis != state.cutAxis ||
                current.cutValue != state.cutValue || current.cutCap != state.cutCap
            ) {
                return@update current
            }
            current.copy(
                cutError = if (outside) StlCutError.OUTSIDE_MODEL else null,
                cutResult = outcome.result,
                cutNegStats = outcome.negStats,
                cutPosStats = outcome.posStats,
                cutPreview = preview,
            )
        }
    }

    private data class CutOutcome(
        val result: CutResult,
        val negStats: MeshStats?,
        val posStats: MeshStats?,
        val negPreview: PreviewMesh?,
        val posPreview: PreviewMesh?,
    )

    // --- Conversión ---

    fun setConvertFormat(format: ConvertFormat) {
        _uiState.update { state -> state.copy(convertFormat = format) }
    }

    fun setJoinParts(join: Boolean) {
        _uiState.update { state -> state.copy(joinParts = join) }
    }

    // --- Guardado ---

    fun saveRepaired() {
        val state = _uiState.value
        val mesh = state.repairMesh ?: return
        if (state.exportQueue.isNotEmpty() || state.saving) return
        pendingSaveTool = TaskTool.STL_REPAIR
        queueExports(listOf(baseName() + "_reparado.stl" to { out: OutputStream -> StlCodec.writeBinary(mesh, out) }))
    }

    fun saveTransformed() {
        val state = _uiState.value
        if (state.mesh == null || state.transformError != null || state.transformPreview == null) return
        val mesh = lastTransformMesh ?: return
        if (state.exportQueue.isNotEmpty() || state.saving) return
        pendingSaveTool = TaskTool.STL_TRANSFORM
        queueExports(listOf(baseName() + "_transformado.stl" to { out: OutputStream -> StlCodec.writeBinary(mesh, out) }))
    }

    fun saveCut() {
        val state = _uiState.value
        val result = state.cutResult ?: return
        if (state.cutError != null) return
        if (state.exportQueue.isNotEmpty() || state.saving) return
        val outputs = mutableListOf<Pair<String, (OutputStream) -> Unit>>()
        if (state.cutChoice == StlCutChoice.NEGATIVE || state.cutChoice == StlCutChoice.BOTH) {
            result.negative?.let { half ->
                outputs += baseName() + "_mitad_negativa.stl" to { out: OutputStream -> StlCodec.writeBinary(half, out) }
            }
        }
        if (state.cutChoice == StlCutChoice.POSITIVE || state.cutChoice == StlCutChoice.BOTH) {
            result.positive?.let { half ->
                outputs += baseName() + "_mitad_positiva.stl" to { out: OutputStream -> StlCodec.writeBinary(half, out) }
            }
        }
        if (outputs.isEmpty()) return
        pendingSaveTool = TaskTool.STL_CUT
        queueExports(outputs)
    }

    fun saveConverted() {
        val state = _uiState.value
        val mesh = state.mesh ?: return
        if (state.exportQueue.isNotEmpty() || state.saving) return
        val format = state.convertFormat
        if (state.is3mf && format == ConvertFormat.THREE_MF) return
        val outputs = mutableListOf<Pair<String, (OutputStream) -> Unit>>()
        val separate = state.is3mf && state.parts.size > 1 && !state.joinParts
        if (separate) {
            state.parts.forEachIndexed { index, part ->
                val safePart = sanitizePart(part.name).ifEmpty { "pieza${index + 1}" }
                val base = baseName() + "_" + safePart + "_" + (index + 1)
                outputs += base + "." + format.extension to writerFor(part.mesh, format, base)
            }
        } else {
            val base = baseName() + "_convertido"
            outputs += base + "." + format.extension to writerFor(mesh, format, base)
        }
        pendingSaveTool = TaskTool.STL_CONVERT
        queueExports(outputs)
    }

    private fun writerFor(
        mesh: TriangleMesh,
        format: ConvertFormat,
        title: String,
    ): (OutputStream) -> Unit = when (format) {
        ConvertFormat.STL_BINARY -> { out -> StlCodec.writeBinary(mesh, out) }
        ConvertFormat.STL_ASCII -> { out -> StlCodec.writeAscii(mesh, out) }
        ConvertFormat.THREE_MF -> { out -> ThreeMfCodec.write(mesh, out, title) }
        ConvertFormat.OBJ -> { out -> ObjWriter.write(mesh, out) }
    }

    private fun sanitizePart(name: String): String =
        name.trim().filter { character -> character.isLetterOrDigit() || character == '_' || character == '-' }
            .take(24)

    private fun queueExports(outputs: List<Pair<String, (OutputStream) -> Unit>>) {
        val pending = outputs.map { (name, writer) ->
            PendingExport(id = nextExportId++, fileName = name, write = writer)
        }
        _uiState.update { state -> state.copy(exportQueue = pending) }
    }

    fun onSaveResult(uri: Uri?) {
        if (uri == null) {
            onSaveCancelled()
            return
        }
        val pending = _uiState.value.exportQueue.firstOrNull() ?: return
        if (_uiState.value.saving) return
        val tool = pendingSaveTool
        val taskId = tool.key.lowercase()
        val savingPhase = appContext.getString(R.string.task_phase_saving)
        _uiState.update { state -> state.copy(saving = true) }
        taskManager.launch(
            id = taskId,
            toolId = tool.key,
            title = appContext.getString(tool.titleRes),
            phase = savingPhase,
            indeterminate = true,
        ) {
            try {
                withContext(Dispatchers.IO) {
                    val output = appContext.contentResolver.openOutputStream(uri, "wt")
                        ?: throw IOException("Sin salida")
                    output.use { stream -> pending.write(stream) }
                }
                _uiState.update { state ->
                    val remaining = state.exportQueue.drop(1)
                    state.copy(
                        saving = false,
                        exportQueue = remaining,
                        notice = if (remaining.isEmpty()) {
                            appContext.getString(R.string.stl_saved, pending.fileName)
                        } else {
                            appContext.getString(R.string.stl_saved_more, pending.fileName, remaining.size)
                        },
                    )
                }
                update(1f, savingPhase)
            } catch (cancelled: CancellationException) {
                _uiState.update { state -> state.copy(saving = false) }
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state ->
                    state.copy(
                        saving = false,
                        exportQueue = emptyList(),
                        notice = appContext.getString(R.string.stl_error_save),
                    )
                }
                throw error
            }
        }
    }

    fun onSaveCancelled() {
        _uiState.update { state ->
            state.copy(
                saving = false,
                exportQueue = emptyList(),
                notice = appContext.getString(R.string.stl_save_cancelled),
            )
        }
    }

    private fun parseNumber(text: String): Double? {
        val clean = text.trim().replace(',', '.')
        if (clean.isEmpty()) return null
        val value = clean.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() }
    }

    private fun parseDegrees(text: String): Double? {
        if (text.isBlank()) return 0.0
        return parseNumber(text)
    }

    private fun formatNumber(value: Double): String =
        java.math.BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP)
            .stripTrailingZeros().toPlainString()

    override fun onCleared() {
        loadJob?.cancel()
        transformJob?.cancel()
        cutJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val REPAIR_TASK_ID = "stl_repair"
        val sharedState = MutableStateFlow(StlUiState())
    }
}
