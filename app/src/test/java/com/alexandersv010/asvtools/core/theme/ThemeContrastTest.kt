package com.alexandersv010.asvtools.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.alexandersv010.asvtools.core.tools.ToolId
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Contraste de los tokens de tema y barrido de colores de texto fijos. */
class ThemeContrastTest {

    private val cases = listOf(
        Triple("Luz", LuzColors, ThemeMode.LUZ),
        Triple("Cristal", CristalColors, ThemeMode.CRISTAL),
        Triple("Sereno", SerenoColors, ThemeMode.SERENO),
    )

    private fun surfaces(scheme: ColorScheme): List<Pair<String, Color>> = listOf(
        "background" to scheme.background,
        "surface" to scheme.surface,
        "surfaceVariant" to scheme.surfaceVariant,
        "surfaceContainerLowest" to scheme.surfaceContainerLowest,
        "surfaceContainerLow" to scheme.surfaceContainerLow,
        "surfaceContainer" to scheme.surfaceContainer,
        "surfaceContainerHigh" to scheme.surfaceContainerHigh,
        "surfaceContainerHighest" to scheme.surfaceContainerHighest,
    )

    @Test
    fun `los tokens de texto llegan a 4 5 en los tres temas`() {
        cases.forEach { (name, scheme, _) ->
            val foregrounds = mapOf(
                "onSurface" to scheme.onSurface,
                "onBackground" to scheme.onBackground,
                "onSurfaceVariant" to scheme.onSurfaceVariant,
                "primary" to scheme.primary,
                "secondary" to scheme.secondary,
                "tertiary" to scheme.tertiary,
                "error" to scheme.error,
            )
            surfaces(scheme).forEach { (surfaceName, surface) ->
                foregrounds.forEach { (fgName, fg) ->
                    val ratio = contrastRatio(fg, surface)
                    assertTrue(
                        "$name: $fgName sobre $surfaceName = $ratio",
                        ratio >= 4.5f,
                    )
                }
            }
            val pairs = listOf(
                "onPrimary/primary" to (scheme.onPrimary to scheme.primary),
                "onSecondary/secondary" to (scheme.onSecondary to scheme.secondary),
                "onTertiary/tertiary" to (scheme.onTertiary to scheme.tertiary),
                "onError/error" to (scheme.onError to scheme.error),
                "onPrimaryContainer/primaryContainer" to
                    (scheme.onPrimaryContainer to scheme.primaryContainer),
                "onSecondaryContainer/secondaryContainer" to
                    (scheme.onSecondaryContainer to scheme.secondaryContainer),
                "onTertiaryContainer/tertiaryContainer" to
                    (scheme.onTertiaryContainer to scheme.tertiaryContainer),
                "onErrorContainer/errorContainer" to
                    (scheme.onErrorContainer to scheme.errorContainer),
                "inverseOnSurface/inverseSurface" to
                    (scheme.inverseOnSurface to scheme.inverseSurface),
                "inversePrimary/inverseSurface" to
                    (scheme.inversePrimary to scheme.inverseSurface),
            )
            pairs.forEach { (pairName, colors) ->
                val ratio = contrastRatio(colors.first, colors.second)
                assertTrue("$name: $pairName = $ratio", ratio >= 4.5f)
            }
        }
    }

    @Test
    fun `los acentos de seccion y el aviso se leen en los tres temas`() {
        cases.forEach { (name, scheme, theme) ->
            val backgrounds = surfaces(scheme)
            ToolId.entries.forEach { id ->
                val accent = accentFor(theme, id)
                backgrounds.forEach { (bgName, bg) ->
                    val ratio = contrastRatio(accent, bg)
                    assertTrue("$name: acento $id sobre $bgName = $ratio", ratio >= 4.5f)
                }
            }
            val warning = warningFor(theme)
            backgrounds.forEach { (bgName, bg) ->
                val ratio = contrastRatio(warning, bg)
                assertTrue("$name: aviso sobre $bgName = $ratio", ratio >= 4.5f)
            }
        }
    }

    @Test
    fun `el texto sobre fondos ajenos al esquema usa tokens y contrasta`() {
        val backgrounds = listOf(
            Color.White,
            Color.Black,
            Color(0xFFFF0000),
            Color(0xFF00FF00),
            Color(0xFF0000FF),
            Color(0xFFFFFF00),
            Color(0xFF4CAF50),
            Color(0xFFFFC107),
            Color(0xFFFF9800),
            Color(0xFFE53935),
            Color(0xFF777777),
        )
        cases.forEach { (name, scheme, theme) ->
            val allowed = setOf(
                onColorDark(theme),
                onColorLight(theme),
                scheme.onPrimary,
                scheme.onSurface,
                scheme.inverseSurface,
            )
            backgrounds.forEach { background ->
                val ink = readableOn(background, scheme, theme)
                assertTrue("$name: el texto no es un token", ink in allowed)
                val ratio = contrastRatio(ink, background)
                assertTrue("$name: $ink sobre $background = $ratio", ratio >= 4.5f)
            }
        }
    }

