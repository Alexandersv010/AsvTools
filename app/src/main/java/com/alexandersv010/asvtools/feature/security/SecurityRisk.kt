package com.alexandersv010.asvtools.feature.security

import java.text.Normalizer

/**
 * Reglas de riesgo y filtros de la auditoría, sin Android.
 *
 * Cada motivo suma puntos y la suma se corta en 100. Los motivos se ordenan de
 * mayor a menor peso, así el primero es el que se enseña en la fila.
 */

/** Puntuación mínima de riesgo alto. */
const val HIGH_RISK_SCORE = 70

/** Puntuación mínima de riesgo medio. */
const val MEDIUM_RISK_SCORE = 40

/** SDK objetivo por debajo del cual se suma el motivo de versión antigua. */
const val OLD_TARGET_SDK = 30

/** Permisos que cuentan como riesgo y su peso en la lista de la ficha. */
private val RISKY_PERMISSIONS = setOf(
    "android.permission.CAMERA",
    "android.permission.RECORD_AUDIO",
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.ACCESS_COARSE_LOCATION",
    "android.permission.ACCESS_BACKGROUND_LOCATION",
    "android.permission.READ_SMS",
    "android.permission.RECEIVE_SMS",
    "android.permission.SEND_SMS",
    "android.permission.CALL_PHONE",
    "android.permission.READ_CALL_LOG",
    "android.permission.WRITE_CALL_LOG",
    "android.permission.READ_CONTACTS",
    "android.permission.WRITE_CONTACTS",
    "android.permission.READ_CALENDAR",
    "android.permission.WRITE_CALENDAR",
    "android.permission.READ_PHONE_STATE",
    "android.permission.READ_PHONE_NUMBERS",
    "android.permission.BODY_SENSORS",
    "android.permission.ACTIVITY_RECOGNITION",
    "android.permission.READ_EXTERNAL_STORAGE",
    "android.permission.WRITE_EXTERNAL_STORAGE",
    "android.permission.MANAGE_EXTERNAL_STORAGE",
    "android.permission.SYSTEM_ALERT_WINDOW",
    "android.permission.REQUEST_INSTALL_PACKAGES",
    "android.permission.QUERY_ALL_PACKAGES",
    "android.permission.PACKAGE_USAGE_STATS",
    "android.permission.BIND_ACCESSIBILITY_SERVICE",
    "android.permission.BIND_DEVICE_ADMIN",
)

/** Tiendas conocidas: si el instalador no está aquí, la app es de fuera. */
private val KNOWN_STORES = setOf(
    "com.android.vending",
    "com.google.android.packageinstaller",
    "com.sec.android.app.samsungapps",
    "com.huawei.appmarket",
    "com.amazon.venezia",
    "org.fdroid.fdroid",
    "com.xiaomi.mipicks",
    "com.oppo.market",
    "com.heytap.market",
    "com.bbk.appstore",
    "com.vivo.appstore",
)

/** Puntuación y motivos de una app. */
fun appRisk(signals: AppSignals): AppRisk {
    val reasons = buildList {
        if (signals.accessibility) add(RiskReason.ACCESSIBILITY)
        if (signals.deviceAdmin) add(RiskReason.DEVICE_ADMIN)
        if (signals.overlay) add(RiskReason.OVERLAY)
        if (signals.installPackages) add(RiskReason.INSTALL_PACKAGES)
        if (signals.smsOrCalls) add(RiskReason.SMS_CALLS)
        if (signals.backgroundLocation) add(RiskReason.BACKGROUND_LOCATION)
        if (signals.sideloaded) add(RiskReason.SIDELOADED)
        if (signals.backgroundCameraMic) add(RiskReason.BACKGROUND_CAMERA_MIC)
        if (signals.targetSdk < OLD_TARGET_SDK) add(RiskReason.OLD_TARGET)
    }.sortedByDescending { reason -> reason.points }

    val score = reasons.sumOf { reason -> reason.points }.coerceAtMost(100)
    return AppRisk(score = score, level = riskLevel(score), reasons = reasons)
}

/** Nivel a partir de la puntuación: 70 o más alto, 40 o más medio. */
fun riskLevel(score: Int): RiskLevel = when {
    score >= HIGH_RISK_SCORE -> RiskLevel.HIGH
    score >= MEDIUM_RISK_SCORE -> RiskLevel.MEDIUM
    else -> RiskLevel.LOW
}

/** Texto corto de un motivo, para la fila y para el CSV. */
fun riskReasonText(reason: RiskReason): String = when (reason) {
    RiskReason.ACCESSIBILITY -> "Accesibilidad: puede controlar la pantalla"
    RiskReason.DEVICE_ADMIN -> "Administrador del dispositivo"
    RiskReason.OVERLAY -> "Se dibuja encima de otras apps"
    RiskReason.INSTALL_PACKAGES -> "Puede instalar otras apps"
    RiskReason.SMS_CALLS -> "Lee SMS o hace llamadas"
    RiskReason.BACKGROUND_LOCATION -> "Ubicación en segundo plano"
    RiskReason.SIDELOADED -> "Instalada fuera de una tienda"
    RiskReason.BACKGROUND_CAMERA_MIC -> "Cámara o micrófono en segundo plano"
    RiskReason.OLD_TARGET -> "Objetivo de Android antiguo (menos de 30)"
}

