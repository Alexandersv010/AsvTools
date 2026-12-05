package com.alexandersv010.asvtools.feature.networktools.dnstest

import com.alexandersv010.asvtools.R
import javax.inject.Inject
import javax.inject.Singleton

/** Catálogo fijo de resolutores públicos y dominios de prueba. */
@Singleton
class DnsResolverCatalog @Inject constructor() {

    /** Resolutores que compiten con el DNS del sistema. */
    fun publicResolvers(): List<DnsResolver> = listOf(
        udp(
            id = "google_primary",
            brand = DnsResolverBrand.GOOGLE,
            labelRes = R.string.dns_resolver_google,
            address = "8.8.8.8",
        ),
        udp(
            id = "google_secondary",
            brand = DnsResolverBrand.GOOGLE,
            labelRes = R.string.dns_resolver_google,
            address = "8.8.4.4",
        ),
        udp(
            id = "cloudflare_primary",
            brand = DnsResolverBrand.CLOUDFLARE,
            labelRes = R.string.dns_resolver_cloudflare,
            address = "1.1.1.1",
        ),
        udp(
            id = "cloudflare_secondary",
            brand = DnsResolverBrand.CLOUDFLARE,
            labelRes = R.string.dns_resolver_cloudflare,
            address = "1.0.0.1",
        ),
        udp(
            id = "quad9",
            brand = DnsResolverBrand.QUAD9,
            labelRes = R.string.dns_resolver_quad9,
            address = "9.9.9.9",
        ),
        udp(
            id = "opendns",
            brand = DnsResolverBrand.OPENDNS,
            labelRes = R.string.dns_resolver_opendns,
            address = "208.67.222.222",
        ),
        udp(
            id = "adguard",
            brand = DnsResolverBrand.ADGUARD,
            labelRes = R.string.dns_resolver_adguard,
            address = "94.140.14.14",
        ),
        doh(
            id = "cloudflare_doh",
            brand = DnsResolverBrand.CLOUDFLARE_DOH,
            labelRes = R.string.dns_resolver_cloudflare_doh,
            url = "https://cloudflare-dns.com/dns-query",
            endpoint = "cloudflare-dns.com",
        ),
        doh(
            id = "google_doh",
            brand = DnsResolverBrand.GOOGLE_DOH,
            labelRes = R.string.dns_resolver_google_doh,
            url = "https://dns.google/dns-query",
            endpoint = "dns.google",
        ),
    )

    /** Tres dominios populares distintos por análisis, para esquivar la caché. */
    fun randomDomains(count: Int = ATTEMPTS): List<String> =
        domains.shuffled().take(count)

    /** Dominio fijo del control de secuestro, comparado con Cloudflare. */
    fun controlDomain(): String = CONTROL_DOMAIN

    /** Cloudflare 1.1.1.1, el resolutor de control. */
    fun controlCloudflare(): DnsResolver =
        publicResolvers().first { resolver -> resolver.id == "cloudflare_primary" }

    private fun udp(
        id: String,
        brand: DnsResolverBrand,
        labelRes: Int,
        address: String,
    ): DnsResolver = DnsResolver(
        id = id,
        brand = brand,
        labelRes = labelRes,
        address = address,
        endpointLabel = address,
        transport = DnsResolverTransport.UDP,
    )

    private fun doh(
        id: String,
        brand: DnsResolverBrand,
        labelRes: Int,
        url: String,
        endpoint: String,
    ): DnsResolver = DnsResolver(
        id = id,
        brand = brand,
        labelRes = labelRes,
        address = url,
        endpointLabel = endpoint,
        dohUrl = url,
        transport = DnsResolverTransport.DOH,
    )

    companion object {
        const val ATTEMPTS = 3
        const val CONTROL_DOMAIN = "example.com"

        private val domains = listOf(
            "google.com",
            "youtube.com",
            "facebook.com",
            "wikipedia.org",
            "amazon.com",
            "reddit.com",
            "netflix.com",
            "microsoft.com",
            "apple.com",
            "cloudflare.com",
            "github.com",
            "stackoverflow.com",
            "whatsapp.com",
            "instagram.com",
            "tiktok.com",
            "linkedin.com",
            "yahoo.com",
            "bing.com",
            "duckduckgo.com",
            "spotify.com",
        )
    }
}
