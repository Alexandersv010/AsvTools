package com.alexandersv010.asvtools.feature.device.packages

import java.text.Normalizer

/**
 * Revisión de permisos peligrosos.
 *
 * La pantalla entrega los permisos ya concedidos y las apps que los tienen;
 * aquí se ponen nombre legible, se agrupan y se buscan. Sin Android.
 */

/** Un permiso con las apps que lo tienen concedido. */
data class PermissionUsage(
    val permission: String,
    val apps: List<String>,
)

/** Un permiso peligroso listo para pintar. */
data class PermissionGroup(
    val permission: String,
    val label: String,
    val apps: List<String>,
)

/** Nombre legible de los permisos peligrosos más habituales. */
fun permissionLabel(permission: String): String = when (permission) {
    "android.permission.CAMERA" -> "Cámara"
    "android.permission.RECORD_AUDIO" -> "Micrófono"
    "android.permission.ACCESS_FINE_LOCATION" -> "Ubicación precisa"
    "android.permission.ACCESS_COARSE_LOCATION" -> "Ubicación aproximada"
    "android.permission.ACCESS_BACKGROUND_LOCATION" -> "Ubicación en segundo plano"
    "android.permission.READ_CONTACTS" -> "Leer contactos"
    "android.permission.WRITE_CONTACTS" -> "Escribir contactos"
    "android.permission.READ_CALENDAR" -> "Leer calendario"
    "android.permission.WRITE_CALENDAR" -> "Escribir calendario"
    "android.permission.READ_SMS" -> "Leer SMS"
    "android.permission.SEND_SMS" -> "Enviar SMS"
    "android.permission.RECEIVE_SMS" -> "Recibir SMS"
    "android.permission.READ_CALL_LOG" -> "Leer llamadas"
    "android.permission.WRITE_CALL_LOG" -> "Escribir llamadas"
    "android.permission.CALL_PHONE" -> "Hacer llamadas"
    "android.permission.READ_PHONE_STATE" -> "Estado del teléfono"
    "android.permission.READ_PHONE_NUMBERS" -> "Números de teléfono"
    "android.permission.BODY_SENSORS" -> "Sensores corporales"
    "android.permission.ACTIVITY_RECOGNITION" -> "Actividad física"
    "android.permission.READ_EXTERNAL_STORAGE" -> "Leer almacenamiento"
    "android.permission.WRITE_EXTERNAL_STORAGE" -> "Escribir almacenamiento"
    "android.permission.ACCESS_MEDIA_LOCATION" -> "Ubicación de fotos"
    "android.permission.READ_MEDIA_IMAGES" -> "Leer imágenes"
    "android.permission.READ_MEDIA_VIDEO" -> "Leer vídeos"
    "android.permission.READ_MEDIA_AUDIO" -> "Leer audio"
    "android.permission.BLUETOOTH_SCAN" -> "Escanear Bluetooth"
    "android.permission.BLUETOOTH_CONNECT" -> "Conectar Bluetooth"
    "android.permission.BLUETOOTH_ADVERTISE" -> "Anunciar Bluetooth"
    "android.permission.NEARBY_WIFI_DEVICES" -> "Dispositivos WiFi cercanos"
    "android.permission.POST_NOTIFICATIONS" -> "Notificaciones"
    "android.permission.SYSTEM_ALERT_WINDOW" -> "Superponer ventanas"
    "android.permission.REQUEST_INSTALL_PACKAGES" -> "Instalar apps"
    else -> humanizePermission(permission)
}

/** Último tramo del permiso en texto legible: «READ_SMS» → «Read SMS». */
fun humanizePermission(permission: String): String {
    val short = permission.substringAfterLast('.')
    if (short.isBlank()) return permission
    return short.lowercase()
        .split('_')
        .filter { part -> part.isNotBlank() }
        .joinToString(" ") { part -> part.replaceFirstChar { char -> char.uppercase() } }
}

/**
 * Agrupa por permiso y ordena por número de apps, de más a menos.
 * Los permisos sin apps no se muestran.
 */
fun groupPermissions(usages: List<PermissionUsage>): List<PermissionGroup> =
    usages
        .filter { usage -> usage.apps.isNotEmpty() }
        .map { usage ->
            PermissionGroup(
                permission = usage.permission,
                label = permissionLabel(usage.permission),
                apps = usage.apps.distinct().sorted(),
            )
        }
        .sortedWith(
            compareByDescending<PermissionGroup> { group -> group.apps.size }
                .thenBy { group -> group.label.lowercase() },
        )

/** Normaliza la búsqueda: minúsculas, sin acentos y sin espacios sobrantes. */
fun normalizePermissionSearch(text: String): String =
    Normalizer.normalize(text.lowercase().trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")

/** Filtra grupos por nombre del permiso o por nombre de app. */
fun filterPermissionGroups(groups: List<PermissionGroup>, query: String): List<PermissionGroup> {
    val normalized = normalizePermissionSearch(query)
    if (normalized.isEmpty()) return groups
    return groups.filter { group ->
        normalizePermissionSearch(group.label).contains(normalized) ||
            normalizePermissionSearch(group.permission).contains(normalized) ||
            group.apps.any { app -> normalizePermissionSearch(app).contains(normalized) }
    }
}
