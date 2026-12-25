package com.example.bible

import com.example.bible.data.NoteAudioPlayGate
import com.example.bible.data.NoteAudioQueue
import com.example.bible.data.NoteAudioTrackId
import com.example.bible.data.NoteAudioTrackSwitch
import com.example.bible.data.NoteScriptureLinks
import com.example.bible.data.TranslationId
import com.example.bible.ui.TranslationCopyBlock
import com.example.bible.ui.VerseCopyRange
import com.example.bible.ui.VerseMultiTranslationCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NoteAudioQueueTest {

    @Before
    fun resetGate() {
        NoteAudioPlayGate.reset()
    }

    @Test
    fun exactCopiedHebrewsNote_buildsSynNrtRboQueueFromTappedSyn() {
        val text = """
            К Евреям 2:7

            Синодальный
            Ты не много унизил его пред Ангелами; славою и честью увенчал его, и поставил его над делами рук Твоих,
            🔊 Евр 2:7@SYN

            Новый русский
            Ты немногим умалил его ниже ангелов; Ты увенчал его славой и честью,
            🔊 Евр 2:7@NRT

            РБО
            Ты на краткое время поставил его ниже ангелов, Ты увенчал его славой и честью...
            🔊 Евр 2:7@RBO
        """.trimIndent()
        val links = NoteScriptureLinks.findInText(text).filter { it.isAudioLink }
        assertEquals(listOf("SYN", "NRT", "RBO"), links.map { it.translationCode })
        val syn = links.first { it.translationCode == "SYN" }
        val chain = NoteScriptureLinks.consecutiveAudioLinks(text, syn.start)
            .map { it.toParsedNavigation() }
        val queue = NoteAudioQueue()
        queue.start(chain)
        assertEquals("SYN", queue.current()?.audio?.translationCode)
        assertEquals("NRT", queue.advance()?.audio?.translationCode)
        assertEquals("RBO", queue.advance()?.audio?.translationCode)
        assertNull(queue.advance())
    }

    @Test
    fun copiedMultiTranslationFormat_keepsSpeakerEmojiAndQueueOrder() {
        val text = VerseMultiTranslationCopy.format(
            bookName = "К Евреям",
            chapter = 2,
            range = VerseCopyRange(7, 7),
            blocks = listOf(
                TranslationCopyBlock(TranslationId.SYNODAL, mapOf(7 to "Ты не много унизил его пред Ангелами")),
                TranslationCopyBlock(TranslationId.NRT, mapOf(7 to "Ты немногим умалил его ниже ангелов")),
                TranslationCopyBlock(TranslationId.RBO, mapOf(7 to "Ты на краткое время поставил его ниже ангелов")),
            ),
            missingVerseText = "(нет стиха)",
            missingChapterText = "(текст недоступен)",
            bookId = "hebrews",
            includeAudioLinks = true,
        )
        assertTrue(text.contains("🔊 Евр 2:7@SYN"))
        assertTrue(text.contains("🔊 Евр 2:7@NRT"))
        assertTrue(text.contains("🔊 Евр 2:7@RBO"))
        val links = NoteScriptureLinks.findInText(text).filter { it.isAudioLink }
        assertEquals(3, links.size)
        val fromNrt = NoteScriptureLinks.consecutiveAudioLinks(text, links[1].start)
        assertEquals(listOf("NRT", "RBO"), fromNrt.map { it.translationCode })
    }

    @Test
    fun variationSelectorAfterSpeakerEmoji_stillFindsFollowingLinks() {
        val text = "🔊\uFE0F Евр 2:7@SYN\nтекст\n🔊\uFE0F Евр 2:7@NRT"
        val links = NoteScriptureLinks.findInText(text).filter { it.isAudioLink }
        assertEquals(2, links.size)
        val chain = NoteScriptureLinks.consecutiveAudioLinks(text, links[0].start)
        assertEquals(listOf("SYN", "NRT"), chain.map { it.translationCode })
        val fromInsideLink = NoteScriptureLinks.consecutiveAudioLinks(text, links[0].start + 1)
        assertEquals(2, fromInsideLink.size)
    }

    @Test
    fun queue_pauseDoesNotDropRemainingTranslations() {
        val queue = NoteAudioQueue()
        queue.start(
            NoteScriptureLinks.findInText("🔊 Евр 2:7@SYN\n🔊 Евр 2:7@NRT\n🔊 Евр 2:7@RBO")
                .filter { it.isAudioLink }
                .map { it.toParsedNavigation() },
        )
        assertEquals(0, queue.index)
        // Пауза не вызывает advance(): очередь остаётся на текущем переводе.
        assertEquals("SYN", queue.current()?.audio?.translationCode)
        assertTrue(queue.hasNext)
        assertEquals("NRT", queue.advance()?.audio?.translationCode)
        assertEquals("RBO", queue.advance()?.audio?.translationCode)
    }

    @Test
    fun playGate_startsEachNonceOnceAndDoesNotSkipAlreadyStartedItem() {
        assertTrue(NoteAudioPlayGate.tryBegin(10L))
        assertFalse(NoteAudioPlayGate.tryBegin(10L))
        assertTrue(NoteAudioPlayGate.hasStarted(10L))
        assertFalse(NoteAudioPlayGate.trySkip(10L))
        assertTrue(NoteAudioPlayGate.tryBegin(11L))
        assertTrue(NoteAudioPlayGate.trySkip(12L))
        assertFalse(NoteAudioPlayGate.trySkip(12L))
    }
}

