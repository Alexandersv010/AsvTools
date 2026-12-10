package com.alexandersv010.asvtools.feature.audio

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager

/**
 * Control de la antorcha con Camera2.
 *
 * Busca la primera cámara trasera con flash y enciende su linterna con
 * [CameraManager.setTorchMode]. Todo va con `runCatching`: si el móvil no
 * tiene antorcha, otro proceso usa la cámara o falta el permiso, el sonido
 * sigue funcionando y [set] solo devuelve false.
 */
class TorchController(context: Context) {

    private val cameraManager: CameraManager? =
        context.getSystemService(CameraManager::class.java)

    /** Cámara con flash, o null si el móvil no tiene antorcha. */
    private val torchCameraId: String? = runCatching {
        val manager = cameraManager ?: return@runCatching null
        manager.cameraIdList.firstOrNull { id ->
            val characteristics = manager.getCameraCharacteristics(id)
            val flash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE)
            val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
            flash == true && facing == CameraCharacteristics.LENS_FACING_BACK
        } ?: manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    /** True si el móvil tiene una cámara con flash. */
    val hasTorch: Boolean get() = torchCameraId != null

    /** Enciende o apaga la antorcha; false si no se pudo. */
    fun set(enabled: Boolean): Boolean {
        val id = torchCameraId ?: return false
        val manager = cameraManager ?: return false
        return runCatching {
            manager.setTorchMode(id, enabled)
            true
        }.getOrDefault(false)
    }

    /** Apaga la antorcha al salir, sin propagar errores. */
    fun release() {
        set(false)
    }
}
