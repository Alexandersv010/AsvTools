package com.alexandersv010.asvtools.settings.data

import com.alexandersv010.asvtools.core.theme.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de los ajustes de tema.
 *
 * La interfaz no sabe dónde se guarda el modo: hoy es DataStore, mañana puede
 * ser otra cosa sin tocar los ViewModels.
 */
interface ThemeRepository {

    /** Modo de tema guardado, como flujo observable. */
    val themeMode: Flow<ThemeMode>

    /** Guarda el modo de tema elegido por el usuario. */
    suspend fun setThemeMode(mode: ThemeMode)

    /** Escala de letra de toda la app (1.0 a 1.3). */
    val fontScale: Flow<Float>

    /** Guarda la escala de letra. */
    suspend fun setFontScale(scale: Float)
}
