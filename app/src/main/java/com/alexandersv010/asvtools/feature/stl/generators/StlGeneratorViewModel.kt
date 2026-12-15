package com.alexandersv010.asvtools.feature.stl.generators

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.printers.PrinterPreferences
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import com.alexandersv010.asvtools.feature.printers.gcode.PrinterVolume
import com.alexandersv010.asvtools.feature.stl.MeshAnalysis
import com.alexandersv010.asvtools.feature.stl.MeshError
import com.alexandersv010.asvtools.feature.stl.MeshPreview
import com.alexandersv010.asvtools.feature.stl.MeshStats
import com.alexandersv010.asvtools.feature.stl.PendingExport
import com.alexandersv010.asvtools.feature.stl.PreviewMesh
import com.alexandersv010.asvtools.feature.stl.StlCodec
import com.alexandersv010.asvtools.feature.stl.StlHandoff
import com.alexandersv010.asvtools.feature.stl.StlHandoffModel
import com.alexandersv010.asvtools.feature.stl.TriangleMesh
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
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

enum class StlGeneratorTool { IMAGE, TEXT, QR, PARAMETRIC }

enum class ImageStlMode { LITHOPHANY, HEIGHTMAP, SILHOUETTE }

enum class QrFormError { EMPTY, TOO_LONG, INVALID_VALUES }

data class StlGeneratorUiState(
    val tool: StlGeneratorTool? = null,
    val material: FilamentMaterial = FilamentMaterial.PLA,
    val diameterMm: Double = PrinterPreferences.DEFAULT_DIAMETER,
    val volume: PrinterVolume = PrinterVolume(),
    val showSettings: Boolean = false,
    // Resultado común.
    val mesh: TriangleMesh? = null,
    val preview: PreviewMesh? = null,
    val stats: MeshStats? = null,
    val resultLabel: String? = null,
    val suggestedFileName: String? = null,
    val limited: Boolean = false,
    val computing: Boolean = false,
    val progress: Float = 0f,
    val pendingExport: PendingExport? = null,
    val saving: Boolean = false,
    val notice: String? = null,
    // Imagen.
    val imageMode: ImageStlMode = ImageStlMode.LITHOPHANY,
    val imageName: String? = null,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val imageHasAlpha: Boolean = false,
    val imageLoadError: Boolean = false,
    val imageFormInvalid: Boolean = false,
    val imageAlphaMissing: Boolean = false,
    val imageNoMask: Boolean = false,
    val lithoWidth: String = "100",
    val lithoBase: String = "0.8",
    val lithoMaxHeight: String = "3.2",
    val lithoInverted: Boolean = false,
    val lithoSmooth: String = "0",
    val lithoContrast: String = "1.0",
    val heightWidth: String = "100",
    val heightBase: String = "1.0",
    val heightMaxHeight: String = "5.0",
    val heightStep: String = "2",
    val silWidth: String = "80",
    val silHeight: String = "80",
    val silThickness: String = "2.0",
    val silUseAlpha: Boolean = true,
    val silThreshold: String = "0.5",
    // Texto.
    val text: String = "",
    val textFont: String = "sans-serif",
    val textSize: String = "20",
    val textExtrusion: String = "4",
    val textCenter: Boolean = true,
    val textDrop: Boolean = true,
    val textFormInvalid: Boolean = false,
    val textFailed: Boolean = false,
    // QR.
    val qrContent: String = "",
    val qrSize: String = "40",
    val qrBaseHeight: String = "1.2",
    val qrRelief: String = "0.8",
    val qrWithPlate: Boolean = false,
    val qrCaption: String = "",
    val qrModules: Int? = null,
    val qrRecommendedMm: Double? = null,
    val qrBelowRecommended: Boolean = false,
    val qrError: QrFormError? = null,
    // Paramétrico.
    val parametricPiece: ParametricPiece = ParametricPiece.BOX,
    val parametricValues: Map<String, String> = ParametricForm.defaults(ParametricPiece.BOX),
    val parametricErrors: List<ParametricFieldError> = emptyList(),
    val parametricBusy: Boolean = false,
)

