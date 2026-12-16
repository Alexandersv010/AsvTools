package com.alexandersv010.asvtools.feature.clients.quotes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.alexandersv010.asvtools.core.navigation.QuoteDetailRoute
import com.alexandersv010.asvtools.data.repository.QuoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Aviso efímero del detalle. */
enum class QuoteDetailNotice {
    PDF_FAILED,
    DUPLICATE_FAILED,
    DELETE_FAILED,
    STATUS_SAVED,
    STATUS_FAILED,
}

/** Estado del detalle de un presupuesto o recibo. */
data class QuoteDetailUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val document: QuoteDocument? = null,
    val totals: QuoteTotals? = null,
    val business: QuoteBusiness = QuoteBusiness(),
    val isWorking: Boolean = false,
    val sharePdf: GeneratedQuotePdf? = null,
    val duplicatedId: Long? = null,
    val deleted: Boolean = false,
    val notice: QuoteDetailNotice? = null,
)

/** Detalle con cambio de estado, duplicado, borrado, PDF y resumen. */
@HiltViewModel
class QuoteDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: QuoteRepository,
    private val settingsStore: QuotesSettingsStore,
    private val pdfWriter: QuotePdfWriter,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<QuoteDetailRoute>()
    private val mutableUiState = MutableStateFlow(QuoteDetailUiState())
    val uiState: StateFlow<QuoteDetailUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsStore.business.collect { business ->
                mutableUiState.update { state -> state.copy(business = business) }
            }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            val document = runCatching { repository.getDocument(route.quoteId) }.getOrNull()
            if (document == null) {
                mutableUiState.update { state ->
                    state.copy(isLoading = false, notFound = true)
                }
                return@launch
            }
            val totals = QuoteMath.calculate(
                document.lines,
                document.discountPercent,
                document.vatPercent,
            )
            mutableUiState.update { state ->
                state.copy(
                    isLoading = false,
                    notFound = false,
                    document = document,
                    totals = totals,
                )
            }
        }
    }

    fun setStatus(status: QuoteStatus) {
        val document = mutableUiState.value.document ?: return
        if (document.status == status || mutableUiState.value.isWorking) return
        mutableUiState.update { state -> state.copy(isWorking = true, notice = null) }
        viewModelScope.launch {
            val updated = document.copy(status = status, updatedAt = System.currentTimeMillis())
            val ok = runCatching { repository.saveDocument(updated) }.isSuccess
            mutableUiState.update { state ->
                state.copy(
                    isWorking = false,
                    document = if (ok) updated else state.document,
                    notice = if (ok) QuoteDetailNotice.STATUS_SAVED else QuoteDetailNotice.STATUS_FAILED,
                )
            }
        }
    }

    /** Crea una copia como borrador con el siguiente número y avisa con su id. */
    fun duplicate() {
        val document = mutableUiState.value.document ?: return
        if (mutableUiState.value.isWorking) return
        mutableUiState.update { state -> state.copy(isWorking = true, notice = null) }
        viewModelScope.launch {
            val newId = runCatching { repository.duplicateDocument(document.id) }.getOrNull()
            mutableUiState.update { state ->
                state.copy(
                    isWorking = false,
                    duplicatedId = newId,
                    notice = if (newId == null) QuoteDetailNotice.DUPLICATE_FAILED else null,
                )
            }
        }
    }

    fun onDuplicatedHandled() {
        mutableUiState.update { state -> state.copy(duplicatedId = null) }
    }

    fun delete() {
        val document = mutableUiState.value.document ?: return
        if (mutableUiState.value.isWorking) return
        mutableUiState.update { state -> state.copy(isWorking = true, notice = null) }
        viewModelScope.launch {
            val ok = runCatching { repository.deleteDocument(document.id) }.isSuccess
            mutableUiState.update { state ->
                state.copy(
                    isWorking = false,
                    deleted = ok,
                    notice = if (ok) null else QuoteDetailNotice.DELETE_FAILED,
                )
            }
        }
    }

    /** Genera el PDF y lo deja listo para compartir. */
    fun exportPdf() {
        val state = mutableUiState.value
        val document = state.document ?: return
        val totals = state.totals ?: return
        if (state.isWorking) return
        mutableUiState.update { current -> current.copy(isWorking = true, notice = null) }
        viewModelScope.launch {
            val generated = pdfWriter.write(document, totals, state.business)
            mutableUiState.update { current ->
                current.copy(
                    isWorking = false,
                    sharePdf = generated,
                    notice = if (generated == null) QuoteDetailNotice.PDF_FAILED else null,
                )
            }
        }
    }

    fun onShareHandled() {
        mutableUiState.update { state -> state.copy(sharePdf = null) }
    }

    fun onShareFailed() {
        mutableUiState.update { state ->
            state.copy(sharePdf = null, notice = QuoteDetailNotice.PDF_FAILED)
        }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }
}
