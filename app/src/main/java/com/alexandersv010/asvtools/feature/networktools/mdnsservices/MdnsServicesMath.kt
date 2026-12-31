package com.alexandersv010.asvtools.feature.networktools.mdnsservices

import com.alexandersv010.asvtools.feature.networktools.discovery.DnsPacketParser
import com.alexandersv010.asvtools.feature.networktools.discovery.DnsRecordData
import java.util.Locale

/** Un servicio mDNS con los datos que dio la red local. */
data class MdnsServiceEntry(
    val type: String,
    val name: String,
    val host: String?,
    val port: Int?,
    val ipv4: String?,
    val txt: Map<String, String>,
) {
    val key: String get() = "${type.lowercase(Locale.ROOT)}|${name.lowercase(Locale.ROOT)}|$host|$port"
}

/** Servicios del mismo tipo, ya ordenados por nombre. */
data class MdnsServiceGroup(
    val type: String,
    val services: List<MdnsServiceEntry>,
)

/**
 * Parser y agrupación de servicios mDNS.
 *
 * Junta PTR (instancia y tipo), SRV (host y puerto), TXT (campos) y A (IPv4)
 * de todos los paquetes recibidos. Un paquete roto no tira el resto. También
 * resume el TXT y prepara las consultas PTR de los tipos encontrados.
 */
object MdnsServicesMath {

    const val BASE_SERVICE_TYPE = "_services._dns-sd._udp.local"
    const val MAX_TXT_FIELDS = 4

    val DEFAULT_SERVICE_TYPES: List<String> = listOf(
        "_http._tcp.local",
        "_ipp._tcp.local",
        "_airplay._tcp.local",
        "_googlecast._tcp.local",
        "_printer._tcp.local",
        "_raop._tcp.local",
        "_smb._tcp.local",
        "_ssh._tcp.local",
        "_workstation._tcp.local",
        "_spotify-connect._tcp.local",
        "_hap._tcp.local",
        "_rtsp._tcp.local",
        "_onvif._tcp.local",
    )

    fun parse(packets: List<ByteArray>): List<MdnsServiceEntry> {
        val records = packets.flatMap { packet -> DnsPacketParser.parse(packet) }
        if (records.isEmpty()) return emptyList()

        val instances = linkedMapOf<String, Pair<String, String>>()
        records.forEach { record ->
            if (record.type != DnsPacketParser.TYPE_PTR) return@forEach
            val owner = record.name.trimEnd('.')
            if (!isServiceType(owner)) return@forEach
            val target = (record.data as? DnsRecordData.Ptr)?.target?.trimEnd('.') ?: return@forEach
            if (target.isBlank() || target.startsWith("_")) return@forEach
            val key = target.lowercase(Locale.ROOT)
            instances.putIfAbsent(key, target to owner)
        }

        records.forEach { record ->
            if (record.type != DnsPacketParser.TYPE_SRV && record.type != DnsPacketParser.TYPE_TXT) return@forEach
            val instance = record.name.trimEnd('.')
            if (instance.isBlank() || instance.startsWith("_")) return@forEach
            val key = instance.lowercase(Locale.ROOT)
            if (instances.containsKey(key)) return@forEach
            val type = serviceTypeFromInstance(instance) ?: return@forEach
            instances[key] = instance to type
        }

        val srvByInstance = records
            .filter { record -> record.type == DnsPacketParser.TYPE_SRV }
            .associateBy { record -> record.name.trimEnd('.').lowercase(Locale.ROOT) }
        val txtByInstance = records
            .filter { record -> record.type == DnsPacketParser.TYPE_TXT }
            .associateBy { record -> record.name.trimEnd('.').lowercase(Locale.ROOT) }
        val ipv4ByHost = records
            .asSequence()
            .filter { record -> record.type == DnsPacketParser.TYPE_A }
            .mapNotNull { record ->
                val address = (record.data as? DnsRecordData.A)?.address ?: return@mapNotNull null
                record.name.trimEnd('.').lowercase(Locale.ROOT) to address
            }
            .toMap()

        return instances.mapNotNull { (key, value) ->
            val (displayInstance, type) = value
            val srv = srvByInstance[key]?.data as? DnsRecordData.Srv
            val txt = txtByInstance[key]?.data as? DnsRecordData.Txt
            val host = srv?.target?.trimEnd('.')?.takeIf { it.isNotBlank() }
            val name = displayInstance.substringBefore("._").trim().ifBlank { displayInstance }
            MdnsServiceEntry(
                type = type.lowercase(Locale.ROOT),
                name = name,
                host = host,
                port = srv?.port,
                ipv4 = host?.lowercase(Locale.ROOT)?.let { ipv4ByHost[it] },
                txt = txt?.values.orEmpty(),
            )
        }.sortedWith(
            compareBy<MdnsServiceEntry> { it.type }
                .thenBy { it.name.lowercase(Locale.ROOT) }
                .thenBy { it.host.orEmpty() },
        )
    }

    fun group(entries: List<MdnsServiceEntry>): List<MdnsServiceGroup> =
        entries
            .groupBy { entry -> entry.type }
            .toSortedMap()
            .map { (type, services) ->
                MdnsServiceGroup(
                    type = type,
                    services = services.sortedWith(
                        compareBy<MdnsServiceEntry> { it.name.lowercase(Locale.ROOT) }
                            .thenBy { it.host.orEmpty() },
                    ),
                )
            }

    /** Tipos anunciados en `_services._dns-sd._udp.local` o presentes en los paquetes. */
    fun discoveredTypes(packets: List<ByteArray>): List<String> {
        val records = packets.flatMap { packet -> DnsPacketParser.parse(packet) }
        val types = linkedSetOf<String>()
        records.forEach { record ->
            if (record.type != DnsPacketParser.TYPE_PTR) return@forEach
            val owner = record.name.trimEnd('.').lowercase(Locale.ROOT)
            if (owner == BASE_SERVICE_TYPE) {
                val target = (record.data as? DnsRecordData.Ptr)?.target
                    ?.trimEnd('.')
                    ?.lowercase(Locale.ROOT)
                    .orEmpty()
                if (isServiceType(target)) types += target
            } else if (isServiceType(owner)) {
                types += owner
            }
        }
        return types.toList()
    }

    /** Resumen corto del TXT: hasta [maxFields] campos separados por punto y coma. */
    fun summarizeTxt(txt: Map<String, String>, maxFields: Int = MAX_TXT_FIELDS): String {
        if (txt.isEmpty()) return ""
        val limit = maxFields.coerceAtLeast(1)
        val shown = txt.entries.take(limit).joinToString("; ") { (key, value) ->
            if (value.isBlank()) key else "$key=$value"
        }
        val rest = txt.size - limit
        return if (rest > 0) "$shown (+$rest)" else shown
    }

    /** Tipo visible sin el sufijo `.local`. */
    fun displayType(type: String): String {
        val clean = type.trimEnd('.')
        return clean.removeSuffix(".local").ifBlank { clean }
    }

    private fun serviceTypeFromInstance(instance: String): String? {
        val suffix = instance.substringAfter('.', missingDelimiterValue = "")
        return suffix.takeIf { isServiceType(it) }
    }

    private fun isServiceType(value: String): Boolean {
        val normalized = value.trimEnd('.').lowercase(Locale.ROOT)
        return normalized.startsWith("_") &&
            normalized != BASE_SERVICE_TYPE &&
            (normalized.contains("._tcp.") || normalized.contains("._udp."))
    }
}