class NoteAudioTrackSwitchTest {

    private val syn = NoteAudioTrackId("SYN", "bondarenko", "hebrews", 2)
    private val nrt = NoteAudioTrackId("NRT", "new-russian", "hebrews", 2)
    private val rbo = NoteAudioTrackId("RBO", "rbo", "hebrews", 2)

    @Test
    fun sameChapterDifferentTranslation_isNotTheSameTrack() {
        assertFalse(NoteAudioTrackSwitch.isSameTrack(syn, nrt))
        assertFalse(NoteAudioTrackSwitch.shouldReusePlayer(syn, nrt, playerReady = true))
        assertTrue(NoteAudioTrackSwitch.shouldReusePlayer(syn, syn, playerReady = true))
        assertFalse(NoteAudioTrackSwitch.shouldReusePlayer(syn, syn, playerReady = false))
    }

    @Test
    fun staleSynEndPosition_mustNotFinishNrtVerse() {
        val synVerse7End = 83_280
        val nrtVerse7Start = 74_645
        val nrtVerse7End = 80_809
        assertTrue(synVerse7End > nrtVerse7End)
        assertTrue(
            NoteAudioTrackSwitch.shouldIgnoreVerseEnd(
                positionMs = synVerse7End,
                newStartMs = nrtVerse7Start,
                newTrackPrepared = false,
                stopChecksArmed = false,
            ),
        )
        assertTrue(
            NoteAudioTrackSwitch.shouldIgnoreVerseEnd(
                positionMs = synVerse7End,
                newStartMs = nrtVerse7Start,
                newTrackPrepared = true,
                stopChecksArmed = false,
            ),
        )
        assertFalse(
            NoteAudioTrackSwitch.shouldIgnoreVerseEnd(
                positionMs = nrtVerse7End,
                newStartMs = nrtVerse7Start,
                newTrackPrepared = true,
                stopChecksArmed = true,
            ),
        )
        assertTrue(
            NoteAudioTrackSwitch.shouldIgnoreVerseEnd(
                positionMs = 1_000,
                newStartMs = nrtVerse7Start,
                newTrackPrepared = true,
                stopChecksArmed = true,
            ),
        )
    }

    @Test
    fun previousTrackDuration_isNotUsedAfterTranslationSwitch() {
        assertEquals(0, NoteAudioTrackSwitch.durationForStopEstimate(sameTrack = false, currentDurationMs = 180_000))
        assertEquals(180_000, NoteAudioTrackSwitch.durationForStopEstimate(sameTrack = true, currentDurationMs = 180_000))
        assertFalse(NoteAudioTrackSwitch.isSameTrack(nrt, rbo))
    }
}
