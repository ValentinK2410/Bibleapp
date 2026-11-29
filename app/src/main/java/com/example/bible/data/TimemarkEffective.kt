package com.example.bible.data

/**
 * Комплектные таймкоды и правки пользователя.
 *
 * Файлы в assets названы дорожкой (GRK, SYN, NRT, RBO, BTI, WEB).
 * У греческого текста дорожка GRK, а код перевода в приложении — PODSTR.
 */
object TimemarkEffective {

    private val bundledId = Regex("^align-.+-(GRK|SYN|NRT|RBO|BTI|WEB)-\\d+$")

    fun isBundledProjectId(id: String): Boolean = bundledId.matches(id)

    /** Дорожка файла в assets для кода перевода. PODSTR и GRK — один комплект. */
    fun bundledTrackForTranslation(translationCode: String): String? = when (translationCode.trim().uppercase()) {
        "SYN" -> "SYN"
        "NRT" -> "NRT"
        "RBO" -> "RBO"
        "BTI" -> "BTI"
        "WEB" -> "WEB"
        "PODSTR", "GRK" -> "GRK"
        else -> null
    }

    fun bundledAssetFileName(bookId: String, track: String, chapter: Int): String =
        "align-$bookId-$track-${chapter.toString().padStart(2, '0')}.json"

    /**
     * Накладывает правку на комплект.
     * Полный снимок заменяет набор целиком.
     * Неполный оставляет стихи комплекта, которых в правке нет, и подменяет те, что правка задала.
     */
    fun mergeCues(
        base: List<TimemarkCue>,
        overlay: List<TimemarkCue>,
        overlayComplete: Boolean,
    ): List<TimemarkCue> {
        if (overlayComplete) return sortCues(overlay)
        if (overlay.isEmpty()) return sortCues(base)
        val touched = overlay.map { it.verseStart }.toSet()
        return sortCues(base.filter { it.verseStart !in touched } + overlay)
    }

    /** В правке есть метка на каждый стих комплекта. */
    fun coversBundledVerses(edited: List<TimemarkCue>, bundled: List<TimemarkCue>): Boolean {
        if (bundled.isEmpty()) return true
        val have = edited.map { it.verseStart }.toSet()
        return bundled.all { it.verseStart in have }
    }

    /**
     * Что записать в правку пользователя.
     * Если глава уже открыта целиком, список редактора — источник правды, в том числе удалённые стихи.
     * Если список ещё не загружен, недостающие стихи комплекта не выбрасываются.
     */
    fun cuesToPersist(
        bundled: List<TimemarkCue>,
        edited: List<TimemarkCue>,
        sessionLoadedFull: Boolean,
    ): List<TimemarkCue> {
        if (sessionLoadedFull) return sortCues(edited)
        return mergeCues(bundled, edited, overlayComplete = false)
    }

    private fun sortCues(cues: List<TimemarkCue>): List<TimemarkCue> =
        cues.sortedWith(compareBy({ it.timeMs }, { it.verseStart }))
}
