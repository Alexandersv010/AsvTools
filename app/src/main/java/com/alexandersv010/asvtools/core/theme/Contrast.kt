package com.alexandersv010.asvtools.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

/** Relación de contraste WCAG entre dos colores opacos (de 1 a 21). */
fun contrastRatio(foreground: Color, background: Color): Float {
    val light = max(foreground.luminance(), background.luminance())
    val dark = min(foreground.luminance(), background.luminance())
    return (light + 0.05f) / (dark + 0.05f)
}

/**
 * Elige el color de texto con más contraste de la paleta activa para un fondo
 * que no es un rol del tema (acentos, muestras de color, fondos forzados).
 * Solo usa tokens: los extremos claro y oscuro del tema y los roles de texto.
 */
fun readableOn(background: Color, scheme: ColorScheme, theme: ThemeMode): Color {
    val candidates = listOf(
        onColorDark(theme),
        onColorLight(theme),
        scheme.onPrimary,
        scheme.onSurface,
        scheme.inverseSurface,
    )
    return candidates.maxByOrNull { candidate -> contrastRatio(candidate, background) }
        ?: scheme.onSurface
}

/** Versión composable de [readableOn] con los tokens del tema activo. */
@Composable
fun onColor(background: Color): Color =
    readableOn(background, MaterialTheme.colorScheme, LocalAppTheme.current)
