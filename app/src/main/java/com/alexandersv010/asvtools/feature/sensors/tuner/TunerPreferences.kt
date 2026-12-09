package com.alexandersv010.asvtools.feature.sensors.tuner

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Ajustes guardados del afinador. */
data class TunerSettings(
    val referenceA4: Double = TunerMath.DEFAULT_A4_HZ,
    val instrument: Instrument = Instrument.CHROMATIC,
)

/**
 * Persistencia del afinador en el DataStore compartido.
 *
 * Solo guarda la referencia A4 y el instrumento; no se guarda audio.
 */
@Singleton
class TunerPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val settings: Flow<TunerSettings> = context.settingsDataStore.data.map { preferences ->
        val storedReference = preferences[REFERENCE_A4]?.toDouble()
        TunerSettings(
            referenceA4 = if (storedReference != null) {
                TunerMath.clampReferenceA4(storedReference)
            } else {
                TunerMath.DEFAULT_A4_HZ
            },
            instrument = when (preferences[INSTRUMENT]) {
                Instrument.GUITAR.name -> Instrument.GUITAR
                Instrument.BASS.name -> Instrument.BASS
                else -> Instrument.CHROMATIC
            },
        )
    }

    suspend fun setReferenceA4(value: Double) {
        context.settingsDataStore.edit { preferences ->
            preferences[REFERENCE_A4] = TunerMath.clampReferenceA4(value).toFloat()
        }
    }

    suspend fun setInstrument(instrument: Instrument) {
        context.settingsDataStore.edit { preferences ->
            preferences[INSTRUMENT] = instrument.name
        }
    }

    private companion object {
        val REFERENCE_A4 = floatPreferencesKey("tuner_reference_a4")
        val INSTRUMENT = stringPreferencesKey("tuner_instrument")
    }
}
