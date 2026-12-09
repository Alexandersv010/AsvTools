package com.alexandersv010.asvtools.feature.sensors.bubble

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Ajustes guardados del nivel de burbuja. */
data class BubbleSettings(
    val zeroPitchDegrees: Float = 0f,
    val zeroRollDegrees: Float = 0f,
    val hasZero: Boolean = false,
    val sensitivity: Int = BubbleMath.DEFAULT_SENSITIVITY,
    val feedbackEnabled: Boolean = true,
)

/**
 * Persistencia del nivel de burbuja en el DataStore compartido.
 *
 * Guarda el cero de calibración y los dos ajustes. No se guardan lecturas ni
 * historial: solo estos cuatro valores.
 */
@Singleton
class BubblePreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val settings: Flow<BubbleSettings> = context.settingsDataStore.data.map { preferences ->
        BubbleSettings(
            zeroPitchDegrees = preferences[ZERO_PITCH] ?: 0f,
            zeroRollDegrees = preferences[ZERO_ROLL] ?: 0f,
            hasZero = preferences[ZERO_ACTIVE] ?: false,
            sensitivity = (preferences[SENSITIVITY] ?: BubbleMath.DEFAULT_SENSITIVITY)
                .coerceIn(BubbleMath.MIN_SENSITIVITY, BubbleMath.MAX_SENSITIVITY),
            feedbackEnabled = preferences[FEEDBACK] ?: true,
        )
    }

    suspend fun setZero(pitchDegrees: Float, rollDegrees: Float) {
        context.settingsDataStore.edit { preferences ->
            preferences[ZERO_PITCH] = pitchDegrees
            preferences[ZERO_ROLL] = rollDegrees
            preferences[ZERO_ACTIVE] = true
        }
    }

    suspend fun clearZero() {
        context.settingsDataStore.edit { preferences ->
            preferences.remove(ZERO_PITCH)
            preferences.remove(ZERO_ROLL)
            preferences[ZERO_ACTIVE] = false
        }
    }

    suspend fun setSensitivity(level: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[SENSITIVITY] =
                level.coerceIn(BubbleMath.MIN_SENSITIVITY, BubbleMath.MAX_SENSITIVITY)
        }
    }

    suspend fun setFeedbackEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[FEEDBACK] = enabled
        }
    }

    private companion object {
        val ZERO_PITCH = floatPreferencesKey("bubble_zero_pitch")
        val ZERO_ROLL = floatPreferencesKey("bubble_zero_roll")
        val ZERO_ACTIVE = booleanPreferencesKey("bubble_zero_active")
        val SENSITIVITY = intPreferencesKey("bubble_sensitivity")
        val FEEDBACK = booleanPreferencesKey("bubble_feedback")
    }
}
