package com.alexandersv010.asvtools.feature.nfc.emulator

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Estado compartido entre el `HostApduService` y el ViewModel.
 *
 * El servicio corre en el mismo proceso y no tiene ViewModel propio: guarda
 * aquí el NDEF que debe servir y publica cuántas veces un lector ha
 * seleccionado el AID y si hay un lector conectado, para que la pantalla lo
 * muestre sin inventar un estado paralelo.
 */
internal object NfcEmulatorState {

    @Volatile
    var ndefMessage: ByteArray? = null
        private set

    private val mutableSelectCount = MutableStateFlow(0)
    val selectCount: StateFlow<Int> = mutableSelectCount.asStateFlow()

    private val mutableReaderConnected = MutableStateFlow(false)
    val readerConnected: StateFlow<Boolean> = mutableReaderConnected.asStateFlow()

    fun begin(message: ByteArray) {
        ndefMessage = message
        mutableSelectCount.value = 0
        mutableReaderConnected.value = false
    }

    fun end() {
        ndefMessage = null
        mutableReaderConnected.value = false
    }

    fun onApplicationSelected() {
        mutableSelectCount.update { count -> count + 1 }
    }

    fun onReaderActivated() {
        mutableReaderConnected.value = true
    }

    fun onReaderDeactivated() {
        mutableReaderConnected.value = false
    }
}
