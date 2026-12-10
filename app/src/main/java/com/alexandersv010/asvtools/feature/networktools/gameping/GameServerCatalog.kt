package com.alexandersv010.asvtools.feature.networktools.gameping

/**
 * Servidores de referencia para medir el ping a juegos.
 *
 * Son endpoints publicos de los servicios de cada juego (inicio de sesion,
 * tienda o API), estables y sin clave. No son los servidores de partida: dan
 * una latencia de referencia hacia la infraestructura del juego. Se miden con
 * TCP al puerto 443, que no necesita root.
 */
object GameServerCatalog {

    val servers: List<GameServer> = listOf(
        GameServer("fortnite", "Fortnite (Epic)", "launcher.epicgames.com", 443, "Global"),
        GameServer("valorant", "Valorant (Riot)", "auth.riotgames.com", 443, "Global"),
        GameServer("lol", "League of Legends (Riot)", "lol.secure.dyn.riotcdn.net", 443, "Europa"),
        GameServer("cs2", "CS2 (Steam)", "store.steampowered.com", 443, "Global"),
        GameServer("minecraft", "Minecraft", "api.minecraftservices.com", 443, "Global"),
        GameServer("roblox", "Roblox", "auth.roblox.com", 443, "Global"),
        GameServer("call-of-duty", "Call of Duty", "profile.callofduty.com", 443, "Global"),
        GameServer("battle-net", "Battle.net (Europa)", "eu.battle.net", 443, "Europa"),
        GameServer("playstation", "PlayStation Network", "store.playstation.com", 443, "Global"),
        GameServer("xbox", "Xbox Live", "www.xbox.com", 443, "Global"),
    )
}
