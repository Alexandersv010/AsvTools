package com.alexandersv010.asvtools.feature.calc.finance

import androidx.lifecycle.ViewModel
import com.alexandersv010.asvtools.feature.calc.parseNumber
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Campos de texto libre de la calculadora financiera. */
enum class FinanceField {
    CAPITAL,
    CONTRIBUTION,
    ANNUAL_RATE,
    YEARS,
    LOAN_AMOUNT,
    LOAN_RATE,
    LOAN_YEARS,
    PRICE,
    DISCOUNT,
    VAT,
    COST,
    SALE_PRICE,
}

/** Estado completo de la pantalla; los resultados ya vienen calculados. */
data class FinanceUiState(
    val mode: FinanceMode = FinanceMode.INTEREST,
    val interestKind: InterestKind = InterestKind.COMPOUND,
    val capital: String = "",
    val contribution: String = "",
    val annualRate: String = "",
    val years: String = "",
    val frequency: Int = 12,
    val loanAmount: String = "",
    val loanRate: String = "",
    val loanYears: String = "",
    val price: String = "",
    val discountPercent: String = "0",
    val vatPercent: String = "21",
    val priceIncludesVat: Boolean = false,
    val cost: String = "",
    val salePrice: String = "",
    val interestResult: InterestResult? = null,
    val loanResult: LoanResult? = null,
    val discountResult: DiscountVatResult? = null,
    val marginResult: MarginResult? = null,
    val invalid: Boolean = false,
)

/** ViewModel de la calculadora financiera; el cálculo vive en [FinanceMath]. */
@HiltViewModel
class FinanceCalcViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(FinanceUiState())
    val uiState: StateFlow<FinanceUiState> = _uiState.asStateFlow()

    fun onModeSelected(mode: FinanceMode) {
        _uiState.update { state -> state.copy(mode = mode).recalculated() }
    }

    fun onInterestKindSelected(kind: InterestKind) {
        _uiState.update { state -> state.copy(interestKind = kind).recalculated() }
    }

    fun onFrequencySelected(frequency: Int) {
        _uiState.update { state -> state.copy(frequency = frequency).recalculated() }
    }

    fun onPriceIncludesVatChanged(included: Boolean) {
        _uiState.update { state -> state.copy(priceIncludesVat = included).recalculated() }
    }

    fun onFieldChanged(field: FinanceField, value: String) {
        _uiState.update { state ->
            val next = when (field) {
                FinanceField.CAPITAL -> state.copy(capital = value)
                FinanceField.CONTRIBUTION -> state.copy(contribution = value)
                FinanceField.ANNUAL_RATE -> state.copy(annualRate = value)
                FinanceField.YEARS -> state.copy(years = value)
                FinanceField.LOAN_AMOUNT -> state.copy(loanAmount = value)
                FinanceField.LOAN_RATE -> state.copy(loanRate = value)
                FinanceField.LOAN_YEARS -> state.copy(loanYears = value)
                FinanceField.PRICE -> state.copy(price = value)
                FinanceField.DISCOUNT -> state.copy(discountPercent = value)
                FinanceField.VAT -> state.copy(vatPercent = value)
                FinanceField.COST -> state.copy(cost = value)
                FinanceField.SALE_PRICE -> state.copy(salePrice = value)
            }
            next.recalculated()
        }
    }

    private fun FinanceUiState.recalculated(): FinanceUiState = when (mode) {
        FinanceMode.INTEREST -> {
            val complete = capital.isNotBlank() && annualRate.isNotBlank() && years.isNotBlank()
            val capitalValue = parseNumber(capital)
            val contributionValue = if (contribution.isBlank()) 0.0 else parseNumber(contribution)
            val rateValue = parseNumber(annualRate)
            val yearsValue = parseNumber(years)
            val result = if (
                capitalValue != null &&
                contributionValue != null &&
                rateValue != null &&
                yearsValue != null
            ) {
                FinanceMath.interest(
                    kind = interestKind,
                    capital = capitalValue,
                    contribution = contributionValue,
                    annualRatePercent = rateValue,
                    years = yearsValue,
                    frequencyPerYear = frequency,
                )
            } else {
                null
            }
            copy(
                interestResult = result,
                loanResult = null,
                discountResult = null,
                marginResult = null,
                invalid = complete && result == null,
            )
        }

        FinanceMode.LOAN -> {
            val complete = loanAmount.isNotBlank() && loanRate.isNotBlank() && loanYears.isNotBlank()
            val amount = parseNumber(loanAmount)
            val rate = parseNumber(loanRate)
            val years = parseNumber(loanYears)
            val result = if (amount != null && rate != null && years != null) {
                FinanceMath.loan(amount, rate, years)
            } else {
                null
            }
            copy(
                interestResult = null,
                loanResult = result,
                discountResult = null,
                marginResult = null,
                invalid = complete && result == null,
            )
        }

        FinanceMode.DISCOUNT_VAT -> {
            val complete = price.isNotBlank() && discountPercent.isNotBlank() && vatPercent.isNotBlank()
            val priceValue = parseNumber(price)
            val discountValue = parseNumber(discountPercent)
            val vatValue = parseNumber(vatPercent)
            val result = if (priceValue != null && discountValue != null && vatValue != null) {
                FinanceMath.discountVat(priceValue, discountValue, vatValue, priceIncludesVat)
            } else {
                null
            }
            copy(
                interestResult = null,
                loanResult = null,
                discountResult = result,
                marginResult = null,
                invalid = price.isNotBlank() && result == null,
            )
        }

        FinanceMode.MARGIN_ROI -> {
            val complete = cost.isNotBlank() && salePrice.isNotBlank()
            val costValue = parseNumber(cost)
            val saleValue = parseNumber(salePrice)
            val result = if (costValue != null && saleValue != null) {
                FinanceMath.margin(costValue, saleValue)
            } else {
                null
            }
            copy(
                interestResult = null,
                loanResult = null,
                discountResult = null,
                marginResult = result,
                invalid = complete && result == null,
            )
        }
    }
}
