package com.example.bible

import com.example.bible.ui.verseMenuShowsAudioLinkActions
import com.example.bible.ui.verseNumberClick
import com.example.bible.ui.VerseMultiSelectState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseActionsMenuTest {

    @Test
    fun audioLinkItemsStayVisibleWhenNotesAreOff() {
        assertTrue(verseMenuShowsAudioLinkActions(notesActionsEnabled = false))
        assertTrue(verseMenuShowsAudioLinkActions(notesActionsEnabled = true))
    }

    @Test
    fun verseNumberTapOpensMenuUnlessMultiSelectIsActive() {
        val multiSelect = VerseMultiSelectState()
        var opened = 0
        verseNumberClick(3, multiSelect) { opened++ }
        assertEquals(1, opened)
        assertFalse(multiSelect.isActive)

        multiSelect.start(3)
        verseNumberClick(4, multiSelect) { opened++ }
        assertEquals(1, opened)
        assertTrue(multiSelect.isSelected(3))
        assertTrue(multiSelect.isSelected(4))
    }
}
