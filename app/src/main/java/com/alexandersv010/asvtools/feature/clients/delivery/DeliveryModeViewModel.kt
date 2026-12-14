package com.alexandersv010.asvtools.feature.clients.delivery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.ClientAccountRepository
import com.alexandersv010.asvtools.data.repository.ClientVisitRepository
import com.alexandersv010.asvtools.feature.clients.ClientAccount
import com.alexandersv010.asvtools.feature.clients.ClientVisitMath
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Aviso corto al guardar la entrega en la ficha. */
enum class DeliveryNotice {
    SAVED,
    NO_MATCH,
}

/** Estado visible del asistente de entrega. */
data class DeliveryModeUiState(
    val fields: DeliveryFields = DeliveryFields(),
    val done: Set<DeliveryStep> = emptySet(),
    val matchedAccount: ClientAccount? = null,
    val showQr: Boolean = false,
    val notice: DeliveryNotice? = null,
    val isSaving: Boolean = false,
)

/**
 * Asistente del modo entrega.
 *
 * Guarda los datos y los pasos mientras la pantalla vive. Si el nombre escrito
 * coincide con una ficha, deja apuntar la visita en su historial; si no, lo
 * dice y no inventa ninguna ficha.
 */
@HiltViewModel
class DeliveryModeViewModel @Inject constructor(
    private val accounts: ClientAccountRepository,
    private val visits: ClientVisitRepository,
) : ViewModel() {

    private val fields = MutableStateFlow(DeliveryFields())
    private val done = MutableStateFlow<Set<DeliveryStep>>(emptySet())
    private val showQr = MutableStateFlow(false)
    private val notice = MutableStateFlow<DeliveryNotice?>(null)
    private val saving = MutableStateFlow(false)

    private val accountList = accounts.observeAll()
        .catch { emit(emptyList()) }

    val uiState: StateFlow<DeliveryModeUiState> = combine(
        fields,
        done,
        combine(showQr, notice, saving) { qr, message, isSaving ->
            Triple(qr, message, isSaving)
        },
        accountList,
    ) { current, steps, extras, all ->
        val (qr, message, isSaving) = extras
        DeliveryModeUiState(
            fields = current,
            done = steps,
            matchedAccount = matchAccount(all, current.client),
            showQr = qr,
            notice = message,
            isSaving = isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DeliveryModeUiState(),
    )

    fun setClient(value: String) = fields.update { it.copy(client = value) }

    fun setNetwork(value: String) = fields.update { it.copy(network = value) }

    fun setDevice(value: String) = fields.update { it.copy(device = value) }

    fun setAccount(value: String) = fields.update { it.copy(account = value) }

    fun setNotes(value: String) = fields.update { it.copy(notes = value) }

    /** Marca o desmarca un paso; el orden de la lista no cambia. */
    fun toggleStep(step: DeliveryStep) {
        done.update { current ->
            if (step in current) current - step else current + step
        }
    }

    fun setShowQr(show: Boolean) {
        showQr.value = show
    }

    fun onNoticeShown() {
        notice.value = null
    }

    /** Apunta la entrega como visita de la ficha que coincida con el nombre. */
    fun saveVisit() {
        if (saving.value) return
        val account = uiState.value.matchedAccount
        if (account == null) {
            notice.value = DeliveryNotice.NO_MATCH
            return
        }

        saving.value = true
        viewModelScope.launch {
            val current = uiState.value
            runCatching {
                visits.add(
                    clientId = account.id,
                    visitAt = ClientVisitMath.todayMillis(),
                    work = ClientVisitMath.deliveryWork(
                        completedSteps = current.done.count(),
                        totalSteps = DeliveryModeMath.steps.size,
                    ),
                    device = current.fields.device,
                )
            }
            saving.value = false
            notice.value = DeliveryNotice.SAVED
        }
    }

    /** Ficha cuyo nombre coincide, sin acentos ni mayúsculas. */
    private fun matchAccount(all: List<ClientAccount>, name: String): ClientAccount? {
        val wanted = DeliveryModeMath.normalizeName(name)
        if (wanted.isEmpty()) return null
        return all.firstOrNull { account ->
            DeliveryModeMath.normalizeName(account.cliente) == wanted
        }
    }
}
