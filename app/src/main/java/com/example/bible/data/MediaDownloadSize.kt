package com.example.bible.data

import java.util.Locale

/**
 * Размер файла из строки прогресса yt-dlp, например
 * `[download]  12.5% of ~  15.23MiB at  1.20MiB/s ETA 00:11`.
 */
object MediaDownloadSize {

    private val ofSize = Regex(
        """of\s+~?\s*([0-9]+(?:[.,][0-9]+)?)\s*(GiB|MiB|KiB|GB|MB|KB|B)\b""",
        RegexOption.IGNORE_CASE,
    )

    /** Байты из строки прогресса. -1, если размера в строке нет. */
    fun totalBytesFromYtDlp(line: String?): Long {
        if (line.isNullOrBlank()) return -1L
        val match = ofSize.find(line) ?: return -1L
        val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return -1L
        if (value < 0.0 || value.isNaN()) return -1L
        val factor = when (match.groupValues[2].lowercase(Locale.US)) {
            "b" -> 1.0
            "kib", "kb" -> 1024.0
            "mib", "mb" -> 1024.0 * 1024.0
            "gib", "gb" -> 1024.0 * 1024.0 * 1024.0
            else -> return -1L
        }
        val bytes = value * factor
        if (bytes > Long.MAX_VALUE) return -1L
        return bytes.toLong()
    }

    fun format(bytes: Long): String {
        if (bytes < 0L) return ""
        val kb = 1024.0
        return when {
            bytes < 1024L -> "$bytes Б"
            bytes < 1024L * 1024L -> trim(bytes / kb) + " КБ"
            bytes < 1024L * 1024L * 1024L -> trim(bytes / (kb * kb)) + " МБ"
            else -> trim(bytes / (kb * kb * kb)) + " ГБ"
        }
    }

    /** «4.5 / 15 МБ», либо только общий размер, если файл уже докачан или процент неизвестен. */
    fun sizeCaption(percent: Float, totalBytes: Long): String {
        if (totalBytes <= 0L) return ""
        val total = format(totalBytes)
        if (percent < 0f || percent >= 100f) return total
        val done = (totalBytes * (percent.coerceIn(0f, 100f) / 100.0)).toLong()
        return "${format(done)} / $total"
    }

    private fun trim(value: Double): String {
        val text = String.format(Locale.US, "%.1f", value)
        return if (text.endsWith(".0")) text.dropLast(2) else text
    }
}

/** Аудиокач: либо «только звук», либо файл кладётся в раздел «Аудио». */
fun MediaDownloadItem.isBackgroundAudio(): Boolean = task.audioOnly || task.importAsAudio

fun MediaDownloadItemStatus.sectionRank(): Int = when (this) {
    MediaDownloadItemStatus.RUNNING -> 0
    MediaDownloadItemStatus.QUEUED -> 1
    MediaDownloadItemStatus.PAUSED -> 2
    MediaDownloadItemStatus.FAILED -> 3
    MediaDownloadItemStatus.DONE -> 4
    MediaDownloadItemStatus.SKIPPED -> 5
}

/** Строки одного раздела: сначала то, что ещё качается, затем ошибки и готовые. */
fun MediaDownloadState.sectionItems(audio: Boolean): List<MediaDownloadItem> =
    items.filter { it.isBackgroundAudio() == audio }
        .sortedWith(compareBy({ it.status.sectionRank() }, { it.label.lowercase() }))

/** Сколько файлов этого раздела ещё не докачано — для значка на кнопке. */
fun MediaDownloadState.activeCount(audio: Boolean): Int =
    items.count { it.isBackgroundAudio() == audio && !it.status.terminal }
