package com.alexandersv010.asvtools.feature.calc.statistics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatisticsMathTest {

    @Test
    fun `percentiles con interpolacion lineal`() {
        val data = (1..10).map { it.toDouble() }
        assertEquals(5.5, StatisticsMath.percentile(data, 50.0)!!, 1e-6)
        assertEquals(3.25, StatisticsMath.percentile(data, 25.0)!!, 1e-6)
        assertEquals(9.1, StatisticsMath.percentile(data, 90.0)!!, 1e-6)
        assertEquals(1.0, StatisticsMath.percentile(data, 0.0)!!, 1e-6)
        assertEquals(10.0, StatisticsMath.percentile(data, 100.0)!!, 1e-6)
        assertNull(StatisticsMath.percentile(data, 120.0))
        assertNull(StatisticsMath.percentile(emptyList(), 50.0))
    }

    @Test
    fun `resumen descriptivo`() {
        val summary = StatisticsMath.summarize(listOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))
        assertNotNull(summary)
        assertEquals(8, summary!!.count)
        assertEquals(5.0, summary.mean, 1e-6)
        assertEquals(4.5, summary.median, 1e-6)
        assertEquals(2.0, summary.min, 1e-6)
        assertEquals(9.0, summary.max, 1e-6)
        assertEquals(2.0, summary.stdDev, 1e-6)
    }

    @Test
    fun `regresion lineal exacta`() {
        val xs = listOf(0.0, 1.0, 2.0, 3.0)
        val ys = xs.map { x -> 2.0 + 3.0 * x }
        val result = StatisticsMath.linearRegression(xs, ys)
        assertNotNull(result)
        assertEquals(3.0, result!!.slope, 1e-9)
        assertEquals(2.0, result.intercept, 1e-9)
        assertEquals(1.0, result.rSquared, 1e-9)
        assertEquals(11.0, result.predict(3.0), 1e-9)
        assertNull(StatisticsMath.linearRegression(listOf(1.0), listOf(1.0)))
        assertNull(StatisticsMath.linearRegression(listOf(1.0, 1.0), listOf(2.0, 3.0)))
    }

    @Test
    fun `regresion polinomica de grado dos exacta`() {
        val xs = listOf(-2.0, -1.0, 0.0, 1.0, 2.0, 3.0)
        val ys = xs.map { x -> 2.0 + 3.0 * x + 4.0 * x * x }
        val result = StatisticsMath.polynomialRegression(xs, ys, 2)
        assertNotNull(result)
        assertEquals(2, result!!.degree)
        assertEquals(2.0, result.coefficients[0], 1e-6)
        assertEquals(3.0, result.coefficients[1], 1e-6)
        assertEquals(4.0, result.coefficients[2], 1e-6)
        assertEquals(1.0, result.rSquared, 1e-9)
        assertEquals(9.0, result.predict(1.0), 1e-6)
    }

    @Test
    fun `regresion polinomica rechaza grados y datos invalidos`() {
        assertNull(StatisticsMath.polynomialRegression(listOf(1.0, 2.0), listOf(1.0, 2.0), 2))
        assertNull(StatisticsMath.polynomialRegression(listOf(1.0, 2.0, 3.0), listOf(1.0, 2.0, 3.0), 4))
    }

    @Test
    fun `histograma reparte los datos y conserva el total`() {
        val result = StatisticsMath.histogram(listOf(1.0, 2.0, 2.0, 3.0, 4.0, 5.0), 3)
        assertNotNull(result)
        assertEquals(6, result!!.bins.sumOf { it.count })
        assertEquals(3, result.bins.size)
        assertEquals(1.0, result.min, 0.0)
        assertEquals(5.0, result.max, 0.0)
        assertEquals(5.0, result.bins.last().end, 0.0)
        assertTrue(result.bins.zipWithNext().all { (a, b) -> a.end == b.start })
        val equal = StatisticsMath.histogram(listOf(3.0, 3.0, 3.0), 4)
        assertEquals(3, equal!!.bins.sumOf { it.count })
    }

    @Test
    fun `lee numeros pegados o escritos`() {
        assertEquals(listOf(1.0, 2.5, 3.0), StatisticsMath.parseNumbers("1; 2,5\n3"))
        assertEquals(listOf(1.2, 3.4), StatisticsMath.parseNumbers("1.2 3.4"))
        assertTrue(StatisticsMath.parseNumbers("   ").isEmpty())
    }

    @Test
    fun `lee pares para la regresion`() {
        val pairs = StatisticsMath.parsePairs("1, 2\n2, 4\n3, 6")
        assertEquals(listOf(1.0 to 2.0, 2.0 to 4.0, 3.0 to 6.0), pairs)
        assertEquals(2, StatisticsMath.parsePairs("0 1; 1 3").size)
        assertTrue(StatisticsMath.parsePairs("solo texto").isEmpty())
    }
}
