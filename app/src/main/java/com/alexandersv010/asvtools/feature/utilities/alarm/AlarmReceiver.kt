package com.alexandersv010.asvtools.feature.utilities.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/** Recibe el disparo de AlarmManager y arranca el servicio que hace sonar la alarma. */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != AlarmScheduler.ACTION_FIRE) return
        val service = Intent(context, AlarmRingService::class.java)
        runCatching {
            ContextCompat.startForegroundService(context, service)
        }
    }
}
