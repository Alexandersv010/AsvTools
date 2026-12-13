package com.alexandersv010.asvtools.feature.networktools.report

import com.alexandersv010.asvtools.data.repository.SpeedHistoryRepository
import com.alexandersv010.asvtools.feature.networkscan.DeviceMemoryRepository
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind
import com.alexandersv010.asvtools.feature.networktools.portscan.PortScanPorts
import com.alexandersv010.asvtools.feature.networktools.portscan.PortScanner
import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reúne los datos del informe de red.
 *
 * Todo sale del propio móvil: la red actual, los dispositivos ya guardados por
 * el analizador, los puertos habituales del router, una consulta DNS de prueba
 * y el último test de velocidad. Si un paso falla, ese punto queda como null y
 * el informe lo dice; nunca se rellena con datos inventados.
 */
@Singleton
class NetworkReportDataProvider @Inject constructor(
    private val networkInfoProvider: NetworkInfoProvider,
    private val portScanner: PortScanner,
    private val deviceMemoryRepository: DeviceMemoryRepository,
    private val speedHistoryRepository: SpeedHistoryRepository,
) {

    /** Devuelve null si no hay una red local que describir. */
    suspend fun collect(title: String): NetworkReportData? = withContext(Dispatchers.IO) {
        val snapshot = (networkInfoProvider.lookup() as? NetworkLookupResult.Available)
            ?.snapshot
            ?: return@withContext null

        val networkKey = snapshot.networkName ?: ETHERNET_KEY
        val devices = deviceMemoryRepository.devicesOf(networkKey)
            .sortedBy { row -> ipKey(row.ip) }
            .map { row ->
                ReportDevice(
                    ip = row.ip,
                    name = row.customName?.takeIf { it.isNotBlank() } ?: row.name,
                    kind = runCatching { DeviceKind.valueOf(row.kind) }
                        .getOrDefault(DeviceKind.UNKNOWN),
                    mac = row.mac,
                    isNew = row.isNew,
                )
            }

        val ports = snapshot.gatewayIp?.let { gateway ->
            runCatching {
                portScanner.scan(
                    host = gateway,
                    ports = PortScanPorts.commonPorts.sorted(),
                ) { }
                    .map { port -> ReportPort(port.port, port.service, port.banner) }
            }.getOrNull()
        }

        val dns = runCatching { checkDns(snapshot.dnsServers) }.getOrNull()

        val lastSpeed = runCatching { speedHistoryRepository.latest() }.getOrNull()
        val speed = lastSpeed?.let { record ->
            ReportSpeed(
                timestamp = record.timestamp,
                downloadMbps = record.downloadMbps,
                uploadMbps = record.uploadMbps,
                pingMs = record.pingMs,
                serverName = record.serverName,
                network = record.network,
            )
        }

        NetworkReportData(
            generatedAt = System.currentTimeMillis(),
            title = title,
            networkName = snapshot.networkName,
            localIp = snapshot.localIp,
            gatewayIp = snapshot.gatewayIp,
            devices = devices,
            routerPorts = ports,
            dns = dns,
            speed = speed,
        )
    }

    /** Consulta de prueba con el DNS del sistema, con su latencia. */
    private fun checkDns(servers: List<String>): ReportDns {
        val startedAt = System.currentTimeMillis()
        val responds = runCatching {
            InetAddress.getAllByName(DNS_TEST_NAME).isNotEmpty()
        }.getOrDefault(false)
        val elapsed = System.currentTimeMillis() - startedAt
        return ReportDns(
            servers = servers,
            responds = responds,
            latencyMs = elapsed.takeIf { responds },
        )
    }

    private fun ipKey(ip: String): Long {
        val parts = ip.split('.')
        if (parts.size != 4) return Long.MAX_VALUE
        var value = 0L
        for (part in parts) {
            val octet = part.toIntOrNull() ?: return Long.MAX_VALUE
            if (octet !in 0..255) return Long.MAX_VALUE
            value = (value shl 8) or octet.toLong()
        }
        return value
    }

    private companion object {
        const val ETHERNET_KEY = "Ethernet"
        const val DNS_TEST_NAME = "example.com"
    }
}
