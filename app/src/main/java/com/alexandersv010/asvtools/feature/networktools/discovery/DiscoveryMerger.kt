package com.alexandersv010.asvtools.feature.networktools.discovery

import java.util.Locale

/**
 * Junta mDNS y SSDP por dispositivo/host.
 *
 * mDNS se agrupa por IPv4 (o host) y SSDP ya llega agrupado por LOCATION. Si
 * comparten IPv4, host o clave, se fusionan; los servicios se deduplican sin
 * perder el origen. No se inventa ningún campo que no venga en los anuncios.
 */
object DiscoveryMerger {

    fun merge(
        mdnsServices: List<DiscoveredService>,
        ssdpDevices: List<DiscoveredDevice>,
    ): List<DiscoveredDevice> {
        val merged = linkedMapOf<String, DiscoveredDevice>()

        mdnsServices
            .groupBy { service ->
                service.ipv4
                    ?: service.host
                    ?: service.instanceName
                    ?: service.type
            }
            .forEach { (fallbackKey, services) ->
                val ipv4 = services.firstNotNullOfOrNull { service -> service.ipv4 }
                val host = services.firstNotNullOfOrNull { service -> service.host }
                val friendlyName = services.firstNotNullOfOrNull { service ->
                    service.friendlyName
                }
                val name = friendlyName
                    ?: services.firstNotNullOfOrNull { service -> service.instanceName }
                    ?: host
                    ?: ipv4
                val key = (ipv4 ?: host ?: fallbackKey).lowercase(Locale.ROOT)

                merged[key] = DiscoveredDevice(
                    key = key,
                    name = name,
                    ipv4 = ipv4,
                    host = host,
                    services = services
                        .distinctBy { service -> serviceKey(service) }
                        .sortedWith(serviceComparator()),
                    friendlyName = friendlyName,
                    modelName = services.firstNotNullOfOrNull { service ->
                        service.modelLabel
                    },
                )
            }

        ssdpDevices.forEach { ssdp ->
            val match = merged.values.firstOrNull { existing ->
                matches(existing = existing, ssdp = ssdp)
            }

            if (match == null) {
                merged[ssdp.key] = ssdp.copy(
                    services = ssdp.services
                        .distinctBy { service -> serviceKey(service) }
                        .sortedWith(serviceComparator()),
                )
            } else {
                merged.remove(match.key)
                merged[match.key] = mergeDevice(existing = match, ssdp = ssdp)
            }
        }

        return merged.values
            .map { device ->
                device.copy(
                    services = device.services
                        .distinctBy { service -> serviceKey(service) }
                        .sortedWith(serviceComparator()),
                )
            }
            .sortedWith(
                compareBy<DiscoveredDevice> { device ->
                    (device.friendlyName ?: device.name ?: device.ipv4 ?: device.key)
                        .lowercase(Locale.ROOT)
                }.thenBy { device -> device.ipv4 ?: device.key },
            )
    }

    private fun matches(
        existing: DiscoveredDevice,
        ssdp: DiscoveredDevice,
    ): Boolean {
        if (existing.ipv4 != null && ssdp.ipv4 != null) {
            return existing.ipv4 == ssdp.ipv4
        }
        if (existing.key == ssdp.key) return true
        if (existing.host != null && ssdp.host != null) {
            return existing.host.equals(ssdp.host, ignoreCase = true)
        }
        return false
    }

    private fun mergeDevice(
        existing: DiscoveredDevice,
        ssdp: DiscoveredDevice,
    ): DiscoveredDevice = existing.copy(
        name = ssdp.friendlyName ?: ssdp.name ?: existing.name,
        ipv4 = existing.ipv4 ?: ssdp.ipv4,
        host = existing.host ?: ssdp.host,
        services = (existing.services + ssdp.services)
            .distinctBy { service -> serviceKey(service) }
            .sortedWith(serviceComparator()),
        friendlyName = ssdp.friendlyName ?: existing.friendlyName,
        manufacturer = ssdp.manufacturer ?: existing.manufacturer,
        modelName = ssdp.modelName ?: existing.modelName,
        ssdpServer = ssdp.ssdpServer ?: existing.ssdpServer,
        usn = ssdp.usn ?: existing.usn,
        location = ssdp.location ?: existing.location,
    )

    private fun serviceKey(service: DiscoveredService): String =
        listOf(
            service.source.name,
            service.type,
            service.instanceName,
            service.port,
            service.host,
            service.ipv4,
        ).joinToString(separator = "|")

    private fun serviceComparator(): Comparator<DiscoveredService> =
        compareBy<DiscoveredService> { service -> service.type.lowercase(Locale.ROOT) }
            .thenBy { service ->
                service.instanceName.orEmpty().lowercase(Locale.ROOT)
            }
}
