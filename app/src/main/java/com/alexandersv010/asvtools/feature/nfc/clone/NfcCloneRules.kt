package com.alexandersv010.asvtools.feature.nfc.clone

/** Motivos por los que una etiqueta no sirve como origen de la copia. */
enum class NfcCloneSourceError {
    NO_NDEF,
    EMPTY_MESSAGE,
    TOO_LARGE,
}

/**
 * Validaciones puras de la copia de NDEF entre etiquetas.
 *
 * La copia es byte a byte: solo se comprueba que el origen tenga un mensaje
 * NDEF no vacío y de tamaño razonable, y que la etiqueta de destino tenga
 * capacidad suficiente. Nada se envía fuera del móvil.
 */
object NfcCloneRules {

    /** Límite prudente para una copia manual entre etiquetas. */
    const val MAX_SOURCE_BYTES = 8_192

    fun validateSource(hasNdef: Boolean, messageBytes: Int): NfcCloneSourceError? = when {
        !hasNdef -> NfcCloneSourceError.NO_NDEF
        messageBytes <= 0 -> NfcCloneSourceError.EMPTY_MESSAGE
        messageBytes > MAX_SOURCE_BYTES -> NfcCloneSourceError.TOO_LARGE
        else -> null
    }

    fun fitsTarget(messageBytes: Int, targetMaxSize: Int): Boolean =
        messageBytes > 0 && targetMaxSize >= messageBytes

    /** Texto corto con el número de registros y el tamaño del NDEF. */
    fun summary(recordCount: Int, messageBytes: Int): String {
        val records = if (recordCount == 1) "1 registro" else "$recordCount registros"
        return "$records · $messageBytes bytes"
    }
}
