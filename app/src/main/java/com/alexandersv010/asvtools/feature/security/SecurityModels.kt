package com.alexandersv010.asvtools.feature.security

/**
 * Datos de «Seguridad práctica», sin Android.
 *
 * Todo lo que se puede probar con JUnit vive aquí: las señales de riesgo de una
 * app, su puntuación, el certificado de firma y los agrupados por firma o por
 * nombre parecido.
 */

/** Nivel de riesgo de una app, a partir de su puntuación. */
enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
}

/** Motivo de riesgo con su peso; el orden es el que rompe los empates. */
enum class RiskReason(val points: Int) {
    ACCESSIBILITY(25),
    DEVICE_ADMIN(25),
    OVERLAY(20),
    INSTALL_PACKAGES(15),
    SMS_CALLS(15),
    BACKGROUND_LOCATION(15),
    SIDELOADED(10),
    BACKGROUND_CAMERA_MIC(10),
    OLD_TARGET(5),
}

/**
 * Señales que se miran en una app instalada.
 *
 * Se rellenan una vez desde `PackageManager` y su puntuación se calcula aquí,
 * sin Android, para poder probarla.
 */
data class AppSignals(
    val accessibility: Boolean = false,
    val deviceAdmin: Boolean = false,
    val overlay: Boolean = false,
    val installPackages: Boolean = false,
    val smsOrCalls: Boolean = false,
    val backgroundLocation: Boolean = false,
    val backgroundCameraMic: Boolean = false,
    val sideloaded: Boolean = false,
    val targetSdk: Int = 35,
) {
    val risk: AppRisk get() = appRisk(this)
}

/** Puntuación de riesgo de 0 a 100 con sus motivos, el mayor primero. */
data class AppRisk(
    val score: Int,
    val level: RiskLevel,
    val reasons: List<RiskReason>,
) {
    /** Motivo principal, el que se enseña al lado de la barra. */
    val mainReason: RiskReason? get() = reasons.firstOrNull()
}

/** Certificado con el que se firmó el APK instalado. */
data class AppSignature(
    /** Huella SHA-256 del certificado, en mayúsculas y con dos puntos. */
    val sha256: String,
    /** Nombre distinguido del firmante (DN). */
    val subject: String,
    /** Algoritmo de firma del certificado. */
    val algorithm: String,
)

/** Un permiso declarado por la app, con su texto claro. */
data class AppPermission(
    val name: String,
    val label: String,
    val description: String,
    val risky: Boolean,
)

/** Una app instalada, ya resumida para la auditoría. */
data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val versionName: String,
    /** Paquete que la instaló; null si no consta. */
    val installer: String?,
    val sideloaded: Boolean,
    val isSystem: Boolean,
    val apkBytes: Long,
    val targetSdk: Int,
    val minSdk: Int,
    val installedAt: Long,
    val updatedAt: Long,
    val signature: AppSignature?,
    val signals: AppSignals,
    val permissions: List<AppPermission>,
) {
    val risk: AppRisk get() = signals.risk

    /** Permisos normales, sin los que puntúan riesgo. */
    val normalPermissions: List<AppPermission>
        get() = permissions.filter { permission -> !permission.risky }

    /** Permisos que puntúan riesgo, ordenados por nombre. */
    val riskyPermissions: List<AppPermission>
        get() = permissions.filter { permission -> permission.risky }
            .sortedBy { permission -> permission.label.lowercase() }
}

/** Apps distintas que comparten certificado. */
data class SignatureGroup(
    val sha256: String,
    val subject: String,
    val apps: List<InstalledAppInfo>,
)

/** Dos apps con nombre parecido y firma distinta: para revisar, no una prueba. */
data class SimilarPair(
    val first: InstalledAppInfo,
    val second: InstalledAppInfo,
    /** Parecido de 0 a 100. */
    val similarity: Int,
)

/** Resumen de la cabecera de la auditoría. */
data class AuditSummary(
    val total: Int,
    val highRisk: Int,
    val sideloaded: Int,
)

/** Filtros de la lista de auditoría. */
enum class RiskFilter {
    ALL,
    HIGH,
    MEDIUM,
    SIDELOADED,
    ACCESSIBILITY,
}
