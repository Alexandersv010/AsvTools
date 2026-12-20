package com.alexandersv010.asvtools.feature.health.food

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Ajustes de «Alimentación».
 *
 * Guarda el perfil para los cálculos y el objetivo diario, el objetivo de agua
 * y las horas de ayuno. Todo en el DataStore compartido.
 */
@Singleton
class NutritionPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val profile: Flow<BodyProfile> = context.settingsDataStore.data.map { preferences ->
        BodyProfile(
            pesoKg = preferences[WEIGHT]?.toDoubleOrNull() ?: 75.0,
            alturaCm = preferences[HEIGHT]?.toDoubleOrNull() ?: 175.0,
            edad = preferences[AGE] ?: 30,
            sexo = Sex.fromToken(preferences[SEX]),
            actividad = ActivityLevel.fromToken(preferences[ACTIVITY]),
            objetivo = MacroGoal.fromToken(preferences[GOAL]),
            objetivoCalorias = preferences[CALORIE_TARGET] ?: 2_200,
        )
    }

    val waterGoalVasos: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        (preferences[WATER_GOAL] ?: 8).coerceIn(1, 40)
    }

    val waterReminders: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[WATER_REMINDERS] ?: false
    }

    val waterReminderInterval: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        (preferences[WATER_INTERVAL] ?: 2).coerceIn(
            WaterMath.MIN_INTERVAL_HOURS,
            WaterMath.MAX_INTERVAL_HOURS,
        )
    }

    val waterReminderWindow: Flow<Pair<Int, Int>> = context.settingsDataStore.data.map { preferences ->
        (preferences[WATER_START] ?: 8) to (preferences[WATER_END] ?: 22)
    }

    val fastingHours: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        FastingMath.sanitizeHours(preferences[FASTING_HOURS] ?: 16)
    }

    suspend fun saveProfile(profile: BodyProfile) {
        context.settingsDataStore.edit { preferences ->
            preferences[WEIGHT] = profile.pesoKg.coerceIn(20.0, 400.0).toString()
            preferences[HEIGHT] = profile.alturaCm.coerceIn(80.0, 250.0).toString()
            preferences[AGE] = profile.edad.coerceIn(10, 110)
            preferences[SEX] = profile.sexo.token
            preferences[ACTIVITY] = profile.actividad.token
            preferences[GOAL] = profile.objetivo.token
            preferences[CALORIE_TARGET] = profile.objetivoCalorias.coerceIn(500, 8_000)
        }
    }

    suspend fun saveCalorieTarget(calorias: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[CALORIE_TARGET] = calorias.coerceIn(500, 8_000)
        }
    }

    suspend fun saveWaterGoal(vasos: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[WATER_GOAL] = vasos.coerceIn(1, 40)
        }
    }

    suspend fun setWaterReminders(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[WATER_REMINDERS] = enabled
        }
    }

    suspend fun saveWaterReminderInterval(hours: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[WATER_INTERVAL] = hours.coerceIn(
                WaterMath.MIN_INTERVAL_HOURS,
                WaterMath.MAX_INTERVAL_HOURS,
            )
        }
    }

    suspend fun saveWaterReminderWindow(startHour: Int, endHour: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[WATER_START] = startHour.coerceIn(0, 23)
            preferences[WATER_END] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun saveFastingHours(hours: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[FASTING_HOURS] = FastingMath.sanitizeHours(hours)
        }
    }

    private companion object {
        val WEIGHT = stringPreferencesKey("nutrition_weight_kg")
        val HEIGHT = stringPreferencesKey("nutrition_height_cm")
        val AGE = intPreferencesKey("nutrition_age")
        val SEX = stringPreferencesKey("nutrition_sex")
        val ACTIVITY = stringPreferencesKey("nutrition_activity")
        val GOAL = stringPreferencesKey("nutrition_goal")
        val CALORIE_TARGET = intPreferencesKey("nutrition_calorie_target")
        val WATER_GOAL = intPreferencesKey("nutrition_water_goal")
        val WATER_REMINDERS = booleanPreferencesKey("nutrition_water_reminders")
        val FASTING_HOURS = intPreferencesKey("nutrition_fasting_hours")
        val WATER_INTERVAL = intPreferencesKey("nutrition_water_interval")
        val WATER_START = intPreferencesKey("nutrition_water_start")
        val WATER_END = intPreferencesKey("nutrition_water_end")
    }
}
