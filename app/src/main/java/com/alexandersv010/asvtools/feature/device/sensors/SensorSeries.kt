package com.alexandersv010.asvtools.feature.device.sensors

import android.hardware.Sensor
import kotlin.math.abs
import kotlin.math.max

/**
 * Serie circular de muestras para las gráficas en vivo.
 *
 * Guarda como máximo [capacity] muestras y calcula la escala automática con el
 * mayor valor absoluto visto. Es lógica pura: la gráfica solo lee el resultado.
 */
class SensorSeries(val capacity: Int = 200) {

    private val samples = ArrayDeque<FloatArray>()
    private var peak = 0f

    /** Añade una muestra de tres ejes (x, y, z). */
    fun add(x: Float, y: Float, z: Float) {
        if (samples.size >= capacity) {
            samples.removeFirst()
        }
        samples.addLast(floatArrayOf(x, y, z))
        peak = max(peak, max(abs(x), max(abs(y), abs(z))))
    }

    /** Añade una muestra de un solo valor (luz). */
    fun add(value: Float) {
        add(value, 0f, 0f)
    }

    /** Vacía la serie y reinicia la escala. */
    fun reset() {
        samples.clear()
        peak = 0f
    }

    /** Copia de las muestras actuales, de la más antigua a la más nueva. */
    fun snapshot(): List<FloatArray> = samples.toList()

    /** Mayor valor absoluto visto desde el último reinicio. */
    fun peak(): Float = peak

    /** Escala de la gráfica: el pico con un 10 % de margen y un mínimo de 1. */
    fun autoScale(): Float = max(1f, peak * 1.1f)

    /** Última muestra, o null si todavía no hay ninguna. */
    fun latest(): FloatArray? = samples.lastOrNull()

    val size: Int get() = samples.size
}

/** Nombre en español de los tipos de sensor más comunes. */
fun sensorTypeName(type: Int): String = when (type) {
    Sensor.TYPE_ACCELEROMETER -> "Acelerómetro"
    Sensor.TYPE_MAGNETIC_FIELD -> "Magnetómetro"
    Sensor.TYPE_GYROSCOPE -> "Giroscopio"
    Sensor.TYPE_LIGHT -> "Luz ambiental"
    Sensor.TYPE_PRESSURE -> "Presión"
    Sensor.TYPE_PROXIMITY -> "Proximidad"
    Sensor.TYPE_GRAVITY -> "Gravedad"
    Sensor.TYPE_LINEAR_ACCELERATION -> "Aceleración lineal"
    Sensor.TYPE_ROTATION_VECTOR -> "Vector de rotación"
    Sensor.TYPE_RELATIVE_HUMIDITY -> "Humedad relativa"
    Sensor.TYPE_AMBIENT_TEMPERATURE -> "Temperatura ambiente"
    Sensor.TYPE_STEP_COUNTER -> "Podómetro"
    Sensor.TYPE_STEP_DETECTOR -> "Detector de pasos"
    Sensor.TYPE_HEART_RATE -> "Ritmo cardíaco"
    Sensor.TYPE_GAME_ROTATION_VECTOR -> "Rotación de juego"
    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> "Rotación geomagnética"
    Sensor.TYPE_SIGNIFICANT_MOTION -> "Movimiento significativo"
    Sensor.TYPE_LOW_LATENCY_OFFBODY_DETECT -> "Detección fuera del cuerpo"
    Sensor.TYPE_ACCELEROMETER_UNCALIBRATED -> "Acelerómetro sin calibrar"
    Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "Giroscopio sin calibrar"
    Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "Magnetómetro sin calibrar"
    Sensor.TYPE_HINGE_ANGLE -> "Ángulo de bisagra"
    Sensor.TYPE_HEAD_TRACKER -> "Seguimiento de cabeza"
    else -> "Sensor tipo $type"
}

/** Unidad de los valores de cada sensor de las gráficas. */
fun sensorUnit(type: Int): String = when (type) {
    Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GRAVITY, Sensor.TYPE_LINEAR_ACCELERATION -> "m/s²"
    Sensor.TYPE_GYROSCOPE, Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "rad/s"
    Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "µT"
    Sensor.TYPE_LIGHT -> "lx"
    Sensor.TYPE_PRESSURE -> "hPa"
    else -> ""
}

/** Formatea un valor de sensor con dos decimales y su unidad. */
fun sensorValueLabel(value: Float?, unit: String): String {
    if (value == null) return "Sin datos"
    val number = String.format(java.util.Locale("es", "ES"), "%.2f", value)
    return if (unit.isBlank()) number else "$number $unit"
}
