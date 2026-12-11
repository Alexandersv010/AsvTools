package com.alexandersv010.asvtools.settings

/** Escalas de letra que ofrece Ajustes. */
enum class FontScaleOption(val scale: Float) {
    NORMAL(1.0f),
    LARGE(1.15f),
    XLARGE(1.3f),
}

/** Lógica pura de los ajustes generales: escala de letra y tamaño de caché. */
object SettingsMath {

    const val MIN_FONT_SCALE = 1.0f
    const val MAX_FONT_SCALE = 1.3f

    /** Limita la escala guardada al rango legible y admite valores antiguos. */
    fun clampFontScale(value: Float?): Float {
        val candidate = value ?: MIN_FONT_SCALE
        if (candidate.isNaN()) return MIN_FONT_SCALE
        return candidate.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
    }

    /** Opción más cercana a una escala guardada. */
    fun optionFor(scale: Float): FontScaleOption =
        FontScaleOption.entries.minBy { option -> kotlin.math.abs(option.scale - scale) }

    /** Tamaño legible en B, KB o MB, sin decimales innecesarios. */
    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> "%.1f KB".format(safe / 1024.0)
            else -> "%.1f MB".format(safe / (1024.0 * 1024.0))
        }
    }
}
