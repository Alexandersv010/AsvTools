package com.alexandersv010.asvtools.feature.printers.spools

import android.content.Context
import android.net.Uri
import android.nfc.NdefMessage
import android.nfc.Tag
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.FilamentSpoolEntity
import com.alexandersv010.asvtools.data.repository.FilamentSpoolRepository
import com.alexandersv010.asvtools.feature.nfc.clone.NfcRawReadOutcome
import com.alexandersv010.asvtools.feature.nfc.clone.NfcRawReader
import com.alexandersv010.asvtools.feature.nfc.writer.NfcTagWriter
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteOutcome
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import com.alexandersv010.asvtools.feature.printers.gcode.GcodeAnalysisOptions
import com.alexandersv010.asvtools.feature.printers.gcode.GcodeAnalyzer
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val NFC_TIMEOUT_MS = 15_000L
private const val MAX_TEMP_C = 400

/** Campos que pueden fallar al guardar una bobina. */
enum class SpoolField {
    DIAMETER,
    INITIAL,
    REMAINING,
    PRICE,
    DATE,
    TEMPERATURE,
}

/** Estado editable de una bobina (alta o edición). */
data class SpoolFormState(
    val id: Long = 0L,
    val brand: String = "",
    val material: FilamentMaterial = FilamentMaterial.PLA,
    val colorName: String = "",
    val colorHex: String = "1E88E5",
    val diameterText: String = "1.75",
    val initialText: String = "1000",
    val remainingText: String = "1000",
    val priceText: String = "",
    val purchaseDateText: String = "",
    val minTempText: String = "190",
    val maxTempText: String = "220",
    val invalid: Set<SpoolField> = emptySet(),
    val fromNfc: Boolean = false,
)

/** Un consumo pendiente de confirmar tras analizar un G-code. */
data class GcodeConsumption(
    val spoolId: Long,
    val fileName: String,
    val grams: Double,
    val remainingAfter: Double,
)

enum class SpoolNotice {
    SAVED,
    DELETED,
    CONSUMED,
    GCODE_FAILED,
    GCODE_APPLIED,
    NFC_READ_OK,
    NFC_READ_NOT_OPENSPOOL,
    NFC_READ_FAILED,
    NFC_WRITE_OK,
    NFC_WRITE_READ_ONLY,
    NFC_WRITE_TOO_LARGE,
    NFC_WRITE_FAILED,
}

enum class SpoolNfcMode { READ, WRITE }

data class FilamentSpoolsUiState(
    val spools: List<FilamentSpoolEntity> = emptyList(),
    val loading: Boolean = true,
    val form: SpoolFormState? = null,
    val detailId: Long? = null,
    val pendingDeleteId: Long? = null,
    val consumeText: String = "",
    val consumeError: Boolean = false,
    val gcodePending: GcodeConsumption? = null,
    val gcodeLoading: Boolean = false,
    val nfcMode: SpoolNfcMode? = null,
    val nfcBusy: Boolean = false,
    val busy: Boolean = false,
    val notice: SpoolNotice? = null,
)

/**
 * Inventario de bobinas de filamento.
 *
 * Guarda las bobinas en Room, resta consumo a mano o con el peso de filamento
 * del analizador de G-code existente, y lee o escribe etiquetas OpenSpool con
 * el lector y el escritor NFC que ya tiene la app. Todo ocurre en el móvil.
 */
