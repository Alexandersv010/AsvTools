package com.alexandersv010.asvtools.feature.clients

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.alexandersv010.asvtools.core.navigation.ClientAccountDetailRoute
import com.alexandersv010.asvtools.data.repository.ClientAccountRepository
import com.alexandersv010.asvtools.data.repository.ClientVisitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del detalle de una cuenta de cliente. */
data class ClientAccountDetailUiState(
    val isLoading: Boolean = true,
    val account: ClientAccount? = null,
    /** Contraseña descifrada solo tras pedirla. */
    val password: String? = null,
    val isMissing: Boolean = false,
    val passwordError: Boolean = false,
    val isDeleted: Boolean = false,
    val visitSaved: Boolean = false,
)

/**
 * Detalle de una cuenta: muestra los datos, descifra la contraseña solo cuando
 * hace falta, cambia el estado y borra con confirmación.
 */
@HiltViewModel
class ClientAccountDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ClientAccountRepository,
    private val visits: ClientVisitRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ClientAccountDetailRoute>()
    private val accountId: Long = route.accountId

    private val _uiState = MutableStateFlow(ClientAccountDetailUiState())
    val uiState: StateFlow<ClientAccountDetailUiState> = _uiState.asStateFlow()

    /** Visitas de esta cuenta, de la más reciente a la más antigua. */
    val visitList: StateFlow<List<ClientVisit>> = visits.observeForClient(accountId)
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    init {
        refresh()
    }

    /** Apunta una visita en la ficha: fecha, trabajo y aparato dejado. */
    fun addVisit(visitAt: Long, work: String, device: String) {
        if (!ClientVisitMath.isValidWork(work)) return
        viewModelScope.launch {
            val ok = runCatching { visits.add(accountId, visitAt, work, device) }.isSuccess
            _uiState.update { state -> state.copy(visitSaved = ok) }
        }
    }

    fun onVisitSavedShown() {
        _uiState.update { state -> state.copy(visitSaved = false) }
    }

    /** Vuelve a leer la cuenta al regresar de la edición. */
    fun refresh() {
        viewModelScope.launch {
            val account = repository.get(accountId)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    account = account,
                    isMissing = account == null,
                )
            }
        }
    }

    /** Descifra la contraseña para mostrarla o copiarla. */
    fun revealPassword() {
        val current = _uiState.value.password
        if (current != null) return

        viewModelScope.launch {
            val password = runCatching { repository.password(accountId) }.getOrNull()
            _uiState.update { state ->
                state.copy(password = password, passwordError = password == null)
            }
        }
    }

    fun cycleStatus() {
        val account = _uiState.value.account ?: return
        val next = account.estado.next()
        viewModelScope.launch {
            repository.setStatus(accountId, next)
            val updated = repository.get(accountId)
            _uiState.update { state -> state.copy(account = updated ?: state.account) }
        }
    }

    fun delete() {
        viewModelScope.launch {
            val ok = runCatching { repository.delete(accountId) }.isSuccess
            _uiState.update { state -> state.copy(isDeleted = ok) }
        }
    }
}
