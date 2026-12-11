package com.alexandersv010.asvtools.feature.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.repository.ClientAccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado visible de la lista de cuentas de clientes. */
data class ClientAccountsUiState(
    val isLoading: Boolean = true,
    val accounts: List<ClientAccount> = emptyList(),
    val query: String = "",
    val settings: ClientAccountsSettings = ClientAccountsSettings(),
    val showSettings: Boolean = false,
    val pendingCount: Int = 0,
    val createdCount: Int = 0,
    val deliveredCount: Int = 0,
    val hasError: Boolean = false,
)

/** Selección de cuentas y contraseñas para exportar. */
data class ClientExportUiState(
    val visible: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val includePasswords: Boolean = false,
    val isExporting: Boolean = false,
)

/**
 * Lista de altas de clientes: buscador, contadores, cambio de estado de un
 * toque, ajustes de la herramienta y exportación a CSV.
 */
@HiltViewModel
class ClientAccountsViewModel @Inject constructor(
    private val repository: ClientAccountRepository,
    private val settingsStore: ClientAccountsSettingsStore,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val showSettings = MutableStateFlow(false)

    private val accounts = repository.observeAll()
        .catch { emit(emptyList()) }

    val uiState: StateFlow<ClientAccountsUiState> = combine(
        accounts,
        query,
        settingsStore.settings,
        showSettings,
    ) { all, search, settings, settingsVisible ->
        val filtered = filterAccounts(all, search)
        ClientAccountsUiState(
            isLoading = false,
            accounts = filtered,
            query = search,
            settings = settings,
            showSettings = settingsVisible,
            pendingCount = all.count { account -> account.estado == ClientAccountStatus.PENDING },
            createdCount = all.count { account -> account.estado == ClientAccountStatus.CREATED },
            deliveredCount = all.count {
                account -> account.estado == ClientAccountStatus.DELIVERED
            },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ClientAccountsUiState(),
    )

    private val _exportState = MutableStateFlow(ClientExportUiState())
    val exportState: StateFlow<ClientExportUiState> = _exportState.asStateFlow()

    private val _shareState = MutableStateFlow(CsvExportUiState())
    val shareState: StateFlow<CsvExportUiState> = _shareState.asStateFlow()

    fun onQueryChanged(value: String) {
        query.value = value
    }

    fun onShowSettings(show: Boolean) {
        showSettings.value = show
    }

    fun setPrefix(prefix: String) {
        viewModelScope.launch { settingsStore.setPrefix(prefix) }
    }

    fun setWords(words: Int) {
        viewModelScope.launch { settingsStore.setWords(words) }
    }

    fun setDigits(digits: Boolean) {
        viewModelScope.launch { settingsStore.setDigits(digits) }
    }

    fun setDomain(domain: String) {
        viewModelScope.launch { settingsStore.setDomain(domain) }
    }

    /** Pendiente → creada → entregada, con un toque en el estado. */
    fun cycleStatus(account: ClientAccount) {
        val next = account.estado.next()
        viewModelScope.launch { repository.setStatus(account.id, next) }
    }

    fun openExport() {
        _exportState.value = ClientExportUiState(
            visible = true,
            selectedIds = uiState.value.accounts.map { account -> account.id }.toSet(),
        )
    }

    fun closeExport() {
        _exportState.value = ClientExportUiState()
    }

    fun toggleSelected(accountId: Long) {
        _exportState.update { state ->
            val selected = state.selectedIds.toMutableSet().apply {
                if (!add(accountId)) remove(accountId)
            }
            state.copy(selectedIds = selected)
        }
    }

    fun toggleAllSelected() {
        _exportState.update { state ->
            val all = uiState.value.accounts.map { account -> account.id }.toSet()
            state.copy(selectedIds = if (state.selectedIds.containsAll(all)) emptySet() else all)
        }
    }

    fun setIncludePasswords(include: Boolean) {
        _exportState.update { state -> state.copy(includePasswords = include) }
    }

    /** Escribe el CSV con las cuentas elegidas y lo deja listo para compartir. */
    fun exportSelected() {
        val selection = _exportState.value
        if (selection.isExporting || selection.selectedIds.isEmpty()) return

        val chosen = uiState.value.accounts.filter { account ->
            account.id in selection.selectedIds
        }
        if (chosen.isEmpty()) return

        _exportState.update { state -> state.copy(isExporting = true) }
        viewModelScope.launch {
            val passwords = if (selection.includePasswords) {
                chosen.mapNotNull { account ->
                    runCatching { account.id to repository.password(account.id) }.getOrNull()
                }.toMap()
            } else {
                emptyMap()
            }

            val uri = csvShareManager.writeCsv(
                prefix = "altas_clientes",
                header = ClientAccountsCsv.header(selection.includePasswords),
                rows = ClientAccountsCsv.rows(
                    accounts = chosen,
                    includePasswords = selection.includePasswords,
                    passwords = passwords,
                ),
            )

            _exportState.value = ClientExportUiState()
            _shareState.value = CsvExportUiState(exportUri = uri, hasError = uri == null)
        }
    }

    fun onShareHandled() {
        _shareState.value = CsvExportUiState()
    }

    /** Buscador sin acentos ni mayúsculas por cliente, correo o etiqueta. */
    fun filterAccounts(accounts: List<ClientAccount>, search: String): List<ClientAccount> {
        val term = normalize(search)
        if (term.isEmpty()) return accounts
        return accounts.filter { account ->
            normalize(account.cliente).contains(term) ||
                normalize(account.correo).contains(term) ||
                normalize(account.etiqueta).contains(term)
        }
    }

    private fun normalize(text: String): String = Normalizer
        .normalize(text, Normalizer.Form.NFD)
        .replace(Regex("[\\u0300-\\u036f]"), "")
        .lowercase(Locale.ROOT)
        .trim()
}