    @Test
    fun `el texto de la interfaz no usa colores fijos oscuros fuera de tokens`() {
        val root = projectRoot()
        val sources = File(root, "src/main/java/com/alexandersv010/asvtools")
        val forbiddenDarkText = Regex(
            """(Color\.(Black|DarkGray)|\bColor\(\s*0xFF(?:0[0-9A-Fa-f]{6}|1[0-9A-Fa-f]{6}|2[0-9A-Fa-f]{6}|3[0-9A-Fa-f]{6})\s*\))""",
        )
        val offenders = mutableListOf<String>()
        sources.walkTopDown()
            .filter { file -> file.isFile && file.extension == "kt" }
            .filterNot { file -> file.relativeTo(sources).path.startsWith("core/theme/") }
            .forEach { file ->
                val text = file.readText()
                val rel = file.relativeTo(sources).path
                Regex("""\b(Text|BasicText)\s*\(""").findAll(text).forEach { match ->
                    val block = callBlock(text, match.range.last)
                    val colorExpr = Regex("""\bcolor\s*=\s*([^\n]+)""")
                        .find(block)?.groupValues?.get(1)?.trim() ?: return@forEach
                    val direct = colorExpr.replace(Regex("""onColor\([^)]*\)"""), "")
                    if (forbiddenDarkText.containsMatchIn(direct)) {
                        offenders += "$rel: $colorExpr"
                    }
                }
                if (rel == "core/ui/components/AsvPanel.kt" &&
                    Regex("""Color\.(Black|DarkGray)|Color\(\s*0xFF""").containsMatchIn(text)
                ) {
                    offenders += "$rel: color fijo en el panel"
                }
            }
        assertTrue(
            "Colores de texto fijos fuera de tokens:\n" + offenders.joinToString("\n"),
            offenders.isEmpty(),
        )
    }

    @Test
    fun `la tipografia y el tema no arrastran colores oscuros fijos`() {
        val styles = listOf(
            "displayLarge" to AsvToolsTypography.displayLarge,
            "displayMedium" to AsvToolsTypography.displayMedium,
            "displaySmall" to AsvToolsTypography.displaySmall,
            "headlineLarge" to AsvToolsTypography.headlineLarge,
            "headlineMedium" to AsvToolsTypography.headlineMedium,
            "headlineSmall" to AsvToolsTypography.headlineSmall,
            "titleLarge" to AsvToolsTypography.titleLarge,
            "titleMedium" to AsvToolsTypography.titleMedium,
            "titleSmall" to AsvToolsTypography.titleSmall,
            "bodyLarge" to AsvToolsTypography.bodyLarge,
            "bodyMedium" to AsvToolsTypography.bodyMedium,
            "bodySmall" to AsvToolsTypography.bodySmall,
            "labelLarge" to AsvToolsTypography.labelLarge,
            "labelMedium" to AsvToolsTypography.labelMedium,
            "labelSmall" to AsvToolsTypography.labelSmall,
        )
        styles.forEach { (name, style) ->
            assertTrue("$name fija un color: ${style.color}", style.color == Color.Unspecified)
        }
        val root = projectRoot()
        val theme = File(root, "src/main/java/com/alexandersv010/asvtools/core/theme/Theme.kt")
            .readText()
        assertTrue(
            "El tema no define LocalContentColor con onBackground",
            "LocalContentColor provides colors.onBackground" in theme,
        )
        val sources = File(root, "src/main/java/com/alexandersv010/asvtools")
        val allowedToken = Regex(
            """MaterialTheme\.colorScheme\.|onColor\(|onPanelAccent\(|LocalContentColor|Color\.Unspecified""",
        )
        val offenders = mutableListOf<String>()
        sources.walkTopDown()
            .filter { file -> file.isFile && file.extension == "kt" }
            .forEach { file ->
                val text = file.readText()
                val rel = file.relativeTo(sources).path
                Regex("""\b(TextStyle|SpanStyle|Typography)\s*\(""").findAll(text).forEach { match ->
                    val block = callBlock(text, match.range.last)
                    val colorExpr = Regex("""\bcolor\s*=\s*([^\n]+)""")
                        .find(block)?.groupValues?.get(1)?.trim() ?: return@forEach
                    if (!allowedToken.containsMatchIn(colorExpr)) {
                        offenders += "$rel: estilo con color fijo: $colorExpr"
                    }
                }
                Regex("""\bcontentColor\s*=\s*([^\n]+)""").findAll(text).forEach { match ->
                    val expr = match.groupValues[1].trim()
                    val direct = expr.replace(Regex("""onColor\([^)]*\)"""), "")
                    val literal = Regex(
                        """Color\.(Black|DarkGray|Gray|White)|\bColor\(\s*0xFF[0-9A-Fa-f]{6}\s*\)""",
                    )
                    if (literal.containsMatchIn(direct)) {
                        offenders += "$rel: contentColor con color fijo: $expr"
                    }
                }
            }
        assertTrue(
            "Estilos o contentColor con color fijo:\n" + offenders.joinToString("\n"),
            offenders.isEmpty(),
        )
    }

