package com.alexandersv010.asvtools.feature.networktools.portscan

import java.net.InetSocketAddress
import java.net.Socket
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager

/**
 * Lee el certificado que presenta un puerto HTTPS local.
 *
 * Hace el saludo TLS normal y acepta cualquier certificado (muchos routers usan
 * uno autofirmado) solo para mostrar titular, emisor y caducidad. No valida
 * nombres ni cadenas de confianza y no envía datos de aplicación. Los tiempos
 * están acotados para no alargar el escaneo.
 */
@Singleton
class TlsCertificateProbe @Inject constructor() {

    fun probe(host: String, port: Int): TlsCertificateInfo? {
        return try {
            val trustAll = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, arrayOf(trustAll), SecureRandom())

            Socket().use { raw ->
                raw.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
                val tls = sslContext.socketFactory
                    .createSocket(raw, host, port, true) as SSLSocket
                tls.use { socket ->
                    socket.soTimeout = READ_TIMEOUT_MS
                    socket.startHandshake()
                    val cert = socket.session.peerCertificates
                        .firstOrNull() as? X509Certificate
                        ?: return null
                    val subjectDn = cert.subjectX500Principal.name
                    val issuerDn = cert.issuerX500Principal.name
                    TlsCertificateInfo(
                        subject = commonNameOf(subjectDn) ?: subjectDn.take(80),
                        issuer = commonNameOf(issuerDn) ?: issuerDn.take(80),
                        validToEpochMs = runCatching { cert.notAfter.time }.getOrNull(),
                        selfSigned = cert.subjectX500Principal == cert.issuerX500Principal,
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 1_200
        const val READ_TIMEOUT_MS = 1_200
    }
}
