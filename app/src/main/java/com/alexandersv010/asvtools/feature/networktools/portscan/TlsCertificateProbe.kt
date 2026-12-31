package com.alexandersv010.asvtools.feature.networktools.portscan

import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Lee el certificado y el comportamiento TLS de un puerto HTTPS.
 *
 * Hace el saludo normal aceptando cualquier certificado para poder enseñar
 * también los routers con certificado propio. Después comprueba, con tiempos
 * cortos: la cadena contra las autoridades del sistema, la coincidencia del
 * nombre, qué versiones de TLS acepta (1.2 y 1.3), los días para caducar y si
 * responde con la cabecera HSTS. No envía datos de aplicación: solo un HEAD
 * para leer las cabeceras.
 */
@Singleton
class TlsCertificateProbe @Inject constructor() {

    fun probe(host: String, port: Int): TlsCertificateInfo? {
        return try {
            val permissive = permissiveContext()
            val firstSocket = openHandshake(permissive, host, port, protocol = null) ?: return null
            firstSocket.use { socket ->
                val chain = socket.session.peerCertificates
                    .filterIsInstance<X509Certificate>()
                val cert = chain.firstOrNull() ?: return null
                val subjectDn = cert.subjectX500Principal.name
                val issuerDn = cert.issuerX500Principal.name
                val names = certificateNames(cert)

                TlsCertificateInfo(
                    subject = commonNameOf(subjectDn) ?: subjectDn.take(80),
                    issuer = commonNameOf(issuerDn) ?: issuerDn.take(80),
                    validToEpochMs = runCatching { cert.notAfter.time }.getOrNull(),
                    selfSigned = cert.subjectX500Principal == cert.issuerX500Principal,
                    tlsVersions = acceptedTlsVersions(permissive, host, port),
                    chainTrusted = chainTrusted(host, port),
                    hostnameMatches = hostnameMatchesCertificate(host, names),
                    hsts = detectHsts(permissive, host, port),
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun permissiveContext(): SSLContext {
        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        return SSLContext.getInstance("TLS").apply {
            init(null, arrayOf(trustAll), SecureRandom())
        }
    }

    private fun systemContext(): SSLContext {
        val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        factory.init(null as KeyStore?)
        return SSLContext.getInstance("TLS").apply {
            init(null, factory.trustManagers, SecureRandom())
        }
    }

    private fun openHandshake(
        context: SSLContext,
        host: String,
        port: Int,
        protocol: String?,
        timeoutMs: Int = READ_TIMEOUT_MS,
    ): SSLSocket? {
        return try {
            val raw = Socket()
            try {
                raw.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
                val tls = context.socketFactory
                    .createSocket(raw, host, port, true) as SSLSocket
                tls.soTimeout = timeoutMs
                if (protocol != null) {
                    if (!tls.supportedProtocols.contains(protocol)) {
                        tls.close()
                        raw.close()
                        return null
                    }
                    tls.enabledProtocols = arrayOf(protocol)
                }
                tls.startHandshake()
                tls
            } catch (error: Exception) {
                runCatching { raw.close() }
                throw error
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun acceptedTlsVersions(context: SSLContext, host: String, port: Int): List<String> {
        val accepted = mutableListOf<String>()
        for ((protocol, label) in TLS_PROTOCOLS) {
            val socket = openHandshake(context, host, port, protocol, TIMEOUT_MS)
            if (socket != null) {
                val negotiated = runCatching { socket.session.protocol }.getOrNull()
                socket.close()
                if (negotiated != null && negotiated.equals(protocol, ignoreCase = true)) {
                    accepted += label
                }
            }
        }
        return accepted
    }

    private fun chainTrusted(host: String, port: Int): Boolean? {
        return try {
            val socket = openHandshake(systemContext(), host, port, null, TIMEOUT_MS) ?: return false
            socket.use { true }
        } catch (_: Exception) {
            null
        }
    }

    private fun certificateNames(cert: X509Certificate): List<String> {
        val names = mutableListOf<String>()
        val sans = runCatching { cert.subjectAlternativeNames }.getOrNull().orEmpty()
        sans.forEach { entry ->
            val type = (entry.getOrNull(0) as? Number)?.toInt()
            val value = entry.getOrNull(1) as? String
            if (value != null && (type == 2 || type == 7)) names += value
        }
        val subjectDn = cert.subjectX500Principal.name
        commonNameOf(subjectDn)?.let { cn -> names += cn }
        return names.distinct()
    }

    /** Envía un HEAD mínimo y mira si la respuesta trae Strict-Transport-Security. */
    private fun detectHsts(context: SSLContext, host: String, port: Int): Boolean? {
        val socket = openHandshake(context, host, port, null, HSTS_TIMEOUT_MS) ?: return null
        return try {
            socket.use { tls ->
                val request = "HEAD / HTTP/1.1\r\nHost: $host\r\nConnection: close\r\n\r\n"
                tls.outputStream.write(request.toByteArray(Charsets.US_ASCII))
                tls.outputStream.flush()
                val headers = readHeaders(tls)
                headers != null && HSTS_HEADER.containsMatchIn(headers)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readHeaders(socket: SSLSocket): String? {
        return try {
            val input = socket.inputStream
            val buffer = ByteArray(1024)
            val output = ByteArrayOutputStream()
            var total = 0
            while (total < MAX_HEADER_BYTES) {
                val read = input.read(buffer)
                if (read <= 0) break
                val allowed = minOf(read, MAX_HEADER_BYTES - total)
                output.write(buffer, 0, allowed)
                total += allowed
                val text = output.toString(Charsets.ISO_8859_1.name())
                if (text.contains("\r\n\r\n") || text.contains("\n\n")) break
            }
            output.toString(Charsets.ISO_8859_1.name())
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 1_000
        const val READ_TIMEOUT_MS = 1_200
        const val TIMEOUT_MS = 900
        const val HSTS_TIMEOUT_MS = 1_000
        const val MAX_HEADER_BYTES = 8_192
        val TLS_PROTOCOLS = listOf("TLSv1.2" to "TLS 1.2", "TLSv1.3" to "TLS 1.3")
        val HSTS_HEADER = Regex("(?im)^strict-transport-security\\s*:")
    }
}
