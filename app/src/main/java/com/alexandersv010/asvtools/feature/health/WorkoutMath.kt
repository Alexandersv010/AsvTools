package com.alexandersv010.asvtools.feature.health

import kotlin.math.roundToInt

/** Tipo de sesión del diario; el token no depende del texto visible. */
enum class WorkoutType(val token: String) {
    STRENGTH("FUERZA"),
    CARDIO("CARDIO"),
    BIKE("BICI"),
    SWIM("NATACION"),
    OTHER("OTRO"),
    ;

    companion object {
        fun fromToken(token: String?): WorkoutType =
            entries.firstOrNull { type -> type.token == token } ?: OTHER
    }
}

/** Datos de un ejercicio tal como se guardan y se muestran. */
data class WorkoutEntry(
    val ejercicio: String,
    val series: Int,
    val pesoKg: Double,
    val repeticiones: Int,
    val distanciaKm: Double,
    val tiempoMin: Int,
)

/** Récord personal de un ejercicio con su progreso por fecha. */
data class ExerciseRecord(
    val ejercicio: String,
    val maxWeightKg: Double,
    val volumeKg: Double,
    /** Pares fecha (milisegundos) y peso máximo de ese día, de antiguo a nuevo. */
    val history: List<Pair<Long, Double>>,
)

/** Cuentas del diario: volumen, récords y formatos. */
object WorkoutMath {

    /** Volumen de un ejercicio: series × repeticiones × peso. */
    fun volumeKg(entry: WorkoutEntry): Double =
        entry.series.coerceAtLeast(0) * entry.repeticiones.coerceAtLeast(0) * entry.pesoKg

    /**
     * Récords por ejercicio a partir de los ejercicios y la fecha de su sesión.
     *
     * El peso máximo y el volumen suman todos los registros con el mismo nombre
     * (sin distinguir mayúsculas). El historial guarda el peso máximo de cada
     * día, en orden cronológico, para la gráfica.
     */
    fun records(entries: List<Pair<WorkoutEntry, Long>>): List<ExerciseRecord> {
        val groups = entries.groupBy { (entry, _) ->
            entry.ejercicio.trim().lowercase().replaceFirstChar { it.uppercase() }
        }
        return groups.map { (name, rows) ->
            val maxWeight = rows.maxOf { (entry, _) -> entry.pesoKg }
            val volume = rows.sumOf { (entry, _) -> volumeKg(entry) }
            val history = rows
                .groupBy { (_, date) -> date }
                .map { (date, sameDay) ->
                    date to sameDay.maxOf { (entry, _) -> entry.pesoKg }
                }
                .sortedBy { (date, _) -> date }
            ExerciseRecord(
                ejercicio = name,
                maxWeightKg = maxWeight,
                volumeKg = volume,
                history = history,
            )
        }.sortedBy { record -> record.ejercicio }
    }

    /** Volumen total de una sesión, para el resumen de la lista. */
    fun sessionVolume(entries: List<WorkoutEntry>): Double = entries.sumOf { entry ->
        volumeKg(entry)
    }

    /** Kilo con un decimal y coma, sin ceros de más. */
    fun formatKg(value: Double): String {
        val rounded = (value * 10).roundToInt() / 10.0
        return if (rounded == rounded.toInt().toDouble()) {
            rounded.toInt().toString()
        } else {
            rounded.toString().replace('.', ',')
        }
    }

    /** `mm:ss` para los tiempos de la prueba y los descansos. */
    fun formatClock(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        return "%02d:%02d".format(safe / 60, safe % 60)
    }
}
