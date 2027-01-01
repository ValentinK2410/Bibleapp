package com.example.bible

import com.example.bible.data.BibleVerse
import com.example.bible.data.TranslationId
import com.example.bible.ui.PaneState
import com.example.bible.ui.applyDualPaneUpdate
import com.example.bible.ui.dualReaderRoute
import com.example.bible.ui.nearestVerseNumber
import com.example.bible.ui.readerReturnRoute
import com.example.bible.ui.verseAlignedListIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DualBibleNavTest {
    @Test
    fun plusButtonRouteKeepsBookChapterVerseAndTranslation() {
        val route = dualReaderRoute(
            bookId = "matthew",
            chapter = 16,
            verse = 18,
            primary = "SYN",
        )
        assertEquals("dual?bookId=matthew&chapter=16&verse=18&primary=SYN", route)
        assertTrue(route.contains("verse=18"))
    }

    @Test
    fun closingSplitReturnsToTheSameVerse() {
        assertEquals("read/matthew/16/18", readerReturnRoute("matthew", 16, 18))
        assertEquals("read/john/3/0", readerReturnRoute("john", 3, 0))
    }

    @Test
    fun linkedModeCopiesBookAndChapterButKeepsTranslation() {
        val panes = listOf(
            PaneState(TranslationId.SYNODAL, "matthew", 16),
            PaneState(TranslationId.WEB, "matthew", 16),
        )
        val updated = applyDualPaneUpdate(
            panes = panes,
            index = 0,
            newState = panes[0].copy(bookId = "john", chapter = 3),
            linked = true,
        )
        assertEquals("john", updated[0].bookId)
        assertEquals(3, updated[0].chapter)
        assertEquals(TranslationId.SYNODAL, updated[0].translation)
        assertEquals("john", updated[1].bookId)
        assertEquals(3, updated[1].chapter)
        assertEquals(TranslationId.WEB, updated[1].translation)
    }

    @Test
    fun independentModeLeavesTheOtherPaneUntouched() {
        val panes = listOf(
            PaneState(TranslationId.SYNODAL, "matthew", 16),
            PaneState(TranslationId.WEB, "luke", 2),
        )
        val updated = applyDualPaneUpdate(
            panes = panes,
            index = 0,
            newState = panes[0].copy(chapter = 17),
            linked = false,
        )
        assertEquals(17, updated[0].chapter)
        assertEquals("luke", updated[1].bookId)
        assertEquals(2, updated[1].chapter)
    }

    @Test
    fun verseSyncUsesVerseNumbersWhenTranslationsHaveDifferentVerseCounts() {
        val synodal = (1..28).map { BibleVerse(it, "syn $it") }
        val shorter = listOf(1, 2, 3, 5, 6, 8).map { BibleVerse(it, "alt $it") }
        assertEquals(18, verseAlignedListIndex(synodal, 18))
        assertEquals(4, verseAlignedListIndex(shorter, 4))
        assertEquals(5, nearestVerseNumber(shorter, 4))
        assertEquals(8, nearestVerseNumber(shorter, 20))
        assertNull(nearestVerseNumber(emptyList(), 1))
    }
}
