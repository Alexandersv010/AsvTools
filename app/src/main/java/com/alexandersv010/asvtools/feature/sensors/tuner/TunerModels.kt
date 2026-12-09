package com.alexandersv010.asvtools.feature.sensors.tuner

/** Errores posibles del afinador. */
enum class TunerError {
    NO_MICROPHONE,
    PERMISSION,
    RECORD_FAILED,
}

/**
 * Estado visible del afinador.
 *
 * Guarda la nota detectada, el volumen de entrada y los ajustes. Las cifras y
 * el estado de afinación salen de [TunerMath].
 */
data class TunerUiState(
    val hasMicrophone: Boolean,
    val hasPermission: Boolean = false,
    val isRunning: Boolean = false,
    val referenceA4: Double = TunerMath.DEFAULT_A4_HZ,
    val instrument: Instrument = Instrument.CHROMATIC,
    val note: NoteReading? = null,
    val nearestString: InstrumentString? = null,
    val volumeFraction: Float = 0f,
    val error: TunerError? = null,
) {
    val status: TuningStatus?
        get() = note?.let { reading -> TunerMath.tuningStatus(reading.cents) }

    val hasSignal: Boolean
        get() = volumeFraction > 0.03f

    val strings: List<InstrumentString>
        get() = TunerMath.stringsFor(instrument, referenceA4)
}
