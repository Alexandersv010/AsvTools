package com.alexandersv010.asvtools.feature.clients.quotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.QuoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado de la lista de presupuestos y recibos. */
data class QuotesListUiState(
    val isLoading: Boolean = true,
    val documents: List<QuoteDocument> = emptyList(),
    val query: String = "",
    val newestFirst: Boolean = true,
    val business: QuoteBusiness = QuoteBusiness(),
    val showSettings: Boolean = false,
)

/** Lista con búsqueda, orden por fecha y ajustes del negocio en DataStore. */
@HiltViewModel
class QuotesViewModel @Inject constructor(
    repository: QuoteRepository,
    private val settingsStore: QuotesSettingsStore,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val newestFirst = MutableStateFlow(true)
    private val showSettings = MutableStateFlow(false)

    val uiState: StateFlow<QuotesListUiState> = combine(
        repository.observeDocuments().catch { emit(emptyList()) },
        query,
        newestFirst,
        settingsStore.business,
        showSettings,
    ) { documents, search, newest, business, settingsVisible ->
        val filtered = QuoteMath.filterDocuments(documents, search)
        QuotesListUiState(
            isLoading = false,
            documents = QuoteMath.sortDocuments(filtered, newest),
            query = search,
            newestFirst = newest,
            business = business,
            showSettings = settingsVisible,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuotesListUiState(),
    )

    fun onQueryChanged(value: String) {
        query.value = value
    }

    fun setNewestFirst(newest: Boolean) {
        newestFirst.value = newest
    }

    fun onShowSettings(show: Boolean) {
        showSettings.value = show
    }

    fun setBusiness(business: QuoteBusiness) {
        viewModelScope.launch { settingsStore.setBusiness(business) }
    }
}
