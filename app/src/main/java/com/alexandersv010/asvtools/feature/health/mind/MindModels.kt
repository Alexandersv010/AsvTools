package com.alexandersv010.asvtools.feature.health.mind

/** Lo que influye en el ánimo. */
enum class MoodTag(val token: String) {
    SLEEP("SUENO"),
    WORK("TRABAJO"),
    SPORT("DEPORTE"),
    FAMILY("FAMILIA"),
    HEALTH("SALUD"),
    OTHER("OTRO"),
    ;

    companion object {
        fun fromToken(token: String?): MoodTag =
            entries.firstOrNull { tag -> tag.token == token } ?: OTHER
    }
}

/** Un registro de ánimo del día. */
data class MoodEntry(
    val id: Long = 0L,
    val fecha: Long,
    val animo: Int,
    val etiqueta: MoodTag,
    val nota: String,
)

/** Una sesión de meditación. */
data class MeditationSession(
    val id: Long,
    val inicio: Long,
    val duracionMin: Int,
    val completada: Boolean,
)

/** Hábitos de sueño de un día. */
data class SleepCheck(
    val fecha: Long,
    val habitos: Int,
)

/** Una pausa activa hecha. */
data class ActiveBreak(
    val id: Long,
    val fecha: Long,
    val creadoEn: Long,
)

/** Actividades de la pausa activa, en orden. */
val activeBreakSteps: List<String> = listOf(
    "Cuello: gira despacio a cada lado",
    "Hombros: sube y baja cinco veces",
    "Espalda: estira los brazos hacia arriba",
    "Mirada lejos: mira un punto lejano",
    "Respiración: inhala 4 s, exhala 6 s",
)
