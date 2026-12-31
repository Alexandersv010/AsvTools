package com.alexandersv010.asvtools.feature.hub

import com.alexandersv010.asvtools.core.tools.ToolId

/**
 * Recuerda qué grupo está abierto en cada sección mientras dura la sesión.
 *
 * No se guarda en disco: al cerrar la app vuelve el primer grupo abierto.
 */
internal object HubGroupMemory {

    private val openBySection = mutableMapOf<ToolId, Int>()

    /** Índice abierto; por defecto el primero. -1 significa ninguno. */
    fun openIndex(section: ToolId, groupCount: Int): Int {
        if (groupCount <= 0) return -1
        return (openBySection[section] ?: 0).coerceIn(-1, groupCount - 1)
    }

    fun remember(section: ToolId, index: Int) {
        openBySection[section] = index
    }

    fun clear() {
        openBySection.clear()
    }
}
