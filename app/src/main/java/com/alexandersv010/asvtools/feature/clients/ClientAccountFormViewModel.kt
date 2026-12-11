package com.alexandersv010.asvtools.feature.clients

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.alexandersv010.asvtools.core.navigation.ClientAccountFormRoute
import com.alexandersv010.asvtools.data.repository.ClientAccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del formulario de alta o edición. */
data class ClientAccountFormUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = true,
    val cliente: String = "",
    val etiqueta: String = "",
    val correo: String = "",
    val password: String = "",
    val settings: ClientAccountsSettings = ClientAccountsSettings(),
    val errors: Set<ClientAccountFormError> = emptySet(),
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val notFound: Boolean = false,
)

/**
 * Formulario de alta de clientes.
 *
 * Propone el correo a partir del nombre y genera una contraseña dictable; el
 * campo de correo se puede editar siempre. Guardar deja la cuenta como
 * pendiente y vuelve a la lista.
 */
@HiltViewModel
class ClientAccountFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ClientAccountRepository,
    private val settingsStore: ClientAccountsSettingsStore,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ClientAccountFormRoute>()
    private val accountId: Long = route.accountId

    private val _uiState = MutableStateFlow(
        ClientAccountFormUiState(isEditing = accountId > 0),
    )
    val uiState: StateFlow<ClientAccountFormUiState> = _uiState.asStateFlow()

    private var emailTouched = false
    private var passwordTouched = false
    private val takenEmails = mutableListOf<String>()

    init {
        viewModelScope.launch {
            settingsStore.settings.collect { settings ->
                _uiState.update { state -> state.copy(settings = settings) }
                if (accountId <= 0 && !passwordTouched) {
                    _uiState.update { state ->
                        if (state.password.isEmpty()) {
                            state.copy(
                                password = ClientAccountMath.generatePassword(
                                    words = settings.words,
                                    digits = settings.digits,
                                ),
                            )
                        } else {
                            state
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            takenEmails += repository.emails()
            if (accountId > 0) {
                loadAccount()
            } else {
                _uiState.update { state -> state.copy(isLoading = false) }
            }
        }
    }

    private suspend fun loadAccount() {
        val account = repository.get(accountId)
        if (account == null) {
            _uiState.update { state -> state.copy(isLoading = false, notFound = true) }
            return
        }

        val password = runCatching { repository.password(accountId) }.getOrDefault("")
        emailTouched = true
        passwordTouched = true
        takenEmails.removeAll { email -> email.equals(account.correo, ignoreCase = true) }
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                cliente = account.cliente,
                etiqueta = account.etiqueta,
                correo = account.correo,
                password = password,
            )
        }
    }

    fun setCliente(value: String) {
        _uiState.update { state ->
            val next = state.copy(cliente = value, errors = state.errors - ClientAccountFormError.CLIENT)
            if (emailTouched) {
                next
            } else {
                next.copy(correo = suggestEmail(value, next.settings))
            }
        }
    }

    fun setEtiqueta(value: String) {
        _uiState.update { state -> state.copy(etiqueta = value) }
    }

    fun setCorreo(value: String) {
        emailTouched = true
        _uiState.update { state ->
            state.copy(correo = value, errors = state.errors - ClientAccountFormError.EMAIL)
        }
    }

    fun setPassword(value: String) {
        passwordTouched = true
        _uiState.update { state ->
            state.copy(password = value, errors = state.errors - ClientAccountFormError.PASSWORD)
        }
    }

    /** «Otra»: nueva contraseña con los ajustes actuales. */
    fun generateAnotherPassword() {
        passwordTouched = true
        _uiState.update { state ->
            state.copy(
                password = ClientAccountMath.generatePassword(
                    words = state.settings.words,
                    digits = state.settings.digits,
                ),
                errors = state.errors - ClientAccountFormError.PASSWORD,
            )
        }
    }

    private fun suggestEmail(name: String, settings: ClientAccountsSettings): String {
        if (name.isBlank()) return ""
        return ClientAccountMath.suggestEmail(
            name = name,
            prefix = settings.prefix,
            domain = settings.domain,
            taken = takenEmails,
        )
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val errors = buildSet {
            if (state.cliente.isBlank()) add(ClientAccountFormError.CLIENT)
            if (!ClientAccountMath.isValidEmail(state.correo)) add(ClientAccountFormError.EMAIL)
            if (state.password.length < MIN_PASSWORD_LENGTH) add(ClientAccountFormError.PASSWORD)
        }
        if (errors.isNotEmpty()) {
            _uiState.update { current -> current.copy(errors = errors) }
            return
        }

        _uiState.update { current -> current.copy(isSaving = true, errors = emptySet()) }
        val input = ClientAccountInput(
            cliente = state.cliente,
            correo = state.correo,
            etiqueta = state.etiqueta,
            notas = "",
            password = state.password,
        )

        viewModelScope.launch {
            val result = runCatching {
                if (accountId > 0) {
                    repository.update(accountId, input)
                } else {
                    repository.add(input)
                }
            }
            _uiState.update { current ->
                if (result.isSuccess) {
                    current.copy(isSaving = false, saved = true)
                } else {
                    current.copy(
                        isSaving = false,
                        errors = current.errors + ClientAccountFormError.PASSWORD,
                    )
                }
            }
        }
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 6
    }
}
