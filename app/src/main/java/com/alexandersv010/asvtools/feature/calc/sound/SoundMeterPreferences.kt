package com.alexandersv010.asvtools.feature.calc.sound

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Calibración del sonómetro en el DataStore compartido.
 *
 * Solo se guarda el desfase en dB; no se guarda audio ni medidas.
 */
@Singleton
class SoundMeterPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val calibrationOffset: Flow<Double> = context.settingsDataStore.data.map { preferences ->
        clampCalibration(preferences[CALIBRATION_OFFSET] ?: 0.0)
    }

    suspend fun setCalibrationOffset(value: Double) {
        context.settingsDataStore.edit { preferences ->
            preferences[CALIBRATION_OFFSET] = clampCalibration(value)
        }
    }

    private companion object {
        val CALIBRATION_OFFSET = doublePreferencesKey("sound_calibration_offset")
    }
}
