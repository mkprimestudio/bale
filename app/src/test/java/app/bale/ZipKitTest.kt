package app.bale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZipKitTest {

    private fun archive(): ByteArray = ZipKit.create(
        listOf("notes.txt", "photos/one.jpg", "data.csv"),
        listOf("hello".toByteArray(), ByteArray(2048) { 7 }, "a,b\n1,2\n".toByteArray()),
        6
    )

    @Test
    fun createsThenListsEntries() {
        val entries = ZipKit.list(archive())
        assertEquals(3, entries.size)
        assertEquals("notes.txt", entries[0].name)
        assertEquals("photos/one.jpg", entries[1].name)
        assertEquals(2048, entries[1].size)
    }

    @Test
    fun roundTripsContents() {
        val files = ZipKit.extract(archive())
        assertEquals(3, files.size)
        assertEquals("hello", String(files["notes.txt"]!!))
        assertEquals(2048, files["photos/one.jpg"]!!.size)
    }

    @Test
    fun zipSlipIsStripped() {
        assertEquals("etc/passwd", ZipKit.safeName("/etc/passwd"))
        assertEquals("file", ZipKit.safeName("../../"))
        assertEquals("a/b", ZipKit.safeName("a/./b"))
        assertEquals("file", ZipKit.safeName(null))
    }

    @Test
    fun duplicateNamesGetSuffixes() {
        val zip = ZipKit.create(listOf("a.txt", "a.txt"), listOf(ByteArray(1), ByteArray(1)), 6)
        val names = ZipKit.list(zip).map { it.name }
        assertEquals(listOf("a.txt", "a-2.txt"), names)
    }

    @Test
    fun rejectsThingsThatAreNotZip() {
        var failed = false
        try { ZipKit.list("nope".toByteArray()) } catch (e: java.io.IOException) { failed = true }
        assertTrue(failed)
    }

    @Test
    fun humanSizeReadsNaturally() {
        assertEquals("512 B", ZipKit.humanSize(512))
        assertEquals("2.0 KB", ZipKit.humanSize(2048))
        assertEquals("1.5 MB", ZipKit.humanSize(1572864))
    }
}
