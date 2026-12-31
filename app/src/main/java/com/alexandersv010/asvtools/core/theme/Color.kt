package com.alexandersv010.asvtools.core.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Paletas de los tres temas de AsvTools. Los roles de Material 3 se definen a
// mano (sin color dinámico) para que cada tema tenga su propia identidad:
// Luz (claro), Cristal (oscuro translúcido) y Sereno (oscuro sin tarjetas).

/** Esquema de colores de Luz: fondo suave y tarjetas blancas. */
internal val LuzColors = lightColorScheme(
    primary = Color(0xFF2A5FE1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF0B2A6F),
    inversePrimary = Color(0xFFA9C2FF),
    secondary = Color(0xFF52627A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7EDF7),
    onSecondaryContainer = Color(0xFF1A2940),
    tertiary = Color(0xFF0C7668),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC9F1EA),
    onTertiaryContainer = Color(0xFF063B34),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE1DE),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF3F5FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEEF1F7),
    onSurfaceVariant = Color(0xFF5B6A7F),
    surfaceTint = Color(0xFF2A5FE1),
    inverseSurface = Color(0xFF0F172A),
    inverseOnSurface = Color(0xFFF1F5F9),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFE7EBF3),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFEEF1F6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF8FAFD),
    surfaceContainerHigh = Color(0xFFEEF2F8),
    surfaceContainerHighest = Color(0xFFE7EBF3),
)

/** Esquema de colores de Cristal: oscuro con fondo azul y tarjetas translúcidas. */
internal val CristalColors = darkColorScheme(
    primary = Color(0xFF8FB0FF),
    onPrimary = Color(0xFF0B1A42),
    primaryContainer = Color(0xFF22345C),
    onPrimaryContainer = Color(0xFFDCE7FF),
    inversePrimary = Color(0xFF456AC0),
    secondary = Color(0xFFA7B4C8),
    onSecondary = Color(0xFF1A2332),
    secondaryContainer = Color(0xFF243044),
    onSecondaryContainer = Color(0xFFDCE4F2),
    tertiary = Color(0xFF5FD3C4),
    onTertiary = Color(0xFF04322D),
    tertiaryContainer = Color(0xFF163F3C),
    onTertiaryContainer = Color(0xFFC9F5EF),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF4A0A08),
    errorContainer = Color(0xFF5C1A17),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E131D),
    onBackground = Color(0xFFEEF2F8),
    surface = Color(0xFF161C26),
    onSurface = Color(0xFFEEF2F8),
    surfaceVariant = Color(0xFF1E2735),
    onSurfaceVariant = Color(0xFF909CAF),
    surfaceTint = Color(0xFF5B8CFF),
    inverseSurface = Color(0xFFEEF2F8),
    inverseOnSurface = Color(0xFF1A2230),
    outline = Color(0xFF4A566A),
    outlineVariant = Color(0xFF2A3647),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF1C2534),
    surfaceDim = Color(0xFF0B0F17),
    surfaceContainerLowest = Color(0xFF0B0F17),
    // 90 % opaco: deja pasar un poco de la luz de color del fondo.
    surfaceContainerLow = Color(0xE6161C26),
    surfaceContainer = Color(0xFF1A2230),
    surfaceContainerHigh = Color(0xFF202A3A),
    surfaceContainerHighest = Color(0xFF273346),
)

/** Esquema de colores de Sereno: oscuro plano con un solo acento azul. */
internal val SerenoColors = darkColorScheme(
    primary = Color(0xFF7C9CFF),
    onPrimary = Color(0xFF0B1A42),
    primaryContainer = Color(0xFF202C4A),
    onPrimaryContainer = Color(0xFFDCE5FF),
    inversePrimary = Color(0xFF4B69CA),
    secondary = Color(0xFF8B95A5),
    onSecondary = Color(0xFF141A24),
    secondaryContainer = Color(0xFF1C2430),
    onSecondaryContainer = Color(0xFFD7DEE8),
    tertiary = Color(0xFF6FC7B2),
    onTertiary = Color(0xFF052F28),
    tertiaryContainer = Color(0xFF173D36),
    onTertiaryContainer = Color(0xFFC9F1E7),
    error = Color(0xFFF08A82),
    onError = Color(0xFF440A08),
    errorContainer = Color(0xFF531B18),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0C0F13),
    onBackground = Color(0xFFF2F5F9),
    surface = Color(0xFF0C0F13),
    onSurface = Color(0xFFF2F5F9),
    surfaceVariant = Color(0xFF141A22),
    onSurfaceVariant = Color(0xFF8B95A5),
    surfaceTint = Color(0xFF7C9CFF),
    inverseSurface = Color(0xFFF2F5F9),
    inverseOnSurface = Color(0xFF141A22),
    outline = Color(0xFF3A4350),
    outlineVariant = Color(0xFF1E2532),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF171E28),
    surfaceDim = Color(0xFF090C10),
    surfaceContainerLowest = Color(0xFF090C10),
    surfaceContainerLow = Color(0xFF11161D),
    surfaceContainer = Color(0xFF121820),
    surfaceContainerHigh = Color(0xFF171E28),
    surfaceContainerHighest = Color(0xFF1C2430),
)

/**
 * Extremos de texto para fondos ajenos al esquema (acentos, muestras, mapas).
 * Son tokens del tema: casi negro y casi blanco, con el mismo matiz que el tema.
 */
internal fun onColorDark(theme: ThemeMode): Color = when (theme) {
    ThemeMode.LUZ -> Color(0xFF000000)
    ThemeMode.CRISTAL -> Color(0xFF000000)
    ThemeMode.SERENO -> Color(0xFF000000)
}

internal fun onColorLight(theme: ThemeMode): Color = when (theme) {
    ThemeMode.LUZ -> Color(0xFFFFFFFF)
    ThemeMode.CRISTAL -> Color(0xFFFFFFFF)
    ThemeMode.SERENO -> Color(0xFFFFFFFF)
}

/** Colores resumidos de cada tema para la miniatura del selector de Ajustes. */
data class ThemePreviewColors(
    val background: Color,
    val card: Color,
    val outline: Color,
    val text: Color,
    val secondary: Color,
    val accent: Color,
)

/** Miniatura de colores de un tema, sin depender de la composición actual. */
fun themePreviewColors(theme: ThemeMode): ThemePreviewColors = when (theme) {
    ThemeMode.LUZ -> ThemePreviewColors(
        background = Color(0xFFF3F5FA),
        card = Color(0xFFFFFFFF),
        outline = Color(0xFFE7EBF3),
        text = Color(0xFF0F172A),
        secondary = Color(0xFF5B6A7F),
        accent = Color(0xFF2A5FE1),
    )

    ThemeMode.CRISTAL -> ThemePreviewColors(
        background = Color(0xFF0E131D),
        card = Color(0xFF161C26),
        outline = Color(0xFF2A3647),
        text = Color(0xFFEEF2F8),
        secondary = Color(0xFF909CAF),
        accent = Color(0xFF5B8CFF),
    )

    ThemeMode.SERENO -> ThemePreviewColors(
        background = Color(0xFF0C0F13),
        card = Color(0xFF0C0F13),
        outline = Color(0xFF1E2532),
        text = Color(0xFFF2F5F9),
        secondary = Color(0xFF8B95A5),
        accent = Color(0xFF7C9CFF),
    )
}
