package com.alexandersv010.asvtools.feature.clients.quotes

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Datos del negocio para presupuestos y recibos, guardados en DataStore. */
@Singleton
class QuotesSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val business: Flow<QuoteBusiness> = context.settingsDataStore.data.map { preferences ->
        QuoteBusiness(
            name = preferences[BUSINESS_NAME].orEmpty(),
            nif = preferences[BUSINESS_NIF].orEmpty(),
            phone = preferences[BUSINESS_PHONE].orEmpty(),
            address = preferences[BUSINESS_ADDRESS].orEmpty(),
        )
    }

    suspend fun setBusiness(business: QuoteBusiness) {
        context.settingsDataStore.edit { preferences ->
            preferences[BUSINESS_NAME] = business.name.trim().take(120)
            preferences[BUSINESS_NIF] = business.nif.trim().take(40)
            preferences[BUSINESS_PHONE] = business.phone.trim().take(40)
            preferences[BUSINESS_ADDRESS] = business.address.trim().take(240)
        }
    }

    private companion object {
        val BUSINESS_NAME = stringPreferencesKey("quotes_business_name")
        val BUSINESS_NIF = stringPreferencesKey("quotes_business_nif")
        val BUSINESS_PHONE = stringPreferencesKey("quotes_business_phone")
        val BUSINESS_ADDRESS = stringPreferencesKey("quotes_business_address")
    }
}
