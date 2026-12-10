package com.alexandersv010.asvtools.feature.networktools.alerts

import com.alexandersv010.asvtools.feature.networkscan.DeviceType
import com.alexandersv010.asvtools.feature.networkscan.ScannedDevice

/**
 * Lógica pura de las alertas de red.
 *
 * No usa Android ni Room: compara la lista escaneada con la guardada, decide
 * qué es nuevo, calcula el nombre visible y los tiempos relativos. Así se puede
 * probar en la JVM sin móvil.
 */
object NetworkAlertsMath {

    /** Nombre que se muestra cuando el escáner no da hostname ni fabricante. */
    const val UNKNOWN_DEVICE_NAME = "Dispositivo sin nombre"

    private const val MINUTE_MS = 60_000L
    private const val HOUR_MS = 60 * MINUTE_MS
    private const val DAY_MS = 24 * HOUR_MS

    /** MAC en mayúsculas y sin espacios; null si no hay una MAC utilizable. */
    fun normalizeMac(mac: String?): String? =
        mac?.trim()?.uppercase()?.takeIf { value -> value.isNotEmpty() }

    /**
     * Clave estable del dispositivo: la MAC si existe y, si no, la IP.
     *
     * Se prefiere la MAC porque un router por DHCP puede cambiar la IP del
     * mismo aparato entre escaneos.
     */
    fun deviceKey(mac: String?, ip: String): String {
        val normalized = normalizeMac(mac)
        return if (normalized != null) "mac:$normalized" else "ip:${ip.trim()}"
    }

    /**
     * Nombre visible: el hostname, si lo hay; si no, el fabricante con la IP;
     * si tampoco, [UNKNOWN_DEVICE_NAME].
     */
    fun displayName(hostname: String?, vendor: String?, ip: String): String {
        val host = hostname?.trim().orEmpty()
        if (host.isNotEmpty() && host != ip) return host

        val maker = vendor?.trim().orEmpty()
        if (maker.isNotEmpty()) return "$maker ($ip)"

        return UNKNOWN_DEVICE_NAME
    }

    /**
     * Combina un dispositivo escaneado con el ya guardado.
     *
     * Conserva la primera vez visto y el nombre anterior si el escaneo nuevo no
     * trae uno mejor. La primera vez que aparece queda como desconocido
     * ([KnownDevice.isKnown] en false) para que la pantalla lo marque como nuevo.
     */
    fun mergeDevice(existing: KnownDevice?, device: ScannedDevice, now: Long): KnownDevice {
        val mac = normalizeMac(device.mac) ?: existing?.mac
        val vendor = device.vendor?.takeIf { value -> value.isNotBlank() } ?: existing?.vendor
        val deviceType = if (device.deviceType != DeviceType.UNKNOWN) {
            device.deviceType
        } else {
            existing?.deviceType ?: DeviceType.UNKNOWN
        }
        val freshName = displayName(device.hostname, vendor, device.ip)

        return KnownDevice(
            key = existing?.key ?: deviceKey(mac, device.ip),
            name = if (freshName == UNKNOWN_DEVICE_NAME) {
                existing?.name ?: freshName
            } else {
                freshName
            },
            ip = device.ip,
            mac = mac,
            vendor = vendor,
            deviceType = deviceType,
            firstSeen = existing?.firstSeen ?: now,
            lastSeen = maxOf(now, existing?.lastSeen ?: now),
            seenCount = (existing?.seenCount ?: 0) + 1,
            isKnown = existing?.isKnown ?: false,
        )
    }

    /**
     * Mezcla todos los dispositivos escaneados con los guardados.
     *
     * Los que no aparecen en este escaneo se conservan (con su última vez
     * visto). El resultado va ordenado con los no conocidos primero.
     */
    fun mergeAll(
        existing: List<KnownDevice>,
        scanned: List<ScannedDevice>,
        now: Long,
    ): List<KnownDevice> {
        val byKey = existing.associateBy { device -> device.key }.toMutableMap()

        scanned
            .distinctBy { device -> deviceKey(device.mac, device.ip) }
            .forEach { device ->
                val direct = byKey[deviceKey(device.mac, device.ip)]
                val previous = direct ?: byKey.values.firstOrNull { known -> known.ip == device.ip }
                val merged = mergeDevice(previous, device, now)
                byKey[merged.key] = merged
            }

        return sortDevices(byKey.values.toList())
    }

    /**
     * Dispositivos del escaneo que aún no estaban guardados.
     *
     * Se compara la clave y también la IP, para no declarar nuevo un aparato
     * cuya MAC se resolvió ahora pero no en el escaneo anterior.
     */
    fun findNewDevices(
        existing: List<KnownDevice>,
        scanned: List<ScannedDevice>,
    ): List<ScannedDevice> {
        val keys = existing.map { device -> device.key }.toSet()
        val ips = existing.map { device -> device.ip }.toSet()

        return scanned
            .distinctBy { device -> deviceKey(device.mac, device.ip) }
            .filter { device ->
                deviceKey(device.mac, device.ip) !in keys && device.ip !in ips
            }
    }

    /** Ordena: primero los que no están marcados como conocidos, luego por uso. */
    fun sortDevices(devices: List<KnownDevice>): List<KnownDevice> =
        devices.sortedWith(
            compareBy<KnownDevice> { device -> device.isKnown }
                .thenByDescending { device -> device.lastSeen }
                .thenBy { device -> device.name.lowercase() },
        )

    /** Edad de un avistamiento en minutos, horas o días. */
    fun relativeAge(now: Long, timestamp: Long): RelativeAge {
        val delta = (now - timestamp).coerceAtLeast(0L)
        return when {
            delta < MINUTE_MS -> RelativeAge(RelativeAgeKind.JUST_NOW, 0)
            delta < HOUR_MS -> RelativeAge(RelativeAgeKind.MINUTES, (delta / MINUTE_MS).toInt())
            delta < DAY_MS -> RelativeAge(RelativeAgeKind.HOURS, (delta / HOUR_MS).toInt())
            else -> RelativeAge(RelativeAgeKind.DAYS, (delta / DAY_MS).toInt())
        }
    }

    /** Texto breve de la edad: «hace un momento», «hace 5 min», «hace 2 d»… */
    fun relativeAgeText(now: Long, timestamp: Long): String {
        val age = relativeAge(now, timestamp)
        return when (age.kind) {
            RelativeAgeKind.JUST_NOW -> "hace un momento"
            RelativeAgeKind.MINUTES -> "hace ${age.amount} min"
            RelativeAgeKind.HOURS -> "hace ${age.amount} h"
            RelativeAgeKind.DAYS -> "hace ${age.amount} d"
        }
    }

    /** Texto de la notificación local para los dispositivos nuevos. */
    fun notificationText(names: List<String>): String {
        val clean = names.map { name -> name.trim() }.filter { name -> name.isNotEmpty() }
        return when {
            clean.isEmpty() -> ""
            clean.size == 1 -> "Nuevo dispositivo en tu red: ${clean.first()}"
            else -> {
                val shown = clean.take(MAX_NAMES_IN_NOTIFICATION).joinToString(", ")
                val rest = clean.size - MAX_NAMES_IN_NOTIFICATION
                val suffix = if (rest > 0) " y $rest más" else ""
                "${clean.size} dispositivos nuevos en tu red: $shown$suffix"
            }
        }
    }

    private const val MAX_NAMES_IN_NOTIFICATION = 3
}
