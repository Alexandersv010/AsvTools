package com.alexandersv010.asvtools.feature.calc.finance

import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt

/** Modos de la calculadora financiera. */
enum class FinanceMode {
    INTEREST,
    LOAN,
    DISCOUNT_VAT,
    MARGIN_ROI,
}

/** Tipo de interés de la primera pestaña. */
enum class InterestKind {
    COMPOUND,
    SIMPLE,
}

/** Resultado del interés compuesto o simple, con la evolución del saldo. */
data class InterestResult(
    val kind: InterestKind,
    val total: Double,
    val contributed: Double,
    val interest: Double,
    val periods: Int,
    val periodRate: Double,
    val evolution: List<Double>,
)

/** Resultado de la cuota mensual de un préstamo. */
data class LoanResult(
    val amount: Double,
    val months: Int,
    val monthlyRate: Double,
    val monthlyPayment: Double,
    val totalPaid: Double,
    val totalInterest: Double,
)

/** Resultado de descuento e IVA, con el precio incluya o no impuesto. */
data class DiscountVatResult(
    val priceIncludesVat: Boolean,
    val baseBeforeDiscount: Double,
    val baseAfterDiscount: Double,
    val discountAmount: Double,
    val vatPercent: Double,
    val vatAmount: Double,
    val total: Double,
)

/** Resultado de margen y retorno sobre el coste. */
data class MarginResult(
    val cost: Double,
    val salePrice: Double,
    val profit: Double,
    val marginPercent: Double?,
    val roiPercent: Double,
)

/**
 * Lógica pura de la calculadora financiera.
 *
 * Todos los valores entran como números libres. Las funciones devuelven null
 * si algún valor no es válido para esa operación. Los aportes se suman al
 * final de cada período; el interés simple no capitaliza, solo suma intereses
 * sobre el capital y los aportes ya hechos.
 */
object FinanceMath {

    const val DEFAULT_VAT_PERCENT = 21.0

    /** Frecuencias de capitalización de los atajos: anual a diaria. */
    val FREQUENCY_OPTIONS: List<Int> = listOf(1, 2, 4, 12, 365)

    /** Tope de períodos para que una simulación nunca bloquee el móvil. */
    const val MAX_PERIODS = 120_000

    private const val MAX_CHART_POINTS = 240

    fun interest(
        kind: InterestKind,
        capital: Double,
        contribution: Double,
        annualRatePercent: Double,
        years: Double,
        frequencyPerYear: Int,
    ): InterestResult? {
        if (!capital.isFinite() || capital < 0.0) return null
        if (!contribution.isFinite() || contribution < 0.0) return null
        if (!annualRatePercent.isFinite() || annualRatePercent < 0.0) return null
        if (!years.isFinite() || years <= 0.0) return null
        if (frequencyPerYear <= 0) return null
        if (capital <= 0.0 && contribution <= 0.0) return null

        val rawPeriods = years * frequencyPerYear
        if (!rawPeriods.isFinite() || rawPeriods > MAX_PERIODS + 0.5) return null
        val periods = rawPeriods.roundToInt()
        if (periods <= 0 || periods > MAX_PERIODS) return null

        val periodRate = annualRatePercent / 100.0 / frequencyPerYear
        if (!periodRate.isFinite() || periodRate < 0.0) return null

        val step = maxOf(1, ceil(periods / MAX_CHART_POINTS.toDouble()).toInt())
        val evolution = mutableListOf(capital)
        var balance = capital
        var simpleInterest = 0.0

        for (period in 1..periods) {
            when (kind) {
                InterestKind.COMPOUND -> {
                    balance = balance * (1.0 + periodRate) + contribution
                }

                InterestKind.SIMPLE -> {
                    val base = capital + contribution * (period - 1)
                    simpleInterest += base * periodRate
                    balance = capital + contribution * period + simpleInterest
                }
            }
            if (!balance.isFinite()) return null
            if (period % step == 0 || period == periods) evolution += balance
        }

        val contributed = capital + contribution * periods
        val total = if (kind == InterestKind.COMPOUND) balance else contributed + simpleInterest
        val interest = total - contributed
        if (!total.isFinite() || !interest.isFinite()) return null
        return InterestResult(
            kind = kind,
            total = total,
            contributed = contributed,
            interest = interest,
            periods = periods,
            periodRate = periodRate,
            evolution = evolution,
        )
    }

