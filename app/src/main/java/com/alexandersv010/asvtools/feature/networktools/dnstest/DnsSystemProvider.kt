package com.alexandersv010.asvtools.feature.networktools.dnstest

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.Inet4Address
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lee los DNS configurados en todas las redes activas y el gateway.
 *
 * En Android 12+ cada red tiene su LinkProperties. Se recorren todas las redes
 * (no solo la activa) para no perder el DNS de una VPN o de una red secundaria.
 * El router se detecta cuando una IP de DNS coincide con el gateway de una red.
 */
@Singleton
class DnsSystemProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun read(): DnsSystemInfo = withContext(Dispatchers.IO) {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
            ?: return@withContext DnsSystemInfo()

        val activeNetwork = connectivityManager.activeNetwork
        val networks = LinkedHashSet<Network>()
        networks.addAll(connectivityManager.allNetworks.toList())
        activeNetwork?.let(networks::add)

        val gateways = mutableSetOf<String>()
        var activeGateway: String? = null
        val entries = mutableListOf<SystemDnsEntry>()

        networks.forEach { network ->
            val linkProperties = try {
                connectivityManager.getLinkProperties(network)
            } catch (_: Exception) {
                null
            } ?: return@forEach

            val gateway = gatewayOf(linkProperties)
            if (gateway != null) {
                gateways.add(DnsAddresses.normalize(gateway))
                if (network == activeNetwork) activeGateway = gateway
            }

            val isCurrentNetwork = network == activeNetwork
            linkProperties.dnsServers.forEach { dnsServer ->
                val address = dnsServer.hostAddress ?: return@forEach
                val normalized = DnsAddresses.normalize(address)
                if (normalized.isBlank()) return@forEach
                entries.add(
                    SystemDnsEntry(
                        address = address,
                        normalized = normalized,
                        isCurrent = isCurrentNetwork,
                    ),
                )
            }
        }

        val merged = LinkedHashMap<String, MergedDnsEntry>()
        entries.forEach { entry ->
            val existing = merged[entry.normalized]
            if (existing == null) {
                merged[entry.normalized] = MergedDnsEntry(
                    address = entry.address,
                    isCurrent = entry.isCurrent,
                    isRouter = gateways.contains(entry.normalized),
                )
            } else {
                existing.isCurrent = existing.isCurrent || entry.isCurrent
                existing.isRouter = existing.isRouter || gateways.contains(entry.normalized)
            }
        }

        val servers = mutableListOf<DnsResolver>()
        var systemIndex = 0
        merged.values.forEach { entry ->
            val isRouter = entry.isRouter
            if (!isRouter) systemIndex++

            servers.add(
                DnsResolver(
                    id = "system:${DnsAddresses.normalize(entry.address)}",
                    brand = if (isRouter) {
                        DnsResolverBrand.ROUTER
                    } else {
                        DnsResolverBrand.SYSTEM
                    },
                    labelRes = if (isRouter) {
                        com.alexandersv010.asvtools.R.string.dns_resolver_router
                    } else {
                        com.alexandersv010.asvtools.R.string.dns_resolver_system
                    },
                    labelArgs = if (isRouter) emptyList() else listOf(systemIndex),
                    address = entry.address,
                    endpointLabel = entry.address,
                    isPrivate = DnsAddresses.isPrivate(entry.address),
                    isSystem = true,
                    isCurrent = entry.isCurrent,
                    isRouter = isRouter,
                ),
            )
        }

        DnsSystemInfo(
            servers = servers,
            gatewayIp = activeGateway ?: gateways.firstOrNull(),
        )
    }

    private fun gatewayOf(linkProperties: android.net.LinkProperties): String? =
        linkProperties.routes
            .firstOrNull { route ->
                route.isDefaultRoute && route.gateway is Inet4Address
            }
            ?.gateway
            ?.hostAddress
            ?: linkProperties.routes
                .firstOrNull { route -> route.gateway != null }
                ?.gateway
                ?.hostAddress

    private data class SystemDnsEntry(
        val address: String,
        val normalized: String,
        val isCurrent: Boolean,
    )

    private data class MergedDnsEntry(
        val address: String,
        var isCurrent: Boolean,
        var isRouter: Boolean,
    )
}
