package com.alexandersv010.asvtools.feature.calc

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.ceil

/**
 * Lógica pura de la calculadora multiuso.
 *
 * Nada de esta capa toca Android ni Compose: los composables solo pintan el
 * estado que calcula el ViewModel con estas funciones, y las pruebas JVM las
 * cubren sin emulador.
 */

/** Motivo de un valor que no se puede calcular; la pantalla lo traduce. */
enum class CalcError {
    INVALID_NUMBER,
    MUST_BE_POSITIVE,
    MUST_BE_NON_NEGATIVE,
    DIVISOR_ZERO,
    INVALID_PEOPLE,
    PERCENT_OUT_OF_RANGE,
    BELOW_ABSOLUTE_ZERO,
}

/** Acepta coma o punto decimal y rechaza texto vacío, NaN e infinito. */
fun parseNumber(raw: String): Double? {
    val text = raw
        .trim()
        .replace("\u00A0", "")
        .replace(" ", "")
        .replace(',', '.')
    if (text.isEmpty()) return null
    val value = text.toDoubleOrNull() ?: return null
    return value.takeIf { it.isFinite() }
}

fun parseCount(raw: String): Int? = raw.trim().toIntOrNull()

/**
 * Deja solo dígitos, un signo menos al principio y un separador decimal.
 * Así el teclado no puede escribir valores imposibles.
 */
fun sanitizeDecimalInput(raw: String): String {
    val builder = StringBuilder()
    var hasSeparator = false
    raw.forEach { char ->
        when {
            char.isDigit() -> builder.append(char)
            char == '-' && builder.isEmpty() -> builder.append(char)
            (char == ',' || char == '.') && !hasSeparator -> {
                builder.append(char)
                hasSeparator = true
            }
        }
    }
    return builder.toString()
}

/** Número corto para resultados: hasta [maxDecimals] decimales y coma española. */
fun formatNumber(value: Double, maxDecimals: Int = 4): String {
    if (!value.isFinite()) return "—"
    val rounded = BigDecimal.valueOf(value)
        .setScale(maxDecimals, RoundingMode.HALF_UP)
        .stripTrailingZeros()
    return rounded.toPlainString().replace('.', ',')
}

/** Importes con dos decimales fijos. */
fun formatMoney(value: Double): String {
    if (!value.isFinite()) return "—"
    return BigDecimal.valueOf(value)
        .setScale(2, RoundingMode.HALF_UP)
        .toPlainString()
        .replace('.', ',')
}

fun formatPercent(value: Double, maxDecimals: Int = 2): String =
    formatNumber(value, maxDecimals) + " %"

/** Variación con signo explícito cuando es positiva. */
fun formatSignedPercent(value: Double, maxDecimals: Int = 2): String {
    val prefix = if (value > 0) "+" else ""
    return prefix + formatPercent(value, maxDecimals)
}

// --- Propina y cuenta -------------------------------------------------------

data class TipBreakdown(
    val amount: Double,
    val tip: Double,
    val total: Double,
    val perPerson: Double,
    val people: Int,
    val roundedUp: Boolean,
)

/**
 * Propina, total y parte por persona.
 *
 * Sin redondeo, la propina es exacta. Con redondeo hacia arriba, cada persona
 * paga céntimos enteros y el total (y la propina) se ajustan a esa cantidad,
 * para que la suma de las partes cuadre con el total.
 */
fun tipBreakdown(
    amount: Double,
    percent: Double,
    people: Int,
    roundUp: Boolean,
): TipBreakdown {
    require(amount > 0) { "El importe debe ser mayor que cero." }
    require(percent >= 0) { "La propina no puede ser negativa." }
    require(people >= 1) { "Hace falta al menos una persona." }

    val exactTip = amount * percent / 100.0
    val exactTotal = amount + exactTip
    if (!roundUp) {
        return TipBreakdown(
            amount = amount,
            tip = exactTip,
            total = exactTotal,
            perPerson = exactTotal / people,
            people = people,
            roundedUp = false,
        )
    }

    val perPerson = ceil(exactTotal / people)
    val total = perPerson * people
    return TipBreakdown(
        amount = amount,
        tip = total - amount,
        total = total,
        perPerson = perPerson,
        people = people,
        roundedUp = true,
    )
}

