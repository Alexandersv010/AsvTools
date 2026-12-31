package com.alexandersv010.asvtools.feature.system.battery

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Avisos de carga guardados en el DataStore compartido.
 *
 * La lista se guarda como líneas de texto (`id;tipo;umbral;activo`) y los
 * avisos ya disparados como un conjunto de ids. Nada sale del móvil.
 */
@Singleton
class BatteryAlertPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val alerts: Flow<List<BatteryAlert>> = context.settingsDataStore.data.map { preferences ->
        decodeAlerts(preferences[ALERTS_KEY].orEmpty())
    }

    val latched: Flow<Set<Long>> = context.settingsDataStore.data.map { preferences ->
        preferences[LATCHED_KEY].orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    }

    suspend fun saveAlert(alert: BatteryAlert) {
        context.settingsDataStore.edit { preferences ->
            val current = decodeAlerts(preferences[ALERTS_KEY].orEmpty())
            val updated = if (current.any { it.id == alert.id }) {
                current.map { existing -> if (existing.id == alert.id) alert else existing }
            } else {
                current + alert
            }
            preferences[ALERTS_KEY] = encodeAlerts(updated)
            if (!alert.enabled) preferences[LATCHED_KEY] = removeLatch(preferences, alert.id)
        }
    }

    suspend fun setEnabled(alertId: Long, enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            val current = decodeAlerts(preferences[ALERTS_KEY].orEmpty())
            val updated = current.map { alert ->
                if (alert.id == alertId) alert.copy(enabled = enabled) else alert
            }
            preferences[ALERTS_KEY] = encodeAlerts(updated)
            if (!enabled) preferences[LATCHED_KEY] = removeLatch(preferences, alertId)
        }
    }

    suspend fun deleteAlert(alertId: Long) {
        context.settingsDataStore.edit { preferences ->
            val current = decodeAlerts(preferences[ALERTS_KEY].orEmpty())
            preferences[ALERTS_KEY] = encodeAlerts(current.filterNot { it.id == alertId })
            preferences[LATCHED_KEY] = removeLatch(preferences, alertId)
        }
    }

    suspend fun setLatched(ids: Set<Long>) {
        context.settingsDataStore.edit { preferences ->
            preferences[LATCHED_KEY] = ids.map { it.toString() }.toSet()
        }
    }

    private fun removeLatch(
        preferences: androidx.datastore.preferences.core.Preferences,
        alertId: Long,
    ): Set<String> = preferences[LATCHED_KEY].orEmpty() - alertId.toString()

    private fun encodeAlerts(alerts: List<BatteryAlert>): String =
        alerts.joinToString(separator = "\n") { alert ->
            val threshold = String.format(Locale.US, "%.2f", alert.threshold)
            "${alert.id};${alert.kind.name};$threshold;${alert.enabled}"
        }

    private fun decodeAlerts(raw: String): List<BatteryAlert> =
        raw.lines().mapNotNull { line ->
            val parts = line.split(';')
            if (parts.size != 4) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            val kind = runCatching { BatteryAlertKind.valueOf(parts[1]) }.getOrNull()
                ?: return@mapNotNull null
            val threshold = parts[2].toDoubleOrNull() ?: return@mapNotNull null
            val enabled = parts[3].toBooleanStrictOrNull() ?: return@mapNotNull null
            BatteryAlert(id = id, kind = kind, threshold = threshold, enabled = enabled)
        }

    private companion object {
        val ALERTS_KEY = stringPreferencesKey("battery_alert_list")
        val LATCHED_KEY = stringSetPreferencesKey("battery_alert_latched")
    }
}
