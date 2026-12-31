package com.alexandersv010.asvtools.feature.calc.statistics

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/** Resumen descriptivo y percentiles habituales. */
data class StatisticsSummary(
    val count: Int,
    val mean: Double,
    val median: Double,
    val min: Double,
    val max: Double,
    val stdDev: Double,
    val p25: Double,
    val p75: Double,
    val p90: Double,
)

/** Regresión lineal y = intercept + slope * x. */
data class LinearRegressionResult(
    val slope: Double,
    val intercept: Double,
    val rSquared: Double,
) {
    fun predict(x: Double): Double = intercept + slope * x
}

/** Regresión polinómica de grado 1 a 3, coeficientes de menor a mayor. */
data class PolynomialRegressionResult(
    val degree: Int,
    val coefficients: List<Double>,
    val rSquared: Double,
) {
    fun predict(x: Double): Double {
        var total = 0.0
        var power = 1.0
        coefficients.forEach { coefficient ->
            total += coefficient * power
            power *= x
        }
        return total
    }
}

/** Barra del histograma: intervalo [start, end) salvo la última, que incluye el máximo. */
data class HistogramBin(
    val start: Double,
    val end: Double,
    val count: Int,
)

data class HistogramResult(
    val min: Double,
    val max: Double,
    val binWidth: Double,
    val bins: List<HistogramBin>,
)

/** Lógica pura de estadística descriptiva, regresiones e histograma. */
object StatisticsMath {

    private val numberRegex = Regex("[-+]?(?:\\d+(?:[.,]\\d+)?|[.,]\\d+)(?:[eE][-+]?\\d+)?")

    /** Acepta números separados por espacios, saltos de línea o punto y coma. */
    fun parseNumbers(text: String): List<Double> {
        if (text.isBlank()) return emptyList()
        return numberRegex.findAll(text.replace(';', ' ')).mapNotNull { match ->
            match.value.replace(',', '.').toDoubleOrNull()
        }.toList()
    }

    /** Pares x, y: uno por línea, o separados por punto y coma, con dos números cada uno. */
    fun parsePairs(text: String): List<Pair<Double, Double>> {
        if (text.isBlank()) return emptyList()
        val rows = text.split('\n', ';').map { row -> row.trim() }.filter { row -> row.isNotEmpty() }
        return rows.mapNotNull { row ->
            val numbers = parseNumbers(row)
            if (numbers.size >= 2) numbers[0] to numbers[1] else null
        }
    }

    /** Percentil con interpolación lineal entre valores ordenados (regla R-7). */
    fun percentile(values: List<Double>, percentile: Double): Double? {
        if (values.isEmpty() || !percentile.isFinite()) return null
        if (percentile < 0.0 || percentile > 100.0) return null
        val sorted = values.sorted()
        if (sorted.size == 1) return sorted[0]
        val position = percentile / 100.0 * (sorted.size - 1)
        val lower = position.toInt()
        val upper = minOf(lower + 1, sorted.lastIndex)
        val fraction = position - lower
        return sorted[lower] + (sorted[upper] - sorted[lower]) * fraction
    }

    fun mean(values: List<Double>): Double? =
        if (values.isEmpty()) null else values.sum() / values.size

    fun standardDeviation(values: List<Double>): Double? {
        val average = mean(values) ?: return null
        val variance = values.sumOf { value -> (value - average).pow(2) } / values.size
        return sqrt(variance)
    }

    fun summarize(values: List<Double>): StatisticsSummary? {
        if (values.isEmpty()) return null
        val clean = values.filter { value -> value.isFinite() }
        if (clean.isEmpty()) return null
        val sorted = clean.sorted()
        return StatisticsSummary(
            count = clean.size,
            mean = mean(clean) ?: return null,
            median = percentile(clean, 50.0) ?: return null,
            min = sorted.first(),
            max = sorted.last(),
            stdDev = standardDeviation(clean) ?: return null,
            p25 = percentile(clean, 25.0) ?: return null,
            p75 = percentile(clean, 75.0) ?: return null,
            p90 = percentile(clean, 90.0) ?: return null,
        )
    }

