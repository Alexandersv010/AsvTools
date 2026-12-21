package com.alexandersv010.asvtools.feature.updates

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Verifica el APK descargado antes de ofrecer su instalación.
 *
 * Calcula su SHA-256, lee el paquete y el certificado de firma del archivo y
 * los compara con los datos del Release y con la app instalada.
 */
@Singleton
class ApkFileVerifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** SHA-256 en hexadecimal del archivo. */
    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    /** SHA-256 en hexadecimal de la app instalada actualmente. */
    @Suppress("DEPRECATION")
    fun installedSignerSha256(): String? {
        val manager = context.packageManager
        val info = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                manager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES,
                )
            } else {
                manager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Exception) {
            null
        } ?: return null
        return signerSha256(info)
    }

    /** Lee tamaño, hash, firma y paquete del APK en disco. */
    fun readApkFacts(file: File): ApkFacts {
        val manager = context.packageManager
        val info = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                manager.getPackageArchiveInfo(
                    file.absolutePath,
                    PackageManager.GET_SIGNING_CERTIFICATES,
                )
            } else {
                manager.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Exception) {
            null
        }
        return ApkFacts(
            sizeBytes = file.length(),
            sha256 = sha256(file),
            signerSha256 = info?.let(::signerSha256),
            packageName = info?.packageName,
        )
    }

    /** Valida el APK contra el asset del Release y la app instalada; null si es válido. */
    fun verify(asset: ReleaseAsset, file: File): DownloadError? {
        if (!file.exists()) return DownloadError.IO
        val facts = readApkFacts(file)
        return UpdateLogic.validateApk(
            asset = asset,
            facts = facts,
            installedPackage = context.packageName,
            installedSignerSha256 = installedSignerSha256(),
        )
    }

    @Suppress("DEPRECATION")
    private fun signerSha256(info: PackageInfo): String? {
        val signatures: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            when {
                signingInfo == null -> null
                signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
                else -> signingInfo.signingCertificateHistory
            }
        } else {
            info.signatures
        }
        return signatures?.firstOrNull()?.let { signature -> sha256Hex(signature.toByteArray()) }
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).toHex()

    private fun ByteArray.toHex(): String = joinToString(separator = "") { byte ->
        "%02x".format(byte)
    }
}
