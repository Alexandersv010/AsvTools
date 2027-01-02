package com.alexandersv010.asvtools.feature.utilities.alarm

import android.content.Context
import android.content.Intent
import com.alexandersv010.asvtools.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Pide a la navegación que abra la pantalla de la alarma. */
object AlarmLaunch {

    const val EXTRA_OPEN_ALARM = "com.alexandersv010.asvtools.extra.OPEN_ALARM"

    private val _pending = MutableStateFlow(false)
    val pending: StateFlow<Boolean> = _pending.asStateFlow()

    fun publishFromIntent(intent: Intent?): Boolean {
        if (intent?.getBooleanExtra(EXTRA_OPEN_ALARM, false) != true) return false
        _pending.value = true
        return true
    }

    fun consume() {
        _pending.value = false
    }

    /** Intent que abre AsvTools directamente en la alarma. */
    fun openIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_OPEN_ALARM, true)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
}
