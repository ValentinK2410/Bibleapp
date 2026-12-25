package com.example.bible.data

/**
 * Очередь ссылок 🔊 в заметке: текущий индекс, переход к следующей ссылке
 * и защита от повторного старта одного и того же запроса.
 */
class NoteAudioQueue {
    var items: List<ParsedScriptureNavigation> = emptyList()
        private set
    var index: Int = 0
        private set

    val size: Int get() = items.size
    val hasNext: Boolean get() = NoteScriptureLinks.nextNoteAudioChainIndex(index, items.size) != null

    fun start(chain: List<ParsedScriptureNavigation>) {
        items = chain
        index = 0
    }

    fun current(): ParsedScriptureNavigation? = items.getOrNull(index)

    /** Сдвигает очередь и возвращает следующую ссылку либо null, если текущая была последней. */
    fun advance(): ParsedScriptureNavigation? {
        val next = NoteScriptureLinks.nextNoteAudioChainIndex(index, items.size) ?: return null
        index = next
        return items.getOrNull(index)
    }

    fun clear() {
        items = emptyList()
        index = 0
    }
}

/**
 * Один nonce навигации из заметки должен запустить озвучку только один раз:
 * и панель заметки, и читалка могут увидеть один и тот же запрос.
 */
object NoteAudioPlayGate {
    @Volatile
    private var startedNonce: Long = -1L

    @Volatile
    private var skippedNonce: Long = -1L

    fun reset() {
        startedNonce = -1L
        skippedNonce = -1L
    }

    fun tryBegin(nonce: Long): Boolean {
        if (nonce <= 0L) return true
        if (startedNonce == nonce) return false
        startedNonce = nonce
        return true
    }

    fun hasStarted(nonce: Long): Boolean = nonce > 0L && startedNonce == nonce

    fun trySkip(nonce: Long): Boolean {
        if (nonce <= 0L) return true
        if (startedNonce == nonce) return false
        if (skippedNonce == nonce) return false
        skippedNonce = nonce
        return true
    }
}

/** Идентичность дорожки: перевод важнее совпадения книги и главы. */
data class NoteAudioTrackId(
    val translationCode: String,
    val narratorId: String,
    val bookId: String,
    val chapter: Int,
)

/**
 * Правила смены дорожки и конца стиха при очереди заметки.
 * Позиция и длительность предыдущего перевода нельзя принимать за конец следующего.
 */
object NoteAudioTrackSwitch {
    fun isSameTrack(current: NoteAudioTrackId?, next: NoteAudioTrackId): Boolean {
        if (current == null) return false
        return current.translationCode.equals(next.translationCode, ignoreCase = true) &&
            current.narratorId == next.narratorId &&
            current.bookId == next.bookId &&
            current.chapter == next.chapter
    }

    fun shouldReusePlayer(
        current: NoteAudioTrackId?,
        next: NoteAudioTrackId,
        playerReady: Boolean,
    ): Boolean = playerReady && isSameTrack(current, next)

    /**
     * Конец стиха можно проверять только после подготовки новой дорожки и перехода к старту стиха.
     * Иначе позиция конца Синодального (например 83 280 мс) сразу больше конца НРП (80 809 мс).
     */
    fun shouldIgnoreVerseEnd(
        positionMs: Int,
        newStartMs: Int?,
        newTrackPrepared: Boolean,
        stopChecksArmed: Boolean,
    ): Boolean {
        if (!newTrackPrepared || !stopChecksArmed) return true
        val start = newStartMs ?: return false
        return positionMs + 400 < start
    }

    fun durationForStopEstimate(
        sameTrack: Boolean,
        currentDurationMs: Int,
    ): Int = if (sameTrack) currentDurationMs.coerceAtLeast(0) else 0
}
