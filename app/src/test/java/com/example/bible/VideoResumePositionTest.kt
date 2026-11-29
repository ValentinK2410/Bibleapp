package com.example.bible

import com.example.bible.ui.videoPlaybackReachedEnd
import com.example.bible.ui.videoResumePositionMs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoResumePositionTest {

    @Test
    fun finishedPositionRestartsInsteadOfResumingAtTheEnd() {
        assertEquals(0, videoResumePositionMs(savedMs = 60_000, durationMs = 60_000, fromStart = false))
        assertEquals(0, videoResumePositionMs(savedMs = 59_700, durationMs = 60_000, fromStart = false))
        assertEquals(0, videoResumePositionMs(savedMs = 12_000, durationMs = 60_000, fromStart = true))
    }

    @Test
    fun midVideoPositionIsKept() {
        assertEquals(12_000, videoResumePositionMs(savedMs = 12_000, durationMs = 60_000, fromStart = false))
        assertEquals(59_500, videoResumePositionMs(savedMs = 59_500, durationMs = 60_000, fromStart = false))
        assertEquals(0, videoResumePositionMs(savedMs = 200, durationMs = 60_000, fromStart = false))
        assertEquals(0, videoResumePositionMs(savedMs = 5_000, durationMs = 1, fromStart = false))
    }

    @Test
    fun endDetectionUsesTheLastFractionOfASecond() {
        assertTrue(videoPlaybackReachedEnd(positionMs = 60_000, durationMs = 60_000))
        assertTrue(videoPlaybackReachedEnd(positionMs = 59_600, durationMs = 60_000))
        assertFalse(videoPlaybackReachedEnd(positionMs = 59_500, durationMs = 60_000))
        assertFalse(videoPlaybackReachedEnd(positionMs = 0, durationMs = 1))
    }
}
