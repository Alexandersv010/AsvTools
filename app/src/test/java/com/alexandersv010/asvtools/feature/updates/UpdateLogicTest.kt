package com.alexandersv010.asvtools.feature.updates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {

    private val digest = "a".repeat(64)

    private fun asset(
        name: String = "AsvTools-1.29.0.apk",
        url: String = "https://github.com/Alexandersv010/AsvTools/releases/download/v1.29.0/$name",
        size: Long = 7_500_000L,
        sha: String? = digest,
    ) = ReleaseAsset(name = name, downloadUrl = url, sizeBytes = size, sha256 = sha)

    private fun release(
        version: String = "1.29.0",
        assets: List<ReleaseAsset> = listOf(asset()),
        notes: String = "- Novedades",
    ) = GithubRelease(
        tagName = "v$version",
        versionName = version,
        htmlUrl = "https://github.com/Alexandersv010/AsvTools/releases/tag/v$version",
        notes = notes,
        assets = assets,
    )

    private fun json(
        tag: String = "v1.29.0",
        assets: String = """
            [
              {"name":"AsvTools-1.29.0.apk","browser_download_url":"https://github.com/x/AsvTools-1.29.0.apk","size":7500000,"digest":"sha256:$digest"},
              {"name":"AsvTools-1.29.0.apk.sha256","browser_download_url":"https://github.com/x/AsvTools-1.29.0.apk.sha256","size":80}
            ]
        """.trimIndent(),
    ) = """
        {
          "tag_name": "$tag",
          "html_url": "https://github.com/Alexandersv010/AsvTools/releases/tag/$tag",
          "body": "## Novedades\n\n- **Comprobación** al iniciar",
          "assets": $assets
        }
    """.trimIndent()

    @Test
    fun compareVersionNamesOrdersByNumericParts() {
        assertTrue(UpdateLogic.compareVersionNames("1.29.0", "1.28.0") > 0)
        assertTrue(UpdateLogic.compareVersionNames("1.30.0", "1.29.9") > 0)
        assertTrue(UpdateLogic.compareVersionNames("1.29.0", "1.29.1") < 0)
        assertEquals(0, UpdateLogic.compareVersionNames("1.29.0", "1.29.0"))
        assertEquals(0, UpdateLogic.compareVersionNames("v1.29.0", "1.29.0"))
        assertEquals(0, UpdateLogic.compareVersionNames("1.29", "1.29.0"))
        assertTrue(UpdateLogic.compareVersionNames("2.0.0", "1.99.99") > 0)
    }

    @Test
    fun normalizeVersionRemovesPrefixAndSuffixes() {
        assertEquals("1.29.0", UpdateLogic.normalizeVersion("v1.29.0"))
        assertEquals("1.29.0", UpdateLogic.normalizeVersion(" V1.29.0 "))
        assertEquals("1.29.0", UpdateLogic.normalizeVersion("1.29.0-beta.1"))
        assertEquals("1.29.0", UpdateLogic.normalizeVersion("1.29.0+42"))
        assertEquals(listOf(1, 29, 0), UpdateLogic.versionParts("v1.29.0"))
        assertEquals(listOf(0), UpdateLogic.versionParts(""))
    }

    @Test
    fun isNewerUsesNameAndFallsBackToVersionCode() {
        assertTrue(UpdateLogic.isNewer("1.29.0", null, "1.28.0", 41))
        assertTrue(UpdateLogic.isNewer("1.28.0", 43, "1.28.0", 41))
        assertFalse(UpdateLogic.isNewer("1.28.0", 41, "1.28.0", 41))
        assertFalse(UpdateLogic.isNewer("1.27.0", null, "1.28.0", 41))
        assertTrue(UpdateLogic.isNewer("1.29.0", 43, "1.29.0", 42))
        assertFalse(UpdateLogic.isNewer("1.29.0", 42, "1.29.0", 42))
        assertFalse(UpdateLogic.isNewer("1.29.0", null, "1.29.0", 42))
    }

    @Test
    fun shouldCheckOnLaunchRunsAtMostOncePerDay() {
        val now = 1_000_000_000_000L
        assertTrue(UpdateLogic.shouldCheckOnLaunch(null, now, enabled = true))
        assertTrue(UpdateLogic.shouldCheckOnLaunch(0L, now, enabled = true))
        assertFalse(UpdateLogic.shouldCheckOnLaunch(null, now, enabled = false))
        assertFalse(UpdateLogic.shouldCheckOnLaunch(now - 23 * 3_600_000L, now, enabled = true))
        assertTrue(UpdateLogic.shouldCheckOnLaunch(now - 24 * 3_600_000L, now, enabled = true))
        assertTrue(UpdateLogic.shouldCheckOnLaunch(now + 5_000L, now, enabled = true))
    }

    @Test
    fun isIgnoredMatchesSameVersionWithOrWithoutPrefix() {
        assertFalse(UpdateLogic.isIgnored(null, "1.29.0"))
        assertFalse(UpdateLogic.isIgnored("  ", "1.29.0"))
        assertTrue(UpdateLogic.isIgnored("1.29.0", "v1.29.0"))
        assertTrue(UpdateLogic.isIgnored("v1.29.0", "1.29.0"))
        assertFalse(UpdateLogic.isIgnored("1.28.0", "1.29.0"))
    }

    @Test
    fun parseDigestAcceptsOnlySha256Hex() {
        assertEquals(digest, UpdateLogic.parseDigest("sha256:$digest"))
        assertEquals(digest, UpdateLogic.parseDigest("SHA256:${digest.uppercase()}"))
        assertNull(UpdateLogic.parseDigest("sha512:$digest"))
        assertNull(UpdateLogic.parseDigest("sha256:abc"))
        assertNull(UpdateLogic.parseDigest("sha256:${"z".repeat(64)}"))
        assertNull(UpdateLogic.parseDigest(null))
    }

    @Test
    fun parseGithubReleaseReadsTagNotesAndAssets() {
        val parsed = UpdateLogic.parseGithubRelease(json())
        assertNotNull(parsed)
        parsed!!
        assertEquals("v1.29.0", parsed.tagName)
        assertEquals("1.29.0", parsed.versionName)
        assertEquals(2, parsed.assets.size)
        assertEquals(7_500_000L, parsed.assets[0].sizeBytes)
        assertEquals(digest, parsed.assets[0].sha256)
        assertNull(parsed.assets[1].sha256)
    }

    @Test
    fun parseGithubReleaseRejectsBadInput() {
        assertNull(UpdateLogic.parseGithubRelease("no es json"))
        assertNull(UpdateLogic.parseGithubRelease("""{"html_url":"https://github.com/x","assets":[]}"""))
        assertNull(UpdateLogic.parseGithubRelease("""{"tag_name":"v1.29.0","html_url":"http://inseguro","assets":[]}"""))
        assertNull(UpdateLogic.parseGithubRelease("""{"tag_name":"","html_url":"https://github.com/x","assets":[]}"""))
    }

    @Test
    fun parseGithubReleaseDropsUnsafeAssetUrls() {
        val parsed = UpdateLogic.parseGithubRelease(
            json(
                assets = """
                    [
                      {"name":"malo.apk","browser_download_url":"http://inseguro/x.apk","size":10},
                      {"name":"AsvTools-1.29.0.apk","browser_download_url":"https://github.com/x/a.apk","size":20}
                    ]
                """.trimIndent(),
            ),
        )
        assertNotNull(parsed)
        assertEquals(1, parsed!!.assets.size)
        assertEquals("AsvTools-1.29.0.apk", parsed.assets[0].name)
    }

    @Test
    fun pickApkAssetPrefersVersionedReleaseApk() {
        val assets = listOf(
            asset(name = "AsvTools-1.29.0.apk.sha256"),
            asset(name = "AsvTools-1.29.0-debug.apk"),
            asset(name = "AsvTools-1.29.0.apk"),
        )
        assertEquals("AsvTools-1.29.0.apk", UpdateLogic.pickApkAsset("1.29.0", assets)?.name)
    }

    @Test
    fun pickApkAssetFallsBackToGenericOrFirstApk() {
        val generic = listOf(
            asset(name = "notes.txt"),
            asset(name = "AsvTools.apk"),
            asset(name = "otro.apk"),
        )
        assertEquals("AsvTools.apk", UpdateLogic.pickApkAsset("1.29.0", generic)?.name)

        val onlyOther = listOf(asset(name = "release.apk"), asset(name = "AsvTools-1.29.0-debug.apk"))
        assertEquals("release.apk", UpdateLogic.pickApkAsset("1.29.0", onlyOther)?.name)
    }

    @Test
    fun pickApkAssetReturnsNullWhenThereIsNoApk() {
        val assets = listOf(
            asset(name = "AsvTools-1.29.0.apk.sha256"),
            asset(name = "AsvTools-1.29.0.apk", url = "http://inseguro/a.apk"),
        )
        assertNull(UpdateLogic.pickApkAsset("1.29.0", assets))
        assertNull(UpdateLogic.pickApkAsset("1.29.0", emptyList()))
    }

    @Test
    fun shortNotesCleansMarkdownAndTruncates() {
        val cleaned = UpdateLogic.shortNotes("## Título\n\n- **Uno** con `código`\n- Dos")
        assertEquals("Título\n- Uno con código\n- Dos", cleaned)

        val long = UpdateLogic.shortNotes("a".repeat(500), maxChars = 20)
        assertEquals(20, long.length)
        assertTrue(long.endsWith("…"))
        assertEquals("", UpdateLogic.shortNotes("   \n\n  "))
    }

    @Test
    fun classifyHttpCodeMapsPrivateRepoAndNetworkErrors() {
        assertNull(UpdateLogic.classifyHttpCode(200))
        assertEquals(UpdateError.NOT_FOUND, UpdateLogic.classifyHttpCode(404))
        assertEquals(UpdateError.FORBIDDEN, UpdateLogic.classifyHttpCode(401))
        assertEquals(UpdateError.FORBIDDEN, UpdateLogic.classifyHttpCode(403, rateLimitRemaining = 55))
        assertEquals(UpdateError.FORBIDDEN, UpdateLogic.classifyHttpCode(403))
        assertEquals(UpdateError.RATE_LIMITED, UpdateLogic.classifyHttpCode(403, rateLimitRemaining = 0))
        assertEquals(UpdateError.RATE_LIMITED, UpdateLogic.classifyHttpCode(429))
        assertEquals(UpdateError.SERVER_ERROR, UpdateLogic.classifyHttpCode(502))
        assertEquals(UpdateError.BAD_RESPONSE, UpdateLogic.classifyHttpCode(418))
    }

    @Test
    fun classifyDownloadCodeSeparatesAccessFromServerErrors() {
        assertNull(UpdateLogic.classifyDownloadCode(200))
        assertNull(UpdateLogic.classifyDownloadCode(206))
        assertEquals(DownloadError.ACCESS, UpdateLogic.classifyDownloadCode(401))
        assertEquals(DownloadError.ACCESS, UpdateLogic.classifyDownloadCode(403))
        assertEquals(DownloadError.ACCESS, UpdateLogic.classifyDownloadCode(404))
        assertEquals(DownloadError.HTTP, UpdateLogic.classifyDownloadCode(500))
    }

    @Test
    fun evaluateCheckReturnsAvailableForNewerRelease() {
        val outcome = UpdateLogic.evaluateCheck(release(), null, "1.28.0", 41, null)
        assertTrue(outcome is UpdateCheckOutcome.Available)
        outcome as UpdateCheckOutcome.Available
        assertEquals("1.29.0", outcome.release.versionName)
        assertEquals("AsvTools-1.29.0.apk", outcome.asset.name)
    }

    @Test
    fun evaluateCheckReturnsUpToDateForSameOrOlderRelease() {
        assertTrue(UpdateLogic.evaluateCheck(release("1.29.0"), null, "1.29.0", 42, null) is UpdateCheckOutcome.UpToDate)
        assertTrue(UpdateLogic.evaluateCheck(release("1.28.0"), null, "1.29.0", 42, null) is UpdateCheckOutcome.UpToDate)
        assertEquals(
            "1.29.0",
            (UpdateLogic.evaluateCheck(release("1.28.0"), null, "1.29.0", 42, null) as UpdateCheckOutcome.UpToDate).currentVersion,
        )
    }

    @Test
    fun evaluateCheckReturnsFailedWithoutReleaseOrOnError() {
        assertEquals(
            UpdateCheckOutcome.Failed(UpdateError.NOT_FOUND),
            UpdateLogic.evaluateCheck(null, UpdateError.NOT_FOUND, "1.29.0", 42, null),
        )
        assertEquals(
            UpdateCheckOutcome.Failed(UpdateError.NO_NETWORK),
            UpdateLogic.evaluateCheck(release(), UpdateError.NO_NETWORK, "1.29.0", 42, null),
        )
        assertEquals(
            UpdateCheckOutcome.Failed(UpdateError.BAD_RESPONSE),
            UpdateLogic.evaluateCheck(null, null, "1.29.0", 42, null),
        )
        assertEquals(
            UpdateCheckOutcome.Failed(UpdateError.NO_APK),
            UpdateLogic.evaluateCheck(release(assets = listOf(asset(name = "notas.txt"))), null, "1.28.0", 41, null),
        )
    }

    @Test
    fun evaluateCheckReturnsIgnoredForIgnoredVersion() {
        val outcome = UpdateLogic.evaluateCheck(release("1.29.0"), null, "1.28.0", 41, "1.29.0")
        assertEquals(UpdateCheckOutcome.Ignored("1.29.0"), outcome)
    }

    @Test
    fun progressPercentHandlesUnknownAndClamps() {
        assertNull(UpdateLogic.progressPercent(0, 0))
        assertNull(UpdateLogic.progressPercent(10, -5))
        assertEquals(0, UpdateLogic.progressPercent(0, 100))
        assertEquals(50, UpdateLogic.progressPercent(50, 100))
        assertEquals(100, UpdateLogic.progressPercent(100, 100))
        assertEquals(100, UpdateLogic.progressPercent(150, 100))
        assertEquals(0, UpdateLogic.progressPercent(-10, 100))
    }

    @Test
    fun wifiOnlyBlocksOnlyOnMeteredNetworks() {
        assertTrue(UpdateLogic.blockedByWifiOnly(wifiOnly = true, meteredNetwork = true))
        assertFalse(UpdateLogic.blockedByWifiOnly(wifiOnly = true, meteredNetwork = false))
        assertFalse(UpdateLogic.blockedByWifiOnly(wifiOnly = false, meteredNetwork = true))
    }

    @Test
    fun validationAcceptsValidApk() {
        val valid = ApkFacts(
            sizeBytes = 7_500_000L,
            sha256 = digest,
            signerSha256 = "b".repeat(64),
            packageName = "com.alexandersv010.asvtools",
        )
        assertNull(
            UpdateLogic.validateApk(
                asset = asset(),
                facts = valid,
                installedPackage = "com.alexandersv010.asvtools",
                installedSignerSha256 = "B".repeat(64),
            ),
        )
    }

    @Test
    fun validationRejectsSizeMismatch() {
        val facts = ApkFacts(7_400_000L, digest, "b".repeat(64), "com.alexandersv010.asvtools")
        assertEquals(
            DownloadError.SIZE_MISMATCH,
            UpdateLogic.validateApk(asset(), facts, "com.alexandersv010.asvtools", "b".repeat(64)),
        )
        assertNull(UpdateLogic.checkSize(0L, 10L))
        assertNull(UpdateLogic.checkSize(null, 10L))
    }

    @Test
    fun validationRejectsShaMismatchAndSkipsWhenMissing() {
        val facts = ApkFacts(7_500_000L, "c".repeat(64), "b".repeat(64), "com.alexandersv010.asvtools")
        assertEquals(
            DownloadError.SHA_MISMATCH,
            UpdateLogic.validateApk(asset(), facts, "com.alexandersv010.asvtools", "b".repeat(64)),
        )
        assertNull(UpdateLogic.checkSha256(null, "c".repeat(64)))
        assertNull(UpdateLogic.checkSha256("", "c".repeat(64)))
        assertNull(
            UpdateLogic.validateApk(
                asset = asset(sha = null),
                facts = facts,
                installedPackage = "com.alexandersv010.asvtools",
                installedSignerSha256 = "b".repeat(64),
            ),
        )
    }

    @Test
    fun validationRejectsDifferentSignerOrMissingSigner() {
        val facts = ApkFacts(7_500_000L, digest, "d".repeat(64), "com.alexandersv010.asvtools")
        assertEquals(
            DownloadError.SIGNATURE_MISMATCH,
            UpdateLogic.validateApk(asset(), facts, "com.alexandersv010.asvtools", "b".repeat(64)),
        )
        assertEquals(DownloadError.SIGNATURE_MISMATCH, UpdateLogic.checkSigner(null, "d".repeat(64)))
        assertEquals(DownloadError.SIGNATURE_MISMATCH, UpdateLogic.checkSigner("b".repeat(64), null))
        assertEquals(
            DownloadError.SIGNATURE_MISMATCH,
            UpdateLogic.validateApk(
                asset = asset(),
                facts = ApkFacts(7_500_000L, digest, null, "com.alexandersv010.asvtools"),
                installedPackage = "com.alexandersv010.asvtools",
                installedSignerSha256 = "b".repeat(64),
            ),
        )
    }

    @Test
    fun validationRejectsWrongPackageOrInvalidApk() {
        val otherPackage = ApkFacts(7_500_000L, digest, "b".repeat(64), "com.otra.app")
        assertEquals(
            DownloadError.PACKAGE_MISMATCH,
            UpdateLogic.validateApk(asset(), otherPackage, "com.alexandersv010.asvtools", "b".repeat(64)),
        )
        val notAnApk = ApkFacts(7_500_000L, digest, null, null)
        assertEquals(
            DownloadError.INVALID_APK,
            UpdateLogic.validateApk(asset(), notAnApk, "com.alexandersv010.asvtools", "b".repeat(64)),
        )
    }

    @Test
    fun safeFileNameRemovesUnsafeCharacters() {
        assertEquals("AsvTools-1.29.0.apk", UpdateLogic.safeFileName("AsvTools-1.29.0.apk"))
        assertEquals("a_b_c.apk", UpdateLogic.safeFileName("../a/b c.apk"))
        assertEquals("update.apk", UpdateLogic.safeFileName("..."))
    }
}
