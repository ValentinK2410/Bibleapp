package com.example.bible.ui

/**
 * Куда ставить воспроизведение при открытии ролика.
 * Позиция у самого конца не годится: плеер сразу снова получает завершение,
 * и посмотреть ролик ещё раз нельзя.
 */
internal fun videoResumePositionMs(savedMs: Long, durationMs: Int, fromStart: Boolean): Int {
    if (fromStart || durationMs <= 1) return 0
    val seek = savedMs.coerceAtLeast(0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    if (seek < 400) return 0
    if (videoPlaybackReachedEnd(seek, durationMs)) return 0
    return seek.coerceAtMost(durationMs - 1)
}

/** Ролик доигран: текущая позиция у конца файла. */
internal fun videoPlaybackReachedEnd(positionMs: Int, durationMs: Int): Boolean {
    if (durationMs <= 1 || positionMs < 0) return false
    return positionMs >= durationMs - 400
}
