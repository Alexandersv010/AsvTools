package com.alexandersv010.asvtools.feature.networktools.speedhistory

import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import com.alexandersv010.asvtools.core.export.csvDate
import com.alexandersv010.asvtools.core.export.csvNumber
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Medias de un conjunto de tests; null si no hay datos de ese tipo. */
data class SpeedAverages(
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val pingMs: Double? = null,
    val count: Int = 0,
) {
    val hasData: Boolean get() = count > 0
}

/** Mejor y peor resultado de una red, por descarga. */
data class SpeedComparison(
    val best: SpeedTestRecordEntity,
    val worst: SpeedTestRecordEntity,
) {
    val spreadMbps: Double get() = (best.downloadMbps - worst.downloadMbps).coerceAtLeast(0.0)
}

/** Un día con sus tests, del más reciente al más antiguo. */
data class SpeedDay(
    val date: LocalDate,
    val tests: List<SpeedTestRecordEntity>,
)

/** Punto de la gráfica: la subida es 0 si el servidor no la midió. */
data class SpeedChartPoint(
    val timestamp: Long,
    val downloadMbps: Double,
    val uploadMbps: Double,
)

/**
 * Lógica pura del historial de velocidad.
 *
 * Agrupa por días, calcula medias de la semana y del mes, filtra por red y
 * compara con el mejor y el peor resultado. Sin Android, para poder probarla en
 * la JVM. Las fechas usan la zona horaria del móvil.
 */
object SpeedHistoryMath {

    const val WEEK_DAYS = 7
    const val MONTH_DAYS = 30
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    /** Redes con tests guardados, en orden alfabético. */
    fun networks(tests: List<SpeedTestRecordEntity>): List<String> =
        tests.map { test -> test.network }.distinct().sorted()

    /** Filtra por red; null o vacío devuelve todo. */
    fun filterByNetwork(
        tests: List<SpeedTestRecordEntity>,
        network: String?,
    ): List<SpeedTestRecordEntity> =
        if (network.isNullOrBlank()) tests else tests.filter { test -> test.network == network }

    /** Agrupa por día, del más reciente al más antiguo. */
    fun groupByDay(
        tests: List<SpeedTestRecordEntity>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<SpeedDay> =
        tests
            .groupBy { test ->
                Instant.ofEpochMilli(test.timestamp).atZone(zone).toLocalDate()
            }
            .toSortedMap(compareByDescending { date -> date })
            .map { (date, dayTests) ->
                SpeedDay(date = date, tests = dayTests.sortedByDescending { it.timestamp })
            }

    /** Media de los tests de los últimos [days] días, hasta [nowMs]. */
    fun averageOfDays(
        tests: List<SpeedTestRecordEntity>,
        nowMs: Long,
        days: Int,
    ): SpeedAverages {
        val since = nowMs - days * DAY_MS
        return averageBetween(tests = tests, sinceMs = since, untilMs = nowMs)
    }

    /** Media de la semana: últimos 7 días. */
    fun weekAverage(tests: List<SpeedTestRecordEntity>, nowMs: Long): SpeedAverages =
        averageOfDays(tests = tests, nowMs = nowMs, days = WEEK_DAYS)

    /** Media del mes: últimos 30 días. */
    fun monthAverage(tests: List<SpeedTestRecordEntity>, nowMs: Long): SpeedAverages =
        averageOfDays(tests = tests, nowMs = nowMs, days = MONTH_DAYS)

    /** Media entre dos instantes, ambos incluidos. */
    fun averageBetween(
        tests: List<SpeedTestRecordEntity>,
        sinceMs: Long,
        untilMs: Long,
    ): SpeedAverages {
        val inside = tests.filter { test -> test.timestamp in sinceMs..untilMs }
        if (inside.isEmpty()) return SpeedAverages()

        return SpeedAverages(
            downloadMbps = average(inside.map { test -> test.downloadMbps }),
            // Los servidores de solo descarga guardan 0: no bajan la media.
            uploadMbps = average(inside.mapNotNull { test -> test.uploadMbps.takeIf { it > 0.0 } }),
            pingMs = average(inside.map { test -> test.pingMs.toDouble() }),
            count = inside.size,
        )
    }

    /** Mejor y peor test de la lista, o null si está vacía. */
    fun comparison(tests: List<SpeedTestRecordEntity>): SpeedComparison? {
        val best = tests.maxByOrNull { test -> test.downloadMbps } ?: return null
        val worst = tests.minByOrNull { test -> test.downloadMbps } ?: return null
        return SpeedComparison(best = best, worst = worst)
    }

    /** Puntos de la gráfica, del más antiguo al más reciente. */
    fun chartPoints(
        tests: List<SpeedTestRecordEntity>,
        limit: Int = 30,
    ): List<SpeedChartPoint> =
        tests
            .sortedBy { test -> test.timestamp }
            .takeLast(limit)
            .map { test ->
                SpeedChartPoint(
                    timestamp = test.timestamp,
                    downloadMbps = test.downloadMbps,
                    uploadMbps = test.uploadMbps.takeIf { value -> value > 0.0 } ?: 0.0,
                )
            }

    /** Etiqueta de red para la UI: la guardada, o «Red sin nombre». */
    fun networkLabel(network: String): String =
        network.takeIf { value -> value.isNotBlank() } ?: UNKNOWN_NETWORK

    fun average(values: List<Double>): Double? =
        if (values.isEmpty()) null else values.sum() / values.size

    const val UNKNOWN_NETWORK = "Red sin nombre"
}

/** CSV del historial: una fila por test guardado. */
internal object SpeedHistoryCsv {

    val header = listOf(
        "test_id",
        "fecha",
        "red",
        "descarga_mbps",
        "subida_mbps",
        "ping_ms",
        "jitter_ms",
        "servidor",
        "servidor_host",
        "datos_moviles",
    )

    fun rows(tests: List<SpeedTestRecordEntity>): List<List<String>> =
        tests.map { test ->
            listOf(
                test.id.toString(),
                csvDate(test.timestamp),
                test.network,
                csvNumber(test.downloadMbps),
                csvNumber(test.uploadMbps),
                test.pingMs.toString(),
                test.jitterMs.toString(),
                test.serverName,
                test.serverHost,
                if (test.isMobile) "si" else "no",
            )
        }
}
