package com.example.bible

import com.example.bible.data.BibleCanon
import com.example.bible.ui.PassagePickerNavState
import com.example.bible.ui.back
import com.example.bible.ui.bookPickerItemIndex
import com.example.bible.ui.canonBookSections
import com.example.bible.ui.clearHighlight
import com.example.bible.ui.goTo
import com.example.bible.ui.readerTitleChaptersRoute
import com.example.bible.ui.reset
import com.example.bible.ui.selectBook
import com.example.bible.ui.selectChapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassagePickerNavTest {
    @Test
    fun readerTitleOpensChaptersForOldAndNewTestament() {
        assertEquals("chapters/matthew", readerTitleChaptersRoute("matthew"))
        assertEquals("chapters/genesis", readerTitleChaptersRoute("genesis"))
        assertEquals("chapters/revelation", readerTitleChaptersRoute("revelation"))
        assertEquals("chapters/psalms", readerTitleChaptersRoute("psalms"))
        assertNull(readerTitleChaptersRoute("not-a-book"))
    }

    @Test
    fun titleRouteExistsForEveryCanonBook() {
        BibleCanon.allBooks.forEach { book ->
            assertEquals("chapters/${book.id}", readerTitleChaptersRoute(book.id))
        }
    }

    @Test
    fun backFromChaptersReturnsToBookListAndHighlightsBook() {
        val chapters = PassagePickerNavState().selectBook("matthew")
        val (list, handled) = chapters.back()
        assertTrue(handled)
        assertNull(list.bookId)
        assertEquals(0, list.chapter)
        assertEquals("matthew", list.highlightBookId)
    }

    @Test
    fun backFromVersesGoesToChaptersWithoutHighlight() {
        val verses = PassagePickerNavState().selectBook("john").selectChapter(3)
        val (chapters, handled) = verses.back()
        assertTrue(handled)
        assertEquals("john", chapters.bookId)
        assertEquals(0, chapters.chapter)
        assertNull(chapters.highlightBookId)
    }

    @Test
    fun backFromBookListIsNotHandled() {
        val (state, handled) = PassagePickerNavState().back()
        assertFalse(handled)
        assertNull(state.bookId)
    }

    @Test
    fun openingBookClearsPreviousHighlight() {
        val highlighted = PassagePickerNavState(highlightBookId = "matthew")
        val opened = highlighted.selectBook("mark")
        assertEquals("mark", opened.bookId)
        assertNull(opened.highlightBookId)
    }

    @Test
    fun resetClearsPickerAndHighlight() {
        val highlighted = PassagePickerNavState(highlightBookId = "acts")
        assertNull(highlighted.reset().highlightBookId)
        assertNull(highlighted.reset().bookId)
        assertNull(highlighted.clearHighlight().highlightBookId)
    }

    @Test
    fun goToChaptersKeepsBookAndZeroChapter() {
        val state = PassagePickerNavState().goTo("isaiah", 0)
        assertEquals("isaiah", state.bookId)
        assertEquals(0, state.chapter)
    }

    @Test
    fun bookPickerIndexFindsGenesisMatthewAndRevelation() {
        assertEquals(2, bookPickerItemIndex("genesis"))
        assertEquals(47, bookPickerItemIndex("matthew"))
        val revelation = bookPickerItemIndex("revelation")
        assertNotNull(revelation)
        assertTrue(revelation!! > bookPickerItemIndex("matthew")!!)
        assertNull(bookPickerItemIndex("missing"))
    }

    @Test
    fun everyCanonBookHasUniqueIncreasingPickerIndex() {
        val indices = BibleCanon.allBooks.map { book ->
            val index = bookPickerItemIndex(book.id)
            assertNotNull("нет индекса для ${book.id}", index)
            index!!
        }
        assertEquals(indices.sorted(), indices)
        assertEquals(indices.toSet().size, indices.size)
        assertEquals(BibleCanon.allBooks.size, indices.size)
    }

    @Test
    fun pickerIndexMatchesSectionLayout() {
        var expected = 0
        canonBookSections.forEachIndexed { sectionIndex, section ->
            val firstOfTestament = sectionIndex == 0 ||
                canonBookSections[sectionIndex - 1].isOldTestament != section.isOldTestament
            if (firstOfTestament) expected++
            expected++
            section.books.forEach { book ->
                assertEquals(book.id, expected, bookPickerItemIndex(book.id))
                expected++
            }
        }
    }
}
