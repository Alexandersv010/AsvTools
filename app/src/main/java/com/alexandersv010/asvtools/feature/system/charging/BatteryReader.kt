package com.alexandersv010.asvtools.feature.system.charging

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

/** Lectura puntual de la batería con `BatteryManager` y el intent pegajoso. */
data class BatteryReading(
    val level: Int,
    val currentMa: Double,
    val voltageV: Double,
    val temperatureC: Double,
    val status: BatteryStatus,
    val plugged: Boolean,
    val powerW: Double,
    val supported: Boolean,
    val plugType: PlugType = PlugType.NONE,
)

/**
 * Lee nivel, corriente, voltaje, temperatura y estado.
 *
 * `BATTERY_PROPERTY_CURRENT_NOW` llega en microamperios y puede ser 0 o no
 * estar soportado; en ese caso [BatteryReading.supported] es false y la
 * pantalla lo explica. El voltaje y la temperatura vienen del intent
 * `ACTION_BATTERY_CHANGED`, que se lee como receptor nulo (sin registro).
 */
class BatteryReader(private val context: Context) {

    private val batteryManager: BatteryManager? =
        context.getSystemService(BatteryManager::class.java)

    fun read(): BatteryReading {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val manager = batteryManager
        val level = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
            ?: intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)?.takeIf { it in 0..100 }
            ?: 0

        val rawMicroAmps = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?: Int.MIN_VALUE
        val supported = rawMicroAmps != Int.MIN_VALUE
        val currentMa = if (supported) microAmpsToMilliAmps(rawMicroAmps) else 0.0

        val voltageV = (intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1_000.0
        val temperatureC = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        val statusValue = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pluggedValue = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0

        val status = when (statusValue) {
            BatteryManager.BATTERY_STATUS_CHARGING -> BatteryStatus.CHARGING
            BatteryManager.BATTERY_STATUS_FULL -> BatteryStatus.FULL
            BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryStatus.DISCHARGING
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryStatus.NOT_CHARGING
            else -> BatteryStatus.UNKNOWN
        }

        return BatteryReading(
            level = level,
            currentMa = currentMa,
            voltageV = voltageV,
            temperatureC = temperatureC,
            status = status,
            plugged = pluggedValue != 0,
            powerW = powerWatts(currentMa, voltageV),
            supported = supported,
            plugType = plugTypeOf(pluggedValue),
        )
    }

    private fun plugTypeOf(pluggedValue: Int): PlugType = when (pluggedValue) {
        BatteryManager.BATTERY_PLUGGED_AC -> PlugType.AC
        BatteryManager.BATTERY_PLUGGED_USB -> PlugType.USB
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> PlugType.WIRELESS
        0 -> PlugType.NONE
        else -> PlugType.OTHER
    }
}
