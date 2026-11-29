package com.example.bible

import com.example.bible.ui.VideoEndAction
import com.example.bible.ui.VideoEndStep
import com.example.bible.ui.clampVideoPlaybackSpeed
import com.example.bible.ui.resolveVideoEnd
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoEndBehaviorTest {

    @Test
    fun stopShowsReplayEvenWhenPlaylistHasNext() {
        assertEquals(
            VideoEndStep.ShowReplay,
            resolveVideoEnd(VideoEndAction.StopAndReplay, hasNext = true),
        )
        assertEquals(
            VideoEndStep.ShowReplay,
            resolveVideoEnd(VideoEndAction.StopAndReplay, hasNext = false),
        )
    }

    @Test
    fun repeatRestartsAndNextFallsBackToReplay() {
        assertEquals(VideoEndStep.Restart, resolveVideoEnd(VideoEndAction.Repeat, hasNext = true))
        assertEquals(VideoEndStep.PlayNext, resolveVideoEnd(VideoEndAction.PlayNext, hasNext = true))
        assertEquals(VideoEndStep.ShowReplay, resolveVideoEnd(VideoEndAction.PlayNext, hasNext = false))
    }

    @Test
    fun unknownIdAndSpeedStayInRange() {
        assertEquals(VideoEndAction.StopAndReplay, VideoEndAction.fromId(null))
        assertEquals(VideoEndAction.PlayNext, VideoEndAction.fromId("next"))
        assertEquals(0.5f, clampVideoPlaybackSpeed(0.1f))
        assertEquals(2f, clampVideoPlaybackSpeed(2.5f))
        assertEquals(1.25f, clampVideoPlaybackSpeed(1.25f))
    }
}
