package com.alexandersv010.asvtools.core.tools

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Contrato mínimo de una herramienta de sección.
 *
 * Los catálogos de cada sección ya guardan título, descripción, icono y ruta.
 * Con este contrato el hub puede juntarlos todos (70) sin duplicar textos ni
 * rutas, y buscar en ellos.
 */
interface CatalogTool {
    @get:StringRes
    val titleRes: Int

    @get:StringRes
    val descriptionRes: Int

    val icon: ImageVector

    /** Ruta de navegación; null si la herramienta aún no existe. */
    val route: Any?
}

/** Grupo de herramientas de una sección, con su título visible. */
interface CatalogGroup {
    @get:StringRes
    val titleRes: Int

    val tools: List<CatalogTool>
}
