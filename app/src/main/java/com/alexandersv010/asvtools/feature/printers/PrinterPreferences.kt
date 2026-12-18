package com.alexandersv010.asvtools.feature.printers

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import com.alexandersv010.asvtools.feature.printers.gcode.PrinterVolume
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import kotlin.math.abs
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Valores por defecto de la calculadora de coste y consumo. */
data class PrintCostDefaults(
    val pricePerKg: Double = 25.0,
    val averageWatts: Double = 100.0,
    val pricePerKwh: Double = 0.20,
    val machineCostPerHour: Double = 0.30,
    val marginPercent: Double = 30.0,
    val units: Int = 1,
)

/** Preferencias de la sección: monitor, analizador de G-code y calculadora. */
@Singleton
class PrinterPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val pollIntervalSeconds: Flow<Int> = context.settingsDataStore.data
        .map { prefs -> (prefs[POLL_INTERVAL] ?: DEFAULT_INTERVAL).takeIf { it in ALLOWED_INTERVALS } ?: DEFAULT_INTERVAL }
        .distinctUntilChanged()

    val watchedPrinterId: Flow<Long?> = context.settingsDataStore.data
        .map { prefs -> prefs[WATCHED_PRINTER] }
        .distinctUntilChanged()

    val analyzerMaterial: Flow<FilamentMaterial> = context.settingsDataStore.data
        .map { prefs -> FilamentMaterial.fromToken(prefs[ANALYZER_MATERIAL]) ?: FilamentMaterial.PLA }
        .distinctUntilChanged()

    val analyzerDiameter: Flow<Double> = context.settingsDataStore.data
        .map { prefs ->
            (prefs[ANALYZER_DIAMETER] ?: DEFAULT_DIAMETER).takeIf(::isValidDiameter)
                ?: DEFAULT_DIAMETER
        }
        .distinctUntilChanged()

    val analyzerVolume: Flow<PrinterVolume> = context.settingsDataStore.data
        .map { prefs ->
            val x = prefs[VOLUME_X] ?: DEFAULT_VOLUME.xMm
            val y = prefs[VOLUME_Y] ?: DEFAULT_VOLUME.yMm
            val z = prefs[VOLUME_Z] ?: DEFAULT_VOLUME.zMm
            if (x > 0.0 && y > 0.0 && z > 0.0) PrinterVolume(x, y, z) else DEFAULT_VOLUME
        }
        .distinctUntilChanged()

    val analyzerVolumeCheck: Flow<Boolean> = context.settingsDataStore.data
        .map { prefs -> prefs[VOLUME_CHECK] ?: true }
        .distinctUntilChanged()

    val costDefaults: Flow<PrintCostDefaults> = context.settingsDataStore.data
        .map { prefs ->
            PrintCostDefaults(
                pricePerKg = (prefs[COST_PRICE_KG] ?: 25.0).takeIf { it >= 0.0 } ?: 25.0,
                averageWatts = (prefs[COST_WATTS] ?: 100.0).takeIf { it >= 0.0 } ?: 100.0,
                pricePerKwh = (prefs[COST_PRICE_KWH] ?: 0.20).takeIf { it >= 0.0 } ?: 0.20,
                machineCostPerHour = (prefs[COST_MACHINE_HOUR] ?: 0.30).takeIf { it >= 0.0 } ?: 0.30,
                marginPercent = (prefs[COST_MARGIN] ?: 30.0).takeIf { it >= 0.0 } ?: 30.0,
                units = (prefs[COST_UNITS] ?: 1).takeIf { it >= 1 } ?: 1,
            )
        }
        .distinctUntilChanged()

    suspend fun setPollInterval(seconds: Int) {
        val safe = if (seconds in ALLOWED_INTERVALS) seconds else DEFAULT_INTERVAL
        context.settingsDataStore.edit { prefs -> prefs[POLL_INTERVAL] = safe }
    }

    suspend fun setWatchedPrinterId(printerId: Long?) {
        context.settingsDataStore.edit { prefs ->
            if (printerId == null) {
                prefs.remove(WATCHED_PRINTER)
            } else {
                prefs[WATCHED_PRINTER] = printerId
            }
        }
    }

    suspend fun setAnalyzerMaterial(material: FilamentMaterial) {
        context.settingsDataStore.edit { prefs -> prefs[ANALYZER_MATERIAL] = material.name }
    }

    suspend fun setAnalyzerDiameter(diameterMm: Double) {
        val safe = if (isValidDiameter(diameterMm)) diameterMm else DEFAULT_DIAMETER
        context.settingsDataStore.edit { prefs -> prefs[ANALYZER_DIAMETER] = safe }
    }

    suspend fun setAnalyzerVolume(volume: PrinterVolume) {
        val safe = PrinterVolume(
            xMm = volume.xMm.takeIf { it > 0.0 } ?: DEFAULT_VOLUME.xMm,
            yMm = volume.yMm.takeIf { it > 0.0 } ?: DEFAULT_VOLUME.yMm,
            zMm = volume.zMm.takeIf { it > 0.0 } ?: DEFAULT_VOLUME.zMm,
        )
        context.settingsDataStore.edit { prefs ->
            prefs[VOLUME_X] = safe.xMm
            prefs[VOLUME_Y] = safe.yMm
            prefs[VOLUME_Z] = safe.zMm
        }
    }

    suspend fun setAnalyzerVolumeCheck(enabled: Boolean) {
        context.settingsDataStore.edit { prefs -> prefs[VOLUME_CHECK] = enabled }
    }

    suspend fun setCostDefaults(defaults: PrintCostDefaults) {
        val safe = PrintCostDefaults(
            pricePerKg = defaults.pricePerKg.takeIf { it >= 0.0 } ?: 25.0,
            averageWatts = defaults.averageWatts.takeIf { it >= 0.0 } ?: 100.0,
            pricePerKwh = defaults.pricePerKwh.takeIf { it >= 0.0 } ?: 0.20,
            machineCostPerHour = defaults.machineCostPerHour.takeIf { it >= 0.0 } ?: 0.30,
            marginPercent = defaults.marginPercent.takeIf { it >= 0.0 } ?: 30.0,
            units = defaults.units.takeIf { it >= 1 } ?: 1,
        )
        context.settingsDataStore.edit { prefs ->
            prefs[COST_PRICE_KG] = safe.pricePerKg
            prefs[COST_WATTS] = safe.averageWatts
            prefs[COST_PRICE_KWH] = safe.pricePerKwh
            prefs[COST_MACHINE_HOUR] = safe.machineCostPerHour
            prefs[COST_MARGIN] = safe.marginPercent
            prefs[COST_UNITS] = safe.units
        }
    }

    companion object {
        val ALLOWED_INTERVALS = listOf(3, 5, 10)
        const val DEFAULT_INTERVAL = 5
        val ALLOWED_DIAMETERS = listOf(1.75, 2.85)
        const val DEFAULT_DIAMETER = 1.75
        const val MIN_DIAMETER = 0.1
        const val MAX_DIAMETER = 10.0

        fun isValidDiameter(value: Double): Boolean =
            value.isFinite() && value in MIN_DIAMETER..MAX_DIAMETER

        /** Diámetro estándar más cercano a un valor escrito a mano. */
        fun nearestAllowedDiameter(value: Double): Double =
            ALLOWED_DIAMETERS.minByOrNull { option -> abs(option - value) } ?: DEFAULT_DIAMETER
        val DEFAULT_VOLUME = PrinterVolume()
        private val POLL_INTERVAL = intPreferencesKey("printer_poll_interval_seconds")
        private val WATCHED_PRINTER = longPreferencesKey("printer_watched_id")
        private val ANALYZER_MATERIAL = stringPreferencesKey("printer_analyzer_material")
        private val ANALYZER_DIAMETER = doublePreferencesKey("printer_analyzer_diameter")
        private val VOLUME_X = doublePreferencesKey("printer_analyzer_volume_x")
        private val VOLUME_Y = doublePreferencesKey("printer_analyzer_volume_y")
        private val VOLUME_Z = doublePreferencesKey("printer_analyzer_volume_z")
        private val VOLUME_CHECK = booleanPreferencesKey("printer_analyzer_volume_check")
        private val COST_PRICE_KG = doublePreferencesKey("printer_cost_price_kg")
        private val COST_WATTS = doublePreferencesKey("printer_cost_watts")
        private val COST_PRICE_KWH = doublePreferencesKey("printer_cost_price_kwh")
        private val COST_MACHINE_HOUR = doublePreferencesKey("printer_cost_machine_hour")
        private val COST_MARGIN = doublePreferencesKey("printer_cost_margin")
        private val COST_UNITS = intPreferencesKey("printer_cost_units")
    }
}
