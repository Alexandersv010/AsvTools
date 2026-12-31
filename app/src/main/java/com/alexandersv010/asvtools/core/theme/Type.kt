package com.alexandersv010.asvtools.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle

/**
 * Tipografía de AsvTools.
 *
 * Se usan los tamaños y pesos por defecto de Material 3. Las cifras llevan
 * `tnum` (cifras tabulares) para que los contadores y resultados no bailen al
 * cambiar de número.
 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

internal val AsvToolsTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.tabular(),
        displayMedium = base.displayMedium.tabular(),
        displaySmall = base.displaySmall.tabular(),
        headlineLarge = base.headlineLarge.tabular(),
        headlineMedium = base.headlineMedium.tabular(),
        headlineSmall = base.headlineSmall.tabular(),
        titleLarge = base.titleLarge.tabular(),
        titleMedium = base.titleMedium.tabular(),
        titleSmall = base.titleSmall.tabular(),
        labelLarge = base.labelLarge.tabular(),
        labelMedium = base.labelMedium.tabular(),
    )
}
