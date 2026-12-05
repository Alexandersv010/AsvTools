package com.alexandersv010.asvtools.feature.speedtest

import com.alexandersv010.asvtools.core.export.csvDate
import com.alexandersv010.asvtools.core.export.csvNumber
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity

/** CSV del historial de velocidad: una fila por test guardado. */
internal object SpeedTestCsv {

    val header = listOf(
        "test_id",
        "fecha",
        "ping_ms",
        "jitter_ms",
        "descarga_mbps",
        "descarga_pico_mbps",
        "subida_mbps",
        "subida_pico_mbps",
        "servidor",
        "servidor_nombre",
        "servidor_host",
        "error",
    )

    fun rows(results: List<SpeedTestResultEntity>): List<List<String>> =
        results.map { result ->
            listOf(
                result.id.toString(),
                csvDate(result.timestamp),
                result.pingMs.toString(),
                result.jitterMs.toString(),
                csvNumber(result.downloadMbps),
                csvNumber(result.downloadPeakMbps),
                csvNumber(result.uploadMbps),
                csvNumber(result.uploadPeakMbps),
                result.serverUrl,
                result.serverName,
                result.serverHost,
                result.error.orEmpty(),
            )
        }
}
