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
 * La tabla está en `res/raw/oui_prefixes.json`: 250 prefijos de fabricantes
 * habituales en redes domésticas (routers, móviles, TV, impresoras e IoT),
 * extraídos del registro público de asignaciones OUI del IEEE. Si el prefijo no
 * está en la tabla, el fabricante se muestra como "Desconocido".
 */
@Singleton
class OuiLookup @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    // Se carga la primera vez que se usa y se reutiliza en todos los escaneos.
    private val prefixes: Map<String, String> by lazy { loadPrefixes() }

    /** Fabricante del OUI de [mac], o null si no está en la tabla. */
    fun lookup(mac: String?): String? {
        val prefix = mac?.uppercase(Locale.US)?.take(OUI_LENGTH) ?: return null
        return prefixes[prefix]
    }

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

    private companion object {
        /** Longitud de "AA:BB:CC". */
        const val OUI_LENGTH = 8
    }
}
