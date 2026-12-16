package com.alexandersv010.asvtools.feature.networkscan

import android.content.Context
import com.alexandersv010.asvtools.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONObject

/**
 * Fabricante de un dispositivo a partir de los 3 primeros bytes de su MAC (OUI).
 *
 * La tabla está en `res/raw/oui_prefixes.json`: más de 400 prefijos de
 * fabricantes habituales en redes domésticas (routers, móviles, TV, impresoras
 * e IoT), extraídos del registro público de asignaciones OUI del IEEE. La
 * búsqueda acepta mayúsculas o minúsculas y direcciones con dos puntos, guiones
 * o sin separadores. Si el prefijo no está en la tabla, el fabricante se muestra
 * como "Desconocido".
 */
@Singleton
class OuiLookup @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    // Se carga la primera vez que se usa y se reutiliza en todos los escaneos.
    private val prefixes: Map<String, String> by lazy { loadPrefixes() }

    /** Fabricante del OUI de [mac], o null si no está en la tabla. */
    fun lookup(mac: String?): String? = lookup(mac, prefixes)

    private fun loadPrefixes(): Map<String, String> = try {
        val json = context.resources.openRawResource(R.raw.oui_prefixes)
            .bufferedReader()
            .use { reader -> reader.readText() }
        val table = JSONObject(json)
        buildMap {
            val keys = table.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key.uppercase(Locale.US), table.getString(key))
            }
        }
    } catch (error: Exception) {
        emptyMap()
    }

    companion object {
        /**
         * Normaliza una MAC a sus 3 primeros bytes como "AA:BB:CC".
         *
         * Acepta `aa:bb:cc:dd:ee:ff`, `AA-BB-CC-DD-EE-FF`, `aabbccddeeff` o
         * `aa:bb:cc`. Devuelve null si no hay al menos 6 dígitos hexadecimales.
         */
        fun formatOui(mac: String?): String? {
            if (mac.isNullOrBlank()) return null
            val hex = mac.filter { it.isLetterOrDigit() }.uppercase(Locale.US)
            if (hex.length < OUI_HEX_LENGTH) return null
            if (!hex.all { it in '0'..'9' || it in 'A'..'F' }) return null
            return "${hex.substring(0, 2)}:${hex.substring(2, 4)}:${hex.substring(4, 6)}"
        }

        /** Busca la MAC en un mapa de prefijos OUI ya cargado. */
        fun lookup(mac: String?, prefixes: Map<String, String>): String? {
            val oui = formatOui(mac) ?: return null
            return prefixes[oui] ?: prefixes[oui.lowercase(Locale.US)]
        }

        /** Longitud de "AABBCC". */
        private const val OUI_HEX_LENGTH = 6
    }
}
