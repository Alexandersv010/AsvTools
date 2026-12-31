package com.alexandersv010.asvtools.feature.nfc.clone

import com.alexandersv010.asvtools.feature.nfc.reader.NfcRecord
import com.alexandersv010.asvtools.feature.nfc.reader.NfcTagKind
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteOutcome

/** Fase de la copia de una etiqueta a otra. */
enum class NfcClonePhase {
    WAITING_SOURCE,
    WAITING_TARGET,
    WRITING,
    SUCCESS,
    ERROR,
}

/** Contenido ya leído que se copiará tal cual. */
data class NfcCloneSource(
    val uid: String,
    val bytes: Int,
    val kind: NfcTagKind,
    val summary: String,
    val records: List<NfcRecord>,
)

/** Avisos al leer la etiqueta de origen o al repetir. */
enum class NfcCloneMessage {
    SOURCE_NO_NDEF,
    SOURCE_EMPTY,
    SOURCE_TOO_LARGE,
    SOURCE_READ_FAILED,
    SAME_TAG,
}

/** Estado de «Copiar etiqueta». */
data class NfcCloneUiState(
    val phase: NfcClonePhase = NfcClonePhase.WAITING_SOURCE,
    val isWorking: Boolean = false,
    val source: NfcCloneSource? = null,
    val targetUid: String? = null,
    val bytesWritten: Int? = null,
    val failure: NfcWriteOutcome? = null,
    val message: NfcCloneMessage? = null,
)
