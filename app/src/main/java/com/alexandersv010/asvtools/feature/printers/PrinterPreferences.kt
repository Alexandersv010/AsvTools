package com.alexandersv010.asvtools.feature.printers

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Preferencias de la sección: cada cuánto se pide el estado y qué impresora se vigila. */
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

    companion object {
        val ALLOWED_INTERVALS = listOf(3, 5, 10)
        const val DEFAULT_INTERVAL = 5
        private val POLL_INTERVAL = intPreferencesKey("printer_poll_interval_seconds")
        private val WATCHED_PRINTER = longPreferencesKey("printer_watched_id")
    }
}
