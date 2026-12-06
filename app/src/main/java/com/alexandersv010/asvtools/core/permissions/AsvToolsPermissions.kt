package com.alexandersv010.asvtools.core.permissions

import android.Manifest
import android.os.Build

/**
 * Permisos de ejecución que AsvTools puede pedir.
 *
 * Se agrupan por funcionalidad para que cada herramienta pida solo lo que
 * necesita cuando llegue su implementación.
 */
object AsvToolsPermissions {

    /** Permisos para consultar el estado de la red (sin ubicación). */
    val networkState: List<String> = listOf(
        Manifest.permission.ACCESS_NETWORK_STATE,
    )

    /**
     * Permisos para escanear redes WiFi cercanas y leer la red actual.
     *
     * En Android 13+ el escaneo usa NEARBY_WIFI_DEVICES (declarado con
     * `neverForLocation`); en versiones anteriores hace falta la ubicación.
     */
    val wifi: List<String> = buildList {
        add(Manifest.permission.ACCESS_WIFI_STATE)
        add(Manifest.permission.CHANGE_WIFI_STATE)
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
    }

    /** Permiso de cámara para el lector de códigos. */
    val camera: List<String> = listOf(Manifest.permission.CAMERA)

    /** Todos los permisos de ejecución que la app puede solicitar. */
    val all: List<String> = (networkState + wifi).distinct()
}