// --- Porcentajes ------------------------------------------------------------

/** X % de Y. */
fun percentOf(percent: Double, value: Double): Double = value * percent / 100.0

/** Qué porcentaje es [part] de [whole]. */
fun whatPercent(part: Double, whole: Double): Double? =
    if (whole == 0.0) null else part / whole * 100.0

/** Variación porcentual de [from] a [to]; usa el valor absoluto como base. */
fun percentChange(from: Double, to: Double): Double? =
    if (from == 0.0) null else (to - from) / abs(from) * 100.0

/** IVA opcional: sin IVA, un tipo porcentual o un importe escrito a mano. */
sealed interface Vat {
    data object None : Vat
    data class Rate(val percent: Double) : Vat
    data class Amount(val value: Double) : Vat
}

fun vatAmount(base: Double, vat: Vat): Double = when (vat) {
    Vat.None -> 0.0
    is Vat.Rate -> base * vat.percent / 100.0
    is Vat.Amount -> vat.value
}

data class PriceResult(
    val finalPrice: Double,
    val adjustment: Double,
    val tax: Double?,
)

/** Precio con descuento, ahorro e IVA opcional sobre el precio rebajado. */
fun discount(price: Double, percent: Double, vat: Vat): PriceResult {
    require(price > 0) { "El precio debe ser mayor que cero." }
    require(percent in 0.0..100.0) { "El descuento debe estar entre 0 y 100 %." }
    val reduced = price * (1.0 - percent / 100.0)
    val tax = vatAmount(reduced, vat)
    return PriceResult(
        finalPrice = reduced + tax,
        adjustment = price - reduced,
        tax = tax.takeIf { vat != Vat.None },
    )
}

/** Precio con aumento e IVA opcional sobre el precio aumentado. */
fun increase(price: Double, percent: Double, vat: Vat): PriceResult {
    require(price > 0) { "El precio debe ser mayor que cero." }
    require(percent >= 0) { "El aumento no puede ser negativo." }
    val raised = price * (1.0 + percent / 100.0)
    val tax = vatAmount(raised, vat)
    return PriceResult(
        finalPrice = raised + tax,
        adjustment = raised - price,
        tax = tax.takeIf { vat != Vat.None },
    )
}

// --- Regla de tres ----------------------------------------------------------

/** A es a B como C es a X: X = B · C / A. */
fun ruleOfThree(a: Double, b: Double, c: Double): Double? =
    if (a == 0.0) null else b * c / a

/** A es a B como X es a C: X = A · C / B. */
fun inverseRuleOfThree(a: Double, b: Double, c: Double): Double? =
    if (b == 0.0) null else a * c / b

// --- Unidades ---------------------------------------------------------------

/** Unidad con su símbolo visible y su factor hacia la unidad base. */
interface UnitDef {
    val symbol: String
    val factor: Double
}

enum class LengthUnit(override val symbol: String, override val factor: Double) : UnitDef {
    MM("mm", 0.001),
    CM("cm", 0.01),
    M("m", 1.0),
    KM("km", 1000.0),
    IN("in", 0.0254),
    FT("ft", 0.3048),
    YD("yd", 0.9144),
    MI("mi", 1609.344),
}

enum class MassUnit(override val symbol: String, override val factor: Double) : UnitDef {
    G("g", 1.0),
    KG("kg", 1000.0),
    T("t", 1_000_000.0),
    OZ("oz", 28.349523125),
    LB("lb", 453.59237),
}

enum class TemperatureUnit(override val symbol: String) : UnitDef {
    CELSIUS("°C"),
    FAHRENHEIT("°F"),
    KELVIN("K"),
    ;

