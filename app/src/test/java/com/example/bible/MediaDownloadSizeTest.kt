package com.example.bible

import com.example.bible.data.MediaDownloadItem
import com.example.bible.data.MediaDownloadItemStatus
import com.example.bible.data.MediaDownloadSize
import com.example.bible.data.MediaDownloadState
import com.example.bible.data.MediaDownloadTask
import com.example.bible.data.activeCount
import com.example.bible.data.sectionItems
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaDownloadSizeTest {

    @Test
    fun totalBytesFromYtDlp_readsMiBKiBAndTilde() {
        assertEquals(
            15L * 1024 * 1024,
            MediaDownloadSize.totalBytesFromYtDlp(
                "[download]  12.5% of 15.00MiB at  1.00MiB/s ETA 00:10",
            ),
        )
        assertEquals(
            1536L,
            MediaDownloadSize.totalBytesFromYtDlp("[download] 100% of 1.50KiB in 00:00"),
        )
        assertEquals(
            15L * 1024 * 1024,
            MediaDownloadSize.totalBytesFromYtDlp(
                "[download]   0.1% of ~15.00MiB at Unknown speed ETA Unknown",
            ),
        )
        assertEquals(-1L, MediaDownloadSize.totalBytesFromYtDlp("[download] Destination: file.mp4"))
        assertEquals(-1L, MediaDownloadSize.totalBytesFromYtDlp(null))
    }

    @Test
    fun sizeCaption_showsDoneAndTotal() {
        val total = 15L * 1024 * 1024
        assertEquals("4.5 МБ / 15 МБ", MediaDownloadSize.sizeCaption(30f, total))
        assertEquals("15 МБ", MediaDownloadSize.sizeCaption(100f, total))
        assertEquals("", MediaDownloadSize.sizeCaption(10f, -1L))
    }

    @Test
    fun sectionItems_splitsVideoAndAudioAndCountsLive() {
        val video = task(id = "v", title = "Ролик", audioOnly = false)
        val audio = task(id = "a", title = "Трек", audioOnly = true)
        val done = MediaDownloadItem(
            task = task(id = "d", title = "Готово", audioOnly = false),
            status = MediaDownloadItemStatus.DONE,
            progress = 100f,
        )
        val running = MediaDownloadItem(
            task = video,
            status = MediaDownloadItemStatus.RUNNING,
            progress = 10f,
        )
        val queued = MediaDownloadItem(task = audio, status = MediaDownloadItemStatus.QUEUED)
        val state = MediaDownloadState(items = listOf(done, running, queued))

        assertEquals(1, state.activeCount(audio = false))
        assertEquals(1, state.activeCount(audio = true))
        assertEquals(listOf("Ролик", "Готово"), state.sectionItems(audio = false).map { it.label })
        assertEquals(listOf("Трек"), state.sectionItems(audio = true).map { it.label })
    }

    private fun task(id: String, title: String, audioOnly: Boolean) = MediaDownloadTask(
        url = "https://example.test/$id",
        title = title,
        audioOnly = audioOnly,
        videoQuality = 720,
        skipIfExists = true,
        importAsAudio = false,
        id = id,
    )
}
