package com.alexandersv010.asvtools.feature.networktools.captiveportal

import android.content.Context
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** URL de detección de conectividad publicada por Android. */
data class SystemPortalInfo(
    val url: String,
    val httpUrl: String?,
    val httpsUrl: String?,
    val fromSystem: Boolean,
)

/**
 * Lee la URL de detección de conectividad del sistema sin cambiarla.
 *
 * Android publica las claves `captive_portal_http_url`, `captive_portal_https_url`
 * y `captive_portal_server` en los ajustes globales. Solo se leen; la app no
 * modifica ningún ajuste.
 */
@Singleton
class CaptivePortalSystem @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun read(): SystemPortalInfo {
        val resolver = context.contentResolver
        val httpUrl = readGlobal(resolver, KEY_HTTP_URL)
        val httpsUrl = readGlobal(resolver, KEY_HTTPS_URL)
        val server = readGlobal(resolver, KEY_SERVER)
        val url = CaptivePortalMath.resolveSystemUrl(
            httpsUrl = httpsUrl,
            httpUrl = httpUrl,
            server = server,
        )
        return SystemPortalInfo(
            url = url,
            httpUrl = httpUrl,
            httpsUrl = httpsUrl,
            fromSystem = CaptivePortalMath.validUrl(httpUrl) != null ||
                CaptivePortalMath.validUrl(httpsUrl) != null ||
                !server.isNullOrBlank(),
        )
    }

    private fun readGlobal(
        resolver: android.content.ContentResolver,
        key: String,
    ): String? = runCatching {
        Settings.Global.getString(resolver, key)?.trim()?.takeIf { value -> value.isNotEmpty() }
    }.getOrNull()

    private companion object {
        const val KEY_HTTP_URL = "captive_portal_http_url"
        const val KEY_HTTPS_URL = "captive_portal_https_url"
        const val KEY_SERVER = "captive_portal_server"
    }
}
