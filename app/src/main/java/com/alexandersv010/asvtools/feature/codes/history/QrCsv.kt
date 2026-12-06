package com.alexandersv010.asvtools.feature.codes.history

import com.alexandersv010.asvtools.core.export.csvDate
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity

/** CSV del historial de códigos: una fila por lectura guardada. */
internal object QrCsv {

    val header = listOf(
        "codigo_id",
        "fecha",
        "formato",
        "tipo",
        "valor",
    )

    fun rows(scans: List<QrScanEntity>): List<List<String>> = scans.map { scan ->
        listOf(
            scan.id.toString(),
            csvDate(scan.timestamp),
            scan.format,
            scan.detectedType,
            scan.value,
        )
    }
}
