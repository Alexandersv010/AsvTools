package com.alexandersv010.asvtools.feature.networkscan

import com.alexandersv010.asvtools.core.export.csvDate
import com.alexandersv010.asvtools.data.local.entity.ScanWithDevices

/**
 * CSV del historial de red: una fila por dispositivo encontrado, con los datos
 * del escaneo repetidos. Un escaneo sin dispositivos deja una fila con las
 * columnas del dispositivo vacías.
 */
internal object ScanCsv {

    val header = listOf(
        "escaneo_id",
        "fecha",
        "red",
        "puerta_de_enlace",
        "ip_local",
        "subred",
        "duracion_ms",
        "dispositivos",
        "ip",
        "mac",
        "nombre",
        "fabricante",
        "tipo",
        "primera_vez",
        "ultima_vez",
        "tiempo_respuesta_ms",
    )

    fun rows(scans: List<ScanWithDevices>): List<List<String>> = buildList {
        scans.forEach { entry ->
            val scan = entry.scan
            val scanColumns = listOf(
                scan.id.toString(),
                csvDate(scan.timestamp),
                scan.networkName.orEmpty(),
                scan.gatewayIp.orEmpty(),
                scan.localIp.orEmpty(),
                scan.subnetPrefix.orEmpty(),
                scan.durationMs.toString(),
                scan.deviceCount.toString(),
            )

            if (entry.devices.isEmpty()) {
                add(scanColumns + List(DEVICE_COLUMNS) { "" })
            } else {
                entry.devices.forEach { device ->
                    add(
                        scanColumns + listOf(
                            device.ip,
                            device.mac.orEmpty(),
                            device.hostname.orEmpty(),
                            device.vendor.orEmpty(),
                            device.deviceType,
                            csvDate(device.firstSeen),
                            csvDate(device.lastSeen),
                            device.responseTimeMs?.toString().orEmpty(),
                        ),
                    )
                }
            }
        }
    }

    private const val DEVICE_COLUMNS = 8
}
