package com.alexandersv010.asvtools.feature.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Firmas repetidas y nombres parecidos, sin Android. */
class SecuritySignaturesTest {

    private fun app(
        packageName: String,
        label: String,
        sha: String? = "AA:BB",
        subject: String = "CN=Dev",
    ): InstalledAppInfo = InstalledAppInfo(
        packageName = packageName,
        label = label,
        versionName = "1.0",
        installer = "com.android.vending",
        sideloaded = false,
        isSystem = false,
        apkBytes = 0L,
        targetSdk = 34,
        minSdk = 26,
        installedAt = 0L,
        updatedAt = 0L,
        signature = sha?.let { value ->
            AppSignature(sha256 = value, subject = subject, algorithm = "SHA256withRSA")
        },
        signals = AppSignals(targetSdk = 34),
        permissions = emptyList(),
    )

    @Test
    fun `edit distance counts changes`() {
        assertEquals(0, editDistance("banco", "banco"))
        assertEquals(1, editDistance("banco", "banca"))
        assertEquals(3, editDistance("", "abc"))
        assertEquals(3, editDistance("abc", ""))
        assertEquals(3, editDistance("kitten", "sitting"))
    }

    @Test
    fun `names are compared without accents or spaces`() {
        assertEquals(100, nameSimilarity("Banco Sol", "bancosol"))
        assertEquals(100, nameSimilarity("Música", "musica"))
        assertTrue(nameSimilarity("Banco Sol", "Banco Sur") < 100)
        assertEquals(0, nameSimilarity("", "algo"))
    }

    @Test
    fun `same certificate groups different apps`() {
        val apps = listOf(
            app("com.dev.uno", "Uno", sha = "AA"),
            app("com.dev.dos", "Dos", sha = "AA"),
            app("com.otro.app", "Otra", sha = "BB"),
        )
        val groups = repeatedSignatures(apps)
        assertEquals(1, groups.size)
        assertEquals("AA", groups.first().sha256)
        assertEquals(listOf("Dos", "Uno"), groups.first().apps.map { entry -> entry.label })
    }

    @Test
    fun `a single app is not a group`() {
        val apps = listOf(
            app("com.dev.uno", "Uno", sha = "AA"),
            app("com.otro.app", "Otra", sha = "BB"),
        )
        assertTrue(repeatedSignatures(apps).isEmpty())
    }

    @Test
    fun `similar names with different certificates are a pair`() {
        val apps = listOf(
            app("com.falso.banco", "Banco Sol", sha = "AA"),
            app("com.real.banco", "Banco Sol", sha = "BB"),
        )
        val pairs = similarNamePairs(apps)
        assertEquals(1, pairs.size)
        assertEquals(100, pairs.first().similarity)
        assertTrue(similarNamePairs(apps, threshold = 101).isEmpty())
    }

    @Test
    fun `same developer with similar name is not a pair`() {
        val apps = listOf(
            app("com.dev.uno", "Banco Sol", sha = "AA"),
            app("com.dev.dos", "Banco Sol Pro", sha = "AA"),
        )
        assertTrue(similarNamePairs(apps).isEmpty())
    }

    @Test
    fun `names below the threshold are not a pair`() {
        val apps = listOf(
            app("com.uno", "Banco Sol", sha = "AA"),
            app("com.dos", "Banco Mar", sha = "BB"),
        )
        assertTrue(similarNamePairs(apps, threshold = 85).isEmpty())
        assertTrue(similarNamePairs(apps, threshold = 60).isNotEmpty())
    }

    @Test
    fun `apps without certificate are not compared`() {
        val apps = listOf(
            app("com.uno", "Banco Sol", sha = null),
            app("com.dos", "Banco Sol", sha = "BB"),
            app("com.tres", "Banco Sol", sha = null),
        )
        assertTrue(similarNamePairs(apps).isEmpty())
    }

    @Test
    fun `pairs are sorted by similarity`() {
        val apps = listOf(
            app("com.a", "Banco Sol", sha = "A1"),
            app("com.b", "Banco Sol", sha = "B1"),
            app("com.c", "Banco So", sha = "C1"),
        )
        val pairs = similarNamePairs(apps)
        assertTrue(pairs.size >= 2)
        assertEquals(
            pairs.map { pair -> pair.similarity }.sortedDescending(),
            pairs.map { pair -> pair.similarity },
        )
    }
}
