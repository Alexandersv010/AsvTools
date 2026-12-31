package com.alexandersv010.asvtools.feature.system.battery

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.alexandersv010.asvtools.feature.system.charging.BatteryReader
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * Programa la comprobación periódica de los avisos de carga.
 *
 * WorkManager limita los trabajos periódicos a 15 minutos como mínimo, así que
 * la batería se revisa en ese intervalo cuando la app está cerrada. Con la
 * pantalla abierta, el ViewModel revisa cada 2 segundos y avisa al momento.
 */
object BatteryAlertScheduler {

    private const val WORK_NAME = "battery_alerts"
    private const val PERIOD_MINUTES = 15L

    fun sync(context: Context, alerts: List<BatteryAlert>) {
        val manager = WorkManager.getInstance(context)
        if (alerts.none { it.enabled }) {
            manager.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<BatteryAlertWorker>(
            PERIOD_MINUTES,
            TimeUnit.MINUTES,
        ).build()
        manager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    /** Fuerza una comprobación inmediata sin esperar al siguiente ciclo. */
    fun checkNow(context: Context) {
        val request = androidx.work.OneTimeWorkRequestBuilder<BatteryAlertWorker>().build()
        WorkManager.getInstance(context).enqueue(request)
    }
}

/** Trabajo periódico que lee la batería y lanza los avisos que toquen. */
class BatteryAlertWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entry = EntryPointAccessors.fromApplication(
            applicationContext,
            BatteryAlertWorkerEntryPoint::class.java,
        )
        val preferences = entry.batteryAlertPreferences()
        val alerts = preferences.alerts.first()
        if (alerts.none { it.enabled }) return Result.success()

        val reading = BatteryReader(applicationContext).read()
        val snapshot = BatterySnapshot(
            level = reading.level,
            temperatureC = reading.temperatureC,
        )
        val previous = preferences.latched.first()
        val evaluation = BatteryAlertMath.evaluate(alerts, snapshot, previous)
        val notifier = entry.batteryAlertNotifier()

        if (evaluation.triggered.isNotEmpty()) {
            if (notifier.canNotify()) {
                evaluation.triggered.forEach { alert -> notifier.notifyAlert(alert, snapshot) }
                preferences.setLatched(evaluation.nextLatched)
            }
        } else if (evaluation.nextLatched != previous) {
            preferences.setLatched(evaluation.nextLatched)
        }
        return Result.success()
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BatteryAlertWorkerEntryPoint {
        fun batteryAlertPreferences(): BatteryAlertPreferences
        fun batteryAlertNotifier(): BatteryAlertNotifier
    }
}
