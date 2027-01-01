package com.example.bible

import com.example.bible.data.BibleVerse
import com.example.bible.data.TranslationId
import com.example.bible.ui.DualVisibleListItem
import com.example.bible.ui.PaneState
import com.example.bible.ui.applyDualPaneUpdate
import com.example.bible.ui.coerceDualPaneSplit
import com.example.bible.ui.dualReaderRoute
import com.example.bible.ui.nearestVerseNumber
import com.example.bible.ui.readerReturnRoute
import com.example.bible.ui.verseAlignedListIndex
import com.example.bible.ui.shouldFollowDualScroll
import com.example.bible.ui.shouldPublishDualScroll
import com.example.bible.ui.verseNumberAtViewportTop
import com.example.bible.ui.verseNumberForListIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun linkedPanesMapTheSameVerseThroughTheHeaderRow() {
        val verses = (1..28).map { BibleVerse(it, "v $it") }
        assertEquals(16, verseAlignedListIndex(verses, 16))
        assertEquals(16, verseNumberForListIndex(verses, 16))
        assertEquals(1, verseNumberForListIndex(verses, 1))
        assertNull(verseNumberForListIndex(verses, 0))
    }

    @Test
    fun viewportTopKeepsPartlyVisibleVerseInsteadOfTheNextOne() {
        val verses = (1..28).map { BibleVerse(it, "v $it") }
        val visible = listOf(
            DualVisibleListItem(index = 16, offset = -24),
            DualVisibleListItem(index = 17, offset = 40),
        )
        assertEquals(16, verseNumberAtViewportTop(verses, visible))
        assertEquals(16, verseAlignedListIndex(verses, verseNumberAtViewportTop(verses, visible)!!))
    }

    @Test
    fun liveScrollPublishesOnlyFromThePaneTheUserIsMoving() {
        assertTrue(shouldPublishDualScroll(linked = true, userScrollInProgress = true, applyingRemoteScroll = false, verse = 16))
        assertFalse(shouldPublishDualScroll(linked = true, userScrollInProgress = false, applyingRemoteScroll = false, verse = 16))
        assertFalse(shouldPublishDualScroll(linked = true, userScrollInProgress = true, applyingRemoteScroll = true, verse = 16))
        assertFalse(shouldPublishDualScroll(linked = false, userScrollInProgress = true, applyingRemoteScroll = false, verse = 16))
    }

    @Test
    fun followerMovesOnlyForTheOtherPaneAndKeepsVerseMapping() {
        val verses = (1..28).map { BibleVerse(it, "v $it") }
        assertTrue(shouldFollowDualScroll(linked = true, sourcePane = 0, paneIndex = 1, verse = 16))
        assertTrue(shouldFollowDualScroll(linked = true, sourcePane = 1, paneIndex = 0, verse = 16))
        assertFalse(shouldFollowDualScroll(linked = true, sourcePane = 0, paneIndex = 0, verse = 16))
        assertFalse(shouldFollowDualScroll(linked = false, sourcePane = 0, paneIndex = 1, verse = 16))
        assertEquals(16, verseAlignedListIndex(verses, 16))
    }

    @Test
    fun splitRatioStaysBetweenPaneLimits() {
        assertEquals(0.5f, coerceDualPaneSplit(0.5f))
        assertEquals(0.2f, coerceDualPaneSplit(0.05f))
        assertEquals(0.8f, coerceDualPaneSplit(0.95f))
        assertEquals(0.35f, coerceDualPaneSplit(0.35f))
    }
}
