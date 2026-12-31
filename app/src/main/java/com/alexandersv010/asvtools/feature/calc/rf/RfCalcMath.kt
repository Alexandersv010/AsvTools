package com.alexandersv010.asvtools.feature.calc.rf

import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

/** Calculadoras disponibles en la pantalla de RF y electrónica. */
enum class RfCalcMode {
    WAVELENGTH,
    FSPL,
    DBM_MW,
    DIVIDER,
    LED,
}

/** Campo del que sale la última conversión entre dBm y mW. */
enum class RfDbmMwSource {
    MW,
    DBM,
}

/** Fila de resultado con su etiqueta y su valor ya formateado. */
data class RfCalcRow(
    val label: String,
    val value: String,
)

/** Resultado con la fórmula, las filas principales y los pasos. */
data class RfCalcResult(
    val formula: String,
    val rows: List<RfCalcRow>,
    val steps: List<String>,
)

/** Longitud de onda y sus fracciones de media y cuarto de onda, en metros. */
data class WavelengthResult(
    val frequencyMhz: Double,
    val wavelengthM: Double,
) {
    val halfM: Double get() = wavelengthM / 2.0
    val quarterM: Double get() = wavelengthM / 4.0
}

/** Pérdida en espacio libre en decibelios y sus dos términos. */
data class FsplResult(
    val frequencyMhz: Double,
    val distanceKm: Double,
    val fsplDb: Double,
    val distanceTermDb: Double,
    val frequencyTermDb: Double,
    val constantDb: Double,
)

/** Divisor de tensión con dos resistencias. */
data class DividerResult(
    val voltageIn: Double,
    val r1: Double,
    val r2: Double,
    val voltageOut: Double,
    val currentA: Double,
    val totalResistance: Double,
)

/** Resistencia serie para un LED y la potencia que disipa. */
data class LedResistorResult(
    val supplyV: Double,
    val forwardV: Double,
    val currentA: Double,
    val dropV: Double,
    val resistanceOhm: Double,
    val resistorPowerW: Double,
)

/**
 * Lógica pura de las calculadoras de RF y electrónica.
 *
 * Todas las entradas son números libres: la pantalla no impone listas. Las
 * funciones devuelven null si el valor no es válido para esa fórmula.
 */
object RfCalcMath {

    const val SPEED_OF_LIGHT = 299_792_458.0

    /** Constante de la FSPL cuando la distancia va en km y la frecuencia en MHz. */
    const val FSPL_CONSTANT_DB = 32.4478

