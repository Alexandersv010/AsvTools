package com.alexandersv010.asvtools.feature.bluetooth.scanner

import com.alexandersv010.asvtools.data.repository.BtRepository
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceSnapshot
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Guarda la sesión fuera del ciclo de vida del ViewModel.
 *
 * Al volver de la pantalla el ViewModel se destruye y `viewModelScope` se
 * cancela; este ámbito de aplicación termina la escritura en Room igualmente.
 */
@Singleton
class BleScanSaver @Inject constructor(
    private val repository: BtRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun save(
        devices: List<BleDeviceSnapshot>,
        onFinished: (saved: Boolean) -> Unit,
    ) {
        if (devices.isEmpty()) return
        scope.launch {
            val saved = runCatching { repository.saveScan(devices) }
                .onFailure { error -> error.printStackTrace() }
                .isSuccess
            withContext(Dispatchers.Main.immediate) {
                onFinished(saved)
            }
        }
    }
}
