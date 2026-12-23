package com.example.bible

import com.example.bible.data.VideoExtractor
import com.example.bible.data.YoutubeDownloadSupport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YoutubeDownloadSupportTest {

    @Test
    fun normalizeUrl_canonicalWatchForCommonYoutubeLinks() {
        val watch = "https://www.youtube.com/watch?v=jNQXAC9IVRw"
        assertEquals(watch, VideoExtractor.normalizeInputUrl("https://youtu.be/jNQXAC9IVRw"))
        assertEquals(watch, VideoExtractor.normalizeInputUrl("https://www.youtube.com/shorts/jNQXAC9IVRw"))
        assertEquals(watch, VideoExtractor.normalizeInputUrl("https://youtube.com/live/jNQXAC9IVRw?feature=share"))
        assertEquals(watch, VideoExtractor.normalizeInputUrl("https://www.youtube.com/embed/jNQXAC9IVRw"))
        assertEquals(watch, VideoExtractor.normalizeInputUrl("https://m.youtube.com/watch?v=jNQXAC9IVRw&t=12s"))
        assertEquals(watch, VideoExtractor.normalizeInputUrl("https://music.youtube.com/watch?v=jNQXAC9IVRw&list=RDAMVM"))
        assertEquals(
            watch,
            VideoExtractor.normalizeInputUrl("https://www.youtube-nocookie.com/embed/jNQXAC9IVRw"),
        )
        assertEquals(
            watch,
            VideoExtractor.normalizeInputUrl(
                "https://www.youtube.com/attribution_link?u=/watch%3Fv%3DjNQXAC9IVRw%26feature%3Dshare",
            ),
        )
    }

    @Test
    fun playlistLinksStayPlaylists() {
        val playlist = "https://www.youtube.com/playlist?list=PLrAXtmRdnEQy6nuLMHjMZOz59Oq8I4W9S"
        assertTrue(VideoExtractor.isPlaylistUrl(playlist))
        assertEquals(playlist, VideoExtractor.normalizeInputUrl(playlist))
        assertFalse(VideoExtractor.isPlaylistUrl("https://www.youtube.com/watch?v=jNQXAC9IVRw&list=PLtest"))
        assertFalse(VideoExtractor.isPlaylistUrl("https://www.youtube.com/shorts/jNQXAC9IVRw?list=PLtest"))
        assertFalse(VideoExtractor.isPlaylistUrl("https://youtu.be/jNQXAC9IVRw?list=PLtest"))
    }

    @Test
    fun extractVideoId_readsIdFromMixedQuery() {
        assertEquals("jNQXAC9IVRw", YoutubeDownloadSupport.extractVideoId("https://www.youtube.com/watch?v=jNQXAC9IVRw"))
        assertNull(YoutubeDownloadSupport.extractVideoId("https://www.youtube.com/playlist?list=PLtest"))
        assertTrue(YoutubeDownloadSupport.isYouTubeUrl("https://www.youtubekids.com/watch?v=jNQXAC9IVRw"))
        assertFalse(YoutubeDownloadSupport.isYouTubeUrl("https://vk.com/video-1_2"))
    }

    @Test
    fun clientStrategies_useCurrentYtDlpClients() {
        val joined = YoutubeDownloadSupport.clientStrategies.joinToString("\n") { it.orEmpty() }
        assertTrue(YoutubeDownloadSupport.clientStrategies.first() == null)
        assertTrue("tv_samsung" in joined)
        assertTrue("visionos" in joined)
        assertTrue("ios_producer" in joined)
        assertTrue("web_embedded" in joined)
        assertTrue("tv_simply" in joined)
        assertFalse("player_client=tv,web_safari" in joined)
        assertFalse("android_vr" in joined)
        assertFalse("player_client=android" in joined)
    }

    @Test
    fun formatSelectors_keepMuxedFallback() {
        assertEquals(
            "bv*[height<=720]+ba/b[height<=720]/bv*+ba/b/b",
            YoutubeDownloadSupport.videoFormatSelector(720),
        )
        assertEquals("b/bv*+ba/best", YoutubeDownloadSupport.fallbackVideoFormatSelector())
        assertEquals("ba/b/bestaudio/best", YoutubeDownloadSupport.audioFormatSelector())
    }

    @Test
    fun retryableErrors_coverCurrentYoutubeFailures() {
        assertTrue(YoutubeDownloadSupport.isRetryableError("ERROR: [youtube] abc: Sign in to confirm you’re not a bot"))
        assertTrue(YoutubeDownloadSupport.isRetryableError("HTTP Error 403: Forbidden"))
        assertTrue(YoutubeDownloadSupport.isRetryableError("Requested format is not available"))
        assertTrue(YoutubeDownloadSupport.isRetryableError("Only images are available for download"))
        assertTrue(YoutubeDownloadSupport.isRetryableError("The page needs to be reloaded"))
        assertTrue(YoutubeDownloadSupport.isRetryableError("n challenge solving failed"))
        assertFalse(YoutubeDownloadSupport.isNetworkGlitch("Requested format is not available"))
        assertTrue(YoutubeDownloadSupport.isNetworkGlitch("EOF occurred in violation of protocol"))
    }

    @Test
    fun ytDlpVersion_requiresDecember2026Clients() {
        assertTrue(YoutubeDownloadSupport.isYtDlpTooOld(null))
        assertTrue(YoutubeDownloadSupport.isYtDlpTooOld("2025.09.26"))
        assertTrue(YoutubeDownloadSupport.isYtDlpTooOld("2026.11.23"))
        assertFalse(YoutubeDownloadSupport.isYtDlpTooOld("2026.12.06"))
        assertFalse(YoutubeDownloadSupport.isYtDlpTooOld("2026.12.22.232701"))
    }

    @Test
    fun looksLikeYtDlpBinary_acceptsZipimportShebang() {
        val header = "#!/usr/bin/env python3\n".toByteArray()
        assertTrue(YoutubeDownloadSupport.looksLikeYtDlpBinary(header, 3_000_000))
        assertFalse(YoutubeDownloadSupport.looksLikeYtDlpBinary("not-a-binary".toByteArray(), 3_000_000))
        assertFalse(YoutubeDownloadSupport.looksLikeYtDlpBinary(header, 100))
    }

    @Test
    fun userMessage_explainsYoutube403() {
        val text = VideoExtractor.userMessage("ERROR: unable to download video data: HTTP Error 403: Forbidden")
        assertTrue(text.contains("403"))
        assertTrue(text.contains("yt-dlp"))
    }
}
