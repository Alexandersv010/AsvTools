package com.alexandersv010.asvtools.feature.networktools.discovery

/** Origen del servicio descubierto. */
enum class DiscoverySource {
    MDNS,
    SSDP,
}

/** Fase de la búsqueda de descubrimiento. */
enum class DiscoveryPhase {
    IDLE,
    SEARCHING,
    FINISHED,
    CANCELLED,
    FAILED,
}

/**
 * Un servicio anunciado.
 *
 * Los campos son opcionales porque mDNS y SSDP no siempre mandan todo: si un
 * dato no viene, se queda en null y la UI no lo inventa.
 */
data class DiscoveredService(
    val type: String,
    val instanceName: String?,
    val host: String?,
    val port: Int?,
    val ipv4: String?,
    val txt: Map<String, String> = emptyMap(),
    val source: DiscoverySource,
) {
    /** `fn` es el nombre amigable de Bonjour, cuando existe. */
    val friendlyName: String? get() = firstTxt("fn")

    /** Modelo declarado en TXT; solo se usa si la clave existe. */
    val modelLabel: String? get() = firstTxt("md", "model", "modelname")

    /** Versión declarada en TXT; solo se usa si la clave existe. */
    val versionLabel: String? get() = firstTxt("vs", "version", "ver")

    private fun firstTxt(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key ->
            txt[key]?.trim()?.takeIf { value -> value.isNotBlank() }
        }
}

/** Un dispositivo/host con sus servicios. */
data class DiscoveredDevice(
    val key: String,
    val name: String?,
    val ipv4: String?,
    val host: String?,
    val services: List<DiscoveredService>,
    val friendlyName: String? = null,
    val manufacturer: String? = null,
    val modelName: String? = null,
    val ssdpServer: String? = null,
    val usn: String? = null,
    val location: String? = null,
    /** Contexto de solo lectura del último escaneo de red, si coincide. */
    val mac: String? = null,
    val vendor: String? = null,
)

/** Resultado de una búsqueda completa. */
data class DiscoveryResult(
    val devices: List<DiscoveredDevice>,
    /** Si mDNS o SSDP fallaron; con resultados, no se muestra como error. */
    val hadFailure: Boolean = false,
)

/** Estado de la pantalla de descubrimiento. */
data class DiscoveryUiState(
    val phase: DiscoveryPhase = DiscoveryPhase.IDLE,
    val progress: Float = 0f,
    val devices: List<DiscoveredDevice> = emptyList(),
) {
    val isSearching: Boolean get() = phase == DiscoveryPhase.SEARCHING

    val totalDevices: Int get() = devices.size

    val totalServices: Int get() = devices.sumOf { device -> device.services.size }

    val hasResults: Boolean get() = phase == DiscoveryPhase.FINISHED && devices.isNotEmpty()

    val isEmpty: Boolean get() = phase == DiscoveryPhase.FINISHED && devices.isEmpty()
}