@HiltViewModel
class FilamentSpoolsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: FilamentSpoolRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FilamentSpoolsUiState())
    val uiState: StateFlow<FilamentSpoolsUiState> = _uiState.asStateFlow()

    private var pendingWriteMessage: NdefMessage? = null

    init {
        viewModelScope.launch {
            repository.observeAll().collect { list ->
                _uiState.update { state -> state.copy(spools = list, loading = false) }
            }
        }
    }

    // --- Navegación interna --------------------------------------------------

    fun openNewForm() {
        val defaults = SpoolMath.defaultTemps(FilamentMaterial.PLA)
        _uiState.update { state ->
            state.copy(
                form = SpoolFormState(
                    minTempText = defaults.nozzleMinC.toString(),
                    maxTempText = defaults.nozzleMaxC.toString(),
                ),
                detailId = null,
                notice = null,
            )
        }
    }

    fun openEditForm(spool: FilamentSpoolEntity) {
        val material = FilamentMaterial.fromToken(spool.material) ?: FilamentMaterial.PLA
        val temps = SpoolMath.defaultTemps(material)
        _uiState.update { state ->
            state.copy(
                form = SpoolFormState(
                    id = spool.id,
                    brand = spool.brand,
                    material = material,
                    colorName = spool.colorName,
                    colorHex = spool.colorHex,
                    diameterText = spool.diameterMm.toPlainText(),
                    initialText = spool.initialGrams.toPlainText(),
                    remainingText = spool.remainingGrams.toPlainText(),
                    priceText = if (spool.price > 0.0) spool.price.toPlainText() else "",
                    purchaseDateText = spool.purchaseDate,
                    minTempText = (spool.minTempC.takeIf { it > 0 } ?: temps.nozzleMinC).toString(),
                    maxTempText = (spool.maxTempC.takeIf { it > 0 } ?: temps.nozzleMaxC).toString(),
                ),
                detailId = null,
                notice = null,
            )
        }
    }

    fun closeForm() {
        _uiState.update { state -> state.copy(form = null) }
    }

    fun updateForm(form: SpoolFormState) {
        _uiState.update { state -> state.copy(form = form) }
    }

    fun setFormMaterial(material: FilamentMaterial) {
        val temps = SpoolMath.defaultTemps(material)
        _uiState.update { state ->
            val form = state.form ?: return@update state
            state.copy(
                form = form.copy(
                    material = material,
                    minTempText = temps.nozzleMinC.toString(),
                    maxTempText = temps.nozzleMaxC.toString(),
                ),
            )
        }
    }

    fun selectSpool(spoolId: Long?) {
        _uiState.update { state ->
            state.copy(
                detailId = spoolId,
                pendingDeleteId = null,
                consumeText = "",
                consumeError = false,
                notice = null,
            )
        }
    }

    fun clearNotice() {
        _uiState.update { state -> state.copy(notice = null) }
    }

    // --- Guardar y borrar ----------------------------------------------------

    fun saveForm() {
        val form = _uiState.value.form ?: return
        val invalid = mutableSetOf<SpoolField>()
        val diameter = SpoolMath.parseNumber(form.diameterText)
            ?.takeIf { value -> value in 0.5..10.0 }
        if (diameter == null) invalid += SpoolField.DIAMETER
        val initial = SpoolMath.parseNumber(form.initialText)
            ?.takeIf { value -> value > 0.0 && value <= SpoolMath.MAX_GRAMS }
        if (initial == null) invalid += SpoolField.INITIAL
        val remaining = SpoolMath.parseNumber(form.remainingText)
            ?.takeIf { value -> value >= 0.0 && (initial == null || value <= initial) }
        if (remaining == null) invalid += SpoolField.REMAINING
        val price = if (form.priceText.isBlank()) {
            0.0
        } else {
            SpoolMath.parseNumber(form.priceText)
                ?.takeIf { value -> value >= 0.0 && value <= SpoolMath.MAX_PRICE }
        }
        if (price == null) invalid += SpoolField.PRICE
        val date = SpoolMath.normalizePurchaseDate(form.purchaseDateText)
        if (date == null) invalid += SpoolField.DATE
        val defaults = SpoolMath.defaultTemps(form.material)
        val minTemp = if (form.minTempText.isBlank()) {
            defaults.nozzleMinC
        } else {
            SpoolMath.parseNumber(form.minTempText)?.toInt()?.takeIf { value ->
                value in 0..MAX_TEMP_C && form.minTempText.trim().toIntOrNull() != null
            }
        }
        val maxTemp = if (form.maxTempText.isBlank()) {
            defaults.nozzleMaxC
        } else {
            SpoolMath.parseNumber(form.maxTempText)?.toInt()?.takeIf { value ->
                value in 0..MAX_TEMP_C && form.maxTempText.trim().toIntOrNull() != null
            }
        }
        if (minTemp == null || maxTemp == null || minTemp > maxTemp) {
            invalid += SpoolField.TEMPERATURE
        }

        if (invalid.isNotEmpty()) {
            _uiState.update { state -> state.copy(form = form.copy(invalid = invalid)) }
            return
        }

        val hex = SpoolMath.normalizeColorHex(form.colorHex) ?: "000000"
        val now = System.currentTimeMillis()
        val draft = FilamentSpoolEntity(
            id = form.id,
            brand = form.brand.trim().take(60),
            material = form.material.name,
            colorName = form.colorName.trim().take(40),
            colorHex = hex,
            diameterMm = diameter!!,
            initialGrams = initial!!,
            remainingGrams = remaining!!,
            price = price!!,
            purchaseDate = date.orEmpty(),
            minTempC = minTemp!!,
            maxTempC = maxTemp!!,
            createdAt = now,
            updatedAt = now,
        )

        viewModelScope.launch {
            if (draft.id > 0L) {
                val existing = repository.get(draft.id)
                repository.update(draft.copy(createdAt = existing?.createdAt ?: now))
            } else {
                repository.insert(draft)
            }
            _uiState.update { state ->
                state.copy(form = null, detailId = null, notice = SpoolNotice.SAVED)
            }
        }
    }

    fun askDelete(spoolId: Long) {
        _uiState.update { state -> state.copy(pendingDeleteId = spoolId) }
    }

    fun cancelDelete() {
        _uiState.update { state -> state.copy(pendingDeleteId = null) }
    }

    fun confirmDelete() {
        val spoolId = _uiState.value.pendingDeleteId ?: return
        val spool = _uiState.value.spools.firstOrNull { it.id == spoolId } ?: return
        viewModelScope.launch {
            repository.delete(spool)
            _uiState.update { state ->
                state.copy(
                    pendingDeleteId = null,
                    detailId = null,
                    notice = SpoolNotice.DELETED,
                )
            }
        }
    }

    // --- Consumo manual ------------------------------------------------------

    fun setConsumeText(raw: String) {
        _uiState.update { state -> state.copy(consumeText = raw, consumeError = false) }
    }

    fun consumeManual() {
        val state = _uiState.value
        val spool = state.spools.firstOrNull { it.id == state.detailId } ?: return
        val grams = SpoolMath.parseNumber(state.consumeText)?.takeIf { value -> value > 0.0 }
        if (grams == null) {
            _uiState.update { current -> current.copy(consumeError = true) }
            return
        }
        applyConsumption(spool, grams, SpoolNotice.CONSUMED)
    }

    // --- Consumo desde G-code ------------------------------------------------

    fun pickGcode(uri: Uri) {
        val state = _uiState.value
        val spool = state.spools.firstOrNull { it.id == state.detailId } ?: return
        if (state.gcodeLoading) return
        _uiState.update { current -> current.copy(gcodeLoading = true, notice = null) }
        viewModelScope.launch {
            val analysis = withContext(Dispatchers.IO) {
                runCatching {
                    val name = displayName(uri)
                    val size = fileSize(uri)
                    val material = FilamentMaterial.fromToken(spool.material) ?: FilamentMaterial.PLA
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Sin entrada")
                    input.use { stream ->
                        GcodeAnalyzer.analyzeBlocking(
                            input = stream,
                            fileName = name,
                            fileSizeBytes = size,
                            options = GcodeAnalysisOptions(
                                filamentDiameterMm = spool.diameterMm,
                                material = material,
                                checkVolume = false,
                            ),
                        )
                    }
                }.getOrNull()
            }
            _uiState.update { current ->
                if (analysis == null || analysis.filamentGrams <= 0.0) {
                    current.copy(gcodeLoading = false, notice = SpoolNotice.GCODE_FAILED)
                } else {
                    current.copy(
                        gcodeLoading = false,
                        gcodePending = GcodeConsumption(
                            spoolId = spool.id,
                            fileName = analysis.fileName,
                            grams = analysis.filamentGrams,
                            remainingAfter = SpoolMath.afterConsumption(
                                spool.remainingGrams,
                                analysis.filamentGrams,
                            ),
                        ),
                    )
                }
            }
        }
    }

    fun confirmGcode() {
        val pending = _uiState.value.gcodePending ?: return
        val spool = _uiState.value.spools.firstOrNull { it.id == pending.spoolId } ?: run {
            _uiState.update { state -> state.copy(gcodePending = null) }
            return
        }
        _uiState.update { state -> state.copy(gcodePending = null) }
        applyConsumption(spool, pending.grams, SpoolNotice.GCODE_APPLIED)
    }

    fun cancelGcode() {
        _uiState.update { state -> state.copy(gcodePending = null) }
    }

    private fun applyConsumption(spool: FilamentSpoolEntity, grams: Double, notice: SpoolNotice) {
        val remaining = SpoolMath.afterConsumption(spool.remainingGrams, grams)
        val updated = spool.copy(
            remainingGrams = remaining,
            updatedAt = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            repository.update(updated)
            _uiState.update { state ->
                state.copy(consumeText = "", consumeError = false, notice = notice)
            }
        }
    }

    // --- NFC: OpenSpool ------------------------------------------------------

    fun startNfcRead() {
        pendingWriteMessage = null
        _uiState.update { state ->
            state.copy(
                nfcMode = SpoolNfcMode.READ,
                nfcBusy = false,
                detailId = null,
                form = null,
                notice = null,
            )
        }
    }

    fun startNfcWrite() {
        val state = _uiState.value
        val spool = state.spools.firstOrNull { it.id == state.detailId } ?: return
        pendingWriteMessage = OpenSpoolNfc.messageFor(spool)
        _uiState.update { current ->
            current.copy(nfcMode = SpoolNfcMode.WRITE, nfcBusy = false, notice = null)
        }
    }

    fun cancelNfc() {
        pendingWriteMessage = null
        _uiState.update { state ->
            state.copy(nfcMode = null, nfcBusy = false)
        }
    }

    fun onTagDiscovered(tag: Tag) {
        val state = _uiState.value
        val mode = state.nfcMode ?: return
        if (state.nfcBusy) return

        when (mode) {
            SpoolNfcMode.READ -> readOpenSpoolTag(tag)
            SpoolNfcMode.WRITE -> writeOpenSpoolTag(tag)
        }
    }

    private fun readOpenSpoolTag(tag: Tag) {
        _uiState.update { state -> state.copy(nfcBusy = true) }
        viewModelScope.launch {
            val data = withContext(Dispatchers.IO) {
                when (val raw = runCatching { NfcRawReader.read(tag) }.getOrNull()) {
                    is NfcRawReadOutcome.Success ->
                        OpenSpoolNfc.read(raw.message)
                    else -> null
                }
            }
            if (data == null) {
                _uiState.update { state ->
                    state.copy(nfcBusy = false, nfcMode = null, notice = SpoolNotice.NFC_READ_NOT_OPENSPOOL)
                }
                return@launch
            }

            val material = FilamentMaterial.fromToken(data.material) ?: FilamentMaterial.PLA
            val temps = SpoolMath.defaultTemps(material)
            val weight = data.weightGrams ?: 1000.0
            _uiState.update { state ->
                state.copy(
                    nfcBusy = false,
                    nfcMode = null,
                    notice = SpoolNotice.NFC_READ_OK,
                    form = SpoolFormState(
                        brand = data.brand,
                        material = material,
                        colorName = "",
                        colorHex = data.colorHex,
                        diameterText = (data.diameterMm ?: 1.75).toPlainText(),
                        initialText = weight.toPlainText(),
                        remainingText = weight.toPlainText(),
                        minTempText = (data.minTempC?.takeIf { it > 0 } ?: temps.nozzleMinC).toString(),
                        maxTempText = (data.maxTempC?.takeIf { it > 0 } ?: temps.nozzleMaxC).toString(),
                        fromNfc = true,
                    ),
                )
            }
        }
    }

    private fun writeOpenSpoolTag(tag: Tag) {
        val message = pendingWriteMessage ?: run {
            cancelNfc()
            return
        }
        _uiState.update { state -> state.copy(nfcBusy = true) }
        viewModelScope.launch {
            val outcome = try {
                withTimeout(NFC_TIMEOUT_MS) {
                    withContext(Dispatchers.IO) { NfcTagWriter.write(tag, message) }
                }
            } catch (_: TimeoutCancellationException) {
                NfcWriteOutcome.TimedOut
            }
            pendingWriteMessage = null
            val notice = when (outcome) {
                is NfcWriteOutcome.Success -> SpoolNotice.NFC_WRITE_OK
                NfcWriteOutcome.ReadOnly -> SpoolNotice.NFC_WRITE_READ_ONLY
                is NfcWriteOutcome.TooLarge -> SpoolNotice.NFC_WRITE_TOO_LARGE
                else -> SpoolNotice.NFC_WRITE_FAILED
            }
            _uiState.update { state ->
                state.copy(nfcBusy = false, nfcMode = null, notice = notice)
            }
        }
    }

    // --- Apoyo ---------------------------------------------------------------

    private fun displayName(uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
    }.getOrNull() ?: "archivo.gcode"

    private fun fileSize(uri: Uri): Long? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index >= 0 && cursor.moveToFirst() && !cursor.isNull(index)) {
                    cursor.getLong(index)
                } else {
                    null
                }
            }
    }.getOrNull()

    private fun Double.toPlainText(): String =
        if (this == toLong().toDouble()) toLong().toString() else toString()
}
