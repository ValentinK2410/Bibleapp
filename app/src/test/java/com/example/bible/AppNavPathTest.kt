package com.example.bible

import com.example.bible.data.AppNavPath
import com.example.bible.data.LastLocation
import com.example.bible.data.LastLocationSession
import com.example.bible.data.NavEntityCatalog
import com.example.bible.data.ReadingAnchor
import com.example.bible.data.navEntityCatalogKey
import com.example.bible.data.navEntryStructurallyValid
import com.example.bible.data.restoredVerseHighlight
import com.example.bible.data.trimNavPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavPathTest {
    @Test
    fun pathRoundTripKeepsStackAndVerse() {
        val path = AppNavPath(
            entries = listOf(place("search"), read("john", 3, 16)),
            remembered = listOf(place("media"), place("songs"), song("s1")),
        )
        val restored = AppNavPath.fromJson(path.toJson())
        assertEquals(path, restored)
        assertEquals("read/john/3/16", restored.entries.last().navigableRoute())
        assertEquals(16, restored.entries.last().reading?.verse)
    }

    @Test
    fun blankPathJsonIsEmpty() {
        assertEquals(AppNavPath(), AppNavPath.fromJson(""))
        assertEquals(AppNavPath(), AppNavPath.fromJson("not-json"))
    }

    @Test
    fun legacySingleLocationBecomesRememberedPath() {
        val path = AppNavPath.fromJson(read("psa", 23, 1).toJson())
        assertTrue(path.entries.isEmpty())
        assertEquals("read/psa/23/1", path.remembered.single().navigableRoute())
    }

    @Test
    fun trimDropsMissingItemAndEverythingDeeper() {
        val catalog = NavEntityCatalog(mapOf("song" to setOf("alive")))
        val kept = trimNavPath(
            listOf(place("media"), place("songs"), song("gone"), place("search")),
            catalog::exists,
        )
        assertEquals(listOf("media", "songs"), kept.map { it.navigableRoute() })
    }

    @Test
    fun trimKeepsSongWhenItStillExists() {
        val catalog = NavEntityCatalog(mapOf("song" to setOf("alive")))
        val kept = trimNavPath(listOf(place("media"), place("songs"), song("alive")), catalog::exists)
        assertEquals(listOf("media", "songs", "songs_open/alive"), kept.map { it.navigableRoute() })
    }

    @Test
    fun unknownCatalogDoesNotDropRoute() {
        val kept = trimNavPath(listOf(place("my_notes"), note("missing")), NavEntityCatalog()::exists)
        assertEquals(2, kept.size)
        assertEquals("my_note", navEntityCatalogKey("my_note/{noteId}?fresh={fresh}"))
    }

    @Test
    fun deletedNoteFallsBackToNotesList() {
        val catalog = NavEntityCatalog(mapOf("my_note" to setOf("keep")))
        val kept = trimNavPath(listOf(place("my_notes"), note("deleted"), place("search")), catalog::exists)
        assertEquals(listOf("my_notes"), kept.map { it.navigableRoute() })
    }

    @Test
    fun invalidBibleBookDropsReaderAndKeepsParent() {
        val kept = trimNavPath(listOf(place("search"), read("not-a-book", 1, 1)), ::navEntryStructurallyValid)
        assertEquals(listOf("search"), kept.map { it.navigableRoute() })
    }

    @Test
    fun chapterWithoutVerseHasNoHighlight() {
        val opened = LastLocation.capture(
            "read/{bookId}/{chapter}/{scrollVerse}",
            mapOf("bookId" to "john", "chapter" to "3", "scrollVerse" to "0"),
            "SYN",
        )!!
        assertNull(opened.reading)
        assertEquals("read/john/3/0", opened.navigableRoute())
        assertNull(restoredVerseHighlight(listOf(place("search"), opened)))
    }

    @Test
    fun preciseVerseIsTheHighlight() {
        val anchor = restoredVerseHighlight(listOf(place("search"), read("john", 3, 16)))
        assertEquals("john", anchor?.bookId)
        assertEquals(3, anchor?.chapter)
        assertEquals(16, anchor?.verse)
        assertEquals("SYN", anchor?.translationCode)
    }

    @Test
    fun gitaAndQuranOutOfRangeAreDropped() {
        val gita = LastLocation.capture(
            "gita/{chapter}/v/{verse}",
            mapOf("chapter" to "19", "verse" to "1"),
            "",
        )!!
        val quran = LastLocation.capture(
            "quran/{surah}/v/{verse}",
            mapOf("surah" to "200", "verse" to "1"),
            "",
        )!!
        assertEquals(listOf("gita"), trimNavPath(listOf(place("gita"), gita)).map { it.navigableRoute() })
        assertEquals(listOf("quran"), trimNavPath(listOf(place("quran"), quran)).map { it.navigableRoute() })
    }

    @Test
    fun backStackRemembersDeepPathWhenUserReturnsHome() {
        val session = LastLocationSession()
        assertTrue(session.replaceBackStack(listOf(place("media"), place("songs"), song("s1"))))
        assertEquals("songs_open/s1", session.path.entries.last().navigableRoute())
        assertTrue(session.replaceBackStack(emptyList()))
        assertTrue(session.path.entries.isEmpty())
        assertEquals(
            listOf("media", "songs", "songs_open/s1"),
            session.path.remembered.map { it.navigableRoute() },
        )
    }

    @Test
    fun scrolledVerseIsWrittenIntoTheSavedStack() {
        val session = LastLocationSession()
        val opened = LastLocation.capture(
            "read/{bookId}/{chapter}/{scrollVerse}",
            mapOf("bookId" to "john", "chapter" to "3", "scrollVerse" to "0"),
            "SYN",
        )!!
        session.onDestination("read-1", opened)
        session.replaceBackStack(listOf(place("search"), opened))
        assertTrue(session.noteReading(anchor("john", 3, 16), nowMs = 10))
        session.flushNow()
        assertEquals("read/john/3/16", session.path.entries.last().navigableRoute())
        assertEquals(16, restoredVerseHighlight(session.path.entries)?.verse)
    }

    @Test
    fun homeDoesNotEraseRememberedVerse() {
        val session = LastLocationSession()
        val opened = read("luk", 2, 1)
        session.onDestination("read-1", opened)
        session.replaceBackStack(listOf(opened))
        session.noteReading(anchor("luk", 2, 14), nowMs = 0)
        session.flushNow()
        session.onDestination("books", null)
        session.replaceBackStack(emptyList())
        assertEquals("read/luk/2/14", session.path.remembered.single().navigableRoute())
        assertEquals(14, session.current?.reading?.verse)
    }

    private fun place(route: String): LastLocation = LastLocation.capture(route, emptyMap(), "")!!

    private fun song(id: String): LastLocation =
        LastLocation.capture("songs_open/{songId}", mapOf("songId" to id), "")!!

    private fun note(id: String): LastLocation = LastLocation.capture(
        "my_note/{noteId}?fresh={fresh}",
        mapOf("noteId" to id, "fresh" to "false"),
        "",
    )!!

    private fun read(bookId: String, chapter: Int, verse: Int): LastLocation = LastLocation.capture(
        "read/{bookId}/{chapter}/{scrollVerse}",
        mapOf("bookId" to bookId, "chapter" to chapter.toString(), "scrollVerse" to verse.toString()),
        "SYN",
    )!!

    private fun anchor(bookId: String, chapter: Int, verse: Int) = ReadingAnchor(
        translationCode = "SYN",
        bookId = bookId,
        chapter = chapter,
        verse = verse,
    )
}
