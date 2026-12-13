package com.alexandersv010.asvtools.feature.security

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Ajustes visibles de «Seguridad práctica». */
data class SecuritySettings(
    val hasKey: Boolean = false,
    val reputationEnabled: Boolean = false,
    val remainingMinute: Int = REPUTATION_PER_MINUTE,
    val remainingToday: Int = REPUTATION_PER_DAY,
)

/**
 * Ajustes de la sección en un fichero de preferencias privado.
 *
 * La clave de VirusTotal no se enseña nunca después de guardarla y no sale del
 * móvil. El consumo de la clave se lleva aquí para respetar los límites de la
 * cuenta gratuita (4 por minuto y 500 al día).
 */
@Singleton
class SecuritySettingsStore @Inject constructor(
    @ApplicationContext context: Context,
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun settings(now: Long = System.currentTimeMillis()): SecuritySettings {
        val (minute, today) = budget(now).remaining(now)
        return SecuritySettings(
            hasKey = hasKey(),
            reputationEnabled = prefs.getBoolean(KEY_REPUTATION, false),
            remainingMinute = minute,
            remainingToday = today,
        )
    }

    fun hasKey(): Boolean = !prefs.getString(KEY_VIRUSTOTAL, null).isNullOrBlank()

    /** Clave guardada; solo la usa el cliente y no se enseña en pantalla. */
    fun apiKey(): String? = prefs.getString(KEY_VIRUSTOTAL, null)?.takeIf { key -> key.isNotBlank() }

    fun saveKey(key: String) {
        prefs.edit().putString(KEY_VIRUSTOTAL, key.trim()).apply()
    }

    fun clearKey() {
        prefs.edit().remove(KEY_VIRUSTOTAL).apply()
    }

    fun isReputationEnabled(): Boolean = prefs.getBoolean(KEY_REPUTATION, false)

    fun setReputationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REPUTATION, enabled).apply()
    }

    /** Consumo actual, con las ventanas caducadas ya descartadas. */
    fun budget(now: Long = System.currentTimeMillis()): ReputationBudget {
        val stored = ReputationBudget(
            minuteStart = prefs.getLong(KEY_MINUTE_START, 0L),
            minuteCount = prefs.getInt(KEY_MINUTE_COUNT, 0),
            dayStart = prefs.getLong(KEY_DAY_START, 0L),
            dayCount = prefs.getInt(KEY_DAY_COUNT, 0),
        )
        val minuteExpired = now - stored.minuteStart >= MINUTE_MILLIS
        val dayExpired = now - stored.dayStart >= DAY_MILLIS
        return stored.copy(
            minuteStart = if (minuteExpired) now else stored.minuteStart,
            minuteCount = if (minuteExpired) 0 else stored.minuteCount,
            dayStart = if (dayExpired) now else stored.dayStart,
            dayCount = if (dayExpired) 0 else stored.dayCount,
        )
    }

    /** Suma una consulta a la ventana del minuto y del día. */
    fun recordQuery(now: Long = System.currentTimeMillis()) {
        val next = budget(now).record(now)
        prefs.edit()
            .putLong(KEY_MINUTE_START, next.minuteStart)
            .putInt(KEY_MINUTE_COUNT, next.minuteCount)
            .putLong(KEY_DAY_START, next.dayStart)
            .putInt(KEY_DAY_COUNT, next.dayCount)
            .apply()
    }

    private companion object {
        const val FILE = "asvtools_security"
        const val KEY_VIRUSTOTAL = "virustotal_key"
        const val KEY_REPUTATION = "reputation_enabled"
        const val KEY_MINUTE_START = "minute_start"
        const val KEY_MINUTE_COUNT = "minute_count"
        const val KEY_DAY_START = "day_start"
        const val KEY_DAY_COUNT = "day_count"
    }
}
