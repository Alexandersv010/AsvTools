package com.alexandersv010.asvtools.feature.networktools.bufferbloat

import com.alexandersv010.asvtools.core.export.csvDate
import com.alexandersv010.asvtools.core.export.csvNumber
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity

/** CSV del historial de bufferbloat: una fila por resultado. */
internal object BufferbloatCsv {

    val header = listOf(
        "resultado_id",
        "fecha",
        "host",
        "servidor_carga",
        "reposo_ms",
        "bajo_carga_ms",
        "recuperacion_ms",
        "p95_reposo_ms",
        "p95_carga_ms",
        "delta_ms",
        "aumento_pct",
        "nota",
        "fiable",
        "bytes_carga",
        "muestras_reposo",
        "muestras_carga",
    )

    fun rows(results: List<BufferbloatResultEntity>): List<List<String>> =
        results.map { result ->
            listOf(
                result.id.toString(),
                csvDate(result.timestamp),
                result.host,
                result.loadServer,
                csvNumber(result.baselineMs),
                csvNumber(result.loadedMs),
                result.recoveryMs?.let { value -> csvNumber(value) }.orEmpty(),
                csvNumber(result.baselineP95Ms),
                csvNumber(result.loadedP95Ms),
                csvNumber(result.deltaMs),
                csvNumber(result.increasePercent),
                result.grade,
                if (result.reliable) "si" else "no",
                result.loadBytes.toString(),
                result.baselineSamples.toString(),
                result.loadedSamples.toString(),
            )
        }
}
