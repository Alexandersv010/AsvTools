package com.alexandersv010.asvtools.feature.nfc.clone

import android.nfc.NdefMessage
import android.nfc.Tag
import android.nfc.tech.Ndef

/** Resultado de leer el mensaje NDEF en bruto de una etiqueta. */
sealed interface NfcRawReadOutcome {
    data class Success(
        val message: NdefMessage,
        val bytes: Int,
    ) : NfcRawReadOutcome

    data class Failure(val error: NfcCloneSourceError) : NfcRawReadOutcome
    data object ReadFailed : NfcRawReadOutcome
}

/**
 * Lee el NDEF original sin reconstruirlo.
 *
 * Se usa el mismo [NdefMessage] que entrega Android para conservar todos los
 * registros, tipos y cargas tal cual; [NfcCloneRules] valida que exista, no
 * esté vacío y no supere el límite.
 */
object NfcRawReader {

    fun read(tag: Tag): NfcRawReadOutcome {
        val ndef = Ndef.get(tag) ?: return NfcRawReadOutcome.Failure(NfcCloneSourceError.NO_NDEF)

        return try {
            ndef.connect()
            val message = ndef.ndefMessage
                ?: return NfcRawReadOutcome.Failure(NfcCloneSourceError.EMPTY_MESSAGE)
            val bytes = message.toByteArray().size
            val error = NfcCloneRules.validateSource(hasNdef = true, messageBytes = bytes)
            if (error != null) {
                NfcRawReadOutcome.Failure(error)
            } else {
                NfcRawReadOutcome.Success(message, bytes)
            }
        } catch (_: Exception) {
            NfcRawReadOutcome.ReadFailed
        } finally {
            runCatching { ndef.close() }
        }
    }
}
