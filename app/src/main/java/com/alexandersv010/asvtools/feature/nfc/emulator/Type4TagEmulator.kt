package com.alexandersv010.asvtools.feature.nfc.emulator

/**
 * Límites y códigos del NFC Forum Type 4 Tag que se emula.
 *
 * La etiqueta se anuncia como versión 2.0 del mapeo, con un único fichero
 * NDEF de 1 KB y acceso de escritura cerrado: el emulador nunca acepta
 * escrituras.
 */
internal object Type4TagLimits {

    /** AID del NDEF Tag Application (D2760000850101). */
    val NDEF_APPLICATION_AID = byteArrayOf(
        0xD2.toByte(), 0x76, 0x00, 0x00, 0x85.toByte(), 0x01, 0x01,
    )

    const val CC_FILE_ID = 0xE103
    const val NDEF_FILE_ID = 0xE104

    /** Tamaño del fichero NDEF, incluidos los dos bytes de NLEN. */
    const val MAX_NDEF_FILE_SIZE = 0x0400

    /** Máximo NDEF que cabe: el fichero menos el NLEN. */
    const val MAX_NDEF_MESSAGE_SIZE = MAX_NDEF_FILE_SIZE - 2

    /** MLe y MLc anunciados en el CC. */
    const val MLE = 0x003B
    const val MLC = 0x0034

    /** Byte de acceso del CC: 0x00 = acceso libre / sin escritura. */
    const val ACCESS_GRANTED = 0x00
    const val WRITE_ACCESS_DENIED = 0x00
}

/** Status words ISO 7816-4 que usa el emulador. */
internal object StatusWords {
    const val OK = 0x9000
    const val WRONG_LENGTH = 0x6700
    const val COMMAND_NOT_ALLOWED = 0x6986
    const val FILE_NOT_FOUND = 0x6A82
    const val INCORRECT_PARAMETERS = 0x6A81
    const val WRONG_P1P2 = 0x6B00
    const val INS_NOT_SUPPORTED = 0x6D00
    const val CLA_NOT_SUPPORTED = 0x6E00

    fun bytes(status: Int): ByteArray = byteArrayOf(
        ((status shr 8) and 0xFF).toByte(),
        (status and 0xFF).toByte(),
    )
}

/** Respuesta a un APDU: datos (pueden ser vacíos), SW y si fue el SELECT del AID. */
internal data class ApduResponse(
    val data: ByteArray,
    val status: Int,
    val applicationSelected: Boolean = false,
) {
    fun toByteArray(): ByteArray = data + StatusWords.bytes(status)
}

/**
 * Implementación del NDEF Tag Application de un Type 4 Tag.
 *
 * Es la parte crítica del emulador y no toca Android: recibe APDUs y devuelve
 * la respuesta, así se puede razonar y probar como una máquina de estados.
 *
 * - SELECT del AID → `9000` sin datos. El FCI es opcional y iOS se atasca si
 *   se devuelve uno; Android acepta ambas formas.
 * - SELECT de `E103` (CC) y `E104` (NDEF) → `9000`.
 * - READ BINARY → datos desde el offset pedido; si el lector pide más de lo que
 *   queda, se devuelve lo disponible con `9000`, que es lo que permite ISO 7816.
 * - Cualquier otra cosa → error, sin cambiar de fichero seleccionado.
 */
internal class Type4TagEmulator(ndefMessage: ByteArray) {

    private enum class Selection { NONE, APPLICATION, CC, NDEF }

    private val ccFile = buildCapabilityContainer()
    private val ndefFile = buildNdefFile(ndefMessage)
    private var selected = Selection.NONE

    fun process(command: ByteArray): ApduResponse {
        if (command.size < 4) return failure(StatusWords.WRONG_LENGTH)

        val cla = command.u8(0)
        val ins = command.u8(1)
        val p1 = command.u8(2)
        val p2 = command.u8(3)

        if (cla != 0x00) return failure(StatusWords.CLA_NOT_SUPPORTED)

        return when (ins) {
            0xA4 -> select(command, p1, p2)
            0xB0 -> readBinary(command, p1, p2)
            else -> failure(StatusWords.INS_NOT_SUPPORTED)
        }
    }