    @Test
    fun `los textos del hub usan tokens del tema`() {
        val sources = File(projectRoot(), "src/main/java/com/alexandersv010/asvtools")
        val hub = File(sources, "feature/hub/HubScreen.kt").readText()
        val allowedHubColor = Regex(
            """MaterialTheme\.colorScheme\.(onBackground|onSurface|onSurfaceVariant|primary|error|tertiary|secondary)\b|onColor\(|onPanelAccent\(""",
        )
        val offenders = mutableListOf<String>()
        Regex("""\b(Text|BasicText)\s*\(""").findAll(hub).forEach { match ->
            val block = callBlock(hub, match.range.last)
            val colorExpr = Regex("""\bcolor\s*=\s*([^\n]+)""")
                .find(block)?.groupValues?.get(1)?.trim()
            if (colorExpr == null || !allowedHubColor.containsMatchIn(colorExpr)) {
                val snippet = block.replace(Regex("""\s+"""), " ").take(90)
                offenders += "HubScreen: Text sin token ($colorExpr): $snippet"
            }
        }
        assertTrue(
            "Textos del hub sin token de tema:\n" + offenders.joinToString("\n"),
            offenders.isEmpty(),
        )
    }

    @Test
    fun `los estilos del hub y el pie contrastan en Luz Cristal y Sereno`() {
        cases.forEach { (name, scheme, _) ->
            val backgrounds = listOf(
                "background" to scheme.background,
                "surface" to scheme.surface,
                "surfaceContainerLow" to scheme.surfaceContainerLow,
            )
            val hubInks = listOf(
                "titulo de pagina" to scheme.onBackground,
                "titulo de bloque" to scheme.onSurface,
                "nombre de fila" to scheme.onBackground,
                "pie" to scheme.onSurfaceVariant,
                "contador" to scheme.onSurfaceVariant,
                "enlace" to scheme.primary,
            )
            backgrounds.forEach { (bgName, bg) ->
                hubInks.forEach { (inkName, ink) ->
                    val ratio = contrastRatio(ink, bg)
                    assertTrue("$name: $inkName sobre $bgName = $ratio", ratio >= 4.5f)
                }
            }
        }
    }

    @Test
    fun `el widget usa colores de recursos para el texto`() {
        val xml = File(
            projectRoot(),
            "src/main/res/layout/widget_favorites.xml",
        ).readText()
        val colors = Regex("""android:textColor="([^"]+)"""").findAll(xml)
            .map { match -> match.groupValues[1] }
            .toList()
        assertTrue("El widget no tiene textos con color", colors.isNotEmpty())
        colors.forEach { value ->
            assertTrue("Color de texto fijo en el widget: $value", value.startsWith("@color/"))
        }
    }

    private fun callBlock(text: String, openParenIndex: Int): String {
        var depth = 0
        var inString = false
        var escaped = false
        var index = openParenIndex
        while (index < text.length) {
            val char = text[index]
            if (inString) {
                when {
                    escaped -> escaped = false
                    char == '\\' -> escaped = true
                    char == '"' -> inString = false
                }
            } else {
                when (char) {
                    '"' -> inString = true
                    '(' -> depth += 1
                    ')' -> {
                        depth -= 1
                        if (depth == 0) return text.substring(openParenIndex + 1, index)
                    }
                }
            }
            index += 1
        }
        return text.substring(openParenIndex + 1)
    }

    private fun projectRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val candidates = listOf(
            cwd,
            File(cwd, "app"),
            cwd.parentFile?.let { parent -> File(parent, "app") } ?: cwd,
            cwd.parentFile ?: cwd,
        )
        return candidates.firstOrNull { dir ->
            File(dir, "src/main/java/com/alexandersv010/asvtools").isDirectory
        } ?: error("No se encuentra el módulo app desde $cwd")
    }
}
