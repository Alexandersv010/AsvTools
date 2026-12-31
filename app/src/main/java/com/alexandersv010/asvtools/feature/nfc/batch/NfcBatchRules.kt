package com.alexandersv010.asvtools.feature.nfc.batch

import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteOutcome
import java.util.Locale

/**
 * Reglas puras de la escritura por lotes.
 *
 * No toca Android: traduce el resultado del escritor NDEF a un estado visible
 * del lote, valida cuántas etiquetas se piden y resume los resultados.
 */
object NfcBatchRules {

    const val MIN_TOTAL = 1
    const val MAX_TOTAL = 100
    const val DEFAULT_TOTAL = 5

    /** Número de etiquetas del lote; null si no es un entero entre 1 y 100. */
    fun parseTotal(raw: String): Int? =
        raw.trim().toIntOrNull()?.takeIf { value -> value in MIN_TOTAL..MAX_TOTAL }

    fun totalError(raw: String): NfcBatchTotalError? = when {
        raw.isBlank() -> NfcBatchTotalError.EMPTY
        parseTotal(raw) == null -> NfcBatchTotalError.RANGE
        else -> null
    }

    /** Una etiqueta de solo lectura se marca como protegida; el resto de fallos, fallida. */
    fun statusFor(outcome: NfcWriteOutcome): NfcBatchStatus = when (outcome) {
        is NfcWriteOutcome.Success -> NfcBatchStatus.WRITTEN
        NfcWriteOutcome.ReadOnly -> NfcBatchStatus.READ_ONLY
        else -> NfcBatchStatus.FAILED
    }

    /** UID legible `AA:BB:CC` a partir de los bytes de la etiqueta. */
    fun formatUid(id: ByteArray?): String =
        id?.joinToString(separator = ":") { byte ->
            String.format(Locale.US, "%02X", byte)
        }.orEmpty()

    /** El lote se cierra cuando se alcanza el total pedido. */
    fun isComplete(completed: Int, total: Int): Boolean = total > 0 && completed >= total

    fun summarize(items: List<NfcBatchItem>): NfcBatchSummary = NfcBatchSummary(
        written = items.count { item -> item.status == NfcBatchStatus.WRITTEN },
        readOnly = items.count { item -> item.status == NfcBatchStatus.READ_ONLY },
        failed = items.count { item -> item.status == NfcBatchStatus.FAILED },
    )
}
