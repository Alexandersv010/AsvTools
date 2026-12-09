package com.alexandersv010.asvtools.feature.sensors.altimeter

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Referencia del altímetro en el DataStore compartido.
 *
 * Solo guarda la presión al nivel del mar. Las lecturas van a Room.
 */
@Singleton
class AltimeterPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val seaLevelHpa: Flow<Double> = context.settingsDataStore.data.map { preferences ->
        val stored = preferences[SEA_LEVEL_HPA]?.toDouble()
        if (stored != null && AltimeterMath.isValidPressure(stored)) {
            stored
        } else {
            AltimeterMath.STANDARD_SEA_LEVEL_HPA
        }
    }

    suspend fun setSeaLevelHpa(pressureHpa: Double) {
        if (!AltimeterMath.isValidPressure(pressureHpa)) return
        context.settingsDataStore.edit { preferences ->
            preferences[SEA_LEVEL_HPA] = pressureHpa.toFloat()
        }
    }

    private companion object {
        val SEA_LEVEL_HPA = floatPreferencesKey("altimeter_sea_level_hpa")
    }
}
