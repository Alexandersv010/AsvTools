package com.alexandersv010.asvtools.feature.networkscan

import com.alexandersv010.asvtools.data.local.entity.NetworkDeviceEntity
import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind
import java.util.Locale

/**
 * Un dispositivo tal como lo pinta la pantalla.
 *
 * Sale de una fila de `network_devices` y, si hay un escaneo recién hecho, se
 * completa con las pistas de ese escaneo (servicios, puertos, tiempo).
 */
data class DeviceCardModel(
    val storedId: Long?,
    val ip: String,
    val mac: String?,
    val name: String?,
    val customName: String?,
    val kind: DeviceKind,
    val vendor: String?,
    val reason: String?,
    val isNew: Boolean,
    val mdnsServices: List<String> = emptyList(),
    val openPorts: List<Int> = emptyList(),
    val serverHeader: String? = null,
    val hostname: String? = null,
    val responseTimeMs: Long? = null,
) {
    /** El nombre a mano manda; si no, el detectado. */
    val displayName: String? get() = customName?.takeIf { it.isNotBlank() } ?: name
}

/** Convierte una fila guardada en un elemento de la lista. */
fun NetworkDeviceEntity.toCardModel(fresh: ScannedDevice? = null): DeviceCardModel =
    DeviceCardModel(
        storedId = id,
        ip = ip,
        mac = mac,
        name = name,
        customName = customName,
        kind = runCatching { DeviceKind.valueOf(kind) }.getOrDefault(DeviceKind.UNKNOWN),
        vendor = vendor,
        reason = reason,
        isNew = isNew,
        mdnsServices = fresh?.mdnsServices.orEmpty(),
        openPorts = fresh?.openPorts.orEmpty(),
        serverHeader = fresh?.serverHeader,
        hostname = fresh?.hostname,
        responseTimeMs = fresh?.responseTimeMs,
    )

/** Convierte un dispositivo recién escaneado antes de guardarlo. */
fun ScannedDevice.toCardModel(): DeviceCardModel = DeviceCardModel(
    storedId = null,
    ip = ip,
    mac = mac,
    name = name,
    customName = null,
    kind = kind,
    vendor = vendor,
    reason = reason,
    isNew = false,
    mdnsServices = mdnsServices,
    openPorts = openPorts,
    serverHeader = serverHeader,
    hostname = hostname,
    responseTimeMs = responseTimeMs,
)

/**
 * Filtro de la lista: texto libre (nombre, IP, MAC o fabricante) y tipo.
 *
 * Sin texto ni tipo devuelve la lista tal cual. Se ordena por IP numérica.
 */
fun filterDevices(
    devices: List<DeviceCardModel>,
    query: String,
    kind: DeviceKind?,
): List<DeviceCardModel> {
    val text = query.trim().lowercase(Locale.US)
    return devices
        .filter { device ->
            kind == null || device.kind == kind
        }
        .filter { device ->
            if (text.isEmpty()) return@filter true
            listOfNotNull(device.displayName, device.ip, device.mac, device.vendor)
                .any { value -> value.lowercase(Locale.US).contains(text) }
        }
        .sortedBy { device -> ipSortKey(device.ip) }
}

/** Clave numérica de una IPv4 para ordenar; las no válidas van al final. */
fun ipSortKey(ip: String): Long {
    val parts = ip.split('.')
    if (parts.size != 4) return Long.MAX_VALUE
    var value = 0L
    for (part in parts) {
        val octet = part.toIntOrNull() ?: return Long.MAX_VALUE
        if (octet !in 0..255) return Long.MAX_VALUE
        value = (value shl 8) or octet.toLong()
    }
    return value
}
