package com.alexandersv010.asvtools.feature.nfc.batch

import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteDraft
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteOutcome
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWritePreview
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteValidation

/** Fase de la escritura por lotes. */
enum class NfcBatchPhase {
    FORM,
    WAITING,
    WRITING,
    SUMMARY,
}

/** Resultado de una etiqueta del lote. */
enum class NfcBatchStatus {
    WRITTEN,
    READ_ONLY,
    FAILED,
}

/** Error del número de etiquetas pedido. */
enum class NfcBatchTotalError {
    EMPTY,
    RANGE,
}

/** Una etiqueta procesada dentro del lote. */
data class NfcBatchItem(
    val index: Int,
    val uid: String,
    val status: NfcBatchStatus,
    val outcome: NfcWriteOutcome,
    val historySaved: Boolean = true,
)

/** Recuento final del lote. */
data class NfcBatchSummary(
    val written: Int,
    val readOnly: Int,
    val failed: Int,
)

/** Estado completo de la pantalla de escritura por lotes. */
data class NfcBatchUiState(
    val draft: NfcWriteDraft = NfcWriteDraft(),
    val preview: NfcWritePreview? = null,
    val validation: NfcWriteValidation? = null,
    val totalText: String = NfcBatchRules.DEFAULT_TOTAL.toString(),
    val totalError: NfcBatchTotalError? = null,
    val phase: NfcBatchPhase = NfcBatchPhase.FORM,
    val total: Int = 0,
    val items: List<NfcBatchItem> = emptyList(),
    val stopped: Boolean = false,
) {
    val completed: Int get() = items.size
    val summary: NfcBatchSummary get() = NfcBatchRules.summarize(items)
}