@HiltViewModel
class StlGeneratorViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val preferences: PrinterPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StlGeneratorUiState())
    val uiState = _uiState.asStateFlow()

    private var loadedImage: GrayImage? = null
    private val generationToken = AtomicInteger(0)
    private var generationJob: Job? = null
    private var parametricJob: Job? = null
    private var parametricVersion = 0
    private var nextExportId = 1L
    private val textRenderer: TextMaskRenderer = AndroidTextMaskRenderer()

    init {
        viewModelScope.launch {
            preferences.analyzerMaterial.collect { value -> _uiState.update { state -> state.copy(material = value) } }
        }
        viewModelScope.launch {
            preferences.analyzerDiameter.collect { value -> _uiState.update { state -> state.copy(diameterMm = value) } }
        }
        viewModelScope.launch {
            preferences.analyzerVolume.collect { value -> _uiState.update { state -> state.copy(volume = value) } }
        }
    }

    fun start(tool: StlGeneratorTool) {
        if (_uiState.value.tool == tool) return
        _uiState.update { state ->
            state.copy(
                tool = tool,
                mesh = null, preview = null, stats = null, resultLabel = null, suggestedFileName = null,
                limited = false, computing = false, progress = 0f, pendingExport = null, saving = false,
                notice = null, imageLoadError = false, imageFormInvalid = false, imageAlphaMissing = false,
                imageNoMask = false, textFormInvalid = false, textFailed = false, qrError = null,
                parametricErrors = emptyList(), parametricBusy = false,
            )
        }
        if (tool == StlGeneratorTool.PARAMETRIC) {
            val piece = _uiState.value.parametricPiece
            _uiState.update { state -> state.copy(parametricValues = ParametricForm.defaults(piece)) }
            scheduleParametric()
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

    fun clearNotice() {
        _uiState.update { state -> state.copy(notice = null) }
    }

    private fun clearResult(transform: (StlGeneratorUiState) -> StlGeneratorUiState = { it }) {
        _uiState.update { state ->
            transform(state).copy(
                mesh = null, preview = null, stats = null, resultLabel = null, suggestedFileName = null,
                limited = false, imageAlphaMissing = false, imageNoMask = false, textFailed = false,
                qrError = state.qrError?.takeIf { state.tool == StlGeneratorTool.QR && it == QrFormError.TOO_LONG },
            )
        }
    }

    private fun parseNumber(text: String): Double? {
        val clean = text.trim().replace(',', '.')
        if (clean.isEmpty()) return null
        return clean.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    private fun parseInt(text: String): Int? = text.trim().toIntOrNull()

    private fun sanitize(value: String, fallback: String): String =
        value.trim().lowercase(Locale.ROOT)
            .filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' }
            .take(18)
            .ifEmpty { fallback }

    private fun baseNameOfFile(name: String?): String {
        val raw = name ?: "imagen"
        return raw.substringBeforeLast('.', raw).trim().ifEmpty { "imagen" }
    }

    // --- Imagen ---

    fun setImageMode(mode: ImageStlMode) {
        clearResult { it.copy(imageMode = mode, imageFormInvalid = false) }
    }

    fun setLithoWidth(value: String) = clearResult { it.copy(lithoWidth = value, imageFormInvalid = false) }
    fun setLithoBase(value: String) = clearResult { it.copy(lithoBase = value, imageFormInvalid = false) }
    fun setLithoMaxHeight(value: String) = clearResult { it.copy(lithoMaxHeight = value, imageFormInvalid = false) }
    fun setLithoInverted(value: Boolean) = clearResult { it.copy(lithoInverted = value, imageFormInvalid = false) }
    fun setLithoSmooth(value: String) = clearResult { it.copy(lithoSmooth = value, imageFormInvalid = false) }
    fun setLithoContrast(value: String) = clearResult { it.copy(lithoContrast = value, imageFormInvalid = false) }
    fun setHeightWidth(value: String) = clearResult { it.copy(heightWidth = value, imageFormInvalid = false) }
    fun setHeightBase(value: String) = clearResult { it.copy(heightBase = value, imageFormInvalid = false) }
    fun setHeightMaxHeight(value: String) = clearResult { it.copy(heightMaxHeight = value, imageFormInvalid = false) }
    fun setHeightStep(value: String) = clearResult { it.copy(heightStep = value, imageFormInvalid = false) }
    fun setSilWidth(value: String) = clearResult { it.copy(silWidth = value, imageFormInvalid = false) }
    fun setSilHeight(value: String) = clearResult { it.copy(silHeight = value, imageFormInvalid = false) }
    fun setSilThickness(value: String) = clearResult { it.copy(silThickness = value, imageFormInvalid = false) }
    fun setSilUseAlpha(value: Boolean) = clearResult { it.copy(silUseAlpha = value, imageFormInvalid = false) }
    fun setSilThreshold(value: String) = clearResult { it.copy(silThreshold = value, imageFormInvalid = false) }

    fun loadImage(uri: Uri) {
        generationToken.incrementAndGet()
        generationJob?.cancel()
        _uiState.update { state ->
            state.copy(
                computing = false, progress = 0f, imageLoadError = false, imageFormInvalid = false,
                imageName = null, imageWidth = 0, imageHeight = 0, imageHasAlpha = false,
                imageAlphaMissing = false, imageNoMask = false,
                mesh = null, preview = null, stats = null, resultLabel = null, suggestedFileName = null,
                limited = false,
            )
        }
        loadedImage = null
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { runCatching { AndroidImageLoader.load(appContext, uri) }.getOrNull() }
            if (loaded == null) {
                _uiState.update { state -> state.copy(imageLoadError = true) }
            } else {
                loadedImage = loaded.image
                _uiState.update { state ->
                    state.copy(
                        imageName = loaded.name,
                        imageWidth = loaded.image.width,
                        imageHeight = loaded.image.height,
                        imageHasAlpha = loaded.image.hasAlpha,
                        imageLoadError = false,
                    )
                }
            }
        }
    }

    fun generateImage() {
        val state = _uiState.value
        val image = loadedImage
        if (image == null) {
            _uiState.update { it.copy(imageLoadError = true) }
            return
        }
        val mode = state.imageMode
        val width: Double
        val base: Double
        val maxHeight: Double
        val smooth: Int
        val contrast: Double
        val pixelStep: Int
        val silHeight: Double
        val thickness: Double
        val threshold: Float
        when (mode) {
            ImageStlMode.LITHOPHANY -> {
                width = parseNumber(state.lithoWidth) ?: 0.0
                base = parseNumber(state.lithoBase) ?: 0.0
                maxHeight = parseNumber(state.lithoMaxHeight) ?: 0.0
                smooth = parseInt(state.lithoSmooth) ?: -1
                contrast = parseNumber(state.lithoContrast) ?: 0.0
                if (width <= 0.0 || base <= 0.0 || maxHeight <= 0.0 || smooth !in 0..4 || contrast < 0.2 || contrast > 3.0) {
                    _uiState.update { it.copy(imageFormInvalid = true) }
                    return
                }
                pixelStep = 1
                silHeight = 0.0
                thickness = 0.0
                threshold = 0.5f
            }

            ImageStlMode.HEIGHTMAP -> {
                width = parseNumber(state.heightWidth) ?: 0.0
                base = parseNumber(state.heightBase) ?: 0.0
                maxHeight = parseNumber(state.heightMaxHeight) ?: 0.0
                pixelStep = parseInt(state.heightStep) ?: 0
                if (width <= 0.0 || base <= 0.0 || maxHeight <= 0.0 || pixelStep !in 1..64) {
                    _uiState.update { it.copy(imageFormInvalid = true) }
                    return
                }
                smooth = 0
                contrast = 1.0
                silHeight = 0.0
                thickness = 0.0
                threshold = 0.5f
            }

            ImageStlMode.SILHOUETTE -> {
                width = parseNumber(state.silWidth) ?: 0.0
                silHeight = parseNumber(state.silHeight) ?: 0.0
                thickness = parseNumber(state.silThickness) ?: 0.0
                threshold = (parseNumber(state.silThreshold) ?: -1.0).toFloat()
                if (width <= 0.0 || silHeight <= 0.0 || thickness <= 0.0 || threshold < 0f || threshold > 1f) {
                    _uiState.update { it.copy(imageFormInvalid = true) }
                    return
                }
                base = 1.0
                maxHeight = 1.0
                smooth = 0
                contrast = 1.0
                pixelStep = 1
            }
        }
        val token = generationToken.incrementAndGet()
        generationJob?.cancel()
        _uiState.update {
            it.copy(
                imageFormInvalid = false, computing = true, progress = 0f,
                mesh = null, preview = null, stats = null, resultLabel = null, suggestedFileName = null,
                limited = false, imageAlphaMissing = false, imageNoMask = false,
            )
        }
        val useAlpha = state.silUseAlpha
        generationJob = viewModelScope.launch {
            try {
                val outcome = withContext(Dispatchers.Default) {
                    val result = when (mode) {
                        ImageStlMode.LITHOPHANY -> ImageStlGenerator.lithophany(
                            image,
                            ImageStlGenerator.LithophanyOptions(
                                widthMm = width,
                                baseMm = base,
                                maxHeightMm = maxHeight,
                                inverted = state.lithoInverted,
                                smoothLevels = smooth,
                                contrast = contrast,
                            ),
                            onProgress = { progress -> publishProgress(token, progress) },
                            shouldCancel = { generationToken.get() != token },
                        )

                        ImageStlMode.HEIGHTMAP -> ImageStlGenerator.heightmap(
                            image,
                            ImageStlGenerator.HeightmapOptions(
                                widthMm = width,
                                baseMm = base,
                                maxHeightMm = maxHeight,
                                pixelStep = pixelStep,
                            ),
                            onProgress = { progress -> publishProgress(token, progress) },
                            shouldCancel = { generationToken.get() != token },
                        )

                        ImageStlMode.SILHOUETTE -> ImageStlGenerator.silhouette(
                            image,
                            ImageStlGenerator.SilhouetteOptions(
                                widthMm = width,
                                heightMm = silHeight,
                                thicknessMm = thickness,
                                useAlpha = useAlpha,
                                threshold = threshold,
                            ),
                            onProgress = { progress -> publishProgress(token, progress) },
                            shouldCancel = { generationToken.get() != token },
                        )
                    }
                    val stats = if (result.hasMask && !result.mesh.isEmpty) MeshAnalysis.analyze(result.mesh) else null
                    val preview = if (stats != null) MeshPreview.build(result.mesh) else null
                    ImageGenerationOutcome(result, stats, preview)
                }
                if (generationToken.get() != token) return@launch
                val result = outcome.result
                val modeSuffix = when (mode) {
                    ImageStlMode.LITHOPHANY -> "litofania"
                    ImageStlMode.HEIGHTMAP -> "heightmap"
                    ImageStlMode.SILHOUETTE -> "silueta"
                }
                val labelRes = when (mode) {
                    ImageStlMode.LITHOPHANY -> R.string.stl_gen_kind_lithophany
                    ImageStlMode.HEIGHTMAP -> R.string.stl_gen_kind_heightmap
                    ImageStlMode.SILHOUETTE -> R.string.stl_gen_kind_silhouette
                }
                _uiState.update { current ->
                    current.copy(
                        computing = false,
                        progress = 1f,
                        mesh = if (result.hasMask && !result.mesh.isEmpty) result.mesh else null,
                        preview = outcome.preview,
                        stats = outcome.stats,
                        resultLabel = appContext.getString(labelRes),
                        suggestedFileName = baseNameOfFile(current.imageName) + "_" + modeSuffix + ".stl",
                        limited = result.limited,
                        imageAlphaMissing = result.alphaMissing,
                        imageNoMask = !result.hasMask,
                    )
                }
            } catch (_: GenerationCancelledException) {
                // La cancelación ya actualizó el estado.
            } catch (_: CancellationException) {
                // El ViewModel se destruyó: no hay que tocar el estado.
            } catch (_: Exception) {
                if (generationToken.get() == token) {
                    _uiState.update {
                        it.copy(
                            computing = false, progress = 0f,
                            notice = appContext.getString(R.string.stl_gen_error),
                        )
                    }
                }
            }
        }
    }

    private data class ImageGenerationOutcome(
        val result: ImageMeshResult,
        val stats: MeshStats?,
        val preview: PreviewMesh?,
    )

    private fun publishProgress(token: Int, progress: Float) {
        if (generationToken.get() != token) return
        _uiState.update { it.copy(progress = progress.coerceIn(0f, 1f)) }
    }

    // --- Texto ---

    fun setText(value: String) = clearResult { it.copy(text = value, textFormInvalid = false, textFailed = false) }
    fun setTextFont(value: String) = clearResult { it.copy(textFont = value) }
    fun setTextSize(value: String) = clearResult { it.copy(textSize = value, textFormInvalid = false) }
    fun setTextExtrusion(value: String) = clearResult { it.copy(textExtrusion = value, textFormInvalid = false) }
    fun setTextCenter(value: Boolean) = clearResult { it.copy(textCenter = value) }
    fun setTextDrop(value: Boolean) = clearResult { it.copy(textDrop = value) }

    fun generateText() {
        val state = _uiState.value
        val size = parseNumber(state.textSize) ?: 0.0
        val extrusion = parseNumber(state.textExtrusion) ?: 0.0
        if (state.text.trim().isEmpty() || size <= 0.0 || extrusion <= 0.0) {
            _uiState.update { it.copy(textFormInvalid = true) }
            return
        }
        val token = generationToken.incrementAndGet()
        generationJob?.cancel()
        _uiState.update {
            it.copy(
                textFormInvalid = false, textFailed = false, computing = true, progress = 0f,
                mesh = null, preview = null, stats = null, resultLabel = null, suggestedFileName = null,
                limited = false,
            )
        }
        val options = TextStlOptions(
            text = state.text,
            fontFamily = state.textFont,
            sizeMm = size,
            extrusionMm = extrusion,
            centerXY = state.textCenter,
            dropToBed = state.textDrop,
        )
        generationJob = viewModelScope.launch {
            try {
                val outcome = withContext(Dispatchers.Default) {
                    val result = TextStlGenerator.generate(
                        options = options,
                        renderer = textRenderer,
                        onProgress = { progress -> publishProgress(token, progress) },
                        shouldCancel = { generationToken.get() != token },
                    )
                    if (result.empty || result.mesh.isEmpty) {
                        TextGenerationOutcome(result, null, null)
                    } else {
                        TextGenerationOutcome(result, MeshAnalysis.analyze(result.mesh), MeshPreview.build(result.mesh))
                    }
                }
                if (generationToken.get() != token) return@launch
                val safe = sanitize(state.text, "texto")
                _uiState.update { current ->
                    current.copy(
                        computing = false,
                        progress = 1f,
                        mesh = if (outcome.stats != null) outcome.result.mesh else null,
                        preview = outcome.preview,
                        stats = outcome.stats,
                        resultLabel = appContext.getString(R.string.stl_gen_kind_text),
                        suggestedFileName = "texto_" + safe + ".stl",
                        limited = outcome.result.limited,
                        textFailed = outcome.result.empty,
                    )
                }
            } catch (_: GenerationCancelledException) {
                // Cancelado por el usuario.
            } catch (_: CancellationException) {
                // ViewModel destruido.
            } catch (_: Exception) {
                if (generationToken.get() == token) {
                    _uiState.update {
                        it.copy(
                            computing = false, progress = 0f, textFailed = true,
                            notice = appContext.getString(R.string.stl_gen_error),
                        )
                    }
                }
            }
        }
    }

    private data class TextGenerationOutcome(
        val result: TextStlResult,
        val stats: MeshStats?,
        val preview: PreviewMesh?,
    )

    fun prepareRepairHandoff(): Boolean {
        val state = _uiState.value
        val mesh = state.mesh ?: return false
        if (mesh.isEmpty) return false
        StlHandoff.put(
            StlHandoffModel(
                fileName = state.suggestedFileName ?: "texto.stl",
                label = state.resultLabel ?: appContext.getString(R.string.stl_gen_kind_text),
                mesh = mesh,
            ),
        )
        return true
    }

    // --- QR ---

    fun setQrContent(value: String) = clearResult { it.copy(qrContent = value) }.also { refreshQrInfo() }
    fun setQrSize(value: String) = clearResult { it.copy(qrSize = value, qrError = null) }.also { refreshQrInfo() }
    fun setQrBaseHeight(value: String) = clearResult { it.copy(qrBaseHeight = value, qrError = null) }
    fun setQrRelief(value: String) = clearResult { it.copy(qrRelief = value, qrError = null) }
    fun setQrWithPlate(value: Boolean) = clearResult { it.copy(qrWithPlate = value, qrError = null) }
    fun setQrCaption(value: String) = clearResult { it.copy(qrCaption = value, qrError = null) }

    private fun refreshQrInfo() {
        val state = _uiState.value
        val content = state.qrContent
        if (content.isBlank()) {
            _uiState.update { it.copy(qrModules = null, qrRecommendedMm = null, qrBelowRecommended = false, qrError = null) }
            return
        }
        val info = QrStlGenerator.info(content)
        if (info == null) {
            _uiState.update { it.copy(qrModules = null, qrRecommendedMm = null, qrBelowRecommended = false, qrError = QrFormError.TOO_LONG) }
            return
        }
        val size = parseNumber(state.qrSize) ?: 0.0
        _uiState.update {
            it.copy(
                qrModules = info.modules,
                qrRecommendedMm = info.recommendedMinMm,
                qrBelowRecommended = size <= 0.0 || size < info.recommendedMinMm - 1e-6,
                qrError = null,
            )
        }
    }

    fun generateQr() {
        val state = _uiState.value
        val content = state.qrContent
        if (content.isBlank()) {
            _uiState.update { it.copy(qrError = QrFormError.EMPTY) }
            return
        }
        val info = QrStlGenerator.info(content)
        if (info == null) {
            _uiState.update { it.copy(qrError = QrFormError.TOO_LONG, qrModules = null, qrRecommendedMm = null) }
            return
        }
        val size = parseNumber(state.qrSize) ?: 0.0
        val baseHeight = parseNumber(state.qrBaseHeight) ?: 0.0
        val relief = parseNumber(state.qrRelief) ?: 0.0
        if (size <= 0.0 || baseHeight <= 0.0 || relief <= 0.0) {
            _uiState.update { it.copy(qrError = QrFormError.INVALID_VALUES) }
            return
        }
        val token = generationToken.incrementAndGet()
        generationJob?.cancel()
        _uiState.update {
            it.copy(
                qrError = null, computing = true, progress = 0f,
                mesh = null, preview = null, stats = null, resultLabel = null, suggestedFileName = null,
                limited = false,
            )
        }
        val input = QrStlInput(
            content = content,
            sizeMm = size,
            baseHeightMm = baseHeight,
            reliefMm = relief,
            withPlate = state.qrWithPlate,
            caption = state.qrCaption,
        )
        generationJob = viewModelScope.launch {
            try {
                val outcome = withContext(Dispatchers.Default) {
                    val result = QrStlGenerator.generate(
                        input = input,
                        renderer = textRenderer,
                        onProgress = { progress -> publishProgress(token, progress) },
                        shouldCancel = { generationToken.get() != token },
                    )
                    QrGenerationOutcome(result, MeshAnalysis.analyze(result.mesh), MeshPreview.build(result.mesh))
                }
                if (generationToken.get() != token) return@launch
                val safe = sanitize(content, "qr")
                _uiState.update { current ->
                    current.copy(
                        computing = false,
                        progress = 1f,
                        mesh = outcome.result.mesh,
                        preview = outcome.preview,
                        stats = outcome.stats,
                        resultLabel = appContext.getString(R.string.stl_gen_kind_qr),
                        suggestedFileName = "qr_" + safe + ".stl",
                        limited = outcome.result.limited,
                        qrModules = outcome.result.modules,
                        qrRecommendedMm = outcome.result.recommendedMinMm,
                        qrBelowRecommended = outcome.result.belowRecommended,
                        qrError = null,
                    )
                }
            } catch (_: GenerationCancelledException) {
                // Cancelado por el usuario.
            } catch (_: CancellationException) {
                // ViewModel destruido.
            } catch (_: Exception) {
                if (generationToken.get() == token) {
                    _uiState.update {
                        it.copy(
                            computing = false, progress = 0f, qrError = QrFormError.TOO_LONG,
                            notice = appContext.getString(R.string.stl_gen_error),
                        )
                    }
                }
            }
        }
    }

    private data class QrGenerationOutcome(
        val result: QrStlResult,
        val stats: MeshStats,
        val preview: PreviewMesh,
    )

    // --- Paramétrico ---

    fun setParametricPiece(piece: ParametricPiece) {
        if (_uiState.value.parametricPiece == piece) return
        _uiState.update {
            it.copy(
                parametricPiece = piece,
                parametricValues = ParametricForm.defaults(piece),
                parametricErrors = emptyList(),
                mesh = null, preview = null, stats = null, resultLabel = null, suggestedFileName = null,
                limited = false,
            )
        }
        scheduleParametric()
    }

    fun setParametricField(key: String, value: String) {
        _uiState.update { state ->
            state.copy(parametricValues = state.parametricValues + (key to value))
        }
        scheduleParametric()
    }

    private fun scheduleParametric() {
        val version = ++parametricVersion
        parametricJob?.cancel()
        parametricJob = viewModelScope.launch {
            delay(200)
            computeParametric(version)
        }
    }

    private suspend fun computeParametric(version: Int) {
        val state = _uiState.value
        val piece = state.parametricPiece
        val values = state.parametricValues
        val parsed = ParametricForm.parse(piece, values)
        val input = parsed.input
        if (input == null) {
            if (version != parametricVersion || piece != _uiState.value.parametricPiece || values != _uiState.value.parametricValues) return
            _uiState.update { current ->
                current.copy(
                    parametricErrors = parsed.errors,
                    mesh = null, preview = null, stats = null, resultLabel = null, suggestedFileName = null,
                    limited = false, parametricBusy = false,
                )
            }
            return
        }
        _uiState.update { current ->
            if (version == parametricVersion) current.copy(parametricErrors = emptyList(), parametricBusy = true) else current
        }
        val outcome = withContext(Dispatchers.Default) {
            runCatching {
                val mesh = ParametricStlGenerator.generate(input)
                ParametricOutcome(mesh, MeshAnalysis.analyze(mesh), MeshPreview.build(mesh))
            }.getOrNull()
        }
        if (version != parametricVersion || piece != _uiState.value.parametricPiece || values != _uiState.value.parametricValues) return
        if (outcome == null) {
            _uiState.update { current ->
                current.copy(
                    parametricBusy = false, notice = appContext.getString(R.string.stl_gen_error),
                )
            }
            return
        }
        val label = when (piece) {
            ParametricPiece.BOX -> R.string.stl_param_piece_box
            ParametricPiece.CYLINDER -> R.string.stl_param_piece_cylinder
            ParametricPiece.WASHER -> R.string.stl_param_piece_washer
            ParametricPiece.L_BRACKET -> R.string.stl_param_piece_bracket
            ParametricPiece.ORGANIZER -> R.string.stl_param_piece_organizer
            ParametricPiece.DIVIDER -> R.string.stl_param_piece_divider
            ParametricPiece.KEYCHAIN -> R.string.stl_param_piece_keychain
            ParametricPiece.TOLERANCE -> R.string.stl_param_piece_tolerance
        }
        _uiState.update { current ->
            current.copy(
                parametricErrors = emptyList(),
                parametricBusy = false,
                mesh = outcome.mesh,
                preview = outcome.preview,
                stats = outcome.stats,
                resultLabel = appContext.getString(label),
                suggestedFileName = ParametricForm.displayName(piece) + ".stl",
                limited = false,
            )
        }
    }

    private data class ParametricOutcome(
        val mesh: TriangleMesh,
        val stats: MeshStats,
        val preview: PreviewMesh,
    )

    // --- Cancelar y guardar ---

    fun cancelGeneration() {
        generationToken.incrementAndGet()
        generationJob?.cancel()
        _uiState.update {
            it.copy(
                computing = false, progress = 0f,
                notice = appContext.getString(R.string.stl_gen_cancelled),
            )
        }
    }

    fun saveCurrent() {
        val state = _uiState.value
        val mesh = state.mesh ?: return
        if (mesh.isEmpty || state.computing || state.saving || state.pendingExport != null || state.parametricBusy) return
        val fileName = state.suggestedFileName ?: "modelo.stl"
        val pending = PendingExport(
            id = nextExportId++,
            fileName = fileName,
            write = { output -> StlCodec.writeBinary(mesh, output) },
        )
        _uiState.update { it.copy(pendingExport = pending) }
    }

    fun onSaveResult(uri: Uri?) {
        if (uri == null) {
            onSaveCancelled()
            return
        }
        val pending = _uiState.value.pendingExport ?: return
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val output = appContext.contentResolver.openOutputStream(uri, "wt")
                        ?: throw IOException("Sin salida")
                    output.use { stream -> pending.write(stream) }
                }
                _uiState.update {
                    it.copy(
                        saving = false,
                        pendingExport = null,
                        notice = appContext.getString(R.string.stl_saved, pending.fileName),
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        pendingExport = null,
                        notice = appContext.getString(R.string.stl_error_save),
                    )
                }
            }
        }
    }

    fun onSaveCancelled() {
        _uiState.update {
            it.copy(
                saving = false,
                pendingExport = null,
                notice = appContext.getString(R.string.stl_save_cancelled),
            )
        }
    }

    override fun onCleared() {
        generationToken.incrementAndGet()
        generationJob?.cancel()
        parametricJob?.cancel()
        super.onCleared()
    }
}
