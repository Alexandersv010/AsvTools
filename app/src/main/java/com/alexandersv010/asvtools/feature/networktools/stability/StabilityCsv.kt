package com.alexandersv010.asvtools.feature.networktools.stability

import com.alexandersv010.asvtools.core.export.csvDate
import com.alexandersv010.asvtools.core.export.csvNumber
import com.alexandersv010.asvtools.data.local.entity.StabilitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity

/**
 * CSV de una sesión de estabilidad.
 *
 * Repite los datos de la sesión en cada muestra para que una hoja de cálculo
 * pueda filtrar y repintar la gráfica sin otro archivo. Las muestras perdidas
 * llevan latencia vacía y estado «perdida».
 */
internal object StabilityCsv {

    val header = listOf(
        "sesion_id",
        "inicio",
        "fin",
        "host",
        "metodo",
        "intervalo_ms",
        "muestras",
        "perdidas",
        "perdida_pct",
        "media_ms",
        "min_ms",
        "max_ms",
        "jitter_ms",
        "calidad",
        "muestra",
        "latencia_ms",
        "estado",
    )

    fun rows(
        session: StabilitySessionEntity,
        samples: List<StabilitySampleEntity>,
    ): List<List<String>> {
        val sessionColumns = listOf(
            session.id.toString(),
            csvDate(session.startedAt),
            csvDate(session.endedAt),
            session.host,
            session.method,
            session.intervalMs.toString(),
            session.sampleCount.toString(),
            session.lostCount.toString(),
            csvNumber(session.lossPercent),
            session.averageMs?.let { value -> csvNumber(value) }.orEmpty(),
            session.minMs?.toString().orEmpty(),
            session.maxMs?.toString().orEmpty(),
            session.jitterMs?.let { value -> csvNumber(value) }.orEmpty(),
            session.quality,
        )

        return samples.map { sample ->
            sessionColumns + listOf(
                csvDate(sample.timestamp),
                sample.latencyMs?.toString().orEmpty(),
                if (sample.latencyMs == null) "perdida" else "ok",
            )
        }
    }
}
