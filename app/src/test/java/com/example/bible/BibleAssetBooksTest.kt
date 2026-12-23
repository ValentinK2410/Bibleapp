package com.example.bible

import com.example.bible.data.BibleCanon
import com.example.bible.data.BibleCoverage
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
    fun alexeevAssetsAreAuthenticNewTestamentRussianGlosses() {
        val ids = assertInterlinearFolder(
            folder = "PODSTR_ALEX",
            translation = "PODSTR_ALEX",
            expectedIds = BibleCanon.newTestamentIds,
        )
        assertEquals(27, ids.size)
        assertFalse(BibleCoverage.booksFor(TranslationId.INTERLINEAR_ALEXEEV.code).any { BibleCanon.isOldTestament(it.id) })
        assertEquals(27, BibleCoverage.booksFor(TranslationId.INTERLINEAR_ALEXEEV.code).size)
        val matt = readBook("PODSTR_ALEX", "matthew")
        val verse = firstVerse(matt)
        assertTrue(verse.getString("text").contains("происхождения"))
        val glosses = glossesOf(verse)
        assertTrue(glosses.contains("Книга"))
        assertFalse(glosses.any { it.equals("beginning", ignoreCase = true) || it == "in" })
        val mt1126 = verseAt(matt, 11, 26)
        assertTrue(glossesOf(mt1126).contains("доброе намерение"))
        assertTrue(TranslationId.INTERLINEAR_ALEXEEV.isInterlinear)
        assertTrue(verse.getJSONArray("words").getJSONObject(0).optString("s").startsWith("G"))
        assertStrongCoverage("PODSTR_ALEX", minGreekRatio = 0.99)
        assertConcordance("strongs_concordance_podstr_alexeev.json")
    }

    @Test
    fun vinokurovAssetsCoverCanonWithCleanRussianGlosses() {
        val ids = assertInterlinearFolder(
            folder = "PODSTR",
            translation = "PODSTR",
            expectedIds = BibleCanon.allBooks.map { it.id }.toSet(),
        )
        assertEquals(66, ids.size)
        val genesis = readBook("PODSTR", "genesis")
        assertEquals(50, genesis.getJSONArray("chapters").length())
        val gen11 = firstVerse(genesis)
        assertTrue(gen11.getJSONArray("words").getJSONObject(0).getString("o").any { it in '\u0590'..'\u05FF' })
        assertTrue(glossesOf(gen11).contains("сотворил"))
        val matt = firstVerse(readBook("PODSTR", "matthew"))
        assertTrue(glossesOf(matt).contains("происхождения"))
        assertFalse(matt.toString().contains("спич"))
        assertConcordance("strongs_concordance_podstr.json")
    }

    @Test
    fun zhuromskyAssetsCoverCanonWithAuthenticGlossesAndStrong() {
        val ids = assertInterlinearFolder(
            folder = "PODSTR_ZHU",
            translation = "PODSTR_ZHU",
            expectedIds = BibleCanon.allBooks.map { it.id }.filter { it != "ezra" }.toSet(),
        )
        assertEquals(65, ids.size)
        val matt = firstVerse(readBook("PODSTR_ZHU", "matthew"))
        val glosses = glossesOf(matt)
        assertTrue(glosses.any { it.contains("Собра") || it.contains("рукопис") })
        assertTrue(matt.getJSONArray("words").getJSONObject(0).optString("s").startsWith("G"))
        val beatitude = verseAt(readBook("PODSTR_ZHU", "matthew"), 5, 3)
        val firstGreek = beatitude.getJSONArray("words").let { words ->
            (0 until words.length()).map { words.getJSONObject(it) }
                .first { it.getString("o").any { ch -> ch in '\u0370'..'\u03FF' || ch in '\u1F00'..'\u1FFF' } }
        }
        assertEquals("G3107", firstGreek.optString("s"))
        assertTrue(firstGreek.optString("r").isNotBlank())
        assertTrue(TranslationId.INTERLINEAR_ZHUROMSKY.isInterlinear)
        assertStrongCoverage("PODSTR_ZHU", minGreekRatio = 0.99)
        assertConcordance("strongs_concordance_podstr_zhuromsky.json")
        assertEquals(65, BibleCoverage.booksFor(TranslationId.INTERLINEAR_ZHUROMSKY.code).size)
        assertTrue(BibleCoverage.booksFor(TranslationId.INTERLINEAR_ZHUROMSKY.code).none { it.id == "ezra" })
    }

    private fun assertInterlinearFolder(folder: String, translation: String, expectedIds: Set<String>): Set<String> {
        val dir = assetsDir().resolve("bible/$folder")
        assertTrue("$folder assets missing: $dir", dir.isDirectory)
        val files = dir.listFiles()?.filter { it.name.endsWith(".json") }.orEmpty()
        assertEquals(expectedIds.size, files.size)
        assertFalse(dir.listFiles()?.any { it.name.endsWith(".gz") } == true)
        val ids = files.map { file ->
            val root = JSONObject(file.readText())
            assertEquals(translation, root.getString("translation"))
            val book = root.getJSONObject("book")
            val id = book.getString("id")
            assertEquals(file.nameWithoutExtension, id)
            assertNotNull(BibleCanon.byId(id))
            val verse = firstVerseWithWords(book)
            val words = verse.getJSONArray("words")
            assertTrue(words.length() > 0)
            var multi = 0
            for (w in 0 until words.length()) {
                val word = words.getJSONObject(w)
                assertTrue(word.has("o") && word.has("t") && word.has("r"))
                if (word.getString("o").length > 1) multi++
            }
            assertTrue("original words look split into letters in $folder/$id", multi * 2 >= words.length())
            assertTrue(verse.getString("text").isNotBlank() || words.length() > 0)
            id
        }.toSet()
        assertEquals(expectedIds, ids)
        return ids
    }

    private fun readBook(folder: String, bookId: String) =
        JSONObject(assetsDir().resolve("bible/$folder/$bookId.json").readText()).getJSONObject("book")

    private fun firstVerse(book: JSONObject) =
        book.getJSONArray("chapters").getJSONObject(0).getJSONArray("verses").getJSONObject(0)

    private fun firstVerseWithWords(book: JSONObject): JSONObject {
        val chapters = book.getJSONArray("chapters")
        for (i in 0 until chapters.length()) {
            val verses = chapters.getJSONObject(i).getJSONArray("verses")
            for (j in 0 until verses.length()) {
                val verse = verses.getJSONObject(j)
                if (verse.optJSONArray("words")?.length() ?: 0 > 0) return verse
            }
        }
        error("no interlinear words in ${book.optString("id")}")
    }

    private fun verseAt(book: JSONObject, chapter: Int, verse: Int): JSONObject {
        val chapters = book.getJSONArray("chapters")
        for (i in 0 until chapters.length()) {
            val ch = chapters.getJSONObject(i)
            if (ch.getInt("number") != chapter) continue
            val verses = ch.getJSONArray("verses")
            for (j in 0 until verses.length()) {
                val v = verses.getJSONObject(j)
                if (v.getInt("number") == verse) return v
            }
        }
        error("verse $chapter:$verse missing")
    }

    private fun glossesOf(verse: JSONObject): List<String> {
        val words = verse.getJSONArray("words")
        return (0 until words.length()).map { words.getJSONObject(it).optString("r") }
    }

    private fun assertStrongCoverage(folder: String, minGreekRatio: Double) {
        val dir = assetsDir().resolve("bible/$folder")
        var greek = 0
        var coded = 0
        dir.listFiles()?.filter { it.name.endsWith(".json") }?.forEach { file ->
            val book = JSONObject(file.readText()).getJSONObject("book")
            val chapters = book.getJSONArray("chapters")
            for (i in 0 until chapters.length()) {
                val verses = chapters.getJSONObject(i).getJSONArray("verses")
                for (j in 0 until verses.length()) {
                    val words = verses.getJSONObject(j).optJSONArray("words") ?: continue
                    for (w in 0 until words.length()) {
                        val word = words.getJSONObject(w)
                        val original = word.optString("o")
                        val isGreek = original.any { ch ->
                            ch in '\u0370'..'\u03FF' || ch in '\u1F00'..'\u1FFF' || ch == '\u0305'
                        }
                        if (!isGreek) continue
                        greek++
                        if (word.optString("s").startsWith("G") || word.optString("s").startsWith("H")) {
                            coded++
                        }
                    }
                }
            }
        }
        assertTrue("$folder has Greek words", greek > 1000)
        val ratio = coded.toDouble() / greek.toDouble()
        assertTrue("$folder Strong coverage $coded/$greek = $ratio", ratio >= minGreekRatio)
    }

    private fun assertConcordance(name: String) {
        val file = assetsDir().resolve(name)
        assertTrue(file.isFile)
        assertTrue("concordance must stay small enough to open on tap", file.length() < 15L * 1024 * 1024)
        val root = JSONObject(file.readText())
        val keys = root.keys()
        var checked = 0
        while (keys.hasNext() && checked < 40) {
            val key = keys.next()
            val arr = root.getJSONArray(key)
            assertTrue(arr.length() <= 800)
            if (arr.length() > 0) {
                val bookId = arr.getJSONObject(0).getString("b")
                assertNotNull("unknown concordance book $bookId", BibleCanon.byId(bookId))
            }
            checked++
        }
        assertTrue(checked > 0)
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
