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

    /** Micrófono del sonómetro; solo se pide al abrir esa herramienta. */
    val microphone: List<String> = listOf(Manifest.permission.RECORD_AUDIO)

    /**
     * Permisos de ejecución del escáner BLE.
     *
     * Android 12+ usa los permisos cercanos; en Android 6–11 el escaneo BLE
     * exige ubicación precisa, aunque BLUETOOTH y BLUETOOTH_ADMIN se declaran
     * en el manifiesto como permisos normales.
     */
    val bluetooth: List<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_CONNECT)
            // Sin neverForLocation Android puede seguir exigiendo ubicación
            // precisa para anuncios de beacons; se pide junto a los cercanos.
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    /**
     * Permiso de conexión GATT en Android 12+. En versiones anteriores la
     * conexión no necesita un permiso de ejecución; el escaneo sigue usando
     * [bluetooth]. Se mantiene separado para poder conectar desde el
     * histórico aunque el escaneo no esté disponible.
     */
    val bluetoothConnect: List<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        listOf(Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        emptyList()
    }

    /**
     * Permiso para anunciar BLE en Android 12+. En Android 6–11 el anuncio usa
     * BLUETOOTH_ADMIN, que es un permiso normal y ya está en el manifiesto.
     */
    val bluetoothAdvertise: List<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        listOf(Manifest.permission.BLUETOOTH_ADVERTISE)
    } else {
        emptyList()
    }

    /** Todos los permisos de ejecución que la app puede solicitar. */
    val all: List<String> = (networkState + wifi).distinct()
}
