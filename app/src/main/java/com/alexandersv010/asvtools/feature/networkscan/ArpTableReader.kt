package com.alexandersv010.asvtools.feature.networkscan

import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lector de la tabla ARP del sistema (`/proc/net/arp`).
 *
 * En Android 10+ el acceso puede estar bloqueado por SELinux: en ese caso
 * devuelve un mapa vacío y la app muestra "MAC desconocida". No es un error
 * del escaneo, por eso se maneja con calma.
 */
@Singleton
class ArpTableReader @Inject constructor() {

    suspend fun read(): Map<String, String> = withContext(Dispatchers.IO) {
        try {
            val table = File(ARP_TABLE_PATH)
            if (!table.exists() || !table.canRead()) {
                return@withContext emptyMap()
            }
            table.useLines { lines ->
                lines.drop(1)
                    .mapNotNull { line -> parseLine(line) }
                    .toMap()
            }
        } catch (error: Exception) {
            // Seguridad, fichero no disponible o permiso de SELinux.
            emptyMap()
        }
    }

    /**
     * Formato de cada línea: `IP HW type Flags HW address Mask Device`.
     * Solo se aceptan entradas completas (flag 0x2) con MAC real.
     */
    private fun parseLine(line: String): Pair<String, String>? {
        val columns = line.trim().split(WHITESPACE)
        if (columns.size < 4) return null

        val ip = columns[0]
        val flags = columns[2].toIntOrNull(16) ?: return null
        if (flags and ARP_FLAG_COMPLETE == 0) return null

        val mac = columns[3].uppercase(Locale.US)
        if (mac == ZERO_MAC) return null

        return ip to mac
    }

    private companion object {
        const val ARP_TABLE_PATH = "/proc/net/arp"
        const val ARP_FLAG_COMPLETE = 0x2
        const val ZERO_MAC = "00:00:00:00:00:00"
        val WHITESPACE = Regex("\\s+")
    }
}
