package com.alexandersv010.asvtools.feature.calc.finance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Calculadora financiera: casos conocidos, límites y validaciones. */
class FinanceMathTest {

    private fun assertNear(expected: Double, actual: Double, delta: Double = 1e-4) {
        assertEquals(expected, actual, delta)
    }

    @Test
    fun `interes compuesto anual simple con capital inicial`() {
        val result = FinanceMath.interest(
            kind = InterestKind.COMPOUND,
            capital = 1_000.0,
            contribution = 0.0,
            annualRatePercent = 10.0,
            years = 1.0,
            frequencyPerYear = 1,
        )!!
        assertNear(1_100.0, result.total)
        assertNear(100.0, result.interest)
        assertNear(1_000.0, result.contributed)
        assertEquals(1, result.periods)
        assertEquals(listOf(1_000.0, 1_100.0), result.evolution)
    }

    @Test
    fun `interes compuesto mensual capitaliza doce veces al ano`() {
        val result = FinanceMath.interest(
            kind = InterestKind.COMPOUND,
            capital = 1_000.0,
            contribution = 0.0,
            annualRatePercent = 10.0,
            years = 1.0,
            frequencyPerYear = 12,
        )!!
        assertNear(1_104.713067, result.total, 1e-6)
        assertNear(104.713067, result.interest, 1e-6)
        assertEquals(12, result.periods)
        assertNear(0.10 / 12.0, result.periodRate, 1e-12)
        assertEquals(13, result.evolution.size)
    }

    @Test
    fun `interes compuesto con aportes al final de cada periodo`() {
        val withoutInterest = FinanceMath.interest(
            kind = InterestKind.COMPOUND,
            capital = 1_000.0,
            contribution = 100.0,
            annualRatePercent = 0.0,
            years = 1.0,
            frequencyPerYear = 12,
        )!!
        assertNear(2_200.0, withoutInterest.total)
        assertNear(2_200.0, withoutInterest.contributed)
        assertNear(0.0, withoutInterest.interest)

        val withInterest = FinanceMath.interest(
            kind = InterestKind.COMPOUND,
            capital = 1_000.0,
            contribution = 100.0,
            annualRatePercent = 12.0,
            years = 1.0,
            frequencyPerYear = 12,
        )!!
        // 1000·1,01^12 + 100·((1,01^12 − 1) / 0,01)
        assertNear(2_395.0753, withInterest.total, 1e-4)
        assertNear(2_200.0, withInterest.contributed)
        assertNear(195.0753, withInterest.interest, 1e-4)
    }

    @Test
    fun `interes simple no capitaliza y suma intereses sobre el capital`() {
        val result = FinanceMath.interest(
            kind = InterestKind.SIMPLE,
            capital = 1_000.0,
            contribution = 0.0,
            annualRatePercent = 10.0,
            years = 2.0,
            frequencyPerYear = 12,
        )!!
        assertNear(1_200.0, result.total)
        assertNear(200.0, result.interest)
        assertNear(1_000.0, result.contributed)
        assertEquals(24, result.periods)
    }

    @Test
    fun `interes simple con aportes calcula intereses solo desde que entran`() {
        val result = FinanceMath.interest(
            kind = InterestKind.SIMPLE,
            capital = 0.0,
            contribution = 100.0,
            annualRatePercent = 12.0,
            years = 1.0,
            frequencyPerYear = 12,
        )!!
        // 100·0,01·(0+1+…+11) = 66
        assertNear(1_266.0, result.total)
        assertNear(66.0, result.interest)
        assertNear(1_200.0, result.contributed)
    }

    @Test
    fun `interes rechaza valores no validos y limita los periodos`() {
        assertNull(FinanceMath.interest(InterestKind.COMPOUND, 0.0, 0.0, 5.0, 1.0, 12))
        assertNull(FinanceMath.interest(InterestKind.COMPOUND, -1.0, 0.0, 5.0, 1.0, 12))
        assertNull(FinanceMath.interest(InterestKind.COMPOUND, 100.0, -1.0, 5.0, 1.0, 12))
        assertNull(FinanceMath.interest(InterestKind.COMPOUND, 100.0, 0.0, -5.0, 1.0, 12))
        assertNull(FinanceMath.interest(InterestKind.COMPOUND, 100.0, 0.0, 5.0, 0.0, 12))
        assertNull(FinanceMath.interest(InterestKind.COMPOUND, 100.0, 0.0, 5.0, 1.0, 0))
        assertNull(FinanceMath.interest(InterestKind.COMPOUND, 100.0, 0.0, 5.0, 10_000.0, 365))
        assertNull(FinanceMath.interest(InterestKind.SIMPLE, 100.0, 0.0, Double.NaN, 1.0, 12))
    }

