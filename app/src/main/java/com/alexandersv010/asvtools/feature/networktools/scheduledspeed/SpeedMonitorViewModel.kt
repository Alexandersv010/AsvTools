package com.alexandersv010.asvtools.feature.networktools.scheduledspeed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Avisos breves de la pantalla de programaciones. */
enum class SpeedMonitorNotice { SAVED, UPDATED, DELETED, FAILED }

/** Estado de la pantalla del monitor de velocidad. */
data class SpeedMonitorUiState(
    val schedules: List<SpeedSchedule> = emptyList(),
    val results: List<SpeedScheduleResult> = emptyList(),
    val showEditor: Boolean = false,
    val editing: SpeedSchedule? = null,
    val deleting: SpeedSchedule? = null,
    val formError: ScheduleValidation? = null,
    val notice: SpeedMonitorNotice? = null,
    val notificationsAllowed: Boolean = true,
)

/**
 * ViewModel del monitor de velocidad programado.
 *
 * Guarda programaciones en Room, las registra en WorkManager y muestra el
 * historial. Activar o desactivar no borra resultados, y borrar una
 * programación conserva su historial.
 */
@HiltViewModel
class SpeedMonitorViewModel @Inject constructor(
    private val repository: SpeedScheduleRepository,
    private val scheduler: SpeedTestScheduler,
    private val notifier: SpeedMonitorNotifier,
) : ViewModel() {

    private val local = MutableStateFlow(
        SpeedMonitorUiState(notificationsAllowed = notifier.canNotify()),
    )

    val uiState: StateFlow<SpeedMonitorUiState> = combine(
        repository.observeSchedules(),
        repository.observeResults(),
        local,
    ) { schedules, results, state ->
        state.copy(schedules = schedules, results = results)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = local.value,
    )

    fun refreshNotificationPermission() {
        local.update { state -> state.copy(notificationsAllowed = notifier.canNotify()) }
    }

    fun openNew() {
        local.update { state ->
            state.copy(
                showEditor = true,
                formError = null,
                editing = SpeedSchedule(
                    id = 0L,
                    label = "",
                    mode = ScheduleMode.INTERVAL,
                    intervalHours = 6,
                    hour = 9,
                    minute = 0,
                    thresholds = SpeedThresholds(),
                    enabled = true,
                ),
            )
        }
    }

    fun openEditor(schedule: SpeedSchedule) {
        local.update { state -> state.copy(showEditor = true, editing = schedule, formError = null) }
    }

    fun dismissEditor() {
        local.update { state -> state.copy(showEditor = false, editing = null, formError = null) }
    }

    /**
     * Guarda la programación ya escrita en los campos de texto.
     *
     * Los campos vacíos de umbral quedan sin umbral. Si algo no vale, se
     * devuelve el error y no se guarda nada.
     */
    fun save(
        label: String,
        mode: ScheduleMode,
        intervalHours: Int,
        hourText: String,
        minuteText: String,
        downloadText: String,
        uploadText: String,
        pingText: String,
    ) {
        val editing = local.value.editing ?: return
        val download = parseDoubleOrNull(downloadText)
        val upload = parseDoubleOrNull(uploadText)
        val ping = parseLongOrNull(pingText)
        val thresholds = SpeedThresholds(download, upload, ping)

        val parsedError = when {
            downloadText.isNotBlank() && download == null -> ScheduleValidation.DOWNLOAD_THRESHOLD
            uploadText.isNotBlank() && upload == null -> ScheduleValidation.UPLOAD_THRESHOLD
            pingText.isNotBlank() && ping == null -> ScheduleValidation.PING_THRESHOLD
            else -> null
        }
        val validation = parsedError ?: SpeedScheduleMath.validate(
            mode = mode,
            intervalHours = intervalHours,
            hour = hourText.toIntOrNull() ?: -1,
            minute = minuteText.toIntOrNull() ?: -1,
            thresholds = thresholds,
        )
        if (validation != ScheduleValidation.OK) {
            local.update { state -> state.copy(formError = validation) }
            return
        }

        val schedule = editing.copy(
            label = label.trim().ifEmpty { "Prueba programada" },
            mode = mode,
            intervalHours = intervalHours,
            hour = hourText.toIntOrNull() ?: 0,
            minute = minuteText.toIntOrNull() ?: 0,
            thresholds = thresholds,
        )

        viewModelScope.launch {
            val savedId = runCatching { repository.saveSchedule(schedule) }.getOrNull()
            if (savedId == null) {
                local.update { state ->
                    state.copy(showEditor = false, editing = null, notice = SpeedMonitorNotice.FAILED)
                }
                return@launch
            }
            scheduler.apply(schedule.copy(id = savedId))
            local.update { state ->
                state.copy(
                    showEditor = false,
                    editing = null,
                    formError = null,
                    notice = if (schedule.id == 0L) {
                        SpeedMonitorNotice.SAVED
                    } else {
                        SpeedMonitorNotice.UPDATED
                    },
                )
            }
        }
    }

    fun toggle(schedule: SpeedSchedule, enabled: Boolean) {
        viewModelScope.launch {
            runCatching { repository.setEnabled(schedule.id, enabled) }
            scheduler.apply(schedule.copy(enabled = enabled))
        }
    }

    fun requestDelete(schedule: SpeedSchedule) {
        local.update { state -> state.copy(deleting = schedule) }
    }

    fun cancelDelete() {
        local.update { state -> state.copy(deleting = null) }
    }

    fun confirmDelete() {
        val schedule = local.value.deleting ?: return
        viewModelScope.launch {
            val deleted = runCatching { repository.deleteSchedule(schedule.id) }.isSuccess
            scheduler.cancel(schedule.id)
            local.update { state ->
                state.copy(
                    deleting = null,
                    notice = if (deleted) SpeedMonitorNotice.DELETED else SpeedMonitorNotice.FAILED,
                )
            }
        }
    }

    fun dismissNotice() {
        local.update { state -> state.copy(notice = null) }
    }

    private fun parseDoubleOrNull(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()

    private fun parseLongOrNull(text: String): Long? = text.trim().toLongOrNull()
}
