package com.alexandersv010.asvtools.core.theme

/**
 * Tema visual elegido por el usuario en Ajustes.
 *
 * Hay tres direcciones: [LUZ] (claro), [CRISTAL] (oscuro con tarjetas
 * translúcidas) y [SERENO] (oscuro sin tarjetas, con líneas finas). Se guarda
 * con su nombre en DataStore; los valores antiguos (`SYSTEM`, `LIGHT`, `DARK`)
 * se migran al leer: `LIGHT` pasa a [LUZ] y `SYSTEM`/`DARK` a [CRISTAL].
 */
enum class ThemeMode {

    /** Modo claro con tarjetas blancas y sombra suave. */
    LUZ,

    /** Modo oscuro con luz tenue y tarjetas translúcidas. */
    CRISTAL,

    /** Modo oscuro sin tarjetas, con líneas finas y más aire. */
    SERENO;

    /** True si el tema usa fondo oscuro. */
    val isDark: Boolean get() = this != LUZ

    /** Valor que se guarda en los ajustes persistentes. */
    val storageValue: String get() = name

    companion object {

        /** Tema por defecto: mantiene la continuidad con el oscuro anterior. */
        val DEFAULT: ThemeMode = CRISTAL

        /** Convierte el valor guardado en un [ThemeMode], con [DEFAULT] como respaldo. */
        fun fromStorageValue(value: String?): ThemeMode = when (value) {
            LUZ.name, "LIGHT" -> LUZ
            CRISTAL.name, "DARK", "SYSTEM" -> CRISTAL
            SERENO.name -> SERENO
            else -> DEFAULT
        }
    }
}
