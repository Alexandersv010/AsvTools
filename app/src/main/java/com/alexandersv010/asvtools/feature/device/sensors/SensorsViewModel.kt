package com.alexandersv010.asvtools.feature.device.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Tipos con gráfica propia. */
enum class SensorChartKind(val sensorType: Int, val title: String, val axes: Int) {
    ACCELEROMETER(Sensor.TYPE_ACCELEROMETER, "Acelerómetro", 3),
    GYROSCOPE(Sensor.TYPE_GYROSCOPE, "Giroscopio", 3),
    MAGNETOMETER(Sensor.TYPE_MAGNETIC_FIELD, "Magnetómetro", 3),
    LIGHT(Sensor.TYPE_LIGHT, "Luz ambiental", 1),
}

/** Una fila de la lista completa de sensores. */
data class SensorRow(
    val name: String,
    val type: Int,
    val typeName: String,
    val vendor: String,
    val range: String,
    val resolution: String,
    val power: String,
    val version: Int,
)

/** Datos de una gráfica en vivo. */
data class ChartState(
    val kind: SensorChartKind,
    val available: Boolean,
    val series: List<FloatArray> = emptyList(),
    val scale: Float = 1f,
    val unit: String = "",
    val latest: FloatArray? = null,
)

/** Estado de la pantalla de sensores. */
data class SensorsUiState(
    val rows: List<SensorRow> = emptyList(),
    val charts: Map<SensorChartKind, ChartState> = emptyMap(),
    val paused: Boolean = false,
    val hasSensors: Boolean = true,
)

/**
 * Lista todos los sensores y mantiene cuatro series en vivo.
 *
 * Los listeners se registran solo con la pantalla visible. Un bucle cada
 * 66 ms copia las series al estado; así Compose no se recomputa por cada
 * muestra del sensor, que puede llegar a cientos por segundo.
 */
@HiltViewModel
class SensorsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val sensorManager = context.getSystemService(SensorManager::class.java)

    private val mutableUiState = MutableStateFlow(SensorsUiState())
    val uiState: StateFlow<SensorsUiState> = mutableUiState.asStateFlow()

    private val series = SensorChartKind.entries.associateWith { SensorSeries(CAPACITY) }
    private var ticker: Job? = null
    private var active = false

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val kind = SensorChartKind.entries.firstOrNull { item ->
                item.sensorType == event.sensor.type
            } ?: return
            val values = event.values
            if (kind.axes == 1) {
                series.getValue(kind).add(values.firstOrNull() ?: 0f)
            } else {
                series.getValue(kind).add(
                    values.getOrElse(0) { 0f },
                    values.getOrElse(1) { 0f },
                    values.getOrElse(2) { 0f },
                )
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    init {
        loadSensors()
    }

    private fun loadSensors() {
        val manager = sensorManager ?: run {
            mutableUiState.update { state -> state.copy(hasSensors = false) }
            return
        }
        val sensors = runCatching { manager.getSensorList(Sensor.TYPE_ALL) }.getOrDefault(emptyList())
        val rows = sensors.map { sensor ->
            SensorRow(
                name = sensor.name,
                type = sensor.type,
                typeName = sensorTypeName(sensor.type),
                vendor = sensor.vendor.ifBlank { "Sin fabricante" },
                range = sensorValueLabel(sensor.maximumRange, sensorUnit(sensor.type)),
                resolution = sensorValueLabel(sensor.resolution, sensorUnit(sensor.type)),
                power = if (sensor.power > 0f) {
                    String.format(java.util.Locale("es", "ES"), "%.2f mA", sensor.power)
                } else {
                    "No disponible"
                },
                version = sensor.version,
            )
        }.sortedWith(compareBy({ it.typeName }, { it.name }))

        mutableUiState.update { state ->
            state.copy(
                rows = rows,
                hasSensors = sensors.isNotEmpty(),
                charts = SensorChartKind.entries.associateWith { kind ->
                    ChartState(
                        kind = kind,
                        available = manager.getDefaultSensor(kind.sensorType) != null,
                        unit = sensorUnit(kind.sensorType),
                    )
                },
            )
        }
    }

    /** La pantalla está visible: registra y arranca el refresco. */
    fun onScreenVisible() {
        if (active) return
        active = true
        val manager = sensorManager ?: return
        SensorChartKind.entries.forEach { kind ->
            val sensor = manager.getDefaultSensor(kind.sensorType) ?: return@forEach
            @Suppress("DEPRECATION")
            runCatching { manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME) }
        }
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive) {
                publishCharts()
                delay(REFRESH_MS)
            }
        }
    }

    /** La pantalla deja de estar visible: suelta los sensores. */
    fun onScreenHidden() {
        active = false
        ticker?.cancel()
        ticker = null
        runCatching { sensorManager?.unregisterListener(listener) }
    }

    fun togglePause() {
        val paused = !mutableUiState.value.paused
        mutableUiState.update { state -> state.copy(paused = paused) }
        if (paused) {
            runCatching { sensorManager?.unregisterListener(listener) }
        } else {
            onScreenVisible()
            val manager = sensorManager ?: return
            SensorChartKind.entries.forEach { kind ->
                val sensor = manager.getDefaultSensor(kind.sensorType) ?: return@forEach
                @Suppress("DEPRECATION")
                runCatching {
                    manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                }
            }
        }
    }

    fun reset() {
        series.values.forEach { item -> item.reset() }
        publishCharts()
    }

    private fun publishCharts() {
        val paused = mutableUiState.value.paused
        mutableUiState.update { state ->
            state.copy(
                charts = state.charts.mapValues { (kind, chart) ->
                    val item = series.getValue(kind)
                    chart.copy(
                        series = if (paused) chart.series else item.snapshot(),
                        scale = item.autoScale(),
                        latest = if (paused) chart.latest else item.latest(),
                    )
                },
            )
        }
    }

    override fun onCleared() {
        onScreenHidden()
        super.onCleared()
    }

    private companion object {
        const val CAPACITY = 200
        const val REFRESH_MS = 66L
    }
}
