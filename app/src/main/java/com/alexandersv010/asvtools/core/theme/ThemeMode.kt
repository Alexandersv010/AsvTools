package com.alexandersv010.asvtools.core.theme

/**
 * Modo de tema elegido por el usuario en Ajustes.
 *
 * Se guarda con su nombre (`SYSTEM`, `LIGHT`, `DARK`); si el valor almacenado
 * no se reconoce, la app vuelve a [SYSTEM].
 */
enum class ThemeMode {

    /** Sigue el modo del sistema operativo. */
    SYSTEM,

    /** Fuerza el tema claro. */
    LIGHT,

    /** Fuerza el tema oscuro. */
    DARK;

    /** Valor que se guarda en los ajustes persistentes. */
    val storageValue: String get() = name

    companion object {

        /** Convierte el valor guardado en un [ThemeMode], con [SYSTEM] como respaldo. */
        fun fromStorageValue(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}
