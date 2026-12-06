package com.alexandersv010.asvtools.feature.nfc.writer

import android.nfc.FormatException
import android.nfc.NdefMessage
import android.nfc.Tag
import android.nfc.TagLostException
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import java.io.IOException
import java.util.Locale

/** Resultado de intentar escribir un mensaje. */
sealed interface NfcWriteOutcome {

    data class Success(
        val uid: String,
        val bytesWritten: Int,
        val capacityBytes: Int,
        val technologies: List<String>,
    ) : NfcWriteOutcome

    /** La etiqueta tiene NDEF pero está bloqueada o marcada como solo lectura. */
    data object ReadOnly : NfcWriteOutcome

    /** El mensaje no cabe en la capacidad de la etiqueta. */
    data class TooLarge(val requiredBytes: Int, val capacityBytes: Int) : NfcWriteOutcome

    /** No tiene NDEF ni se puede formatear. */
    data object NotSupported : NfcWriteOutcome

    /** NdefFormatable rechazó el formateo (tamaño o protección). */
    data object FormatFailed : NfcWriteOutcome

    data object TagLost : NfcWriteOutcome

    data object TimedOut : NfcWriteOutcome

    data object Failed : NfcWriteOutcome
}

/** Resultado de intentar dejar la etiqueta como solo lectura. */
sealed interface NfcLockOutcome {
    data object Success : NfcLockOutcome
    data object AlreadyReadOnly : NfcLockOutcome
    data object NotSupported : NfcLockOutcome
    data object TagLost : NfcLockOutcome
    data object TimedOut : NfcLockOutcome
    data object Failed : NfcLockOutcome
}

/**
 * Escritura real sobre una etiqueta.
 *
 * Se ejecuta siempre en IO. Con NDEF: `connect()`, comprobación de
 * `isWritable` y de `maxSize` antes de tocar el contenido, `writeNdefMessage`
 * y `close()` en `finally`. Sin NDEF: formatea con [NdefFormatable], que tolera
 * más tipos de etiqueta. Nunca se escribe si el mensaje no cabe o si la
 * etiqueta es de solo lectura.
 */
object NfcTagWriter {

    fun write(tag: Tag, message: NdefMessage): NfcWriteOutcome {
        val messageBytes = message.toByteArray()
        val ndef = Ndef.get(tag)

        if (ndef != null) {
            return try {
                ndef.connect()
                when {
                    !ndef.isWritable -> NfcWriteOutcome.ReadOnly
                    ndef.maxSize < messageBytes.size ->
                        NfcWriteOutcome.TooLarge(messageBytes.size, ndef.maxSize)
                    else -> {
                        ndef.writeNdefMessage(message)
                        NfcWriteOutcome.Success(
                            uid = tag.uidHex(),
                            bytesWritten = messageBytes.size,
                            capacityBytes = ndef.maxSize,
                            technologies = tag.technologyNames(),
                        )
                    }
                }
            } catch (_: TagLostException) {
                NfcWriteOutcome.TagLost
            } catch (_: IOException) {
                NfcWriteOutcome.Failed
            } catch (_: SecurityException) {
                NfcWriteOutcome.Failed
            } finally {
                runCatching { ndef.close() }
            }
        }

        val formatable = NdefFormatable.get(tag) ?: return NfcWriteOutcome.NotSupported

        return try {
            formatable.connect()
            formatable.format(message)
            NfcWriteOutcome.Success(
                uid = tag.uidHex(),
                bytesWritten = messageBytes.size,
                capacityBytes = 0,
                technologies = tag.technologyNames(),
            )
        } catch (_: TagLostException) {
            NfcWriteOutcome.TagLost
        } catch (error: IOException) {
            if (error.message?.contains("read-only", ignoreCase = true) == true) {
                NfcWriteOutcome.ReadOnly
            } else {
                NfcWriteOutcome.FormatFailed
            }
        } catch (_: FormatException) {
            NfcWriteOutcome.FormatFailed
        } catch (_: SecurityException) {
            NfcWriteOutcome.FormatFailed
        } finally {
            runCatching { formatable.close() }
        }
    }

    /** `makeReadOnly` es irreversible; la UI lo confirma dos veces. */
    fun makeReadOnly(tag: Tag): NfcLockOutcome {
        val ndef = Ndef.get(tag)

        if (ndef != null) {
            return try {
                ndef.connect()
                if (!ndef.isWritable) {
                    NfcLockOutcome.AlreadyReadOnly
                } else {
                    ndef.makeReadOnly()
                    NfcLockOutcome.Success
                }
            } catch (_: TagLostException) {
                NfcLockOutcome.TagLost
            } catch (_: IOException) {
                NfcLockOutcome.Failed
            } catch (_: SecurityException) {
                NfcLockOutcome.Failed
            } finally {
                runCatching { ndef.close() }
            }
        }

        // NdefFormatable solo formatea; no ofrece makeReadOnly. Bloquear una
        // etiqueta sin NDEF exigiría formatearla antes y volver a detectarla,
        // así que no se toca y se informa de que no es compatible.
        return NfcLockOutcome.NotSupported
    }

    private fun Tag.uidHex(): String =
        id?.joinToString(separator = ":") { byte -> String.format(Locale.US, "%02X", byte) }
            ?: ""

    private fun Tag.technologyNames(): List<String> =
        techList.map { name -> name.substringAfterLast('.') }.sorted()
}
