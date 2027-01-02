package com.alexandersv010.asvtools.feature.utilities.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Programa la alarma con el reloj de alarmas del sistema.
 *
 * Usa `setAlarmClock`, así que aparece como próxima alarma del sistema y
 * respeta sus reglas de ahorro de batería. El sonido se reproduce por el
 * canal de alarma (`USAGE_ALARM`), con el volumen de alarma del móvil.
 */
@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun schedule(triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val operation = PendingIntent.getBroadcast(
            context,
            REQUEST_ALARM,
            Intent(context, AlarmReceiver::class.java).setAction(ACTION_FIRE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val showIntent = PendingIntent.getActivity(
            context,
            REQUEST_SHOW,
            AlarmLaunch.openIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                operation,
            )
        }
    }

    fun cancel() {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val operation = PendingIntent.getBroadcast(
            context,
            REQUEST_ALARM,
            Intent(context, AlarmReceiver::class.java).setAction(ACTION_FIRE),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(operation)
        operation.cancel()
    }

    companion object {
        const val ACTION_FIRE = "com.alexandersv010.asvtools.action.ALARM_FIRE"
        private const val REQUEST_ALARM = 5_120
        private const val REQUEST_SHOW = 5_121
    }
}
