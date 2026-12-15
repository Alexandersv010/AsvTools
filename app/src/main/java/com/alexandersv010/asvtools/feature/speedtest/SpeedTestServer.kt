package com.alexandersv010.asvtools.feature.speedtest

/**
 * Servidor del catálogo del test de velocidad.
 *
 * Solo se incluyen endpoints HTTPS públicos comprobados con `curl` (descarga y
 * subida reales). [pingUrl] se usa para medir la latencia HTTP; el test mide la
 * latencia del handshake TCP contra [latencyHost] y [latencyPort] como antes.
 */
data class SpeedTestServer(
    /** Id estable: se guarda en DataStore para recordar la elección. */
    val id: String,
    /** Nombre visible, por ejemplo «Clouvider · Ámsterdam». */
    val name: String,
    /** País o región visible. */
    val region: String,
    /** Endpoint de descarga, ya con el tamaño de payload. */
    val downloadUrl: String,
    /** Endpoint de subida (POST), o null si el servidor solo permite descarga. */
    val uploadUrl: String?,
    /** Endpoint ligero para medir el ping HTTP del desplegable. */
    val pingUrl: String,
    /** Host del handshake TCP para la latencia del test. */
    val latencyHost: String,
    /** Puerto del handshake TCP. */
    val latencyPort: Int = 443,
    /** Si viene de las URLs manuales de Ajustes. */
    val isCustom: Boolean = false,
    /** Si viene de la lista propia de servidores cercanos. */
    val isNearby: Boolean = false,
) {
    val supportsUpload: Boolean get() = uploadUrl != null

    /** Host visible; incluye el puerto solo cuando no es el 443 habitual. */
    val hostLabel: String
        get() = if (latencyPort == 443) latencyHost else "$latencyHost:$latencyPort"
}

/**
 * Catálogo de servidores del test de velocidad.
 *
 * Todos los Librespeed de esta lista respondieron por HTTPS a una descarga real de 5 MB
 * (`garbage.php?ckSize=5`) y a una subida real de 4 MB (`empty.php`) desde el
 * entorno de desarrollo. Cloudflare respondió a 5 MB y 4 MB. Los servidores que
 * fallaron (Rust backend, GARR de Bari/Bolonia, Bangalore o Singapur) no se
 * incluyen.
 */
object SpeedTestServerCatalog {

    /** Opción por defecto: elige el servidor con menos ping. */
    const val AUTO_ID = "auto"

    /** Id del servidor formado con las URLs manuales de Ajustes. */
    const val CUSTOM_ID = "custom"

    /** Opción que elige el mejor servidor de la lista propia al iniciar el test. */
    const val NEARBY_ID = "nearby"

    /** Servidor de respaldo: Cloudflare, el primero del catálogo. */
    val cloudflare: SpeedTestServer get() = servers.first()

    /** Marca de la opción «Cercano»; el servidor real se elige al iniciar el test. */
    fun nearbyServer(): SpeedTestServer = cloudflare.copy(
        id = NEARBY_ID,
        name = "Cercano",
        region = "Lista propia",
    )

    val servers: List<SpeedTestServer> = listOf(
        SpeedTestServer(
            id = "cloudflare",
            name = "Cloudflare",
            region = "Global",
            downloadUrl = "https://speed.cloudflare.com/__down?bytes=25000000",
            uploadUrl = "https://speed.cloudflare.com/__up",
            pingUrl = "https://speed.cloudflare.com/__down?bytes=1",
            latencyHost = "speed.cloudflare.com",
        ),
        SpeedTestServer(
            id = "clouvider-ams",
            name = "Clouvider · Ámsterdam",
            region = "Países Bajos",
            downloadUrl = "https://ams.speedtest.clouvider.net/backend/garbage.php?ckSize=25",
            uploadUrl = "https://ams.speedtest.clouvider.net/backend/empty.php",
            pingUrl = "https://ams.speedtest.clouvider.net/backend/empty.php",
            latencyHost = "ams.speedtest.clouvider.net",
        ),
        SpeedTestServer(
            id = "sharktech-ams",
            name = "Sharktech · Ámsterdam",
            region = "Países Bajos",
            downloadUrl = "https://amsspeed.sharktech.net/backend/garbage.php?ckSize=25",
            uploadUrl = "https://amsspeed.sharktech.net/backend/empty.php",
            pingUrl = "https://amsspeed.sharktech.net/backend/empty.php",
            latencyHost = "amsspeed.sharktech.net",
        ),
        SpeedTestServer(
            id = "clouvider-atl",
            name = "Clouvider · Atlanta",
            region = "Estados Unidos",
            downloadUrl = "https://atl.speedtest.clouvider.net/backend/garbage.php?ckSize=25",
            uploadUrl = "https://atl.speedtest.clouvider.net/backend/empty.php",
            pingUrl = "https://atl.speedtest.clouvider.net/backend/empty.php",
            latencyHost = "atl.speedtest.clouvider.net",
        ),
        SpeedTestServer(
            id = "sharktech-chi",
            name = "Sharktech · Chicago",
            region = "Estados Unidos",
            downloadUrl = "https://chispeed.sharktech.net/backend/garbage.php?ckSize=25",
            uploadUrl = "https://chispeed.sharktech.net/backend/empty.php",
            pingUrl = "https://chispeed.sharktech.net/backend/empty.php",
            latencyHost = "chispeed.sharktech.net",
        ),
        SpeedTestServer(
            id = "sharktech-den",
            name = "Sharktech · Denver",
            region = "Estados Unidos",
            downloadUrl = "https://denspeed.sharktech.net/backend/garbage.php?ckSize=25",
            uploadUrl = "https://denspeed.sharktech.net/backend/empty.php",
            pingUrl = "https://denspeed.sharktech.net/backend/empty.php",
            latencyHost = "denspeed.sharktech.net",
        ),
        SpeedTestServer(
            id = "clouvider-fra",
            name = "Clouvider · Fráncfort",
            region = "Alemania",
            downloadUrl = "https://fra.speedtest.clouvider.net/backend/garbage.php?ckSize=25",
            uploadUrl = "https://fra.speedtest.clouvider.net/backend/empty.php",
            pingUrl = "https://fra.speedtest.clouvider.net/backend/empty.php",
            latencyHost = "fra.speedtest.clouvider.net",
        ),
        SpeedTestServer(
            id = "sharktech-las",
            name = "Sharktech · Las Vegas",
            region = "Estados Unidos",
            downloadUrl = "https://lasspeed.sharktech.net/backend/garbage.php?ckSize=25",
            uploadUrl = "https://lasspeed.sharktech.net/backend/empty.php",
            pingUrl = "https://lasspeed.sharktech.net/backend/empty.php",
            latencyHost = "lasspeed.sharktech.net",
        ),
        SpeedTestServer(
            id = "clouvider-lon",
            name = "Clouvider · Londres",
            region = "Reino Unido",
            downloadUrl = "https://lon.speedtest.clouvider.net/backend/garbage.php?ckSize=25",
            uploadUrl = "https://lon.speedtest.clouvider.net/backend/empty.php",
            pingUrl = "https://lon.speedtest.clouvider.net/backend/empty.php",
            latencyHost = "lon.speedtest.clouvider.net",
        ),
        SpeedTestServer(
            id = "clouvider-nyc",
            name = "Clouvider · Nueva York",
            region = "Estados Unidos",
            downloadUrl = "https://nyc.speedtest.clouvider.net/backend/garbage.php?ckSize=25",
            uploadUrl = "https://nyc.speedtest.clouvider.net/backend/empty.php",
            pingUrl = "https://nyc.speedtest.clouvider.net/backend/empty.php",
            latencyHost = "nyc.speedtest.clouvider.net",
        ),
    )