    fun loan(amount: Double, annualRatePercent: Double, years: Double): LoanResult? {
        if (!amount.isFinite() || amount <= 0.0) return null
        if (!annualRatePercent.isFinite() || annualRatePercent < 0.0) return null
        if (!years.isFinite() || years <= 0.0) return null

        val rawMonths = years * 12.0
        if (!rawMonths.isFinite() || rawMonths > MAX_PERIODS + 0.5) return null
        val months = rawMonths.roundToInt()
        if (months <= 0 || months > MAX_PERIODS) return null

        val monthlyRate = annualRatePercent / 100.0 / 12.0
        val payment = if (monthlyRate == 0.0) {
            amount / months
        } else {
            val factor = (1.0 + monthlyRate).pow(-months)
            if (!factor.isFinite() || factor >= 1.0) return null
            amount * monthlyRate / (1.0 - factor)
        }
        if (!payment.isFinite() || payment <= 0.0) return null

        val totalPaid = payment * months
        val totalInterest = totalPaid - amount
        if (!totalPaid.isFinite() || !totalInterest.isFinite()) return null
        return LoanResult(
            amount = amount,
            months = months,
            monthlyRate = monthlyRate,
            monthlyPayment = payment,
            totalPaid = totalPaid,
            totalInterest = totalInterest,
        )
    }

    fun discountVat(
        price: Double,
        discountPercent: Double,
        vatPercent: Double,
        priceIncludesVat: Boolean,
    ): DiscountVatResult? {
        if (!price.isFinite() || price <= 0.0) return null
        if (!discountPercent.isFinite() || discountPercent < 0.0 || discountPercent > 100.0) return null
        if (!vatPercent.isFinite() || vatPercent < 0.0 || vatPercent > 100.0) return null

        val discountFactor = 1.0 - discountPercent / 100.0
        val vatFactor = 1.0 + vatPercent / 100.0
        return if (priceIncludesVat) {
            val total = price * discountFactor
            val baseBefore = price / vatFactor
            val baseAfter = total / vatFactor
            val vatAmount = total - baseAfter
            val discountAmount = price - total
            if (!total.isFinite() || !baseBefore.isFinite() || !baseAfter.isFinite()) return null
            DiscountVatResult(
                priceIncludesVat = true,
                baseBeforeDiscount = baseBefore,
                baseAfterDiscount = baseAfter,
                discountAmount = discountAmount,
                vatPercent = vatPercent,
                vatAmount = vatAmount,
                total = total,
            )
        } else {
            val baseAfter = price * discountFactor
            val discountAmount = price - baseAfter
            val vatAmount = baseAfter * vatPercent / 100.0
            val total = baseAfter + vatAmount
            if (!total.isFinite() || !vatAmount.isFinite()) return null
            DiscountVatResult(
                priceIncludesVat = false,
                baseBeforeDiscount = price,
                baseAfterDiscount = baseAfter,
                discountAmount = discountAmount,
                vatPercent = vatPercent,
                vatAmount = vatAmount,
                total = total,
            )
        }
    }

    fun margin(cost: Double, salePrice: Double): MarginResult? {
        if (!cost.isFinite() || cost <= 0.0) return null
        if (!salePrice.isFinite() || salePrice < 0.0) return null
        val profit = salePrice - cost
        val marginPercent = if (salePrice == 0.0) null else profit / salePrice * 100.0
        val roiPercent = profit / cost * 100.0
        if (!profit.isFinite() || !roiPercent.isFinite()) return null
        if (marginPercent != null && !marginPercent.isFinite()) return null
        return MarginResult(
            cost = cost,
            salePrice = salePrice,
            profit = profit,
            marginPercent = marginPercent,
            roiPercent = roiPercent,
        )
    }
}
