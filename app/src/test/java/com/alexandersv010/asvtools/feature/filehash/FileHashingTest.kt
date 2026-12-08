package com.alexandersv010.asvtools.feature.filehash

import java.io.File
import java.nio.charset.StandardCharsets
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comparación de hashes con archivos temporales, sin tocar Android. */
class FileHashingTest {

    private val tempFiles = mutableListOf<File>()

    @After
    fun cleanUp() {
        tempFiles.forEach { file -> file.delete() }
        tempFiles.clear()
    }

    private fun tempFile(content: String): File {
        val file = File.createTempFile("asvtools-hash-", ".bin")
        file.writeText(content, StandardCharsets.UTF_8)
        tempFiles += file
        return file
    }

    private fun digestsOf(file: File, bufferSize: Int = FileHashing.BUFFER_SIZE) =
        file.inputStream().use { input ->
            FileHashing.digests(input = input, bufferSize = bufferSize)
        }

    @Test
    fun `los hashes del archivo vacio son los conocidos`() {
        val hashes = digestsOf(tempFile(""))

        assertEquals("d41d8cd98f00b204e9800998ecf8427e", hashes[HashAlgorithm.MD5])
        assertEquals("da39a3ee5e6b4b0d3255bfef95601890afd80709", hashes[HashAlgorithm.SHA1])
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            hashes[HashAlgorithm.SHA256],
        )
    }

    @Test
    fun `los hashes de abc son los conocidos`() {
        val hashes = digestsOf(tempFile("abc"))

        assertEquals("900150983cd24fb0d6963f7d28e17f72", hashes[HashAlgorithm.MD5])
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", hashes[HashAlgorithm.SHA1])
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            hashes[HashAlgorithm.SHA256],
        )
    }

    @Test
    fun `el muestreo por bloques no cambia el resultado`() {
        val content = "AsvTools compara archivos grandes por bloques sin cargarlos en memoria."

        assertEquals(digestsOf(tempFile(content)), digestsOf(tempFile(content), bufferSize = 3))
    }

    @Test
    fun `dos archivos iguales son identicos`() {
        val content = "misma copia exacta\n"

        assertTrue(digestsMatch(digestsOf(tempFile(content)), digestsOf(tempFile(content))))
    }

    @Test
    fun `un byte distinto hace que no coincidan`() {
        val first = digestsOf(tempFile("copia A"))
        val second = digestsOf(tempFile("copia B"))

        assertFalse(digestsMatch(first, second))
        assertFalse(first[HashAlgorithm.SHA256] == second[HashAlgorithm.SHA256])
    }

    @Test
    fun `el tamano distinto se detecta sin comparar hashes`() {
        val small = tempFile("a").length()
        val large = tempFile("abcdef").length()

        assertFalse(small == large)
    }

    @Test
    fun `el progreso llega al final`() {
        val file = tempFile("x".repeat(200))
        var lastProgress = 0f

        file.inputStream().use { input ->
            FileHashing.digests(
                input = input,
                totalBytes = file.length(),
                bufferSize = 16,
                onProgress = { value -> lastProgress = value },
            )
        }

        assertEquals(1f, lastProgress, 0.0001f)
    }

    @Test
    fun `solo se calculan los algoritmos pedidos`() {
        val hashes = tempFile("abc").inputStream().use { input ->
            FileHashing.digests(input = input, algorithms = listOf(HashAlgorithm.SHA256))
        }

        assertEquals(1, hashes.size)
        assertTrue(hashes.containsKey(HashAlgorithm.SHA256))
    }
}