    /**
     * Servidor con las URLs manuales de la hoja de ajustes.
     *
     * Siempre existe, para que «Personalizado» se pueda elegir aunque los
     * valores coincidan con los de Cloudflare. Si la URL de subida no es
     * válida, el servidor queda como solo descarga.
     */
    fun customServer(targets: SpeedTestTargets): SpeedTestServer = SpeedTestServer(
        id = CUSTOM_ID,
        name = "Personalizado",
        region = "Tus ajustes",
        downloadUrl = targets.downloadUrl,
        uploadUrl = targets.uploadUrl
            .takeIf { url -> SpeedTestTargetsValidation.isValidUrl(url) },
        pingUrl = targets.downloadUrl,
        latencyHost = targets.latencyHost,
        latencyPort = targets.latencyPort,
        isCustom = true,
    )
}

/**
 * Resuelve qué servidor usa el test ahora mismo.
 *
 * Con un servidor fijado se respeta; con «Automático» se usa el de menor ping
 * de los que respondieron y, si aún no hay pings, el de respaldo.
 */
object SpeedTestServerResolver {

    fun resolve(
        selectedServerId: String,
        catalog: List<SpeedTestServer>,
        pingByServerId: Map<String, Long?>,
        fallback: SpeedTestServer,
    ): SpeedTestServer {
        if (selectedServerId != SpeedTestServerCatalog.AUTO_ID) {
            val pinned = catalog.firstOrNull { server -> server.id == selectedServerId }
            if (pinned != null) return pinned
        }

        val best = catalog
            .filter { server -> pingByServerId[server.id] != null }
            .minByOrNull { server -> pingByServerId[server.id] ?: Long.MAX_VALUE }

        return best ?: fallback
    }
}

/** Estado de una entrada del desplegable, con su ping ya medido o null. */
data class SpeedTestServerItem(
    val server: SpeedTestServer,
    val pingMs: Long? = null,
)

/** Estado de la selección de servidor del test de velocidad. */
data class SpeedTestServerSelectionUiState(
    /** Servidores ordenados por ping; los que no responden, al final. */
    val servers: List<SpeedTestServerItem> = emptyList(),
    /** Id elegido por el usuario: «auto», un servidor del catálogo o «custom». */
    val selectedServerId: String = SpeedTestServerCatalog.AUTO_ID,
    /** Servidor que se usará al lanzar el test (auto resuelto o el fijado). */
    val effectiveServer: SpeedTestServer? = null,
    /** Servidor con menor ping, solo entre los que respondieron. */
    val bestServer: SpeedTestServer? = null,
    /** Si queda algún ping en curso. */
    val isPinging: Boolean = false,
    /** Servidores propios de la lista cercana (caché local validada). */
    val nearbyServers: List<SpeedTestNearbyServer> = emptyList(),
    /** Momento de la última descarga correcta de la lista cercana, o null. */
    val nearbyUpdatedAt: Long? = null,
    /** Si hay una descarga de la lista cercana en marcha. */
    val isRefreshingNearby: Boolean = false,
    /** Resultado de la última descarga pedida desde la hoja de ajustes. */
    val nearbyRefreshResult: SpeedTestNearbyRefreshResult? = null,
)