    @Test
    fun `la evolucion se muestrea en simulaciones largas sin perder inicio ni final`() {
        val result = FinanceMath.interest(
            kind = InterestKind.COMPOUND,
            capital = 500.0,
            contribution = 25.0,
            annualRatePercent = 4.0,
            years = 20.0,
            frequencyPerYear = 12,
        )!!
        assertEquals(240, result.periods)
        assertEquals(500.0, result.evolution.first(), 1e-9)
        assertEquals(result.total, result.evolution.last(), 1e-9)

        val long = FinanceMath.interest(
            kind = InterestKind.COMPOUND,
            capital = 500.0,
            contribution = 0.0,
            annualRatePercent = 4.0,
            years = 10.0,
            frequencyPerYear = 365,
        )!!
        assertTrue(long.evolution.size in 2..241)
        assertEquals(500.0, long.evolution.first(), 1e-9)
        assertEquals(long.total, long.evolution.last(), 1e-9)
    }

    @Test
    fun `cuota de prestamo con interes y sin interes`() {
        val loan = FinanceMath.loan(12_000.0, 6.0, 1.0)!!
        assertEquals(12, loan.months)
        assertNear(0.005, loan.monthlyRate, 1e-12)
        // 12000·0,005 / (1 − 1,005^−12) = 1032,80
        assertNear(1_032.80, loan.monthlyPayment, 0.01)
        assertNear(12_393.57, loan.totalPaid, 0.01)
        assertNear(393.57, loan.totalInterest, 0.01)

        val zero = FinanceMath.loan(1_200.0, 0.0, 1.0)!!
        assertNear(100.0, zero.monthlyPayment, 1e-9)
        assertNear(1_200.0, zero.totalPaid, 1e-9)
        assertNear(0.0, zero.totalInterest, 1e-9)

        val twoYears = FinanceMath.loan(5_000.0, 5.0, 2.0)!!
        assertEquals(24, twoYears.months)
    }

    @Test
    fun `prestamo rechaza importes y plazos no validos`() {
        assertNull(FinanceMath.loan(0.0, 5.0, 1.0))
        assertNull(FinanceMath.loan(-100.0, 5.0, 1.0))
        assertNull(FinanceMath.loan(1_000.0, -1.0, 1.0))
        assertNull(FinanceMath.loan(1_000.0, 5.0, 0.0))
        assertNull(FinanceMath.loan(1_000.0, 5.0, 20_000.0))
        assertNull(FinanceMath.loan(Double.NaN, 5.0, 1.0))
    }

    @Test
    fun `descuento e iva con precio sin impuesto`() {
        val result = FinanceMath.discountVat(
            price = 100.0,
            discountPercent = 10.0,
            vatPercent = 21.0,
            priceIncludesVat = false,
        )!!
        assertNear(100.0, result.baseBeforeDiscount)
        assertNear(90.0, result.baseAfterDiscount)
        assertNear(10.0, result.discountAmount)
        assertNear(18.9, result.vatAmount)
        assertNear(108.9, result.total)
        assertEquals(21.0, FinanceMath.DEFAULT_VAT_PERCENT, 0.0)
    }

    @Test
    fun `descuento e iva con precio que ya incluye impuesto`() {
        val noDiscount = FinanceMath.discountVat(
            price = 121.0,
            discountPercent = 0.0,
            vatPercent = 21.0,
            priceIncludesVat = true,
        )!!
        assertNear(100.0, noDiscount.baseAfterDiscount)
        assertNear(21.0, noDiscount.vatAmount)
        assertNear(121.0, noDiscount.total)
        assertNear(0.0, noDiscount.discountAmount)

        val withDiscount = FinanceMath.discountVat(
            price = 121.0,
            discountPercent = 10.0,
            vatPercent = 21.0,
            priceIncludesVat = true,
        )!!
        assertNear(108.9, withDiscount.total)
        assertNear(90.0, withDiscount.baseAfterDiscount)
        assertNear(18.9, withDiscount.vatAmount)
        assertNear(12.1, withDiscount.discountAmount)
        assertNear(100.0, withDiscount.baseBeforeDiscount)

        assertNull(FinanceMath.discountVat(0.0, 0.0, 21.0, false))
        assertNull(FinanceMath.discountVat(100.0, 101.0, 21.0, false))
        assertNull(FinanceMath.discountVat(100.0, -1.0, 21.0, false))
        assertNull(FinanceMath.discountVat(100.0, 0.0, -1.0, false))
    }

    @Test
    fun `margen y roi con beneficio y con perdida`() {
        val good = FinanceMath.margin(cost = 100.0, salePrice = 150.0)!!
        assertNear(50.0, good.profit)
        assertNear(33.333333, good.marginPercent!!, 1e-4)
        assertNear(50.0, good.roiPercent)

        val loss = FinanceMath.margin(cost = 100.0, salePrice = 80.0)!!
        assertNear(-20.0, loss.profit)
        assertNear(-25.0, loss.marginPercent!!)
        assertNear(-20.0, loss.roiPercent)

        val zeroSale = FinanceMath.margin(cost = 100.0, salePrice = 0.0)!!
        assertNear(-100.0, zeroSale.profit)
        assertNull(zeroSale.marginPercent)
        assertNear(-100.0, zeroSale.roiPercent)

        assertNotNull(FinanceMath.margin(1.0, 1.0))
        assertNull(FinanceMath.margin(0.0, 100.0))
        assertNull(FinanceMath.margin(-1.0, 100.0))
        assertNull(FinanceMath.margin(100.0, -1.0))
        assertNull(FinanceMath.margin(100.0, Double.POSITIVE_INFINITY))
    }
}
