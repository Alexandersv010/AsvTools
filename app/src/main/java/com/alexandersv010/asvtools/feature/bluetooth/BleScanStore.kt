package com.alexandersv010.asvtools.feature.bluetooth

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Última tanda de resultados del escaneo, compartida entre la lista y el
 * detalle para no volver a escanear ni pasar un objeto enorme por navegación.
 */
@Singleton
class BleScanStore @Inject constructor() {

    private val mutableDevices = MutableStateFlow<List<BleDeviceSnapshot>>(emptyList())
    val devices: StateFlow<List<BleDeviceSnapshot>> = mutableDevices.asStateFlow()

    fun replace(devices: List<BleDeviceSnapshot>) {
        mutableDevices.value = devices
    }

    fun find(address: String): BleDeviceSnapshot? =
        mutableDevices.value.firstOrNull { device -> device.address == address }

    fun clear() {
        mutableDevices.value = emptyList()
    }
}
