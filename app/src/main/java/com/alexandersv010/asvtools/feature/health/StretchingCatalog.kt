package com.alexandersv010.asvtools.feature.health

/** Zona del cuerpo de un estiramiento, para el icono. */
enum class StretchArea { NECK, SHOULDER, BACK, LEG, HIP, FULL }

/** Un estiramiento con su nombre y su duración. */
data class StretchStep(
    val name: String,
    val seconds: Int = 30,
    val area: StretchArea = StretchArea.FULL,
)

/** Una rutina corta de estiramientos. */
data class StretchRoutine(
    val id: String,
    val name: String,
    val description: String,
    val steps: List<StretchStep>,
)

/**
 * Rutinas de estiramientos guiados.
 *
 * Son contenido fijo: de 3 a 6 minutos, sin vídeos ni archivos. Cada paso dura
 * 30 segundos y se marca la zona para el icono.
 */
object StretchingCatalog {

    val routines: List<StretchRoutine> = listOf(
        StretchRoutine(
            id = "cuello",
            name = "Cuello y hombros",
            description = "Tres minutos para soltar la zona alta de la espalda.",
            steps = listOf(
                StretchStep("Inclina la cabeza a un lado", area = StretchArea.NECK),
                StretchStep("Inclina la cabeza al otro lado", area = StretchArea.NECK),
                StretchStep("Mira por encima del hombro", area = StretchArea.NECK),
                StretchStep("Mira por encima del otro hombro", area = StretchArea.NECK),
                StretchStep("Sube los hombros y suelta", area = StretchArea.SHOULDER),
                StretchStep("Abre el pecho con las manos atrás", area = StretchArea.SHOULDER),
            ),
        ),
        StretchRoutine(
            id = "espalda",
            name = "Espalda",
            description = "Cuatro minutos para la espalda y la cadera.",
            steps = listOf(
                StretchStep("Gato y vaca", area = StretchArea.BACK),
                StretchStep("Postura del niño", area = StretchArea.BACK),
                StretchStep("Rodillas al pecho", area = StretchArea.BACK),
                StretchStep("Torsión tumbado a un lado", area = StretchArea.BACK),
                StretchStep("Torsión tumbado al otro lado", area = StretchArea.BACK),
                StretchStep("Estira un brazo por delante", area = StretchArea.SHOULDER),
                StretchStep("Estira el otro brazo", area = StretchArea.SHOULDER),
                StretchStep("Respira y suelta", area = StretchArea.FULL),
            ),
        ),
        StretchRoutine(
            id = "piernas",
            name = "Piernas",
            description = "Cinco minutos para cuádriceps, femoral y gemelos.",
            steps = listOf(
                StretchStep("Cuádriceps derecho de pie", area = StretchArea.LEG),
                StretchStep("Cuádriceps izquierdo de pie", area = StretchArea.LEG),
                StretchStep("Femoral derecho sentado", area = StretchArea.LEG),
                StretchStep("Femoral izquierdo sentado", area = StretchArea.LEG),
                StretchStep("Gemelo derecho en la pared", area = StretchArea.LEG),
                StretchStep("Gemelo izquierdo en la pared", area = StretchArea.LEG),
                StretchStep("Flexor de cadera derecho", area = StretchArea.HIP),
                StretchStep("Flexor de cadera izquierdo", area = StretchArea.HIP),
                StretchStep("Abre las piernas sentado", area = StretchArea.LEG),
                StretchStep("Suelta y respira", area = StretchArea.FULL),
            ),
        ),
        StretchRoutine(
            id = "despues",
            name = "Después de entrenar",
            description = "Seis minutos de vuelta a la calma.",
            steps = listOf(
                StretchStep("Camina despacio", area = StretchArea.FULL),
                StretchStep("Respira profundo", area = StretchArea.FULL),
                StretchStep("Cuádriceps derecho", area = StretchArea.LEG),
                StretchStep("Cuádriceps izquierdo", area = StretchArea.LEG),
                StretchStep("Femoral derecho", area = StretchArea.LEG),
                StretchStep("Femoral izquierdo", area = StretchArea.LEG),
                StretchStep("Gemelo derecho", area = StretchArea.LEG),
                StretchStep("Gemelo izquierdo", area = StretchArea.LEG),
                StretchStep("Pecho y hombro derecho", area = StretchArea.SHOULDER),
                StretchStep("Pecho y hombro izquierdo", area = StretchArea.SHOULDER),
                StretchStep("Espalda alta", area = StretchArea.BACK),
                StretchStep("Respira y termina", area = StretchArea.FULL),
            ),
        ),
    )

    /** Duración total de la rutina en segundos. */
    fun totalSeconds(routine: StretchRoutine): Int = routine.steps.sumOf { step -> step.seconds }
}
