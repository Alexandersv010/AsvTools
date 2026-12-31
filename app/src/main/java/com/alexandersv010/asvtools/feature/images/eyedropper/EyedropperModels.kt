package com.alexandersv010.asvtools.feature.images.eyedropper

/** Estado del cuentagotas con la cámara. */
data class EyedropperUiState(
    val hasCamera: Boolean = true,
    /** Último color leído del centro de la imagen. */
    val liveColor: RgbColor? = null,
    /** Color fijado con el botón, que es el que se copia y guarda. */
    val pinned: RgbColor? = null,
    /** Colores guardados en esta sesión, el más reciente primero. */
    val saved: List<RgbColor> = emptyList(),
    val cameraError: Boolean = false,
)
