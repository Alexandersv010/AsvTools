package com.alexandersv010.asvtools.feature.security

import com.alexandersv010.asvtools.core.export.csvLine

/**
 * CSV de la auditoría, sin Android.
 *
 * Una fila por app, con el riesgo y su motivo principal. Los campos se
 * entrecomillan con [csvLine] cuando llevan comas o comillas, así una hoja de
 * cálculo los lee igual en cualquier idioma.
 */

/** Cabecera del CSV de la auditoría. */
val AUDIT_CSV_HEADER: List<String> = listOf(
    "Nombre",
    "Paquete",
    "Versión",
    "Instalador",
    "Fuera de tienda",
    "Riesgo",
    "Nivel",
    "Motivo principal",
    "Target SDK",
    "Min SDK",
    "APK (bytes)",
    "Firma SHA-256",
)

/** Filas del CSV, en el mismo orden que la lista. */
fun auditCsvRows(apps: List<InstalledAppInfo>): List<List<String>> = apps.map { app ->
    listOf(
        app.label,
        app.packageName,
        app.versionName,
        app.installer ?: "No consta",
        if (app.sideloaded) "Sí" else "No",
        app.risk.score.toString(),
        riskLevelText(app.risk.level),
        app.risk.mainReason?.let { reason -> riskReasonText(reason) } ?: "Sin motivos",
        app.targetSdk.toString(),
        app.minSdk.toString(),
        app.apkBytes.toString(),
        app.signature?.sha256.orEmpty(),
    )
}

/** Texto completo del CSV, listo para escribir. */
fun auditCsvText(apps: List<InstalledAppInfo>): String =
    buildString {
        appendLine(csvLine(AUDIT_CSV_HEADER))
        auditCsvRows(apps).forEach { row -> appendLine(csvLine(row)) }
    }
