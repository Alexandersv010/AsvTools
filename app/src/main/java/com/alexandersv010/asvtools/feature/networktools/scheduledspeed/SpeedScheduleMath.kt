package com.alexandersv010.asvtools.feature.networktools.scheduledspeed

/** Cómo se repite una prueba programada. */
enum class ScheduleMode { INTERVAL, ONCE }

/** Umbrales opcionales: aviso si baja de descarga/subida o sube el ping. */
data class SpeedThresholds(
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val pingMs: Long? = null,
) {
    val isEmpty: Boolean get() = downloadMbps == null && uploadMbps == null && pingMs == null
}

/** Resultado de validar el formulario. */
enum class ScheduleValidation {
    OK,
    INTERVAL,
    HOUR,
    DOWNLOAD_THRESHOLD,
    UPLOAD_THRESHOLD,
    PING_THRESHOLD,
}

/** Un umbral incumplido con su texto. */
data class ThresholdBreach(
    val label: String,
    val message: String,
)

/**
 * Lógica pura del monitor de velocidad programado: valida la programación,
 * calcula la próxima ejecución y decide si se cruzó un umbral. Sin Android.
 */
object SpeedScheduleMath {

    const val MIN_INTERVAL_HOURS = 1
    const val MAX_INTERVAL_HOURS = 24

    /** Atajos de intervalo; cualquier entero entre 1 y 24 también vale. */
    val INTERVAL_OPTIONS = listOf(1, 2, 3, 6, 12, 24)
    const val MIN_HOUR = 0
    const val MAX_HOUR = 23
    const val MIN_MINUTE = 0
    const val MAX_MINUTE = 59
    const val MAX_MBPS = 10_000.0
    const val MAX_PING_MS = 10_000L

    fun isValidInterval(hours: Int): Boolean = hours in MIN_INTERVAL_HOURS..MAX_INTERVAL_HOURS

    /** Lee las horas escritas a mano (1 a 24); null si no valen. */
    fun parseIntervalHours(raw: String): Int? =
        com.alexandersv010.asvtools.core.ui.components.FreeValueRules.parseInteger(
            raw,
            MIN_INTERVAL_HOURS,
            MAX_INTERVAL_HOURS,
        )

    fun isValidHour(hour: Int): Boolean = hour in MIN_HOUR..MAX_HOUR

    fun isValidMinute(minute: Int): Boolean = minute in MIN_MINUTE..MAX_MINUTE

    fun isValidDownload(value: Double?): Boolean =
        value == null || (value > 0.0 && value <= MAX_MBPS)

    fun isValidUpload(value: Double?): Boolean =
        value == null || (value > 0.0 && value <= MAX_MBPS)

    fun isValidPing(value: Long?): Boolean =
        value == null || (value > 0L && value <= MAX_PING_MS)

    /** Valida todo el formulario en orden. */
    fun validate(
        mode: ScheduleMode,
        intervalHours: Int,
        hour: Int,
        minute: Int,
        thresholds: SpeedThresholds,
    ): ScheduleValidation = when {
        mode == ScheduleMode.INTERVAL && !isValidInterval(intervalHours) ->
            ScheduleValidation.INTERVAL
        mode == ScheduleMode.ONCE && (!isValidHour(hour) || !isValidMinute(minute)) ->
            ScheduleValidation.HOUR
        !isValidDownload(thresholds.downloadMbps) -> ScheduleValidation.DOWNLOAD_THRESHOLD
        !isValidUpload(thresholds.uploadMbps) -> ScheduleValidation.UPLOAD_THRESHOLD
        !isValidPing(thresholds.pingMs) -> ScheduleValidation.PING_THRESHOLD
        else -> ScheduleValidation.OK
    }

    /**
     * Milisegundos hasta la próxima vez que sean [hour]:[minute].
     *
     * Si hoy ya pasó, salta al día siguiente. Los segundos y milisegundos se
     * ponen a cero.
     */
    fun nextRunDelayMillis(nowMillis: Long, hour: Int, minute: Int): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = nowMillis
        calendar.set(java.util.Calendar.HOUR_OF_DAY, hour.coerceIn(MIN_HOUR, MAX_HOUR))
        calendar.set(java.util.Calendar.MINUTE, minute.coerceIn(MIN_MINUTE, MAX_MINUTE))
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)

        if (calendar.timeInMillis <= nowMillis) {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        return (calendar.timeInMillis - nowMillis).coerceAtLeast(0L)
    }

    /** Umbrales incumplidos; lista vacía si todo va bien. */
    fun breaches(
        downloadMbps: Double,
        uploadMbps: Double,
        pingMs: Long,
        thresholds: SpeedThresholds,
    ): List<ThresholdBreach> = buildList {
        thresholds.downloadMbps?.let { minimum ->
            if (downloadMbps < minimum) {
                add(
                    ThresholdBreach(
                        label = "Descarga",
                        message = "Descarga baja: %.2f Mbps (mínimo %.2f)".format(
                            java.util.Locale.US,
                            downloadMbps,
                            minimum,
                        ),
                    ),
                )
            }
        }
        thresholds.uploadMbps?.let { minimum ->
            if (uploadMbps < minimum) {
                add(
                    ThresholdBreach(
                        label = "Subida",
                        message = "Subida baja: %.2f Mbps (mínimo %.2f)".format(
                            java.util.Locale.US,
                            uploadMbps,
                            minimum,
                        ),
                    ),
                )
            }
        }
        thresholds.pingMs?.let { maximum ->
            if (pingMs > maximum) {
                add(
                    ThresholdBreach(
                        label = "Ping",
                        message = "Ping alto: $pingMs ms (máximo $maximum)",
                    ),
                )
            }
        }
    }

    /** Une los avisos en un solo texto, o null si no hay nada que avisar. */
    fun breachText(breaches: List<ThresholdBreach>): String? =
        if (breaches.isEmpty()) null else breaches.joinToString(" · ") { breach -> breach.message }

    /** Resumen legible de la programación. */
    fun describe(mode: ScheduleMode, intervalHours: Int, hour: Int, minute: Int): String =
        if (mode == ScheduleMode.INTERVAL) {
            "Cada $intervalHours h"
        } else {
            "Una vez a las %02d:%02d".format(java.util.Locale.US, hour, minute)
        }

    /** Valor máximo de la gráfica: al menos 1 para no dividir por cero. */
    fun chartMaximum(values: List<Double>): Double =
        (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
}
