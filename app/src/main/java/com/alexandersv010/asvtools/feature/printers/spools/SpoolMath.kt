package com.alexandersv010.asvtools.feature.printers.spools

import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import java.time.DateTimeException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Temperaturas recomendadas de una bobina para la etiqueta OpenSpool. */
data class SpoolTemperatures(
    val nozzleMinC: Int,
    val nozzleMaxC: Int,
    val bedMinC: Int,
    val bedMaxC: Int,
)

/**
 * Cuentas puras de las bobinas de filamento.
 *
 * Sin Android para poder probarlas en la JVM: porcentaje restante, consumo
 * manual, normalización de color y fecha de compra, y temperaturas por
 * material.
 */
object SpoolMath {

    const val MIN_GRAMS = 0.0
    const val MAX_GRAMS = 100_000.0
    const val MAX_PRICE = 100_000.0

    /** Porcentaje que queda de la bobina, entre 0 y 100. */
    fun remainingPercent(remainingGrams: Double, initialGrams: Double): Double {
        if (initialGrams <= 0.0 || remainingGrams <= 0.0) return 0.0
        return (remainingGrams / initialGrams * 100.0).coerceIn(0.0, 100.0)
    }

    /** Gramos que quedan tras restar un consumo; nunca baja de cero. */
    fun afterConsumption(remainingGrams: Double, consumedGrams: Double): Double {
        if (remainingGrams <= 0.0) return 0.0
        if (consumedGrams <= 0.0) return remainingGrams
        return (remainingGrams - consumedGrams).coerceAtLeast(0.0)
    }

    /** Número decimal con coma o punto; null si no es un número válido. */
    fun parseNumber(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { value -> value.isFinite() }

    /**
     * Color a seis dígitos hexadecimales en mayúsculas y sin `#`.
     *
     * Acepta `#RRGGBB`, `RRGGBB` y la forma corta `#RGB`. Devuelve null si no
     * es un color válido.
     */
    fun normalizeColorHex(raw: String): String? {
        val clean = raw.trim().removePrefix("#").trim()
        val expanded = when (clean.length) {
            3 -> clean.map { char -> "$char$char" }.joinToString("")
            6 -> clean
            else -> return null
        }
        if (!expanded.all { char -> char.isDigit() || char.lowercaseChar() in 'a'..'f' }) return null
        return expanded.uppercase(Locale.US)
    }

    /** Color ARGB opaco a partir de un hexadecimal de seis dígitos. */
    fun colorArgb(hex: String): Long? {
        val clean = normalizeColorHex(hex) ?: return null
        val rgb = clean.toLongOrNull(16) ?: return null
        return 0xFF000000L or rgb
    }

    /**
     * Fecha de compra como `AAAA-MM-DD`.
     *
     * Vacío devuelve cadena vacía (fecha opcional). Acepta también `DD/MM/AAAA`
     * y `DD-MM-AAAA`. Devuelve null si no es una fecha real.
     */
    fun normalizePurchaseDate(raw: String): String? {
        val clean = raw.trim()
        if (clean.isEmpty()) return ""
        val iso = runCatching {
            LocalDate.parse(clean, DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull()
        if (iso != null) return iso.toString()

        val parts = clean.split('/', '-', '.').map { part -> part.trim() }
        if (parts.size != 3) return null
        val day = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val year = parts[2].toIntOrNull() ?: return null
        if (year < 1900 || year > 2200) return null
        return try {
            LocalDate.of(year, month, day).format(DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (_: DateTimeException) {
            null
        }
    }

    /** Temperaturas típicas de boquilla y cama para cada material. */
    fun defaultTemps(material: FilamentMaterial): SpoolTemperatures = when (material) {
        FilamentMaterial.PLA -> SpoolTemperatures(190, 220, 50, 60)
        FilamentMaterial.PETG -> SpoolTemperatures(220, 250, 70, 80)
        FilamentMaterial.ABS -> SpoolTemperatures(230, 260, 90, 110)
        FilamentMaterial.TPU -> SpoolTemperatures(200, 230, 40, 60)
        FilamentMaterial.ASA -> SpoolTemperatures(240, 260, 90, 110)
        FilamentMaterial.NYLON -> SpoolTemperatures(240, 270, 70, 80)
        FilamentMaterial.PC -> SpoolTemperatures(260, 290, 90, 110)
        FilamentMaterial.HIPS -> SpoolTemperatures(220, 250, 90, 100)
    }

    /** Etiqueta corta de gramos, por ejemplo «842,5 g». */
    fun formatGrams(grams: Double): String =
        String.format(Locale("es", "ES"), "%.1f g", grams)

    /** Porcentaje corto, por ejemplo «84 %». */
    fun formatPercent(percent: Double): String =
        String.format(Locale("es", "ES"), "%.0f %%", percent)
}
