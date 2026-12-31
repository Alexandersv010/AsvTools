package com.alexandersv010.asvtools.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.core.tools.ToolId

/** Escala de espaciado única de la app. */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
}

/** Radios suaves y consistentes. */
object Radius {
    val small = 12.dp
    val medium = 16.dp
    val group = 20.dp
    val large = 24.dp
}

/** Duraciones cortas: nada retrasa el toque. */
object Motion {
    const val FAST = 150
    const val NORMAL = 200
    const val SLOW = 220
}

/** Tema visual activo; lo fija [AsvToolsTheme]. */
val LocalAppTheme = staticCompositionLocalOf { ThemeMode.CRISTAL }

/** Tema visual activo como atajo de composición. */
@Composable
fun currentAppTheme(): ThemeMode = LocalAppTheme.current

/** Mezcla un acento sobre la superficie de tarjeta del tema activo. */
@Composable
fun accentSurface(accent: Color, fraction: Float): Color =
    lerp(MaterialTheme.colorScheme.surfaceContainerLow, accent, fraction)

/**
 * Acento de sección según el tema.
 *
 * En Luz los tonos son oscuros para que el acento se lea como texto sobre
 * cualquier superficie clara (mínimo 4,5:1). En Cristal y Sereno son tonos
 * pastel legibles sobre las superficies oscuras. Se usa en iconos, etiquetas
 * y detalles; nunca como color de texto sobre un fondo claro en tema oscuro.
 */
internal fun accentFor(theme: ThemeMode, id: ToolId): Color = when (theme) {
    ThemeMode.LUZ -> luzAccent(id)
    ThemeMode.CRISTAL -> cristalAccent(id)
    ThemeMode.SERENO -> serenoAccent(id)
}

/** Acento sobrio por sección, adaptado al tema activo. */
@Composable
fun sectionAccent(id: ToolId): Color = accentFor(LocalAppTheme.current, id)

/**
 * Color de aviso legible sobre las superficies de cada tema.
 * En Luz es ocre oscuro; en Cristal y Sereno, ámbar suave.
 */
internal fun warningFor(theme: ThemeMode): Color = when (theme) {
    ThemeMode.LUZ -> Color(0xFF8A5300)
    ThemeMode.CRISTAL -> Color(0xFFF3C969)
    ThemeMode.SERENO -> Color(0xFFE8C170)
}

/** Color de aviso legible sobre las superficies del tema activo. */
@Composable
fun warningColor(): Color = warningFor(LocalAppTheme.current)

private fun luzAccent(id: ToolId): Color = when (id) {
    ToolId.NETWORK_TOOLS -> Color(0xFF2A5FE1)
    ToolId.NFC -> Color(0xFF5B3FC4)
    ToolId.CODES -> Color(0xFF0B7571)
    ToolId.TEXT_TOOLS -> Color(0xFF6958C8)
    ToolId.BLUETOOTH -> Color(0xFF3B5BDB)
    ToolId.COMPASS -> Color(0xFF8F5F18)
    ToolId.IMAGES_PRIVACY -> Color(0xFF8A46CB)
    ToolId.CALC_MEASURE -> Color(0xFF27774A)
    ToolId.MAPS_GPS -> Color(0xFF14793A)
    ToolId.SENSORS -> Color(0xFFAB4D1D)
    ToolId.AUDIO -> Color(0xFFB83280)
    ToolId.SYSTEM -> Color(0xFF965B07)
    ToolId.DOCUMENTS -> Color(0xFF0369A1)
    ToolId.DEVICE -> Color(0xFF0F766E)
    ToolId.CLIENTS -> Color(0xFF97593E)
    ToolId.HEALTH -> Color(0xFFB2434E)
    ToolId.SECURITY -> Color(0xFFC43030)
    ToolId.UTILITIES -> Color(0xFF4B5563)
    ToolId.PRINTERS -> Color(0xFF0B7668)
    ToolId.STLS -> Color(0xFFB43A77)
}

private fun cristalAccent(id: ToolId): Color = when (id) {
    ToolId.NETWORK_TOOLS -> Color(0xFF7FA9FF)
    ToolId.NFC -> Color(0xFFC7B8EA)
    ToolId.CODES -> Color(0xFF5ED3D9)
    ToolId.TEXT_TOOLS -> Color(0xFFA99BFF)
    ToolId.BLUETOOTH -> Color(0xFF9DB6F0)
    ToolId.COMPASS -> Color(0xFFE5C48A)
    ToolId.IMAGES_PRIVACY -> Color(0xFFBFB9E8)
    ToolId.CALC_MEASURE -> Color(0xFF8FD0B5)
    ToolId.MAPS_GPS -> Color(0xFF9EC99E)
    ToolId.SENSORS -> Color(0xFFE3B39A)
    ToolId.AUDIO -> Color(0xFFD9B6D9)
    ToolId.SYSTEM -> Color(0xFFE0C77A)
    ToolId.DOCUMENTS -> Color(0xFFB2C7D9)
    ToolId.DEVICE -> Color(0xFF9FC5C0)
    ToolId.CLIENTS -> Color(0xFFD8BCA8)
    ToolId.HEALTH -> Color(0xFFF0A0A0)
    ToolId.SECURITY -> Color(0xFFF2A6A6)
    ToolId.UTILITIES -> Color(0xFFC3C8D6)
    ToolId.PRINTERS -> Color(0xFF7FD9C4)
    ToolId.STLS -> Color(0xFFF0A0C0)
}

private fun serenoAccent(id: ToolId): Color = when (id) {
    ToolId.NETWORK_TOOLS -> Color(0xFF7C9CFF)
    ToolId.NFC -> Color(0xFFB7A8EE)
    ToolId.CODES -> Color(0xFF63C7CE)
    ToolId.TEXT_TOOLS -> Color(0xFF9C8CF0)
    ToolId.BLUETOOTH -> Color(0xFF8EA6E8)
    ToolId.COMPASS -> Color(0xFFD9B77A)
    ToolId.IMAGES_PRIVACY -> Color(0xFFA8A2E8)
    ToolId.CALC_MEASURE -> Color(0xFF7FC7A8)
    ToolId.MAPS_GPS -> Color(0xFF86BE8A)
    ToolId.SENSORS -> Color(0xFFD9A98E)
    ToolId.AUDIO -> Color(0xFFCFA6CF)
    ToolId.SYSTEM -> Color(0xFFCDBB7E)
    ToolId.DOCUMENTS -> Color(0xFF9FC0D6)
    ToolId.DEVICE -> Color(0xFF8CC0BA)
    ToolId.CLIENTS -> Color(0xFFCFAF9A)
    ToolId.HEALTH -> Color(0xFFE08A92)
    ToolId.SECURITY -> Color(0xFFE59A9A)
    ToolId.UTILITIES -> Color(0xFFB4BCCB)
    ToolId.PRINTERS -> Color(0xFF6FC7B2)
    ToolId.STLS -> Color(0xFFD98AB0)
}
