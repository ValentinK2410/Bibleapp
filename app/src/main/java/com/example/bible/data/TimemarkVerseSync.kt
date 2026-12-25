package com.example.bible.data

/**
 * По текущей позиции трека и отсортированным меткам возвращает диапазон стихов для подсветки.
 */
fun verseRangeForTimemarkPosition(positionMs: Long, cues: List<TimemarkCue>): IntRange? {
    if (cues.isEmpty()) return null
    val sorted = cues.sortedBy { it.timeMs }
    val active = sorted.lastOrNull { it.timeMs <= positionMs } ?: return null
    val end = active.verseEnd ?: active.verseStart
    return active.verseStart..end
}

/** Позиция трека (мс) для начала озвучки с указанного стиха по меткам проекта. */
fun timeMsForTimemarkVerse(verseNum: Int, cues: List<TimemarkCue>): Long? {
    if (cues.isEmpty() || verseNum < 1) return null
    val sorted = cues.sortedBy { it.timeMs }
    val containing = sorted.lastOrNull { cue ->
        val end = cue.verseEnd ?: cue.verseStart
        verseNum in cue.verseStart..end
    }
    if (containing != null) return containing.timeMs
    return sorted.lastOrNull { it.verseStart <= verseNum }?.timeMs
}

/** Стартовая позиция для читалки, если есть проект таймкодов для главы. */
fun timemarkPlaybackStartMs(project: TimemarkProject?, verseNum: Int): Int? {
    if (project == null || project.cues.isEmpty()) return null
    return timeMsForTimemarkVerse(verseNum, project.cues)?.toInt()
}

/**
 * Позиция (мс), на которой нужно остановить озвучку после [endVerse] (начало следующего стиха).
 * [chapterDurationMs] — запасной вариант для последнего стиха главы.
 */
fun timemarkPlaybackStopAfterMs(
    project: TimemarkProject?,
    endVerse: Int,
    chapterDurationMs: Int? = null,
): Int? {
    if (project == null || project.cues.isEmpty()) return null
    val sorted = project.cues.sortedBy { it.timeMs }
    val nextCue = sorted.firstOrNull { it.verseStart > endVerse }
    if (nextCue != null) return nextCue.timeMs.toInt()
    return chapterDurationMs?.takeIf { it > 0 }
}

/** Окно воспроизведения одного стиха: начало, конец и есть ли таймкоды. */
data class VerseCopyAudioWindow(
    val startMs: Int?,
    val stopMs: Int?,
    val usedTimemarks: Boolean,
)

/**
 * Считает начало стиха и момент остановки (начало следующего стиха).
 * Без меток окно пустое: плеер тогда играет главу целиком.
 */
fun verseCopyAudioWindow(
    cues: List<TimemarkCue>,
    verse: Int,
    chapterDurationMs: Int? = null,
): VerseCopyAudioWindow {
    if (cues.isEmpty() || verse < 1) {
        return VerseCopyAudioWindow(startMs = null, stopMs = null, usedTimemarks = false)
    }
    val start = timeMsForTimemarkVerse(verse, cues)?.toInt() ?: 0
    val project = TimemarkProject(
        translationCode = "",
        bookId = "",
        chapter = 0,
        title = "",
        audioFilePath = "",
        cues = cues,
    )
    val stop = timemarkPlaybackStopAfterMs(project, verse, chapterDurationMs)
    return VerseCopyAudioWindow(
        startMs = start,
        stopMs = stop,
        usedTimemarks = true,
    )
}

/** Оценка начала стиха без таймкодов: равномерное распределение по главе. */
fun estimatedPlaybackStartMs(
    startVerse: Int,
    chapterVerseCount: Int,
    chapterDurationMs: Int,
): Int? {
    if (startVerse <= 1) return 0.takeIf { chapterDurationMs > 0 }
    if (chapterVerseCount <= 0 || chapterDurationMs <= 0) return null
    val fraction = (startVerse - 1).toFloat() / chapterVerseCount.toFloat()
    return (chapterDurationMs * fraction).toInt().coerceIn(0, chapterDurationMs)
}

/** Оценка конца стиха без таймкодов: равномерное распределение по главе. */
fun estimatedPlaybackStopAfterMs(
    endVerse: Int,
    chapterVerseCount: Int,
    chapterDurationMs: Int,
): Int? {
    if (endVerse < 1 || chapterVerseCount <= 0 || chapterDurationMs <= 0) return null
    val nextVerse = (endVerse + 1).coerceAtMost(chapterVerseCount)
    if (nextVerse > chapterVerseCount) return chapterDurationMs
    val fraction = nextVerse.toFloat() / chapterVerseCount.toFloat()
    return (chapterDurationMs * fraction).toInt().coerceIn(0, chapterDurationMs)
}

/**
 * Стихи, чьи интервалы по таймкодам пересекаются с реально прослушанными отрезками.
 * [ranges] — пары (начало, конец) в миллисекундах дорожки.
 */
fun versesHeardInRanges(cues: List<TimemarkCue>, ranges: List<Pair<Long, Long>>): List<Int> {
    if (cues.isEmpty() || ranges.isEmpty()) return emptyList()
    val sorted = cues.sortedBy { it.timeMs }
    val heard = sortedSetOf<Int>()
    for ((from, to) in ranges) {
        if (to <= from) continue
        for (index in sorted.indices) {
            val cue = sorted[index]
            val cueEnd = sorted.getOrNull(index + 1)?.timeMs ?: Long.MAX_VALUE
            if (cue.timeMs < to && cueEnd > from) {
                val endVerse = cue.verseEnd ?: cue.verseStart
                for (verse in cue.verseStart..endVerse) {
                    if (verse > 0) heard += verse
                }
            }
        }
    }
    return heard.toList()
}

/** Стихи по равномерной нарезке главы, если таймкодов нет, но длина озвучки известна. */
fun versesHeardByEstimate(
    verseCount: Int,
    durationMs: Int,
    ranges: List<Pair<Long, Long>>,
): List<Int> {
    if (verseCount <= 0 || durationMs <= 0 || ranges.isEmpty()) return emptyList()
    val heard = sortedSetOf<Int>()
    for (verse in 1..verseCount) {
        val start = estimatedPlaybackStartMs(verse, verseCount, durationMs)?.toLong() ?: continue
        val end = estimatedPlaybackStopAfterMs(verse, verseCount, durationMs)?.toLong() ?: continue
        if (ranges.any { (from, to) -> start < to && end > from }) heard += verse
    }
    return heard.toList()
}
