package com.alexandersv010.asvtools.feature.security

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Huella SHA-256 en streaming y comparación de hashes. */
class FileFingerprintTest {

    @Test
    fun `sha256 of a known text`() {
        val hash = sha256OfStream(ByteArrayInputStream("abc".toByteArray()))
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            hash,
        )
    }

    @Test
    fun `sha256 of an empty file`() {
        val hash = sha256OfStream(ByteArrayInputStream(ByteArray(0)))
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            hash,
        )
    }

    @Test
    fun `progress reports the bytes read`() {
        val data = ByteArray(200_000) { index -> (index % 251).toByte() }
        val reads = mutableListOf<Long>()
        sha256OfStream(ByteArrayInputStream(data)) { read -> reads += read }
        assertTrue(reads.isNotEmpty())
        assertEquals(200_000L, reads.last())
    }

    @Test
    fun `hashes match ignoring case and spaces`() {
        val hash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertTrue(hashesMatch(hash, hash.uppercase()))
        assertTrue(hashesMatch(hash, hash.chunked(8).joinToString(" ")))
        assertFalse(hashesMatch(hash, "0".repeat(64)))
        assertFalse(hashesMatch("", ""))
        assertFalse(hashesMatch(hash, "no es un hash"))
    }

    @Test
    fun `normalize removes spaces and dashes`() {
        val hash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertEquals(hash, normalizeHash(hash.uppercase().chunked(16).joinToString("-")))
    }
}