    fun linearRegression(xs: List<Double>, ys: List<Double>): LinearRegressionResult? {
        if (xs.size != ys.size || xs.size < 2) return null
        val n = xs.size.toDouble()
        val meanX = xs.sum() / n
        val meanY = ys.sum() / n
        var sxx = 0.0
        var sxy = 0.0
        var syy = 0.0
        for (index in xs.indices) {
            val dx = xs[index] - meanX
            val dy = ys[index] - meanY
            sxx += dx * dx
            sxy += dx * dy
            syy += dy * dy
        }
        if (sxx <= 1e-12) return null
        val slope = sxy / sxx
        val intercept = meanY - slope * meanX
        val rSquared = if (syy <= 1e-12) 1.0 else (sxy * sxy) / (sxx * syy)
        return LinearRegressionResult(
            slope = slope,
            intercept = intercept,
            rSquared = rSquared.coerceIn(0.0, 1.0),
        )
    }

    fun polynomialRegression(
        xs: List<Double>,
        ys: List<Double>,
        degree: Int,
    ): PolynomialRegressionResult? {
        if (xs.size != ys.size || degree !in 1..3 || xs.size <= degree) return null
        val size = degree + 1
        val matrix = Array(size) { DoubleArray(size + 1) }
        for (row in 0 until size) {
            for (column in 0 until size) {
                matrix[row][column] = xs.sumOf { x -> x.pow((row + column).toDouble()) }
            }
            matrix[row][size] = xs.indices.sumOf { index -> ys[index] * xs[index].pow(row.toDouble()) }
        }
        val coefficients = solveLinearSystem(matrix) ?: return null
        val meanY = ys.sum() / ys.size
        val total = ys.sumOf { value -> (value - meanY).pow(2) }
        val residual = xs.indices.sumOf { index ->
            var predicted = 0.0
            var power = 1.0
            coefficients.forEach { coefficient ->
                predicted += coefficient * power
                power *= xs[index]
            }
            (ys[index] - predicted).pow(2)
        }
        val rSquared = if (total <= 1e-12) 1.0 else (1.0 - residual / total).coerceIn(0.0, 1.0)
        return PolynomialRegressionResult(degree = degree, coefficients = coefficients.toList(), rSquared = rSquared)
    }

    /** Resuelve un sistema aumentado por eliminación de Gauss con pivote parcial. */
    private fun solveLinearSystem(matrix: Array<DoubleArray>): DoubleArray? {
        val n = matrix.size
        for (column in 0 until n) {
            var pivotRow = column
            var pivotValue = abs(matrix[column][column])
            for (row in column + 1 until n) {
                val value = abs(matrix[row][column])
                if (value > pivotValue) {
                    pivotValue = value
                    pivotRow = row
                }
            }
            if (pivotValue <= 1e-12) return null
            if (pivotRow != column) {
                val temp = matrix[column]
                matrix[column] = matrix[pivotRow]
                matrix[pivotRow] = temp
            }
            val pivot = matrix[column][column]
            for (row in column + 1 until n) {
                val factor = matrix[row][column] / pivot
                if (factor == 0.0) continue
                for (item in column..n) {
                    matrix[row][item] -= factor * matrix[column][item]
                }
            }
        }
        val solution = DoubleArray(n)
        for (row in n - 1 downTo 0) {
            var value = matrix[row][n]
            for (column in row + 1 until n) {
                value -= matrix[row][column] * solution[column]
            }
            solution[row] = value / matrix[row][row]
        }
        return solution
    }

    fun histogram(values: List<Double>, requestedBins: Int): HistogramResult? {
        val clean = values.filter { value -> value.isFinite() }
        if (clean.isEmpty()) return null
        val binsCount = requestedBins.coerceIn(1, 20)
        val min = clean.min()
        val max = clean.max()
        val width = if (max > min) (max - min) / binsCount else 1.0
        val counts = IntArray(binsCount)
        clean.forEach { value ->
            val index = if (max > min) {
                ((value - min) / width).toInt().coerceIn(0, binsCount - 1)
            } else {
                0
            }
            counts[index] += 1
        }
        val bins = (0 until binsCount).map { index ->
            val start = min + index * width
            val end = if (index == binsCount - 1) max else min + (index + 1) * width
            HistogramBin(start = start, end = end, count = counts[index])
        }
        return HistogramResult(min = min, max = max, binWidth = width, bins = bins)
    }
}
