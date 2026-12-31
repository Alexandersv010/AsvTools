package com.alexandersv010.asvtools.feature.utilities.duplicates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Agrupado de duplicados, regla de conservar uno y borrado tolerante a fallos. */
class DuplicateMathTest {

    private fun file(
        name: String,
        size: Long,
        folder: String = "DCIM",
        modified: Long = 0L,
    ) = ScannedFile(
        uri = "content://tree/$folder/$name",
        name = name,
        sizeBytes = size,
        lastModifiedMillis = modified,
        path = "$folder/$name",
    )

    @Test
    fun `solo los archivos que comparten tamano pasan a calcular su hash`() {
        val files = listOf(
            file("a.jpg", 100),
            file("b.jpg", 100),
            file("c.jpg", 50),
            file("d.jpg", 50),
            file("e.jpg", 100),
            file("unico.bin", 200),
            file("vacio1", 0),
            file("vacio2", 0),
        )
        val buckets = DuplicateMath.sizeCandidates(files)
        assertEquals(listOf(100L, 50L), buckets.map { bucket -> bucket.sizeBytes })
        assertEquals(listOf("a.jpg", "b.jpg", "e.jpg"), buckets[0].files.map { it.name })
        assertEquals(listOf("c.jpg", "d.jpg"), buckets[1].files.map { it.name })
    }

    @Test
    fun `agrupa por hash y tamano y descarta los unicos`() {
        val a = file("a.jpg", 100)
        val b = file("b.jpg", 100)
        val e = file("e.jpg", 100)
        val c = file("c.jpg", 50)
        val d = file("d.jpg", 50)
        val files = listOf(a, b, e, c, d)
        val hashes = mapOf(
            a.uri to "hash-1",
            b.uri to "hash-1",
            e.uri to "hash-2",
            c.uri to "hash-3",
            d.uri to "hash-3",
        )
        val groups = DuplicateMath.groups(files, hashes)
        assertEquals(2, groups.size)
        assertEquals("hash-1", groups[0].hash)
        assertEquals(100, groups[0].sizeBytes)
        assertEquals(listOf("a.jpg", "b.jpg"), groups[0].files.map { it.name })
        assertEquals(100L, groups[0].wastedBytes)
        assertEquals("hash-3", groups[1].hash)
        assertEquals(50L, groups[1].wastedBytes)
        assertEquals("hash-1:100", groups[0].key)
        assertTrue(groups.none { group -> group.files.any { file -> file.uri == e.uri } })
    }

    @Test
    fun `mismo tamano con distinto hash no es duplicado`() {
        val a = file("a.bin", 64)
        val b = file("b.bin", 64)
        val groups = DuplicateMath.groups(
            files = listOf(a, b),
            hashes = mapOf(a.uri to "uno", b.uri to "dos"),
        )
        assertTrue(groups.isEmpty())
    }

    @Test
    fun `no se pueden marcar todas las copias de un grupo`() {
        val a = file("a.bin", 10)
        val b = file("b.bin", 10)
        val c = file("c.bin", 10)
        val group = DuplicateGroup("h", 10, listOf(a, b, c))
        var selected = emptySet<String>()

        assertTrue(DuplicateMath.canSelect(group, selected, a.uri))
        selected = DuplicateMath.toggle(group, selected, a.uri)
        assertEquals(setOf(a.uri), selected)

        selected = DuplicateMath.toggle(group, selected, b.uri)
        assertEquals(setOf(a.uri, b.uri), selected)
        assertFalse(DuplicateMath.canSelect(group, selected, c.uri))
        assertEquals(selected, DuplicateMath.toggle(group, selected, c.uri))
        assertEquals(2, DuplicateMath.selectedInGroup(group, selected))

        // Desmarcar siempre se puede.
        assertTrue(DuplicateMath.canSelect(group, selected, a.uri))
        selected = DuplicateMath.toggle(group, selected, a.uri)
        assertEquals(setOf(b.uri), selected)
        assertFalse(DuplicateMath.canSelect(group, selected, "otro"))

        assertEquals(1, DuplicateMath.selectedCount(listOf(group), selected))
        assertEquals(10L, DuplicateMath.selectedBytes(listOf(group), selected))
    }

    @Test
    fun `seleccionar copias conserva la primera y permite volver atras`() {
        val a = file("a.bin", 10)
        val b = file("b.bin", 10)
        val c = file("c.bin", 10)
        val group = DuplicateGroup("h", 10, listOf(a, b, c))
        val selected = DuplicateMath.keepFirst(group, setOf(a.uri))
        assertEquals(setOf(b.uri, c.uri), selected)
        assertEquals(20L, DuplicateMath.selectedBytes(listOf(group), selected))

        // Con la regla aplicada, el último sin marcar (a) no se puede marcar.
        assertFalse(DuplicateMath.canSelect(group, selected, a.uri))
    }

    @Test
    fun `borrar conserva al menos uno aunque la seleccion venga manipulada`() {
        val a = file("a.bin", 10)
        val b = file("b.bin", 10)
        val c = file("c.bin", 10)
        val group = DuplicateGroup("h", 10, listOf(a, b, c))
        val all = setOf(a.uri, b.uri, c.uri)
        val candidates = DuplicateMath.deleteCandidates(listOf(group), all)
        assertEquals(listOf(a.uri, b.uri), candidates.map { file -> file.uri })
        assertEquals(1, group.files.size - candidates.size)

        val onlyB = DuplicateMath.deleteCandidates(listOf(group), setOf(b.uri))
        assertEquals(listOf(b.uri), onlyB.map { file -> file.uri })
        assertTrue(DuplicateMath.deleteCandidates(listOf(group), emptySet()).isEmpty())
    }

    @Test
    fun `tras borrar se quitan los grupos sin duplicados y los fallos siguen en la lista`() {
        val a = file("a.bin", 10)
        val b = file("b.bin", 10)
        val c = file("c.bin", 10)
        val x = file("x.bin", 20)
        val y = file("y.bin", 20)
        val z = file("z.bin", 20)
        val g1 = DuplicateGroup("uno", 10, listOf(a, b, c))
        val g2 = DuplicateGroup("dos", 20, listOf(x, y, z))

        // Se borran a y b del primer grupo (queda c, desaparece) y x del segundo.
        // y falla y z no estaba marcado: el segundo grupo sigue con y y z.
        val remaining = DuplicateMath.afterDelete(
            groups = listOf(g1, g2),
            deletedUris = setOf(a.uri, b.uri, x.uri),
        )
        assertEquals(1, remaining.size)
        assertEquals("dos", remaining[0].hash)
        assertEquals(listOf("y.bin", "z.bin"), remaining[0].files.map { it.name })
        assertEquals(20L, remaining[0].wastedBytes)

        val untouched = DuplicateMath.afterDelete(listOf(g1, g2), emptySet())
        assertEquals(2, untouched.size)
        assertNull(untouched.firstOrNull { group -> group.hash == "tres" })
    }
}
