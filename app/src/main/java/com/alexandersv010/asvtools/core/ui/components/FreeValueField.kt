package com.alexandersv010.asvtools.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType

/** Reglas puras para los campos de valor libre, comprobables en JVM. */
object FreeValueRules {

    /** Entero escrito a mano dentro de un rango cerrado. */
    fun parseInteger(raw: String, min: Int, max: Int): Int? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val value = text.toIntOrNull() ?: return null
        return value.takeIf { it in min..max }
    }

    /** Número con coma o punto decimal dentro de un rango cerrado. */
    fun parseDecimal(raw: String, min: Double, max: Double): Double? {
        val text = raw.trim().replace(',', '.')
        if (text.isEmpty()) return null
        val value = text.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() && it in min..max }
    }

    /** Color #RRGGBB (o RRGGBB) como ARGB opaco; null si no tiene ese formato. */
    fun parseHexColor(raw: String): Long? {
        val text = raw.trim().removePrefix("#")
        if (text.length != 6) return null
        if (text.any { char -> char !in "0123456789abcdefABCDEF" }) return null
        return 0xFF000000L or text.toLong(16)
    }
}

/** Campo de texto reutilizable para ampliar una lista de atajos con un valor libre. */
@Composable
fun FreeValueField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    errorText: String?,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Number,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        isError = errorText != null,
        supportingText = errorText?.let { text -> { Text(text = text) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
    )
}
