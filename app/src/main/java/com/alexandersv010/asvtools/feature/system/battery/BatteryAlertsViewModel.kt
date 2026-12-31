package com.alexandersv010.asvtools.feature.system.battery

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.system.charging.BatteryReader
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Estado de la pantalla de avisos de carga. */
data class BatteryAlertsUiState(
    val alerts: List<BatteryAlert> = emptyList(),
    val reading: BatterySnapshot? = null,
    val notificationsAllowed: Boolean = true,
)

/**
 * ViewModel de los avisos de carga.
 *
 * Guarda los avisos en DataStore, mantiene el trabajo periódico y, mientras la
 * pantalla está viva, lee la batería cada 2 segundos para avisar al momento.
 */
@HiltViewModel
class BatteryAlertsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: BatteryAlertPreferences,
    private val notifier: BatteryAlertNotifier,
) : ViewModel() {

    private val reader = BatteryReader(context)
    private val local = MutableStateFlow(
        BatteryAlertsUiState(notificationsAllowed = notifier.canNotify()),
    )

    private val alerts = preferences.alerts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList(),
    )

    private val latched = preferences.latched.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptySet(),
    )

    val uiState: StateFlow<BatteryAlertsUiState> = combine(alerts, local) { list, state ->
        state.copy(alerts = list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = local.value,
    )

    init {
        viewModelScope.launch {
            runCatching { BatteryAlertScheduler.sync(context, preferences.alerts.first()) }
        }
        viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                val raw = reader.read()
                val snapshot = BatterySnapshot(level = raw.level, temperatureC = raw.temperatureC)
                local.update { state ->
                    state.copy(
                        reading = snapshot,
                        notificationsAllowed = notifier.canNotify(),
                    )
                }

                val currentAlerts = alerts.value
                val previous = latched.value
                val evaluation = BatteryAlertMath.evaluate(currentAlerts, snapshot, previous)
                if (evaluation.triggered.isNotEmpty()) {
                    if (notifier.canNotify()) {
                        evaluation.triggered.forEach { alert ->
                            notifier.notifyAlert(alert, snapshot)
                        }
                        preferences.setLatched(evaluation.nextLatched)
                    }
                } else if (evaluation.nextLatched != previous) {
                    preferences.setLatched(evaluation.nextLatched)
                }

                delay(POLL_MS)
            }
        }
    }

    fun refreshNotificationPermission() {
        local.update { state -> state.copy(notificationsAllowed = notifier.canNotify()) }
    }

    fun saveAlert(kind: BatteryAlertKind, threshold: Double, editingId: Long? = null) {
        viewModelScope.launch {
            val current = preferences.alerts.first()
            val existing = current.firstOrNull { alert -> alert.id == editingId }
            val alert = if (existing != null) {
                existing.copy(kind = kind, threshold = threshold)
            } else {
                BatteryAlert(
                    id = (current.maxOfOrNull { it.id } ?: 0L) + 1L,
                    kind = kind,
                    threshold = threshold,
                    enabled = true,
                )
            }
            preferences.saveAlert(alert)
            BatteryAlertScheduler.sync(context, preferences.alerts.first())
        }
    }

    fun toggle(alert: BatteryAlert, enabled: Boolean) {
        viewModelScope.launch {
            preferences.setEnabled(alert.id, enabled)
            BatteryAlertScheduler.sync(context, preferences.alerts.first())
        }
    }

    fun deleteAlert(alert: BatteryAlert) {
        viewModelScope.launch {
            preferences.deleteAlert(alert.id)
            BatteryAlertScheduler.sync(context, preferences.alerts.first())
        }
    }

    private companion object {
        const val POLL_MS = 2_000L
    }
}
