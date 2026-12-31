package com.alexandersv010.asvtools.core.theme

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/**
 * Tema de AsvTools.
 *
 * Aplica uno de los tres temas guardados en Ajustes ([ThemeMode]): Luz,
 * Cristal o Sereno. Cada uno trae su esquema de color, sus formas, su fondo
 * (con una luz de color tenue en Cristal) y su acento de sección. También
 * ajusta los iconos de las barras de estado y navegación para que se lean
 * sobre el fondo, sin reiniciar la actividad al cambiar.
 */
@Composable
fun AsvToolsTheme(
    themeMode: ThemeMode = ThemeMode.DEFAULT,
    content: @Composable () -> Unit,
) {
    val darkTheme = themeMode.isDark
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            // Mantiene legibles los iconos del sistema al cambiar de tema dentro de la app.
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val colors = when (themeMode) {
        ThemeMode.LUZ -> LuzColors
        ThemeMode.CRISTAL -> CristalColors
        ThemeMode.SERENO -> SerenoColors
    }
    val shapes = if (themeMode == ThemeMode.SERENO) SerenoShapes else AsvShapes

    CompositionLocalProvider(LocalAppTheme provides themeMode) {
        MaterialTheme(
            colorScheme = colors,
            typography = AsvToolsTypography,
            shapes = shapes,
        ) {
            // MaterialTheme no define el color de contenido: sin esto, cualquier
            // Text sin color explícito hereda el negro por defecto de Compose y
            // queda ilegible en Cristal y Sereno.
            CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
                AsvThemeBackdrop(theme = themeMode, content = content)
            }
        }
    }
}

/** Fondo de la app: color base y, en Cristal, una luz de color muy difuminada. */
@Composable
private fun AsvThemeBackdrop(
    theme: ThemeMode,
    content: @Composable () -> Unit,
) {
    val base = when (theme) {
        ThemeMode.LUZ -> Color(0xFFF3F5FA)
        ThemeMode.CRISTAL -> Color(0xFF0E131D)
        ThemeMode.SERENO -> Color(0xFF0C0F13)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(base)
            .drawBehind {
                if (theme != ThemeMode.CRISTAL) return@drawBehind
                // Luz azul tenue arriba a la izquierda; nada de desenfoques caros.
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x385B8CFF),
                            Color(0x165B8CFF),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.02f),
                        radius = size.width * 1.05f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x1F2E9E8A),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.95f, size.height * 0.95f),
                        radius = size.width * 0.9f,
                    ),
                )
            },
    ) {
        content()
    }
}

/** Radios del hub aplicados a todos los componentes Material 3. */
private val AsvShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.small),
    small = RoundedCornerShape(Radius.small),
    medium = RoundedCornerShape(Radius.medium),
    large = RoundedCornerShape(Radius.large),
    extraLarge = RoundedCornerShape(Radius.group),
)

/** Sereno usa esquinas un poco más contenidas, sin cajas grandes. */
private val SerenoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(Radius.group),
)