/** Texto del nivel. */
fun riskLevelText(level: RiskLevel): String = when (level) {
    RiskLevel.HIGH -> "Alto"
    RiskLevel.MEDIUM -> "Medio"
    RiskLevel.LOW -> "Bajo"
}

/** True si el permiso cuenta como riesgo en la ficha. */
fun permissionIsRisky(permission: String): Boolean = permission in RISKY_PERMISSIONS

/** Texto claro de lo que permite un permiso; si no se conoce, uno genérico. */
fun securityPermissionDescription(permission: String): String = when (permission) {
    "android.permission.CAMERA" -> "Hacer fotos y grabar vídeo."
    "android.permission.RECORD_AUDIO" -> "Grabar sonido con el micrófono."
    "android.permission.ACCESS_FINE_LOCATION" -> "Saber dónde estás con precisión."
    "android.permission.ACCESS_COARSE_LOCATION" -> "Saber tu zona aproximada."
    "android.permission.ACCESS_BACKGROUND_LOCATION" ->
        "Saber dónde estás aunque no uses la app."
    "android.permission.READ_SMS" -> "Leer tus mensajes."
    "android.permission.RECEIVE_SMS" -> "Recibir tus mensajes."
    "android.permission.SEND_SMS" -> "Enviar mensajes en tu nombre."
    "android.permission.CALL_PHONE" -> "Hacer llamadas en tu nombre."
    "android.permission.READ_CALL_LOG" -> "Leer tu historial de llamadas."
    "android.permission.WRITE_CALL_LOG" -> "Cambiar tu historial de llamadas."
    "android.permission.READ_CONTACTS" -> "Leer tus contactos."
    "android.permission.WRITE_CONTACTS" -> "Cambiar tus contactos."
    "android.permission.READ_CALENDAR" -> "Leer tu calendario."
    "android.permission.WRITE_CALENDAR" -> "Cambiar tu calendario."
    "android.permission.READ_PHONE_STATE" -> "Ver datos técnicos del teléfono."
    "android.permission.READ_PHONE_NUMBERS" -> "Leer tu número de teléfono."
    "android.permission.BODY_SENSORS" -> "Leer sensores corporales."
    "android.permission.ACTIVITY_RECOGNITION" -> "Saber si andas o corres."
    "android.permission.READ_EXTERNAL_STORAGE" -> "Leer archivos del almacenamiento."
    "android.permission.WRITE_EXTERNAL_STORAGE" -> "Escribir archivos en el almacenamiento."
    "android.permission.MANAGE_EXTERNAL_STORAGE" -> "Acceder a todos los archivos."
    "android.permission.SYSTEM_ALERT_WINDOW" -> "Dibujar encima de otras apps."
    "android.permission.REQUEST_INSTALL_PACKAGES" -> "Pedir instalar otras apps."
    "android.permission.QUERY_ALL_PACKAGES" -> "Ver todas las apps instaladas."
    "android.permission.PACKAGE_USAGE_STATS" -> "Ver qué apps usas y cuánto."
    "android.permission.BIND_ACCESSIBILITY_SERVICE" -> "Controlar la pantalla y los toques."
    "android.permission.BIND_DEVICE_ADMIN" -> "Administrar el móvil."
    "android.permission.POST_NOTIFICATIONS" -> "Enviar notificaciones."
    else -> "Permiso del sistema: solo lo usa la app para su función."
}

/** True si el instalador es una tienda conocida. */
fun isKnownStore(installer: String?): Boolean =
    installer != null && installer in KNOWN_STORES

/** Minúsculas, sin acentos y sin espacios sobrantes. */
fun securityNormalize(text: String): String =
    Normalizer.normalize(text.lowercase().trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")

/** Resumen de la cabecera: total, riesgo alto y fuera de tienda. */
fun auditSummary(apps: List<InstalledAppInfo>): AuditSummary = AuditSummary(
    total = apps.size,
    highRisk = apps.count { app -> app.risk.level == RiskLevel.HIGH },
    sideloaded = apps.count { app -> app.sideloaded },
)

/** Apps que pasan el filtro, de más riesgo a menos y luego por nombre. */
fun filterAuditApps(
    apps: List<InstalledAppInfo>,
    query: String,
    filter: RiskFilter,
): List<InstalledAppInfo> {
    val normalized = securityNormalize(query)
    return apps
        .filter { app -> matchesFilter(app, filter) }
        .filter { app ->
            normalized.isEmpty() ||
                securityNormalize(app.label).contains(normalized) ||
                securityNormalize(app.packageName).contains(normalized)
        }
        .sortedWith(
            compareByDescending<InstalledAppInfo> { app -> app.risk.score }
                .thenBy { app -> app.label.lowercase() },
        )
}

private fun matchesFilter(app: InstalledAppInfo, filter: RiskFilter): Boolean = when (filter) {
    RiskFilter.ALL -> true
    RiskFilter.HIGH -> app.risk.level == RiskLevel.HIGH
    RiskFilter.MEDIUM -> app.risk.level == RiskLevel.MEDIUM
    RiskFilter.SIDELOADED -> app.sideloaded
    RiskFilter.ACCESSIBILITY -> app.signals.accessibility
}
