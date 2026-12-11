package com.alexandersv010.asvtools.feature.system.screentest

import kotlin.math.max

/**
 * Datos y estado puro del test de pantalla.
 *
 * Los colores van en ARGB para pintarlos a pantalla completa. El estado de
 * toques guarda los dedos activos y el máximo alcanzado, sin conocer Compose.
 */

/** Colores planos del test: rojo, verde, azul, blanco, negro y gris. */
val SCREEN_TEST_COLORS: List<Long> = listOf(
    0xFFFF0000,
    0xFF00FF00,
    0xFF0000FF,
    0xFFFFFFFF,
    0xFF000000,
    0xFF808080,
)

/** True si el color es claro y el texto debe ser oscuro. */
fun isLightColor(argb: Long): Boolean {
    val red = (argb shr 16) and 0xFF
    val green = (argb shr 8) and 0xFF
    val blue = argb and 0xFF
    val luminance = (0.299 * red + 0.587 * green + 0.114 * blue) / 255.0
    return luminance >= 0.55
}

/**
 * Siguiente índice de color, o null cuando ya se vieron todos y toca la
 * prueba multitáctil.
 */
fun nextColorIndex(current: Int): Int? {
    val next = current + 1
    return if (next in SCREEN_TEST_COLORS.indices) next else null
}

/** Dedos activos y máximo alcanzado durante la prueba. */
data class TouchState(
    val activePointers: Set<Long> = emptySet(),
    val maxPointers: Int = 0,
) {
    /** Aplica el conjunto de dedos pulsados; el máximo nunca baja. */
    fun withPointers(pointers: Set<Long>): TouchState = copy(
        activePointers = pointers,
        maxPointers = max(maxPointers, pointers.size),
    )
}
