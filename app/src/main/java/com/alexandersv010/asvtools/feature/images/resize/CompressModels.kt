package com.alexandersv010.asvtools.feature.images.resize

/** Cómo se elige el tamaño de la copia. */
enum class SizeMode {
    /** Porcentaje del original (25, 50 o 75). */
    PERCENT,

    /** Ancho máximo en píxeles, conservando la proporción. */
    MAX_WIDTH,

    /** Alto y ancho libres. */
    FREE,
}

/** Formato de salida y su extensión. */
enum class OutputFormat(val extension: String, val mimeType: String) {
    JPEG("jpg", "image/jpeg"),
    WEBP_LOSSY("webp", "image/webp"),
    WEBP_LOSSLESS("webp", "image/webp"),
    ;

    /** Sin pérdida no usa el deslizador de calidad. */
    val isLossless: Boolean get() = this == WEBP_LOSSLESS

    /** WebP sin pérdida existe desde Android 11 (API 30). */
    val minimumSdk: Int get() = if (this == WEBP_LOSSLESS) 30 else 26

    fun isAvailableOn(sdkInt: Int): Boolean = sdkInt >= minimumSdk

    companion object {
        /** Formatos que se pueden ofrecer en esta versión de Android. */
        fun availableOn(sdkInt: Int): List<OutputFormat> =
            entries.filter { format -> format.isAvailableOn(sdkInt) }
    }
}

/** Ajustes de la copia; la pantalla los edita y el ViewModel los aplica. */
data class CompressSettings(
    val mode: SizeMode = SizeMode.PERCENT,
    val percent: Int = 50,
    val maxWidth: Int = 1080,
    val targetWidth: Int = 1080,
    val targetHeight: Int = 1080,
    val keepAspect: Boolean = true,
    val format: OutputFormat = OutputFormat.JPEG,
    val quality: Int = 80,
    val stripMetadata: Boolean = true,
) {
    /** La calidad solo se aplica a JPEG y a WebP con pérdida. */
    val usesQuality: Boolean get() = !format.isLossless
}
