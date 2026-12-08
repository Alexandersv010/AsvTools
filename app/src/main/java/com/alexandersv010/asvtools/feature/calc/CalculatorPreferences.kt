package com.alexandersv010.asvtools.feature.calc

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Lo último usado en cada pestaña; solo categorías, modos y unidades. */
data class CalculatorPrefs(
    val tipPercent: String = "10",
    val percentMode: PercentMode = PercentMode.PERCENT_OF,
    val vatEnabled: Boolean = false,
    val unitCategory: UnitCategory = UnitCategory.LENGTH,
    val unitFrom: String = LengthUnit.M.symbol,
    val unitTo: String = LengthUnit.KM.symbol,
    val sizeKind: SizeKind = SizeKind.CLOTHING,
    val sizeAudience: SizeAudience = SizeAudience.MEN,
    val sizeUnit: SizeUnit = SizeUnit.EU,
)

/**
 * Preferencias de la calculadora en el DataStore compartido.
 *
 * No guarda importes ni resultados: solo la elección de cada pestaña para que
 * al volver todo siga donde lo dejaste.
 */
@Singleton
class CalculatorPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val values: Flow<CalculatorPrefs> = context.settingsDataStore.data.map { preferences ->
        CalculatorPrefs(
            tipPercent = preferences[TIP_PERCENT]?.takeIf { it.isNotBlank() } ?: "10",
            percentMode = preferences[PERCENT_MODE]
                ?.let { name -> PercentMode.entries.firstOrNull { it.name == name } }
                ?: PercentMode.PERCENT_OF,
            vatEnabled = preferences[VAT_ENABLED] == "true",
            unitCategory = preferences[UNIT_CATEGORY]
                ?.let { name -> UnitCategory.entries.firstOrNull { it.name == name } }
                ?: UnitCategory.LENGTH,
            unitFrom = preferences[UNIT_FROM] ?: LengthUnit.M.symbol,
            unitTo = preferences[UNIT_TO] ?: LengthUnit.KM.symbol,
            sizeKind = preferences[SIZE_KIND]
                ?.let { name -> SizeKind.entries.firstOrNull { it.name == name } }
                ?: SizeKind.CLOTHING,
            sizeAudience = preferences[SIZE_AUDIENCE]
                ?.let { name -> SizeAudience.entries.firstOrNull { it.name == name } }
                ?: SizeAudience.MEN,
            sizeUnit = preferences[SIZE_UNIT]
                ?.let { name -> SizeUnit.entries.firstOrNull { it.name == name } }
                ?: SizeUnit.EU,
        )
    }

    suspend fun setTipPercent(value: String) {
        context.settingsDataStore.edit { preferences ->
            if (value.isBlank()) {
                preferences.remove(TIP_PERCENT)
            } else {
                preferences[TIP_PERCENT] = value
            }
        }
    }

    suspend fun setPercentMode(mode: PercentMode, vatEnabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[PERCENT_MODE] = mode.name
            preferences[VAT_ENABLED] = vatEnabled.toString()
        }
    }

    suspend fun setUnits(category: UnitCategory, from: String, to: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[UNIT_CATEGORY] = category.name
            preferences[UNIT_FROM] = from
            preferences[UNIT_TO] = to
        }
    }

    suspend fun setSizes(kind: SizeKind, audience: SizeAudience, unit: SizeUnit) {
        context.settingsDataStore.edit { preferences ->
            preferences[SIZE_KIND] = kind.name
            preferences[SIZE_AUDIENCE] = audience.name
            preferences[SIZE_UNIT] = unit.name
        }
    }

    private companion object {
        val TIP_PERCENT = stringPreferencesKey("calc_tip_percent")
        val PERCENT_MODE = stringPreferencesKey("calc_percent_mode")
        val VAT_ENABLED = stringPreferencesKey("calc_vat_enabled")
        val UNIT_CATEGORY = stringPreferencesKey("calc_unit_category")
        val UNIT_FROM = stringPreferencesKey("calc_unit_from")
        val UNIT_TO = stringPreferencesKey("calc_unit_to")
        val SIZE_KIND = stringPreferencesKey("calc_size_kind")
        val SIZE_AUDIENCE = stringPreferencesKey("calc_size_audience")
        val SIZE_UNIT = stringPreferencesKey("calc_size_unit")
    }
}
