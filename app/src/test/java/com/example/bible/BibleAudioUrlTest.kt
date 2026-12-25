package com.example.bible

import com.example.bible.data.BibleAudioNarrators
import com.example.bible.data.bibleByChapterAudioUrl
import com.example.bible.data.chapterAudioUrl
import com.example.bible.data.chapterAudioUrlCandidates
import com.example.bible.data.efimovChapterAudioUrl
import com.example.bible.data.efimovWordProjectChapterAudioUrl
import com.example.bible.data.greekNtChapterAudioUrl
import com.example.bible.data.hebrewOtChapterAudioUrl
import com.example.bible.data.webChapterAudioUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BibleAudioUrlTest {

    @Test
    fun russianNarratorsUseBibleByStreamWithCanonBookNumbers() {
        val bondarenko = BibleAudioNarrators.byId("bondarenko")
        assertEquals(
            "https://bible.by/i/php/audio-stream.php?audio=syn-bondarenko&book=1&chapter=1",
            chapterAudioUrl(bondarenko, "genesis", 1),
        )
        assertEquals(
            "https://bible.by/i/php/audio-stream.php?audio=syn-bondarenko&book=40&chapter=1",
            chapterAudioUrl(bondarenko, "matthew", 1),
        )
        assertEquals(
            "https://bible.by/i/php/audio-stream.php?audio=rbo-orgin&book=45&chapter=1",
            chapterAudioUrl(BibleAudioNarrators.byId("rbo"), "james", 1),
        )
        assertEquals(
            "https://bible.by/i/php/audio-stream.php?audio=bti-prozorovsky&book=66&chapter=22",
            chapterAudioUrl(BibleAudioNarrators.byId("bti"), "revelation", 22),
        )
    }

    @Test
    fun oldFourBblUrlsAreNotUsed() {
        BibleAudioNarrators.all.forEach { narrator ->
            val url = chapterAudioUrl(narrator, "genesis", 1).orEmpty()
            assertFalse(narrator.id, url.contains("4bbl.ru"))
        }
    }

    @Test
    fun efimovUsesWorkingFallbacksBecauseBibleByStreamIsDown() {
        val efimov = BibleAudioNarrators.byId("efimov")
        val primary = chapterAudioUrl(efimov, "genesis", 1)
        assertEquals(
            "https://theaudiopower.org/RUSV/Recordings/%D0%91%D1%8B%D1%82%D0%B8%D0%B5%201.mp3",
            primary,
        )
        assertEquals(
            "https://theaudiopower.org/RUSV/Recordings/%D0%90%D0%B2%D0%B4%D0%B8%D1%8F.mp3",
            efimovChapterAudioUrl("obadiah", 1),
        )
        assertEquals(
            "https://theaudiopower.org/RUSV/Recordings/2-e%20%D0%98%D0%BE%D0%B0%D0%BD%D0%BD%D0%B0.mp3",
            efimovChapterAudioUrl("2_john", 1),
        )
        assertEquals(
            "https://www.wordproaudio.net/bibles/app/audio/8/59/1.mp3",
            efimovWordProjectChapterAudioUrl("james", 1),
        )
        val candidates = chapterAudioUrlCandidates(efimov, "genesis", 1)
        assertEquals(3, candidates.size)
        assertTrue(candidates[1].contains("wordproaudio.net/bibles/app/audio/8/1/1.mp3"))
        assertTrue(candidates[2].contains("audio=syn-efimov"))
    }

    @Test
    fun webAndGreekUseProtestantBookNumbers() {
        assertEquals(
            "https://www.wordpocket.org/bibles/app/audio/1/1/1.mp3",
            webChapterAudioUrl("genesis", 1),
        )
        assertEquals(
            "https://www.wordpocket.org/bibles/app/audio/1/59/1.mp3",
            webChapterAudioUrl("james", 1),
        )
        assertEquals(
            "https://www.wordproaudio.net/bibles/app/audio/58/40/1.mp3",
            greekNtChapterAudioUrl("matthew", 1),
        )
        assertNull(greekNtChapterAudioUrl("genesis", 1))
        assertEquals(
            webChapterAudioUrl("matthew", 1),
            chapterAudioUrl(BibleAudioNarrators.byId("web"), "matthew", 1),
        )
    }

    @Test
    fun hebrewUsesMechonFileNamesAndSkipsNewTestament() {
        assertEquals(
            "https://www.mechon-mamre.org/mp3/t0101.mp3",
            hebrewOtChapterAudioUrl("genesis", 1),
        )
        assertEquals(
            "https://www.mechon-mamre.org/mp3/t26f0.mp3",
            hebrewOtChapterAudioUrl("psalms", 150),
        )
        assertNull(hebrewOtChapterAudioUrl("matthew", 1))
        assertEquals(
            hebrewOtChapterAudioUrl("genesis", 1),
            chapterAudioUrl(BibleAudioNarrators.hebrewOt, "genesis", 1),
        )
    }

    @Test
    fun bibleByHelperRejectsNarratorsWithoutFolder() {
        assertNull(bibleByChapterAudioUrl(BibleAudioNarrators.byId("web"), "genesis", 1))
    }

    @Test
    fun pickerLabelsNameNarratorAndTranslation() {
        val rbo = BibleAudioNarrators.byId("rbo")
        assertEquals("Дмитрий Оргин", rbo.pickerTitle)
        assertEquals("Современный перевод РБО", rbo.translationLabel)
        val bti = BibleAudioNarrators.byId("bti")
        assertEquals("Никита Прозоровский", bti.pickerTitle)
        assertEquals("Перевод Кулаковых", bti.translationLabel)
        BibleAudioNarrators.forPicker.forEach { narrator ->
            assertTrue(narrator.id, narrator.pickerTitle.isNotBlank())
            assertTrue(narrator.id, narrator.translationLabel.isNotBlank())
        }
    }
}
