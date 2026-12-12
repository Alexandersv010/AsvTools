package com.alexandersv010.asvtools.feature.health.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del lector de alimentos. */
data class FoodBarcodeUiState(
    val scanning: Boolean = true,
    val barcode: String = "",
    val product: FoodProduct? = null,
    val grams: String = "100",
    val slot: MealSlot = MealSlot.BREAKFAST,
    val busy: Boolean = false,
    /** Texto de aviso ya resuelto por la pantalla. */
    val notice: FoodNotice? = null,
)

/** Avisos de la pantalla, sin depender de recursos en el ViewModel. */
enum class FoodNotice { SAVED, ADDED_DIARY, ADDED_SHOPPING, NOT_FOUND, NO_CAMERA }

@HiltViewModel
class FoodBarcodeViewModel @Inject constructor(
    private val repository: NutritionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FoodBarcodeUiState())
    val uiState: StateFlow<FoodBarcodeUiState> = _uiState.asStateFlow()

    /** Un EAN leído por la cámara. */
    fun onBarcode(text: String) {
        val code = text.filter(Char::isDigit)
        if (code.length < 6) return
        if (_uiState.value.busy || (!_uiState.value.scanning && code == _uiState.value.barcode)) return
        lookup(code)
    }

    fun lookup(code: String) {
        if (code.isBlank()) return
        _uiState.update { state -> state.copy(busy = true) }
        viewModelScope.launch {
            val product = repository.product(code)
            _uiState.update { state ->
                state.copy(
                    scanning = false,
                    barcode = code,
                    product = product,
                    busy = false,
                    notice = if (product == null) FoodNotice.NOT_FOUND else null,
                )
            }
        }
    }

    fun saveProduct(nombre: String, kcal: Int, prot: Double, fat: Double, carbs: Double) {
        val code = _uiState.value.barcode
        if (code.isBlank() || nombre.isBlank()) return
        viewModelScope.launch {
            val product = FoodProduct(code, nombre, kcal, prot, fat, carbs)
            repository.saveProduct(product)
            _uiState.update { state ->
                state.copy(product = product, notice = FoodNotice.SAVED)
            }
        }
    }

    fun setGrams(value: String) {
        _uiState.update { state -> state.copy(grams = value) }
    }

    fun setSlot(slot: MealSlot) {
        _uiState.update { state -> state.copy(slot = slot) }
    }

    fun addToDiary() {
        val state = _uiState.value
        val product = state.product ?: return
        val grams = state.grams.replace(',', '.').toDoubleOrNull() ?: 100.0
        viewModelScope.launch {
            repository.addEntry(
                NutritionMath.entryFromProduct(
                    product = product,
                    grams = grams,
                    slot = state.slot,
                    fecha = LocalDate.now().toEpochDay(),
                ),
            )
            _uiState.update { current -> current.copy(notice = FoodNotice.ADDED_DIARY) }
        }
    }

    fun addToShopping() {
        val product = _uiState.value.product ?: return
        viewModelScope.launch {
            repository.addShopping(listOf(product.nombre))
            _uiState.update { current -> current.copy(notice = FoodNotice.ADDED_SHOPPING) }
        }
    }

    fun scanAgain() {
        _uiState.update { state ->
            FoodBarcodeUiState(scanning = true, slot = state.slot)
        }
    }

    fun noCamera() {
        _uiState.update { state -> state.copy(notice = FoodNotice.NO_CAMERA) }
    }

    fun clearNotice() {
        _uiState.update { state -> state.copy(notice = null) }
    }

    /** Barcode manual, para probar sin cámara. */
    fun manualLookup(code: String) = lookup(code)
}