    override val factor: Double get() = 1.0

    fun toCelsius(value: Double): Double = when (this) {
        CELSIUS -> value
        FAHRENHEIT -> (value - 32.0) * 5.0 / 9.0
        KELVIN -> value - 273.15
    }

    fun fromCelsius(celsius: Double): Double = when (this) {
        CELSIUS -> celsius
        FAHRENHEIT -> celsius * 9.0 / 5.0 + 32.0
        KELVIN -> celsius + 273.15
    }
}

enum class Data1024Unit(override val symbol: String, override val factor: Double) : UnitDef {
    B("B", 1.0),
    KB("KB", 1024.0),
    MB("MB", 1024.0 * 1024.0),
    GB("GB", 1024.0 * 1024.0 * 1024.0),
    TB("TB", 1024.0 * 1024.0 * 1024.0 * 1024.0),
}

enum class Data1000Unit(override val symbol: String, override val factor: Double) : UnitDef {
    B("B", 1.0),
    KB("KB", 1000.0),
    MB("MB", 1000.0 * 1000.0),
    GB("GB", 1000.0 * 1000.0 * 1000.0),
    TB("TB", 1000.0 * 1000.0 * 1000.0 * 1000.0),
}

enum class AreaUnit(override val symbol: String, override val factor: Double) : UnitDef {
    M2("m²", 1.0),
    HA("ha", 10_000.0),
    KM2("km²", 1_000_000.0),
    FT2("ft²", 0.09290304),
    ACRE("acre", 4046.8564224),
}

enum class VolumeUnit(override val symbol: String, override val factor: Double) : UnitDef {
    ML("ml", 0.001),
    L("l", 1.0),
    M3("m³", 1000.0),
    GAL_US("gal US", 3.785411784),
    GAL_UK("gal UK", 4.54609),
}

enum class SpeedUnit(override val symbol: String, override val factor: Double) : UnitDef {
    KMH("km/h", 1000.0 / 3600.0),
    MS("m/s", 1.0),
    MPH("mph", 0.44704),
    KNOT("kn", 1852.0 / 3600.0),
}

enum class TimeUnit(override val symbol: String, override val factor: Double) : UnitDef {
    S("s", 1.0),
    MIN("min", 60.0),
    H("h", 3600.0),
    DAY("día", 86_400.0),
}

/** Categoría del selector de unidades con su lista de unidades. */
enum class UnitCategory(val units: List<UnitDef>) {
    LENGTH(LengthUnit.entries),
    MASS(MassUnit.entries),
    TEMPERATURE(TemperatureUnit.entries),
    DATA_1024(Data1024Unit.entries),
    DATA_1000(Data1000Unit.entries),
    AREA(AreaUnit.entries),
    VOLUME(VolumeUnit.entries),
    SPEED(SpeedUnit.entries),
    TIME(TimeUnit.entries),
    ;

    /** Base binaria o decimal de los datos; null en las demás categorías. */
    val dataBase: Int?
        get() = when (this) {
            DATA_1024 -> 1024
            DATA_1000 -> 1000
            else -> null
        }

    fun unitFor(symbol: String): UnitDef =
        units.firstOrNull { it.symbol == symbol } ?: units.first()
}

/**
 * Convierte [value] entre dos unidades de la misma categoría.
 *
 * La temperatura usa su fórmula real (no un factor). Devuelve null si la
 * temperatura queda por debajo del cero absoluto.
 */
fun convert(
    category: UnitCategory,
    value: Double,
    from: UnitDef,
    to: UnitDef,
): Double? {
    if (category == UnitCategory.TEMPERATURE) {
        val fromUnit = from as? TemperatureUnit ?: return null
        val toUnit = to as? TemperatureUnit ?: return null
        val celsius = fromUnit.toCelsius(value)
        if (celsius < -273.15) return null
        return toUnit.fromCelsius(celsius)
    }
    if (from !in category.units || to !in category.units) return null
    return value * from.factor / to.factor
}
