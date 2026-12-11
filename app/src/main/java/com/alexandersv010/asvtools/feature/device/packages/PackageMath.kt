package com.alexandersv010.asvtools.feature.device.packages

/**
 * Datos de las apps instaladas y nombre del APK exportado.
 *
 * La app nunca inventa el tamaño: si el APK base no se puede leer, el valor es
 * 0 y la pantalla lo dice.
 */

/** Una app instalada, ya resumida para la lista. */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val versionName: String,
    val apkBytes: Long,
    val isSystem: Boolean,
    val permissions: List<String>,
)

/** Filtra por nombre o paquete, sin acentos ni mayúsculas. */
fun filterInstalledApps(apps: List<InstalledApp>, query: String): List<InstalledApp> {
    val normalized = normalizePermissionSearch(query)
    if (normalized.isEmpty()) return apps
    return apps.filter { app ->
        normalizePermissionSearch(app.label).contains(normalized) ||
            normalizePermissionSearch(app.packageName).contains(normalized)
    }
}

/** Nombre de archivo del APK exportado, sin caracteres raros. */
fun apkExportFileName(packageName: String, versionName: String): String {
    val safePackage = packageName
        .replace(Regex("[^A-Za-z0-9._-]"), "-")
        .ifBlank { "app" }
    val safeVersion = versionName
        .replace(Regex("[^A-Za-z0-9._-]"), "-")
        .ifBlank { "sin-version" }
    return "$safePackage-$safeVersion.apk"
}

/** Resumen corto de permisos para una fila. */
fun permissionSummary(permissions: List<String>, max: Int = 3): String {
    if (permissions.isEmpty()) return "Sin permisos peligrosos"
    val labels = permissions.take(max).joinToString(", ") { permission -> permissionLabel(permission) }
    val rest = permissions.size - max
    return if (rest > 0) "$labels y $rest más" else labels
}

/** Texto de sistema o usuario. */
fun appOriginLabel(isSystem: Boolean): String = if (isSystem) "Sistema" else "Instalada"