    /** Acepta coma o punto decimal y rechaza textos vacíos, NaN e infinitos. */
    fun parseNumber(raw: String): Double? {
        val clean = raw.trim().replace(',', '.')
        if (clean.isEmpty()) return null
        val value = clean.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() }
    }

    // --- Números -------------------------------------------------------------

    /** Número fijo con coma decimal: `formatFixed(1.8, 2)` devuelve `1,80`. */
    fun formatFixed(value: Double, decimals: Int): String {
        if (!value.isFinite()) return "—"
        return String.format(Locale.US, "%.${decimals}f", value).replace('.', ',')
    }

    /** Número con coma decimal y sin ceros sobrantes al final. */
    fun formatShorter(value: Double, decimals: Int): String {
        if (!value.isFinite()) return "—"
        val text = String.format(Locale.US, "%.${decimals}f", value)
        val trimmed = if (text.contains('.')) text.trimEnd('0').trimEnd('.') else text
        return trimmed.replace('.', ',')
    }

    fun formatLength(meters: Double): String = when {
        meters >= 1000.0 -> formatShorter(meters / 1000.0, 3) + " km"
        meters >= 1.0 -> formatShorter(meters, 3) + " m"
        meters >= 0.01 -> formatShorter(meters * 100.0, 2) + " cm"
        meters >= 0.00001 -> formatShorter(meters * 1000.0, 2) + " mm"
        else -> formatShorter(meters * 1_000_000.0, 2) + " µm"
    }

    fun formatPowerMw(mw: Double): String = when {
        mw >= 1000.0 -> formatShorter(mw / 1000.0, 3) + " W"
        mw >= 1.0 -> formatShorter(mw, 2) + " mW"
        mw >= 0.001 -> formatShorter(mw, 4) + " mW"
        mw >= 0.000001 -> formatShorter(mw * 1000.0, 2) + " µW"
        else -> formatShorter(mw * 1_000_000.0, 2) + " nW"
    }

    fun formatOhm(ohms: Double): String = when {
        ohms >= 1_000_000.0 -> formatShorter(ohms / 1_000_000.0, 2) + " MΩ"
        ohms >= 1_000.0 -> formatShorter(ohms / 1_000.0, 2) + " kΩ"
        else -> formatShorter(ohms, 1) + " Ω"
    }

    fun formatCurrentA(amperes: Double): String =
        if (amperes >= 1.0) {
            formatShorter(amperes, 3) + " A"
        } else {
            formatShorter(amperes * 1000.0, 3) + " mA"
        }

    // --- Cálculos ------------------------------------------------------------

    fun wavelength(frequencyMhz: Double): WavelengthResult? {
        if (!frequencyMhz.isFinite() || frequencyMhz <= 0.0) return null
        val meters = SPEED_OF_LIGHT / (frequencyMhz * 1_000_000.0)
        if (!meters.isFinite() || meters <= 0.0) return null
        return WavelengthResult(frequencyMhz = frequencyMhz, wavelengthM = meters)
    }

    fun fspl(frequencyMhz: Double, distanceKm: Double): FsplResult? {
        if (!frequencyMhz.isFinite() || frequencyMhz <= 0.0) return null
        if (!distanceKm.isFinite() || distanceKm <= 0.0) return null
        val distanceTerm = 20.0 * log10(distanceKm)
        val frequencyTerm = 20.0 * log10(frequencyMhz)
        val fspl = distanceTerm + frequencyTerm + FSPL_CONSTANT_DB
        if (!fspl.isFinite()) return null
        return FsplResult(
            frequencyMhz = frequencyMhz,
            distanceKm = distanceKm,
            fsplDb = fspl,
            distanceTermDb = distanceTerm,
            frequencyTermDb = frequencyTerm,
            constantDb = FSPL_CONSTANT_DB,
        )
    }

    fun mwToDbm(powerMw: Double): Double? {
        if (!powerMw.isFinite() || powerMw <= 0.0) return null
        return (10.0 * log10(powerMw)).takeIf { value -> value.isFinite() }
    }

    fun dbmToMw(powerDbm: Double): Double? {
        if (!powerDbm.isFinite()) return null
        val mw = 10.0.pow(powerDbm / 10.0)
        return mw.takeIf { value -> value.isFinite() && value > 0.0 }
    }

    fun voltageDivider(voltageIn: Double, r1: Double, r2: Double): DividerResult? {
        if (!voltageIn.isFinite() || voltageIn < 0.0) return null
        if (!r1.isFinite() || r1 <= 0.0) return null
        if (!r2.isFinite() || r2 < 0.0) return null
        val total = r1 + r2
        if (!total.isFinite() || total <= 0.0) return null
        val current = voltageIn / total
        val out = current * r2
        if (!current.isFinite() || !out.isFinite()) return null
        return DividerResult(
            voltageIn = voltageIn,
            r1 = r1,
            r2 = r2,
            voltageOut = out,
            currentA = current,
            totalResistance = total,
        )
    }

    fun ledResistor(supplyV: Double, forwardV: Double, currentA: Double): LedResistorResult? {
        if (!supplyV.isFinite() || supplyV <= 0.0) return null
        if (!forwardV.isFinite() || forwardV < 0.0) return null
        if (!currentA.isFinite() || currentA <= 0.0) return null
        val drop = supplyV - forwardV
        if (drop <= 0.0) return null
        val resistance = drop / currentA
        val power = drop * currentA
        if (!resistance.isFinite() || !power.isFinite()) return null
        return LedResistorResult(
            supplyV = supplyV,
            forwardV = forwardV,
            currentA = currentA,
            dropV = drop,
            resistanceOhm = resistance,
            resistorPowerW = power,
        )
    }

    // --- Resultados con fórmula y pasos --------------------------------------

    private const val DBM_MW_FORMULA =
        "P(dBm) = 10·log10(P(mW))  ·  P(mW) = 10^(P(dBm)/10)"

    fun wavelengthResult(frequencyMhz: Double): RfCalcResult? {
        val calc = wavelength(frequencyMhz) ?: return null
        val frequencyHz = calc.frequencyMhz * 1_000_000.0
        return RfCalcResult(
            formula = "λ = c / f  ·  c = 299 792 458 m/s",
            rows = listOf(
                RfCalcRow("Longitud de onda (λ)", formatLength(calc.wavelengthM)),
                RfCalcRow("Media onda (λ/2)", formatLength(calc.halfM)),
                RfCalcRow("Cuarto de onda (λ/4)", formatLength(calc.quarterM)),
            ),
            steps = listOf(
                "f = ${formatShorter(calc.frequencyMhz, 6)} MHz = ${formatShorter(frequencyHz, 2)} Hz",
                "λ = c / f = 299 792 458 / ${formatShorter(frequencyHz, 2)} = ${formatLength(calc.wavelengthM)}",
                "λ/2 = ${formatLength(calc.halfM)}  ·  λ/4 = ${formatLength(calc.quarterM)}",
            ),
        )
    }

    fun fsplResult(frequencyMhz: Double, distanceKm: Double): RfCalcResult? {
        val calc = fspl(frequencyMhz, distanceKm) ?: return null
        return RfCalcResult(
            formula = "FSPL (dB) = 20·log10(d) + 20·log10(f) + 32,4478  ·  d en km, f en MHz",
            rows = listOf(
                RfCalcRow("Pérdida en espacio libre", formatFixed(calc.fsplDb, 2) + " dB"),
            ),
            steps = listOf(
                "20·log10(d) = 20·log10(${formatShorter(calc.distanceKm, 4)}) = ${formatFixed(calc.distanceTermDb, 2)} dB",
                "20·log10(f) = 20·log10(${formatShorter(calc.frequencyMhz, 4)}) = ${formatFixed(calc.frequencyTermDb, 2)} dB",
                "FSPL = ${formatFixed(calc.distanceTermDb, 2)} + ${formatFixed(calc.frequencyTermDb, 2)} + 32,4478 = ${formatFixed(calc.fsplDb, 2)} dB",
            ),
        )
    }

    fun dbmMwResultFromMw(powerMw: Double): RfCalcResult? {
        val dbm = mwToDbm(powerMw) ?: return null
        return RfCalcResult(
            formula = DBM_MW_FORMULA,
            rows = listOf(
                RfCalcRow("Potencia", formatPowerMw(powerMw)),
                RfCalcRow("En dBm", formatShorter(dbm, 2) + " dBm"),
            ),
            steps = listOf(
                "P(dBm) = 10·log10(${formatShorter(powerMw, 4)}) = ${formatShorter(dbm, 2)} dBm",
                "P(mW) = 10^(${formatShorter(dbm, 2)}/10) = ${formatPowerMw(powerMw)}",
            ),
        )
    }

    fun dbmMwResultFromDbm(powerDbm: Double): RfCalcResult? {
        val mw = dbmToMw(powerDbm) ?: return null
        return RfCalcResult(
            formula = DBM_MW_FORMULA,
            rows = listOf(
                RfCalcRow("Potencia", formatPowerMw(mw)),
                RfCalcRow("En dBm", formatShorter(powerDbm, 2) + " dBm"),
            ),
            steps = listOf(
                "P(mW) = 10^(${formatShorter(powerDbm, 2)}/10) = ${formatPowerMw(mw)}",
                "P(dBm) = 10·log10(${formatShorter(mw, 4)}) = ${formatShorter(powerDbm, 2)} dBm",
            ),
        )
    }

    fun dividerResult(voltageIn: Double, r1: Double, r2: Double): RfCalcResult? {
        val calc = voltageDivider(voltageIn, r1, r2) ?: return null
        return RfCalcResult(
            formula = "Vout = Vin · R2 / (R1 + R2)",
            rows = listOf(
                RfCalcRow("Resistencia total", formatOhm(calc.totalResistance)),
                RfCalcRow("Corriente", formatCurrentA(calc.currentA)),
                RfCalcRow("Tensión de salida", formatShorter(calc.voltageOut, 3) + " V"),
            ),
            steps = listOf(
                "Rtotal = R1 + R2 = ${formatOhm(calc.r1)} + ${formatOhm(calc.r2)} = ${formatOhm(calc.totalResistance)}",
                "I = Vin / Rtotal = ${formatShorter(calc.voltageIn, 3)} / ${formatOhm(calc.totalResistance)} = ${formatCurrentA(calc.currentA)}",
                "Vout = I · R2 = ${formatCurrentA(calc.currentA)} · ${formatOhm(calc.r2)} = ${formatShorter(calc.voltageOut, 3)} V",
            ),
        )
    }

    fun ledResult(supplyV: Double, forwardV: Double, currentA: Double): RfCalcResult? {
        val calc = ledResistor(supplyV, forwardV, currentA) ?: return null
        val powerMw = calc.resistorPowerW * 1000.0
        return RfCalcResult(
            formula = "R = (V − Vf) / I",
            rows = listOf(
                RfCalcRow("Caída de tensión", formatShorter(calc.dropV, 3) + " V"),
                RfCalcRow("Resistencia", formatOhm(calc.resistanceOhm)),
                RfCalcRow("Potencia de la resistencia", formatShorter(powerMw, 2) + " mW"),
            ),
            steps = listOf(
                "ΔV = V − Vf = ${formatShorter(calc.supplyV, 3)} − ${formatShorter(calc.forwardV, 3)} = ${formatShorter(calc.dropV, 3)} V",
                "R = ΔV / I = ${formatShorter(calc.dropV, 3)} / ${formatShorter(calc.currentA, 4)} = ${formatOhm(calc.resistanceOhm)}",
                "P = ΔV · I = ${formatShorter(calc.dropV, 3)} · ${formatShorter(calc.currentA, 4)} = ${formatShorter(powerMw, 2)} mW",
            ),
        )
    }
}
