package com.alexandersv010.asvtools.feature.audio.emergency

/** Estado visible de «Silbato y sirena». */
data class EmergencyUiState(
    val sound: EmergencySound = EmergencySound.WHISTLE,
    val isPlaying: Boolean = false,
    val torchEnabled: Boolean = false,
    val hasTorch: Boolean = true,
    /** True si se pidió linterna y falta el permiso de cámara. */
    val needsCameraPermission: Boolean = false,
    /** True si el altavoz no se pudo abrir o dejó de aceptar audio. */
    val audioError: Boolean = false,
)
