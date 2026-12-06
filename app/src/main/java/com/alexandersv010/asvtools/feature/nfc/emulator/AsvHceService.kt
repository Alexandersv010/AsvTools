package com.alexandersv010.asvtools.feature.nfc.emulator

import android.nfc.cardemulation.HostApduService
import android.os.Bundle

/**
 * Servicio HCE que hace de NFC Forum Type 4 Tag.
 *
 * Solo responde mientras la app lo ha marcado como servicio preferido de
 * emulación (pantalla del emulador abierta). Si no hay contenido activo
 * devuelve «fichero no encontrado» en lugar de inventar una etiqueta.
 */
class AsvHceService : HostApduService() {

    private var emulator: Type4TagEmulator? = null

    // HostApduService no avisa de la activación del lector: el primer APDU es
    // la señal de que alguien está intentando leer la etiqueta.
    override fun onDeactivated(reason: Int) {
        emulator = null
        NfcEmulatorState.onReaderDeactivated()
    }

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        val message = NfcEmulatorState.ndefMessage
            ?: return StatusWords.bytes(StatusWords.FILE_NOT_FOUND)
        val command = commandApdu
            ?: return StatusWords.bytes(StatusWords.WRONG_LENGTH)

        NfcEmulatorState.onReaderActivated()
        val engine = emulator ?: Type4TagEmulator(message).also { created -> emulator = created }
        val response = engine.process(command)
        if (response.applicationSelected) {
            NfcEmulatorState.onApplicationSelected()
        }
        return response.toByteArray()
    }
}
