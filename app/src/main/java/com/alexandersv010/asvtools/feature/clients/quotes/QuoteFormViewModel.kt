package com.alexandersv010.asvtools.feature.clients.quotes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.alexandersv010.asvtools.core.navigation.QuoteFormRoute
import com.alexandersv010.asvtools.data.repository.QuoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Una línea tal como se escribe en el formulario. */
data class QuoteLineDraft(
    val concept: String = "",
    val quantityText: String = "1",
    val unitPriceText: String = "",
)

/** Aviso efímero del formulario. */
enum class QuoteFormNotice {
    CLIENT_SAVED,
    CLIENT_NAME_MISSING,
    DISCOUNT_INVALID,
    LINES_INVALID,
    SAVE_FAILED,
}

/** Estado del formulario de presupuesto o recibo. */
data class QuoteFormUiState(
    val isLoading: Boolean = true,
    val isEditing: Boolean = false,
    val notFound: Boolean = false,
    val type: QuoteType = QuoteType.QUOTE,
    val series: String = QuoteType.QUOTE.defaultSeries,
    val number: Int = 1,
    val dateMillis: Long = QuoteMath.todayUtcMillis(),
    val status: QuoteStatus = QuoteStatus.DRAFT,
    val clientName: String = "",
    val clientNif: String = "",
    val clientAddress: String = "",
    val lines: List<QuoteLineDraft> = listOf(QuoteLineDraft()),
    val discountText: String = "",
    val discountError: Boolean = false,
    val vatPercent: Int = 21,
    val notes: String = "",
    val savedClients: List<QuoteClient> = emptyList(),
    val business: QuoteBusiness = QuoteBusiness(),
    val preview: QuoteTotals = QuoteTotals(0, 0, 0, 0, 0),
    val clientError: Boolean = false,
    val lineErrors: Map<Int, Set<QuoteLineError>> = emptyMap(),
    val isSaving: Boolean = false,
    val savedId: Long? = null,
    val notice: QuoteFormNotice? = null,
) {
    val code: String get() = QuoteMath.documentCode(series, number)
}

