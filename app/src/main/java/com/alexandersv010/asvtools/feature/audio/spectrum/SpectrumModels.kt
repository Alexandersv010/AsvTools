package com.alexandersv010.asvtools.feature.audio.spectrum

/** Ventana de muestras de la FFT. */
enum class SpectrumWindow(val samples: Int) {
    W1024(1024),
    W2048(2048),
}

/** Rango de dB que cubre la gráfica. */
enum class SpectrumScale(val minSpanDb: Double) {
    AUTO(60.0),
    WIDE(90.0),
    NARROW(40.0),
}

/** Error de captura del micrófono. */
enum class SpectrumError {
    PERMISSION_DENIED,
    RECORD_FAILED,
}

/** Estado visible del analizador de espectro. */
data class SpectrumUiState(
    val hasMicrophone: Boolean = true,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val window: SpectrumWindow = SpectrumWindow.W2048,
    val scale: SpectrumScale = SpectrumScale.AUTO,
    val bars: List<Float> = emptyList(),
    val dominantHz: Double? = null,
    val peakDb: Double? = null,
    val error: SpectrumError? = null,
)
