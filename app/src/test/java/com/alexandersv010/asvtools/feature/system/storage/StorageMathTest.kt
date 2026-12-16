package com.alexandersv010.asvtools.feature.system.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Agrupación por tipo de archivo y detección de duplicados por tamaño y hash. */
class StorageMathTest {

    private fun file(
        id: Long,
        name: String,
        size: Long,
        mime: String = "",
    ) = StorageFileInfo(
        id = id,
        name = name,
        path = "Download/$name",
        sizeBytes = size,
        mimeType = mime,
        uri = "content://media/$id",
    )

    @Test
    fun `clasifica archivos por mime y por extension`() {
        assertEquals(StorageCategory.IMAGES, StorageMath.categoryOf("image/jpeg", "foto"))
        assertEquals(StorageCategory.IMAGES, StorageMath.categoryOf(null, "foto.HEIC"))
        assertEquals(StorageCategory.VIDEOS, StorageMath.categoryOf("video/mp4", "clip"))
        assertEquals(StorageCategory.AUDIO, StorageMath.categoryOf("", "cancion.mp3"))
        assertEquals(StorageCategory.DOCUMENTS, StorageMath.categoryOf("application/pdf", "factura.pdf"))
        assertEquals(StorageCategory.DOCUMENTS, StorageMath.categoryOf("", "notas.txt"))
        assertEquals(StorageCategory.APPS, StorageMath.categoryOf("", "juego.apk"))
        assertEquals(StorageCategory.OTHER, StorageMath.categoryOf("application/zip", "copia.zip"))
    }

    @Test
    fun `agrupa por tipo con totales y ordena de mayor a menor`() {
        val files = listOf(
            file(1, "a.jpg", 300, "image/jpeg"),
            file(2, "b.jpg", 200, "image/jpeg"),
            file(3, "c.mp4", 900, "video/mp4"),
            file(4, "d.pdf", 400, "application/pdf"),
            file(5, "e.bin", 100, "application/octet-stream"),
        )
        val groups = StorageMath.groupByCategory(files)

        assertEquals(StorageCategory.VIDEOS, groups.first().category)
        assertEquals(900L, groups.first().bytes)
        assertEquals(1, groups.first().fileCount)
        val images = groups.first { group -> group.category == StorageCategory.IMAGES }
        assertEquals(500L, images.bytes)
        assertEquals(2, images.fileCount)
        val documents = groups.first { group -> group.category == StorageCategory.DOCUMENTS }
        assertEquals(400L, documents.bytes)
        assertEquals(StorageCategory.OTHER, groups.last().category)
    }

    @Test
    fun `los mayores salen ordenados y limitados`() {
        val files = listOf(
            file(1, "uno", 10),
            file(2, "dos", 50),
            file(3, "tres", 30),
        )
        val largest = StorageMath.largest(files, limit = 2)
        assertEquals(listOf(2L, 3L), largest.map { item -> item.id })
    }

    @Test
    fun `solo agrupa tamanos repetidos y por encima del minimo`() {
        val files = listOf(
            file(1, "a.bin", 100_000),
            file(2, "b.bin", 100_000),
            file(3, "c.bin", 100_000),
            file(4, "unico.bin", 80_000),
            file(5, "peque.bin", 1_000),
            file(6, "peque2.bin", 1_000),
        )
        val groups = StorageMath.sizeGroups(files, minSizeBytes = 32_768)
        assertEquals(1, groups.size)
        assertEquals(100_000L, groups.first().sizeBytes)
        assertEquals(3, groups.first().files.size)
    }

    @Test
    fun `agrupa duplicados por hash completo y calcula lo que sobra`() {
        val a = file(1, "foto.jpg", 50_000, "image/jpeg")
        val b = file(2, "copia.jpg", 50_000, "image/jpeg")
        val c = file(3, "otra.jpg", 50_000, "image/jpeg")
        val big1 = file(4, "video.mp4", 200_000, "video/mp4")
        val big2 = file(5, "video copia.mp4", 200_000, "video/mp4")
        val small1 = file(6, "nota.txt", 1_000, "text/plain")
        val small2 = file(7, "nota copia.txt", 1_000, "text/plain")

        val entries = listOf(
            DuplicateEntry(a, "aaa"),
            DuplicateEntry(b, "aaa"),
            DuplicateEntry(c, "bbb"),
            DuplicateEntry(big1, "ccc"),
            DuplicateEntry(big2, "ccc"),
            DuplicateEntry(small1, "ddd"),
            DuplicateEntry(small2, "ddd"),
        )
        val groups = StorageMath.groupDuplicates(entries, minSizeBytes = 32_768)

        assertEquals(2, groups.size)
        assertEquals("ccc", groups.first().hash)
        assertEquals(2, groups.first().files.size)
        assertEquals(200_000L, groups.first().wastedBytes)
        assertEquals("aaa", groups[1].hash)
        assertEquals(listOf(2L, 1L), groups[1].files.map { item -> item.id })
        assertEquals(50_000L, groups[1].wastedBytes)
    }

    @Test
    fun `un mismo archivo repetido en la lista no cuenta como duplicado`() {
        val a = file(1, "foto.jpg", 50_000, "image/jpeg")
        val groups = StorageMath.groupDuplicates(
            listOf(DuplicateEntry(a, "aaa"), DuplicateEntry(a, "aaa")),
            minSizeBytes = 32_768,
        )
        assertTrue(groups.isEmpty())
    }

    @Test
    fun `formatea tamanos en espanol`() {
        assertEquals("500 B", StorageMath.formatSize(500))
        assertEquals("1,0 MB", StorageMath.formatSize(1_048_576))
        assertEquals("1,5 GB", StorageMath.formatSize(1_610_612_736))
    }
}
