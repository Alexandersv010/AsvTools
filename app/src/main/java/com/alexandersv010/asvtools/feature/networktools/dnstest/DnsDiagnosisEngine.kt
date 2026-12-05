package com.alexandersv010.asvtools.feature.networktools.dnstest

import javax.inject.Inject
import javax.inject.Singleton

/** Calcula el ranking y las banderas del diagnóstico DNS. */
@Singleton
class DnsDiagnosisEngine @Inject constructor() {

    fun diagnose(
        results: List<DnsResult>,
        systemServers: List<DnsResolver>,
    ): DnsDiagnosis {
        val responded = results
            .filter { result -> result.averageMs != null }
            .sortedBy { result -> result.averageMs }
        val failed = results
            .filter { result -> result.averageMs == null }
            .sortedByDescending { result -> result.failures }

        val currentResolver = systemServers.firstOrNull { server -> server.isCurrent }
            ?: systemServers.firstOrNull()
        val current = currentResolver?.let { server ->
            results.firstOrNull { result -> result.resolver.id == server.id }
        }

        val currentRank = current?.let { result ->
            responded.indexOfFirst { value -> value.resolver.id == result.resolver.id }
                .takeIf { index -> index >= 0 }
                ?.plus(1)
        }

        // Pertenecer a los 3 más lentos: los puestos por encima del umbral.
        // Con pocos resolutores se evita marcar al más rápido.
        val slowestThreshold = (responded.size - 3).coerceAtLeast(1)
        val currentAmongSlowest = currentRank != null &&
            currentRank > slowestThreshold

        return DnsDiagnosis(
            results = responded + failed,
            fastest = responded.firstOrNull(),
            slowest = responded.lastOrNull(),
            current = current,
            currentRank = currentRank,
            currentAmongSlowest = currentAmongSlowest,
        )
    }
}
