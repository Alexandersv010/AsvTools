package com.alexandersv010.asvtools.feature.clients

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
 * Ajustes de «Altas de clientes» en el DataStore compartido.
 *
 * Cada valor se sanea al leer: un prefijo vacío vuelve a `asv`, un dominio sin
 * punto vuelve a `gmail.com` y el número de palabras se queda entre 2 y 4.
 */
@Singleton
class ClientAccountsSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val settings: Flow<ClientAccountsSettings> = context.settingsDataStore.data.map { preferences ->
        ClientAccountsSettings(
            prefix = ClientAccountMath.sanitizePrefix(
                preferences[PREFIX_KEY].orEmpty(),
            ),
            words = ClientAccountMath.sanitizeWords(
                preferences[WORDS_KEY] ?: 3,
            ),
            digits = preferences[DIGITS_KEY] ?: true,
            domain = ClientAccountMath.sanitizeDomain(
                preferences[DOMAIN_KEY].orEmpty(),
            ),
        )
    }

    suspend fun setPrefix(prefix: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[PREFIX_KEY] = ClientAccountMath.sanitizePrefix(prefix)
        }
    }

    suspend fun setWords(words: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[WORDS_KEY] = ClientAccountMath.sanitizeWords(words)
        }
    }

    suspend fun setDigits(digits: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[DIGITS_KEY] = digits
        }
    }

    suspend fun setDomain(domain: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[DOMAIN_KEY] = ClientAccountMath.sanitizeDomain(domain)
        }
    }

    private companion object {
        val PREFIX_KEY = stringPreferencesKey("client_accounts_prefix")
        val WORDS_KEY = intPreferencesKey("client_accounts_words")
        val DIGITS_KEY = booleanPreferencesKey("client_accounts_digits")
        val DOMAIN_KEY = stringPreferencesKey("client_accounts_domain")
    }
}
