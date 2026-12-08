package com.alexandersv010.asvtools.feature.calc

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de la calculadora multiuso.
 *
 * Toda la aritmética pasa por [CalculatorMath] y [SizeCharts]; aquí solo se
 * valida el texto, se guarda el estado y se recuerda lo último usado en cada
 * pestaña. No hay red, permisos ni historial.
 */
@HiltViewModel
class CalculatorViewModel @Inject constructor(
    private val preferences: CalculatorPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = preferences.values.first()
            _uiState.update { state -> state.applyPreferences(saved) }
        }
    }

    fun onTabSelected(tab: CalculatorTab) {
        _uiState.update { state -> state.copy(tab = tab) }
    }

    // --- Propina ------------------------------------------------------------

    fun onTipAmountChanged(raw: String) {
        _uiState.update { state -> state.copy(tipAmount = sanitizeDecimalInput(raw)).recalcTip() }
    }

    fun onTipPercentChanged(raw: String) {
        _uiState.update { state -> state.copy(tipPercent = sanitizeDecimalInput(raw)).recalcTip() }
        val percent = _uiState.value.tipPercent
        viewModelScope.launch { preferences.setTipPercent(percent) }
    }

    fun onTipPeopleChanged(raw: String) {
        _uiState.update { state ->
            state.copy(tipPeople = raw.filter { it.isDigit() }.take(3)).recalcTip()
        }
    }

    fun onTipRoundUpChanged(roundUp: Boolean) {
        _uiState.update { state -> state.copy(tipRoundUp = roundUp).recalcTip() }
    }

    // --- Porcentajes --------------------------------------------------------

    fun onPercentModeChanged(mode: PercentMode) {
        _uiState.update { state -> state.copy(percentMode = mode).recalcPercent() }
        val current = _uiState.value
        viewModelScope.launch { preferences.setPercentMode(current.percentMode, current.vatEnabled) }
    }

    fun onPercentAChanged(raw: String) {
        _uiState.update {
            state -> state.copy(percentA = sanitizeDecimalInput(raw)).recalcPercent()
        }
    }

    fun onPercentBChanged(raw: String) {
        _uiState.update {
            state -> state.copy(percentB = sanitizeDecimalInput(raw)).recalcPercent()
        }
    }

    fun onVatEnabledChanged(enabled: Boolean) {
        _uiState.update { state -> state.copy(vatEnabled = enabled).recalcPercent() }
        val current = _uiState.value
        viewModelScope.launch { preferences.setPercentMode(current.percentMode, current.vatEnabled) }
    }

    fun onVatRateChanged(rate: String) {
        _uiState.update {
            state -> state.copy(vatRate = rate).recalcPercent()
        }
    }

    fun onVatCustomChanged(raw: String) {
        _uiState.update {
            state -> state.copy(vatCustom = sanitizeDecimalInput(raw)).recalcPercent()
        }
    }

    // --- Regla de tres ------------------------------------------------------

    fun onRuleInverseChanged(inverse: Boolean) {
        _uiState.update { state -> state.copy(ruleInverse = inverse).recalcRule() }
    }

    fun onRuleAChanged(raw: String) {
        _uiState.update { state -> state.copy(ruleA = sanitizeDecimalInput(raw)).recalcRule() }
    }

    fun onRuleBChanged(raw: String) {
        _uiState.update { state -> state.copy(ruleB = sanitizeDecimalInput(raw)).recalcRule() }
    }

    fun onRuleCChanged(raw: String) {
        _uiState.update { state -> state.copy(ruleC = sanitizeDecimalInput(raw)).recalcRule() }
    }

    // --- Unidades -----------------------------------------------------------

    fun onUnitCategoryChanged(category: UnitCategory) {
        val units = category.units
        val from = units[0].symbol
        val to = units.getOrNull(1)?.symbol ?: from
        _uiState.update { state ->
            state.copy(
                unitCategory = category,
                unitFrom = from,
                unitTo = to,
                unitFromText = "",
                unitToText = "",
                unitError = null,
            )
        }
        persistUnits()
    }

    fun onUnitFromChanged(symbol: String) {
        _uiState.update { state -> recalcUnits(state.copy(unitFrom = symbol)) }
        persistUnits()
    }

    fun onUnitToChanged(symbol: String) {
        _uiState.update { state -> recalcUnits(state.copy(unitTo = symbol)) }
        persistUnits()
    }

    fun onUnitFromTextChanged(raw: String) {
        _uiState.update { state ->
            val text = sanitizeDecimalInput(raw)
            if (text.isEmpty()) {
                return@update state.copy(unitFromText = "", unitToText = "", unitError = null)
            }
            val value = parseNumber(text)
                ?: return@update state.copy(
                    unitFromText = text,
                    unitToText = "",
                    unitError = CalcError.INVALID_NUMBER,
                )
            val converted = convert(state.unitCategory, value, state.unitFromDef, state.unitToDef)
                ?: return@update state.copy(
                    unitFromText = text,
                    unitToText = "",
                    unitError = CalcError.BELOW_ABSOLUTE_ZERO,
                )
            state.copy(
                unitFromText = text,
                unitToText = formatNumber(converted, 6),
                unitError = null,
            )
        }
    }

    fun onUnitToTextChanged(raw: String) {
        _uiState.update { state ->
            val text = sanitizeDecimalInput(raw)
            if (text.isEmpty()) {
                return@update state.copy(unitFromText = "", unitToText = "", unitError = null)
            }
            val value = parseNumber(text)
                ?: return@update state.copy(
                    unitFromText = "",
                    unitToText = text,
                    unitError = CalcError.INVALID_NUMBER,
                )
            val converted = convert(state.unitCategory, value, state.unitToDef, state.unitFromDef)
                ?: return@update state.copy(
                    unitFromText = "",
                    unitToText = text,
                    unitError = CalcError.BELOW_ABSOLUTE_ZERO,
                )
            state.copy(
                unitFromText = formatNumber(converted, 6),
                unitToText = text,
                unitError = null,
            )
        }
    }

    // --- Tallas -------------------------------------------------------------

    fun onSizeKindChanged(kind: SizeKind) {
        updateSizes { state -> state.copy(sizeKind = kind) }
    }

    fun onSizeAudienceChanged(audience: SizeAudience) {
        updateSizes { state -> state.copy(sizeAudience = audience) }
    }

    fun onSizeUnitChanged(unit: SizeUnit) {
        updateSizes { state -> state.copy(sizeUnit = unit) }
    }

    fun onSizeValueChanged(value: String) {
        _uiState.update { state ->
            state.copy(
                sizeValue = value,
                sizeMatch = SizeCharts.find(
                    state.sizeKind,
                    state.sizeAudience,
                    state.sizeUnit,
                    value,
                ),
            )
        }
    }

    // --- Cálculos -----------------------------------------------------------

    private fun CalculatorUiState.recalcTip(): CalculatorUiState {
        if (tipAmount.isBlank()) return copy(tipResult = null, tipError = null)
        val amount = parseNumber(tipAmount)
            ?: return copy(tipResult = null, tipError = CalcError.INVALID_NUMBER)
        if (amount <= 0) return copy(tipResult = null, tipError = CalcError.MUST_BE_POSITIVE)
        val percent = parseNumber(tipPercent)
            ?: return copy(tipResult = null, tipError = CalcError.INVALID_NUMBER)
        if (percent < 0) return copy(tipResult = null, tipError = CalcError.MUST_BE_NON_NEGATIVE)
        val people = parseCount(tipPeople)
            ?: return copy(tipResult = null, tipError = CalcError.INVALID_PEOPLE)
        if (people < 1) return copy(tipResult = null, tipError = CalcError.INVALID_PEOPLE)
        return copy(
            tipResult = tipBreakdown(amount, percent, people, tipRoundUp),
            tipError = null,
        )
    }

    private fun CalculatorUiState.recalcPercent(): CalculatorUiState {
        if (percentA.isBlank() || percentB.isBlank()) {
            return copy(percentResult = null, percentError = null)
        }
        val a = parseNumber(percentA)
            ?: return copy(percentResult = null, percentError = CalcError.INVALID_NUMBER)
        val b = parseNumber(percentB)
            ?: return copy(percentResult = null, percentError = CalcError.INVALID_NUMBER)

        return when (percentMode) {
            PercentMode.PERCENT_OF -> copy(
                percentResult = PercentResult(primary = percentOf(a, b)),
                percentError = null,
            )

            PercentMode.WHAT_PERCENT -> {
                val result = whatPercent(a, b)
                    ?: return copy(
                        percentResult = null,
                        percentError = CalcError.DIVISOR_ZERO,
                    )
                copy(percentResult = PercentResult(primary = result), percentError = null)
            }

            PercentMode.CHANGE -> {
                val result = percentChange(a, b)
                    ?: return copy(
                        percentResult = null,
                        percentError = CalcError.DIVISOR_ZERO,
                    )
                copy(
                    percentResult = PercentResult(primary = result, secondary = b - a),
                    percentError = null,
                )
            }

            PercentMode.DISCOUNT, PercentMode.INCREASE -> {
                if (a <= 0) {
                    return copy(percentResult = null, percentError = CalcError.MUST_BE_POSITIVE)
                }
                if (percentMode == PercentMode.DISCOUNT && b !in 0.0..100.0) {
                    return copy(
                        percentResult = null,
                        percentError = CalcError.PERCENT_OUT_OF_RANGE,
                    )
                }
                if (percentMode == PercentMode.INCREASE && b < 0) {
                    return copy(
                        percentResult = null,
                        percentError = CalcError.MUST_BE_NON_NEGATIVE,
                    )
                }
                val vat = when {
                    !vatEnabled -> Vat.None
                    vatRate.isBlank() -> {
                        val amount = parseNumber(vatCustom)
                            ?: return copy(
                                percentResult = null,
                                percentError = CalcError.INVALID_NUMBER,
                            )
                        if (amount < 0) {
                            return copy(
                                percentResult = null,
                                percentError = CalcError.MUST_BE_NON_NEGATIVE,
                            )
                        }
                        Vat.Amount(amount)
                    }

                    else -> {
                        val rate = parseNumber(vatRate)
                            ?: return copy(
                                percentResult = null,
                                percentError = CalcError.INVALID_NUMBER,
                            )
                        if (rate !in 0.0..100.0) {
                            return copy(
                                percentResult = null,
                                percentError = CalcError.PERCENT_OUT_OF_RANGE,
                            )
                        }
                        Vat.Rate(rate)
                    }
                }
                val price = if (percentMode == PercentMode.DISCOUNT) {
                    discount(a, b, vat)
                } else {
                    increase(a, b, vat)
                }
                copy(
                    percentResult = PercentResult(
                        primary = price.finalPrice,
                        secondary = price.adjustment,
                        tax = price.tax,
                    ),
                    percentError = null,
                )
            }
        }
    }

    private fun CalculatorUiState.recalcRule(): CalculatorUiState {
        if (ruleA.isBlank() || ruleB.isBlank() || ruleC.isBlank()) {
            return copy(ruleResult = null, ruleError = null)
        }
        val a = parseNumber(ruleA)
            ?: return copy(ruleResult = null, ruleError = CalcError.INVALID_NUMBER)
        val b = parseNumber(ruleB)
            ?: return copy(ruleResult = null, ruleError = CalcError.INVALID_NUMBER)
        val c = parseNumber(ruleC)
            ?: return copy(ruleResult = null, ruleError = CalcError.INVALID_NUMBER)
        val result = if (ruleInverse) {
            inverseRuleOfThree(a, b, c)
        } else {
            ruleOfThree(a, b, c)
        }
        return if (result == null) {
            copy(ruleResult = null, ruleError = CalcError.DIVISOR_ZERO)
        } else {
            copy(ruleResult = result, ruleError = null)
        }
    }

    private fun recalcUnits(state: CalculatorUiState): CalculatorUiState = when {
        state.unitFromText.isNotBlank() -> {
            val value = parseNumber(state.unitFromText)
                ?: return state.copy(unitToText = "", unitError = CalcError.INVALID_NUMBER)
            val converted = convert(
                state.unitCategory,
                value,
                state.unitFromDef,
                state.unitToDef,
            )
                ?: return state.copy(
                    unitToText = "",
                    unitError = CalcError.BELOW_ABSOLUTE_ZERO,
                )
            state.copy(unitToText = formatNumber(converted, 6), unitError = null)
        }

        state.unitToText.isNotBlank() -> {
            val value = parseNumber(state.unitToText)
                ?: return state.copy(unitFromText = "", unitError = CalcError.INVALID_NUMBER)
            val converted = convert(
                state.unitCategory,
                value,
                state.unitToDef,
                state.unitFromDef,
            )
                ?: return state.copy(
                    unitFromText = "",
                    unitError = CalcError.BELOW_ABSOLUTE_ZERO,
                )
            state.copy(unitFromText = formatNumber(converted, 6), unitError = null)
        }

        else -> state.copy(unitError = null)
    }

    private fun updateSizes(transform: (CalculatorUiState) -> CalculatorUiState) {
        _uiState.update { state ->
            val next = transform(state)
            val values = SizeCharts.values(next.sizeKind, next.sizeAudience, next.sizeUnit)
            val value = next.sizeValue.takeIf { it in values } ?: values.firstOrNull().orEmpty()
            next.copy(
                sizeValue = value,
                sizeMatch = SizeCharts.find(
                    next.sizeKind,
                    next.sizeAudience,
                    next.sizeUnit,
                    value,
                ),
            )
        }
        val current = _uiState.value
        viewModelScope.launch {
            preferences.setSizes(current.sizeKind, current.sizeAudience, current.sizeUnit)
        }
    }

    private fun persistUnits() {
        val current = _uiState.value
        viewModelScope.launch {
            preferences.setUnits(current.unitCategory, current.unitFrom, current.unitTo)
        }
    }

    private fun CalculatorUiState.applyPreferences(prefs: CalculatorPrefs): CalculatorUiState {
        val category = prefs.unitCategory
        val next = copy(
            tipPercent = prefs.tipPercent,
            percentMode = prefs.percentMode,
            vatEnabled = prefs.vatEnabled,
            unitCategory = category,
            unitFrom = category.unitFor(prefs.unitFrom).symbol,
            unitTo = category.unitFor(prefs.unitTo).symbol,
            sizeKind = prefs.sizeKind,
            sizeAudience = prefs.sizeAudience,
            sizeUnit = prefs.sizeUnit,
        )
        val values = SizeCharts.values(next.sizeKind, next.sizeAudience, next.sizeUnit)
        val value = next.sizeValue.takeIf { it in values } ?: values.firstOrNull().orEmpty()
        return next
            .copy(
                sizeValue = value,
                sizeMatch = SizeCharts.find(
                    next.sizeKind,
                    next.sizeAudience,
                    next.sizeUnit,
                    value,
                ),
            )
            .recalcTip()
            .recalcPercent()
            .recalcRule()
    }
}
