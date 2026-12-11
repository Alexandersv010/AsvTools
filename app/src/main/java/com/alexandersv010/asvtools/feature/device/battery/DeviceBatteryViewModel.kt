package com.alexandersv010.asvtools.feature.device.battery

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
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

/** Una muestra para las gráficas de nivel y temperatura. */
data class BatterySample(
    val timestamp: Long,
    val level: Int,
    val temperatureCelsius: Float,
)

/** Todos los datos de batería que se pueden leer, con sus huecos marcados. */
data class BatteryUiState(
    val levelPercent: Int? = null,
    val status: String = "Desconocido",
    val health: String = "Desconocida",
    val temperature: Float? = null,
    val voltage: String = "No disponible",
    val technology: String? = null,
    val cycles: Int? = null,
    val cyclesAvailable: Boolean = false,
    val estimatedCapacityMah: Int? = null,
    val currentMa: Float? = null,
    val plugged: String = "Sin cargador",
    val chargeCounterUah: Long? = null,
    val history: List<BatterySample> = emptyList(),
    val notice: String = batteryMissingDataNotice(Build.VERSION.SDK_INT),
)

/**
 * Batería real: intent pegajoso más propiedades de [BatteryManager].
 *
 * El histórico de nivel y temperatura vive solo en memoria mientras la
 * pantalla está abierta; no se guarda en Room. Cada 5 s se añade una muestra
 * (máximo 120, unos 10 minutos).
 */
@HiltViewModel
class DeviceBatteryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(BatteryUiState())
    val uiState: StateFlow<BatteryUiState> = mutableUiState.asStateFlow()

    private var poller: Job? = null
    private val history = ArrayDeque<BatterySample>()

    fun onScreenVisible() {
        if (poller?.isActive == true) return
        refresh()
        poller = viewModelScope.launch {
            while (isActive) {
                delay(POLL_MS)
                refresh()
            }
        }
    }

    fun onScreenHidden() {
        poller?.cancel()
        poller = null
    }

    private fun refresh() {
        val batteryManager = context.getSystemService(BatteryManager::class.java)
        val sticky: Intent? = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { value -> value in 0..100 }
            ?: sticky?.let { intent ->
                val raw = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (raw >= 0 && scale > 0) raw * 100 / scale else null
            }

        val temperatureTenths = sticky?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?.takeIf { value -> value != Int.MIN_VALUE }
        val temperature = temperatureTenths?.let { value -> temperatureCelsius(value) }

        val voltageMv = sticky?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val healthExtra = sticky?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
        val statusExtra = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pluggedExtra = sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val technology = sticky?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            ?.takeIf { value -> value.isNotBlank() }

        val chargeCounter = runCatching {
            batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        }.getOrNull()?.takeIf { value -> value > 0L }

        val current = runCatching {
            batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        }.getOrNull()?.takeIf { value -> value != 0L }

        val cycleExtra = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            sticky?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1) ?: -1
        } else {
            -1
        }

        if (level != null && temperature != null) {
            history.addLast(
                BatterySample(
                    timestamp = System.currentTimeMillis(),
                    level = clampLevel(level),
                    temperatureCelsius = temperature,
                ),
            )
            while (history.size > MAX_SAMPLES) history.removeFirst()
        }

        mutableUiState.update { state ->
            state.copy(
                levelPercent = level,
                status = chargingStatusLabel(statusExtra),
                health = if (healthExtra >= 0) {
                    batteryHealthLabel(batteryHealth(healthExtra))
                } else {
                    "No disponible"
                },
                temperature = temperature,
                voltage = formatVoltage(voltageMv),
                technology = technology,
                cycles = cycleCountOrNull(cycleExtra),
                cyclesAvailable = isCycleCountAvailable(Build.VERSION.SDK_INT),
                estimatedCapacityMah = if (level != null && chargeCounter != null) {
                    estimatedFullCapacityMah(chargeCounter, level)
                } else {
                    null
                },
                currentMa = current?.let { value -> currentMilliAmps(value) },
                plugged = pluggedLabel(pluggedExtra),
                chargeCounterUah = chargeCounter,
                history = history.toList(),
            )
        }
    }

    private fun pluggedLabel(plugged: Int): String = when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> "Cargador de pared"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Inalámbrico"
        else -> "Sin cargador"
    }

    override fun onCleared() {
        onScreenHidden()
        super.onCleared()
    }

    private companion object {
        const val POLL_MS = 5_000L
        const val MAX_SAMPLES = 120
    }
}
