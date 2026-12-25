package com.example.bible

import com.example.bible.data.TranslationId
import com.example.bible.ui.TranslationCopyBlock
import com.example.bible.ui.VerseCopyRange
import com.example.bible.ui.VerseMultiTranslationCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseMultiTranslationCopyTest {

    @Test
    fun defaultRange_usesCurrentVerseWhenNothingSelected() {
        val range = VerseMultiTranslationCopy.defaultRange(
            currentVerse = 33,
            selectedVerses = emptySet(),
            chapterVerseCount = 48,
        )
        assertEquals(VerseCopyRange(33, 33), range)
    }

    @Test
    fun defaultRange_usesSelectedSpan() {
        val range = VerseMultiTranslationCopy.defaultRange(
            currentVerse = 10,
            selectedVerses = setOf(4, 6, 5),
            chapterVerseCount = 20,
        )
        assertEquals(VerseCopyRange(4, 6), range)
    }

    @Test
    fun normalizeRange_swapsAndClamps() {
        val swapped = VerseMultiTranslationCopy.normalizeRange("8", "3", 10, 1)
        assertEquals(VerseCopyRange(3, 8), swapped)

        val clamped = VerseMultiTranslationCopy.normalizeRange("0", "99", 10, 1)
        assertNull(clamped)

        val high = VerseMultiTranslationCopy.normalizeRange("2", "99", 10, 1)
        assertEquals(VerseCopyRange(2, 10), high)
    }

    @Test
    fun normalizeRange_rejectsBlankAndNonNumeric() {
        assertNull(VerseMultiTranslationCopy.normalizeRange("", "3", 10, 1))
        assertNull(VerseMultiTranslationCopy.normalizeRange("2", "abc", 10, 1))
        assertNull(VerseMultiTranslationCopy.normalizeRange("-1", "4", 10, 1))
    }

    @Test
    fun defaultSelection_isMainTextTranslations() {
        val selected = VerseMultiTranslationCopy.defaultTextSelection()
        assertEquals(
            setOf(
                TranslationId.SYNODAL,
                TranslationId.NRT,
                TranslationId.RBO,
                TranslationId.BTI,
                TranslationId.WEB,
            ),
            selected,
        )
        assertFalse(TranslationId.INTERLINEAR in selected)
    }

    @Test
    fun parseSavedTranslations_fallsBackToDefault() {
        assertEquals(
            VerseMultiTranslationCopy.defaultTextSelection(),
            VerseMultiTranslationCopy.parseSavedTranslations(null),
        )
        assertEquals(
            setOf(TranslationId.SYNODAL, TranslationId.WEB),
            VerseMultiTranslationCopy.parseSavedTranslations(listOf("SYN", "WEB", "unknown")),
        )
    }

    @Test
    fun format_singleVerseAcrossTranslations() {
        val text = VerseMultiTranslationCopy.format(
            bookName = "От Матфея",
            chapter = 5,
            range = VerseCopyRange(33, 33),
            blocks = listOf(
                TranslationCopyBlock(
                    TranslationId.SYNODAL,
                    mapOf(33 to "Еще слышали вы"),
                ),
                TranslationCopyBlock(
                    TranslationId.NRT,
                    mapOf(33 to "Вы слышали"),
                ),
            ),
            missingVerseText = "(нет стиха)",
            missingChapterText = "(текст недоступен)",
        )
        assertEquals(
            """
            От Матфея 5:33

            Синодальный
            Еще слышали вы

            Новый русский
            Вы слышали
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun format_rangeNumbersVersesAndMarksMissing() {
        val text = VerseMultiTranslationCopy.format(
            bookName = "От Матфея",
            chapter = 5,
            range = VerseCopyRange(33, 35),
            blocks = listOf(
                TranslationCopyBlock(
                    TranslationId.SYNODAL,
                    mapOf(
                        33 to "Еще слышали вы",
                        34 to "А Я говорю вам",
                        35 to "ни землею",
                    ),
                ),
                TranslationCopyBlock(
                    TranslationId.RBO,
                    mapOf(
                        33 to "Вы слышали",
                        35 to "ни землёй",
                    ),
                ),
                TranslationCopyBlock(
                    TranslationId.INTERLINEAR_ALEXEEV,
                    verseTexts = null,
                ),
            ),
            missingVerseText = "(нет стиха)",
            missingChapterText = "(текст недоступен)",
        )
        assertTrue(text.startsWith("От Матфея 5:33–35\n\n"))
        assertTrue(text.contains("33. Еще слышали вы"))
        assertTrue(text.contains("34. А Я говорю вам"))
        assertTrue(text.contains("34. (нет стиха)"))
        assertTrue(text.contains("Подстрочник (Алексеева)\n(текст недоступен)"))
        assertTrue(
            VerseMultiTranslationCopy.hasAnyVerseText(
                listOf(
                    TranslationCopyBlock(TranslationId.SYNODAL, mapOf(33 to "текст")),
                ),
                VerseCopyRange(33, 33),
            ),
        )
        assertFalse(
            VerseMultiTranslationCopy.hasAnyVerseText(
                listOf(TranslationCopyBlock(TranslationId.RBO, verseTexts = null)),
                VerseCopyRange(33, 35),
            ),
        )
    }
}
