package com.alexandersv010.asvtools.feature.networktools.gameping

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Servidores de juego añadidos por el dueño.
 *
 * Se guardan en el DataStore de ajustes como líneas `nombre|host|puerto`. Así
 * no se toca la base de datos ni se pierden al cerrar la app.
 */
@Singleton
class CustomGameServerStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val servers: Flow<List<GameServer>> = context.settingsDataStore.data.map { preferences ->
        decode(preferences[CUSTOM_SERVERS_KEY].orEmpty())
    }

    /** Añade o reemplaza un servidor por su id. */
    suspend fun save(server: GameServer) {
        context.settingsDataStore.edit { preferences ->
            val current = decode(preferences[CUSTOM_SERVERS_KEY].orEmpty())
                .filterNot { existing -> existing.id == server.id }
            preferences[CUSTOM_SERVERS_KEY] = encode(current + server)
        }
    }

    suspend fun remove(serverId: String) {
        context.settingsDataStore.edit { preferences ->
            val current = decode(preferences[CUSTOM_SERVERS_KEY].orEmpty())
                .filterNot { existing -> existing.id == serverId }
            preferences[CUSTOM_SERVERS_KEY] = encode(current)
        }
    }

    suspend fun current(): List<GameServer> = servers.first()

    companion object {
        private val CUSTOM_SERVERS_KEY = stringPreferencesKey("game_ping_custom_servers")

        /** Texto de guardado: una línea por servidor. */
        fun encode(servers: List<GameServer>): String = servers.joinToString("\n") { server ->
            listOf(server.name, server.host, server.port.toString()).joinToString("|")
        }

        /** Lee el texto guardado; ignora las líneas rotas. */
        fun decode(text: String): List<GameServer> = text.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size != 3) return@mapNotNull null
                val name = parts[0].trim()
                val host = parts[1].trim()
                val port = parts[2].trim().toIntOrNull()
                if (name.isEmpty() || !GamePingMath.isValidHost(host) ||
                    !GamePingMath.isValidPort(port)
                ) {
                    return@mapNotNull null
                }
                GameServer(
                    id = GamePingMath.customId(name, host),
                    name = name,
                    host = host,
                    port = port!!,
                    zone = "Propio",
                    isCustom = true,
                )
            }
            .toList()
    }
}