/** Alta y edición de presupuestos y recibos con cálculo en vivo. */
@HiltViewModel
class QuoteFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: QuoteRepository,
    private val settingsStore: QuotesSettingsStore,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<QuoteFormRoute>()
    private val mutableUiState = MutableStateFlow(
        QuoteFormUiState(
            type = QuoteType.fromToken(route.type),
            series = QuoteType.fromToken(route.type).defaultSeries,
        ),
    )
    val uiState: StateFlow<QuoteFormUiState> = mutableUiState.asStateFlow()

    private var existing: QuoteDocument? = null

    init {
        viewModelScope.launch {
            val business = settingsStore.business.first()
            update { state -> state.copy(business = business) }
        }
        viewModelScope.launch {
            repository.observeClients().collect { clients ->
                update { state -> state.copy(savedClients = clients) }
            }
        }
        if (route.quoteId >= 0L) {
            loadExisting(route.quoteId)
        } else {
            viewModelScope.launch {
                val type = QuoteType.fromToken(route.type)
                val number = repository.nextNumber(type)
                update { state ->
                    state.copy(
                        isLoading = false,
                        type = type,
                        series = type.defaultSeries,
                        number = number,
                    ).recalculated()
                }
            }
        }
    }

    private fun loadExisting(quoteId: Long) {
        viewModelScope.launch {
            val document = repository.getDocument(quoteId)
            if (document == null) {
                mutableUiState.update { state ->
                    state.copy(isLoading = false, notFound = true)
                }
                return@launch
            }
            existing = document
            mutableUiState.update { state ->
                state.copy(
                    isLoading = false,
                    isEditing = true,
                    type = document.type,
                    series = document.series,
                    number = document.number,
                    dateMillis = document.dateMillis,
                    status = document.status,
                    clientName = document.clientName,
                    clientNif = document.clientNif,
                    clientAddress = document.clientAddress,
                    lines = document.lines.map { line ->
                        QuoteLineDraft(
                            concept = line.concept,
                            quantityText = line.quantity.replace('.', ','),
                            unitPriceText = centsToInput(line.unitPriceCents),
                        )
                    }.ifEmpty { listOf(QuoteLineDraft()) },
                    discountText = if (document.discountPercent > 0) {
                        document.discountPercent.toString()
                    } else {
                        ""
                    },
                    vatPercent = document.vatPercent,
                    notes = document.notes,
                ).recalculated()
            }
        }
    }

    fun setType(type: QuoteType) {
        val state = mutableUiState.value
        if (state.isEditing || state.isSaving || state.type == type) return
        update { current ->
            current.copy(type = type, series = type.defaultSeries, notice = null)
        }
        viewModelScope.launch {
            val number = repository.nextNumber(type)
            update { current ->
                if (current.type == type) current.copy(number = number) else current
            }
        }
    }

    fun setSeries(value: String) {
        update { state ->
            state.copy(series = value.take(8).uppercase(), notice = null)
        }
    }

    fun setDate(dateMillis: Long) {
        update { state -> state.copy(dateMillis = dateMillis, notice = null) }
    }

    fun setStatus(status: QuoteStatus) {
        update { state -> state.copy(status = status, notice = null) }
    }

    fun setClientName(value: String) {
        update { state ->
            state.copy(clientName = value, clientError = false, notice = null)
        }
    }

    fun setClientNif(value: String) {
        update { state -> state.copy(clientNif = value, notice = null) }
    }

    fun setClientAddress(value: String) {
        update { state -> state.copy(clientAddress = value, notice = null) }
    }

    fun applyClient(client: QuoteClient) {
        update { state ->
            state.copy(
                clientName = client.name,
                clientNif = client.nif,
                clientAddress = client.address,
                clientError = false,
                notice = null,
            )
        }
    }

    /** Guarda el cliente escrito para reutilizarlo en otro documento. */
    fun saveClient() {
        val state = mutableUiState.value
        if (state.clientName.isBlank()) {
            mutableUiState.update { current ->
                current.copy(notice = QuoteFormNotice.CLIENT_NAME_MISSING)
            }
            return
        }
        viewModelScope.launch {
            val saved = runCatching {
                repository.saveClient(state.clientName, state.clientNif, state.clientAddress)
            }.getOrNull()
            if (saved != null && saved >= 0L) {
                update { current -> current.copy(notice = QuoteFormNotice.CLIENT_SAVED) }
            }
        }
    }

    fun deleteSavedClient(client: QuoteClient) {
        viewModelScope.launch { repository.deleteClient(client.id) }
    }

    fun updateLine(index: Int, line: QuoteLineDraft) {
        update { state ->
            if (index !in state.lines.indices) return@update state
            val lines = state.lines.toMutableList().apply { set(index, line) }
            state.copy(
                lines = lines,
                lineErrors = state.lineErrors - index,
                notice = null,
            ).recalculated()
        }
    }

    fun addLine() {
        update { state ->
            state.copy(lines = state.lines + QuoteLineDraft(), notice = null).recalculated()
        }
    }

    fun removeLine(index: Int) {
        update { state ->
            if (index !in state.lines.indices) return@update state
            val lines = if (state.lines.size <= 1) {
                listOf(QuoteLineDraft())
            } else {
                state.lines.toMutableList().apply { removeAt(index) }
            }
            state.copy(
                lines = lines,
                lineErrors = emptyMap(),
                notice = null,
            ).recalculated()
        }
    }

    fun setDiscountText(value: String) {
        val sanitized = value.filter { character -> character.isDigit() }.take(3)
        val invalid = sanitized.isNotEmpty() && (sanitized.toIntOrNull() ?: 101) > 100
        update { state ->
            state.copy(
                discountText = sanitized,
                discountError = invalid,
                notice = null,
            ).recalculated()
        }
    }

    fun setVatPercent(percent: Int) {
        update { state ->
            state.copy(vatPercent = percent.coerceIn(0, 100), notice = null).recalculated()
        }
    }

    fun setNotes(value: String) {
        update { state -> state.copy(notes = value, notice = null) }
    }

    fun save() {
        val state = mutableUiState.value
        if (state.isSaving || state.isLoading) return

        val effectiveIndices = state.lines.indices.filter { index ->
            val line = state.lines[index]
            line.concept.isNotBlank() || line.unitPriceText.isNotBlank()
        }
        val errors = mutableMapOf<Int, Set<QuoteLineError>>()
        if (effectiveIndices.isEmpty()) {
            errors[0] = setOf(QuoteLineError.CONCEPT)
        }
        effectiveIndices.forEach { index ->
            val line = state.lines[index]
            val lineError = QuoteMath.validateLine(line.concept, line.quantityText, line.unitPriceText)
            if (lineError.isNotEmpty()) errors[index] = lineError
        }
        val clientMissing = state.clientName.isBlank()
        val discountPercent = if (state.discountText.isBlank()) 0 else state.discountText.toIntOrNull()
        val discountInvalid = discountPercent == null || discountPercent !in 0..100

        if (clientMissing || errors.isNotEmpty() || discountInvalid) {
            update { current ->
                current.copy(
                    clientError = clientMissing,
                    lineErrors = errors,
                    discountError = discountInvalid,
                    notice = when {
                        clientMissing -> QuoteFormNotice.CLIENT_NAME_MISSING
                        discountInvalid -> QuoteFormNotice.DISCOUNT_INVALID
                        else -> QuoteFormNotice.LINES_INVALID
                    },
                )
            }
            return
        }

        val quoteLines = effectiveIndices.mapNotNull { index ->
            val line = state.lines[index]
            val quantity = QuoteMath.parseQuantityOrNull(line.quantityText) ?: return@mapNotNull null
            val price = QuoteMath.parseCentsOrNull(line.unitPriceText) ?: return@mapNotNull null
            QuoteLine(
                concept = line.concept.trim(),
                quantity = quantity.toPlainString(),
                unitPriceCents = price,
            )
        }
        val safeDiscount = discountPercent ?: 0
        val totals = QuoteMath.calculate(quoteLines, safeDiscount, state.vatPercent)
        val now = System.currentTimeMillis()
        val document = QuoteDocument(
            id = existing?.id ?: 0L,
            type = state.type,
            series = state.series.trim().uppercase().ifBlank { state.type.defaultSeries },
            number = state.number,
            dateMillis = state.dateMillis,
            status = state.status,
            clientName = state.clientName.trim(),
            clientNif = state.clientNif.trim(),
            clientAddress = state.clientAddress.trim(),
            notes = state.notes.trim(),
            lines = quoteLines,
            discountPercent = safeDiscount,
            vatPercent = state.vatPercent,
            subtotalCents = totals.subtotalCents,
            discountCents = totals.discountCents,
            taxCents = totals.taxCents,
            totalCents = totals.totalCents,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )

        mutableUiState.update { current -> current.copy(isSaving = true, notice = null) }
        viewModelScope.launch {
            val savedId = runCatching { repository.saveDocument(document) }.getOrNull()
            if (savedId != null) existing = document.copy(id = savedId)
            mutableUiState.update { current ->
                if (savedId != null) {
                    current.copy(isSaving = false, savedId = savedId)
                } else {
                    current.copy(
                        isSaving = false,
                        notice = QuoteFormNotice.SAVE_FAILED,
                    )
                }
            }
        }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }

    private fun update(transform: (QuoteFormUiState) -> QuoteFormUiState) {
        mutableUiState.update(transform)
    }

    private fun QuoteFormUiState.recalculated(): QuoteFormUiState {
        val quoteLines = lines.mapNotNull { line ->
            if (line.concept.isBlank()) return@mapNotNull null
            val quantity = QuoteMath.parseQuantityOrNull(line.quantityText) ?: return@mapNotNull null
            val price = QuoteMath.parseCentsOrNull(line.unitPriceText) ?: return@mapNotNull null
            QuoteLine(line.concept.trim(), quantity.toPlainString(), price)
        }
        val discount = discountText.toIntOrNull()?.coerceIn(0, 100) ?: 0
        return copy(preview = QuoteMath.calculate(quoteLines, discount, vatPercent))
    }

    private fun centsToInput(cents: Long): String =
        "${cents / 100},${(cents % 100).toString().padStart(2, '0')}"
}
