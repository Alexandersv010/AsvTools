package com.alexandersv010.asvtools.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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

/**
 * Acento sobrio por sección.
 *
 * Un solo color por sección, con variante para claro y oscuro. Se usa en el
 * icono y en el filete de la cabecera, nunca como fondo de tarjetas.
 */
@Composable
fun sectionAccent(id: ToolId): Color {
    val dark = isSystemInDarkTheme()
    return when (id) {
        ToolId.NETWORK_TOOLS -> if (dark) Color(0xFF8FC7EE) else Color(0xFF1D5F86)
        ToolId.NFC -> if (dark) Color(0xFFC7B8EA) else Color(0xFF584780)
        ToolId.CODES -> if (dark) Color(0xFF7CCFD3) else Color(0xFF00696D)
        ToolId.TEXT_TOOLS -> if (dark) Color(0xFFB7C9DA) else Color(0xFF44586A)
        ToolId.BLUETOOTH -> if (dark) Color(0xFF9DB6F0) else Color(0xFF2F4C8C)
        ToolId.COMPASS -> if (dark) Color(0xFFE5C48A) else Color(0xFF755A1B)
        ToolId.IMAGES_PRIVACY -> if (dark) Color(0xFFBFB9E8) else Color(0xFF4F477E)
        ToolId.CALC_MEASURE -> if (dark) Color(0xFF8FD0B5) else Color(0xFF1E6047)
        ToolId.MAPS_GPS -> if (dark) Color(0xFF9EC99E) else Color(0xFF3B613B)
        ToolId.SENSORS -> if (dark) Color(0xFFE3B39A) else Color(0xFF7A4529)
        ToolId.AUDIO -> if (dark) Color(0xFFD9B6D9) else Color(0xFF6D3F6D)
        ToolId.SYSTEM -> if (dark) Color(0xFFC8BE8E) else Color(0xFF5E551E)
        ToolId.DOCUMENTS -> if (dark) Color(0xFFB2C7D9) else Color(0xFF36566E)
        ToolId.DEVICE -> if (dark) Color(0xFF9FC5C0) else Color(0xFF2D5B55)
        ToolId.CLIENTS -> if (dark) Color(0xFFD8BCA8) else Color(0xFF6B4A33)
        ToolId.HEALTH -> if (dark) Color(0xFFA8D5B5) else Color(0xFF2F5D3F)
        ToolId.SECURITY -> if (dark) Color(0xFFE6A9A9) else Color(0xFF7A2E2E)
        ToolId.UTILITIES -> if (dark) Color(0xFFC3C8D6) else Color(0xFF3F4757)
        ToolId.PRINTERS -> if (dark) Color(0xFFE3B5C7) else Color(0xFF7A3E55)
        ToolId.STLS -> if (dark) Color(0xFF9CCFE0) else Color(0xFF2D5F73)
    }
}
