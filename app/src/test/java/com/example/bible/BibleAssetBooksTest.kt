package com.example.bible

import com.example.bible.data.BibleCanon
import com.example.bible.data.TranslationId
import com.example.bible.data.db.BibleAssetBooks
import com.example.bible.data.isInterlinear
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPOutputStream

class BibleAssetBooksTest {

    @Test
    fun canonicalIdsFixAlexeevTyposAndMissingUnderscores() {
        assertEquals("1_samuel", BibleAssetBooks.canonicalBibleBookId("1samasuel"))
        assertEquals("2_samuel", BibleAssetBooks.canonicalBibleBookId("2samasuel"))
        assertEquals("1_samuel", BibleAssetBooks.canonicalBibleBookId("1samuel"))
        assertEquals("1_chronicles", BibleAssetBooks.canonicalBibleBookId("1chronicles"))
        assertEquals("song_of_solomon", BibleAssetBooks.canonicalBibleBookId("songofsolomon"))
        assertEquals("1_samuel", BibleAssetBooks.canonicalBibleBookId("1_samuel"))
        assertEquals("genesis", BibleAssetBooks.canonicalBibleBookId("genesis"))
    }

    @Test
    fun bookIdFromGzipAndPlainAssetNames() {
        assertEquals("genesis", BibleAssetBooks.bookIdFromAssetFileName("genesis.json"))
        assertEquals("genesis", BibleAssetBooks.bookIdFromAssetFileName("genesis.json.gz"))
        assertEquals("1_samuel", BibleAssetBooks.bookIdFromAssetFileName("1samasuel.json.gz"))
        assertEquals("1_samuel", BibleAssetBooks.bookIdFromAssetFileName("1_samuel.json"))
        assertEquals(null, BibleAssetBooks.bookIdFromAssetFileName("readme.txt"))
    }

    @Test
    fun decodeAssetTextReadsGzipAndPlainJson() {
        val json = """{"book":{"id":"genesis"}}"""
        assertEquals(json, BibleAssetBooks.decodeAssetText(json.toByteArray(Charsets.UTF_8)))
        val gzipped = ByteArrayOutputStream().use { out ->
            GZIPOutputStream(out).use { it.write(json.toByteArray(Charsets.UTF_8)) }
            out.toByteArray()
        }
        assertEquals(json, BibleAssetBooks.decodeAssetText(gzipped))
    }

    @Test
    fun alexeevAssetsCoverCanonWithParsableCompactJson() {
        val dir = assetsDir().resolve("bible/PODSTR_ALEX")
        assertTrue("PODSTR_ALEX assets missing: $dir", dir.isDirectory)
        val files = dir.listFiles()?.filter { it.name.endsWith(".json") }.orEmpty()
        assertEquals(66, files.size)
        assertFalse(dir.listFiles()?.any { it.name.endsWith(".gz") } == true)
        val ids = files.map { file ->
            val root = JSONObject(file.readText())
            val book = root.getJSONObject("book")
            val id = book.getString("id")
            assertEquals(file.nameWithoutExtension, id)
            assertNotNull(BibleCanon.byId(id))
            val verse = book.getJSONArray("chapters").getJSONObject(0).getJSONArray("verses").getJSONObject(0)
            assertTrue(verse.getString("text").isNotBlank())
            val word = verse.getJSONArray("words").getJSONObject(0)
            assertTrue(word.has("o") && word.has("t") && word.has("r"))
            id
        }.toSet()
        assertEquals(BibleCanon.allBooks.map { it.id }.toSet(), ids)
        assertTrue(TranslationId.INTERLINEAR_ALEXEEV.isInterlinear)
    }

    @Test
    fun alexeevConcordanceUsesCanonIdsAndCapsOccurrences() {
        val file = assetsDir().resolve("strongs_concordance_podstr_alexeev.json")
        assertTrue(file.isFile)
        assertTrue("concordance must stay small enough to open on tap", file.length() < 15L * 1024 * 1024)
        val root = JSONObject(file.readText())
        val keys = root.keys()
        var checked = 0
        val books = HashSet<String>()
        while (keys.hasNext() && checked < 50) {
            val key = keys.next()
            val arr = root.getJSONArray(key)
            assertTrue(arr.length() <= 800)
            if (arr.length() > 0) {
                val bookId = arr.getJSONObject(0).getString("b")
                books += bookId
                assertNotNull("unknown concordance book $bookId", BibleCanon.byId(bookId))
            }
            checked++
        }
        assertTrue(checked > 0)
        val samuel = root.optJSONArray("H1732") ?: root.optJSONArray("H3068")
        if (samuel != null) {
            for (i in 0 until minOf(samuel.length(), 20)) {
                val bookId = samuel.getJSONObject(i).getString("b")
                assertFalse(bookId == "1samasuel" || bookId == "1samuel")
            }
        }
    }

    private fun assetsDir(): File {
        val candidates = listOf(
            File("src/main/assets"),
            File("app/src/main/assets"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("assets dir not found, cwd=${File(".").canonicalPath}")
    }
}
