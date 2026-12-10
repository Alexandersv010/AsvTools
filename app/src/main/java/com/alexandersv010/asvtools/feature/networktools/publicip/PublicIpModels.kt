package com.alexandersv010.asvtools.feature.networktools.publicip

/** ASN del proveedor: número y nombre, si el servicio los da. */
data class AsnInfo(val number: Int?, val name: String?)

/** Datos geográficos y de red de la IP pública. */
data class IpGeo(
    val ip: String,
    val country: String?,
    val city: String?,
    val organization: String?,
    val asn: AsnInfo,
    val isProxy: Boolean,
    val isHosting: Boolean,
)

/** Tipo de conexión activa, según el sistema. */
enum class ConnectionTransport { WIFI, MOBILE, ETHERNET, VPN, OTHER }

/** Estado de VPN y de la red local, leído del sistema. */
data class VpnStatus(
    val active: Boolean,
    val interfaceName: String?,
)

/** Situación de la IP local frente a la pública. */
enum class NatSituation { NONE, ROUTER, CGNAT, UNKNOWN }

/** Avisos de la pantalla de IP pública. */
enum class PublicIpNotice { OFFLINE, GEO_FAILED, ALL_FAILED }

/** Estado completo de la pantalla de IP pública. */
data class PublicIpUiState(
    val isLoading: Boolean = false,
    val ipv4: String? = null,
    val ipv6: String? = null,
    val geo: IpGeo? = null,
    val vpn: VpnStatus = VpnStatus(active = false, interfaceName = null),
    val localIp: String? = null,
    val transport: ConnectionTransport = ConnectionTransport.OTHER,
    val nat: NatSituation = NatSituation.UNKNOWN,
    val lastQueryAt: Long? = null,
    val notice: PublicIpNotice? = null,
) {
    val hasAnyIp: Boolean get() = ipv4 != null || ipv6 != null
}
