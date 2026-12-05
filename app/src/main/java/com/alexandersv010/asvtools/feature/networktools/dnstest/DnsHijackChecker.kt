package com.alexandersv010.asvtools.feature.networktools.dnstest

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * Compara el DNS actual con Cloudflare para el mismo dominio de control.
 *
 * No usa una IP esperada fija: las IPs cambian y los CDN pueden devolver
 * varias. Si las respuestas no comparten ninguna IP, se marca como posible
 * secuestro; si no se pudo consultar alguno, queda como desconocido.
 */
@Singleton
class DnsHijackChecker @Inject constructor(
    private val probe: DnsProbe,
    private val catalog: DnsResolverCatalog,
) {

    suspend fun check(
        system: DnsResolver?,
        control: DnsResolver?,
    ): DnsHijackCheck {
        if (system == null || control == null) return DnsHijackCheck.Unknown

        val domain = catalog.controlDomain()
        return coroutineScope {
            val systemAnswer = async(Dispatchers.IO) {
                probe.queryOnce(resolver = system, domain = domain)
            }
            val controlAnswer = async(Dispatchers.IO) {
                probe.queryOnce(resolver = control, domain = domain)
            }

            val systemAddresses = systemAnswer.await()?.addresses.orEmpty()
            val controlAddresses = controlAnswer.await()?.addresses.orEmpty()

            when {
                systemAddresses.isEmpty() || controlAddresses.isEmpty() -> DnsHijackCheck.Unknown
                systemAddresses.any { address -> address in controlAddresses } -> DnsHijackCheck.Clean
                else -> DnsHijackCheck.Suspicious(
                    domain = domain,
                    systemAddresses = systemAddresses,
                    controlAddresses = controlAddresses,
                )
            }
        }
    }
}