    private fun select(command: ByteArray, p1: Int, p2: Int): ApduResponse {
        if (p1 == 0x04 && p2 == 0x00) return selectApplication(command)
        if (p1 == 0x00 && (p2 == 0x0C || p2 == 0x00)) return selectFile(command)
        return failure(StatusWords.INCORRECT_PARAMETERS)
    }

    private fun selectApplication(command: ByteArray): ApduResponse {
        if (command.size < 5) return failure(StatusWords.WRONG_LENGTH)

        val length = command.u8(4)
        if (length == 0 || command.size < 5 + length) {
            return failure(StatusWords.WRONG_LENGTH)
        }

        val aid = command.copyOfRange(5, 5 + length)
        if (!aid.contentEquals(Type4TagLimits.NDEF_APPLICATION_AID)) {
            return failure(StatusWords.FILE_NOT_FOUND)
        }

        selected = Selection.APPLICATION
        // Sin FCI a propósito: solo 9000. Añadirlo rompe la lectura en iOS.
        return ApduResponse(data = ByteArray(0), status = StatusWords.OK, applicationSelected = true)
    }

    private fun selectFile(command: ByteArray): ApduResponse {
        if (selected == Selection.NONE) return failure(StatusWords.COMMAND_NOT_ALLOWED)
        if (command.size < 5) return failure(StatusWords.WRONG_LENGTH)

        val length = command.u8(4)
        if (length != 2 || command.size < 7) return failure(StatusWords.WRONG_LENGTH)

        val fileId = (command.u8(5) shl 8) or command.u8(6)
        return when (fileId) {
            Type4TagLimits.CC_FILE_ID -> {
                selected = Selection.CC
                ApduResponse(data = ByteArray(0), status = StatusWords.OK)
            }

            Type4TagLimits.NDEF_FILE_ID -> {
                selected = Selection.NDEF
                ApduResponse(data = ByteArray(0), status = StatusWords.OK)
            }

            else -> failure(StatusWords.FILE_NOT_FOUND)
        }
    }

    private fun readBinary(command: ByteArray, p1: Int, p2: Int): ApduResponse {
        val file = when (selected) {
            Selection.CC -> ccFile
            Selection.NDEF -> ndefFile
            else -> return failure(StatusWords.COMMAND_NOT_ALLOWED)
        }

        if (command.size != 5) return failure(StatusWords.WRONG_LENGTH)

        val offset = (p1 shl 8) or p2
        if (offset >= file.size) return failure(StatusWords.WRONG_P1P2)

        val le = command.u8(4)
        val requested = if (le == 0) 256 else le
        val count = minOf(requested, file.size - offset)

        return ApduResponse(
            data = file.copyOfRange(offset, offset + count),
            status = StatusWords.OK,
        )
    }

    private fun failure(status: Int): ApduResponse =
        ApduResponse(data = ByteArray(0), status = status)

    private fun ByteArray.u8(index: Int): Int = this[index].toInt() and 0xFF

    private fun buildCapabilityContainer(): ByteArray = byteArrayOf(
        0x00, 0x0F, // CCLEN: 15 bytes
        0x20, // Mapping version 2.0
        (Type4TagLimits.MLE shr 8).toByte(), (Type4TagLimits.MLE and 0xFF).toByte(),
        (Type4TagLimits.MLC shr 8).toByte(), (Type4TagLimits.MLC and 0xFF).toByte(),
        0x04, 0x06, // NDEF File Control TLV
        (Type4TagLimits.NDEF_FILE_ID shr 8).toByte(),
        (Type4TagLimits.NDEF_FILE_ID and 0xFF).toByte(),
        (Type4TagLimits.MAX_NDEF_FILE_SIZE shr 8).toByte(),
        (Type4TagLimits.MAX_NDEF_FILE_SIZE and 0xFF).toByte(),
        Type4TagLimits.ACCESS_GRANTED.toByte(),
        Type4TagLimits.WRITE_ACCESS_DENIED.toByte(),
    )

    private fun buildNdefFile(message: ByteArray): ByteArray {
        require(message.size <= Type4TagLimits.MAX_NDEF_MESSAGE_SIZE) {
            "El NDEF no cabe en el Type 4 Tag emulado"
        }

        val file = ByteArray(2 + message.size)
        file[0] = ((message.size shr 8) and 0xFF).toByte()
        file[1] = (message.size and 0xFF).toByte()
        message.copyInto(destination = file, destinationOffset = 2)
        return file
    }
}
