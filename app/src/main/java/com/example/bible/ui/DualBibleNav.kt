package com.example.bible.ui

import com.example.bible.data.BibleVerse

/** Строка-заголовок перед списком стихов в читалке сравнения. */
internal const val DUAL_READER_HEADER_ITEMS = 1

internal const val DUAL_PANE_SPLIT_MIN = 0.2f
internal const val DUAL_PANE_SPLIT_MAX = 0.8f
internal const val DUAL_PANE_SPLIT_DEFAULT = 0.5f

/** Доля высоты верхнего окна сравнения. */
internal fun coerceDualPaneSplit(fraction: Float): Float =
    fraction.coerceIn(DUAL_PANE_SPLIT_MIN, DUAL_PANE_SPLIT_MAX)

/**
 * Маршрут сравнения переводов. Книга, глава и стих верхней панели
 * передаются явно, чтобы открытие «+» не сбрасывало место чтения.
 */
internal fun dualReaderRoute(
    bookId: String,
    chapter: Int,
    verse: Int,
    primary: String? = null,
    companion: String? = null,
    companionBookId: String? = null,
    companionChapter: Int = 0,
    companionVerse: Int = 0,
): String {
    val safeChapter = chapter.coerceAtLeast(1)
    val safeVerse = verse.coerceAtLeast(0)
    return buildString {
        append("dual?bookId=").append(bookId)
        append("&chapter=").append(safeChapter)
        append("&verse=").append(safeVerse)
        if (!primary.isNullOrBlank()) {
            append("&primary=").append(primary)
        }
        if (!companion.isNullOrBlank()) {
            append("&companion=").append(companion)
        }
        if (!companionBookId.isNullOrBlank()) {
            append("&cBook=").append(companionBookId)
        }
        if (companionChapter > 0) {
            append("&cChapter=").append(companionChapter)
        }
        if (companionVerse > 0) {
            append("&cVerse=").append(companionVerse)
        }
    }
}

/** Возврат из сравнения в обычную читалку с тем же стихом. */
internal fun readerReturnRoute(bookId: String, chapter: Int, verse: Int): String =
    "read/$bookId/${chapter.coerceAtLeast(1)}/${verse.coerceAtLeast(0)}"

/**
 * Обновление одной панели сравнения.
 * [linked] копирует книгу и главу во вторую панель, перевод остаётся своим.
 */
internal fun applyDualPaneUpdate(
    panes: List<PaneState>,
    index: Int,
    newState: PaneState,
    linked: Boolean,
): List<PaneState> {
    if (index !in panes.indices) return panes
    return if (linked) {
        panes.mapIndexed { i, pane ->
            if (i == index) {
                newState
            } else {
                pane.copy(
                    bookId = newState.bookId,
                    chapter = newState.chapter,
                )
            }
        }
    } else {
        panes.mapIndexed { i, pane -> if (i == index) newState else pane }
    }
}

/** Ближайший существующий номер стиха в главе другого перевода. */
internal fun nearestVerseNumber(verses: List<BibleVerse>, verseNumber: Int): Int? {
    if (verses.isEmpty() || verseNumber < 1) return verses.firstOrNull()?.number
    verses.firstOrNull { it.number == verseNumber }?.let { return it.number }
    verses.firstOrNull { it.number > verseNumber }?.let { return it.number }
    return verses.last().number
}

/**
 * Индекс элемента LazyColumn для стиха с учётом строки-заголовка.
 * Если точного номера нет, берётся ближайший стих того же места.
 */
internal fun verseAlignedListIndex(
    verses: List<BibleVerse>,
    verseNumber: Int,
    headerItems: Int = DUAL_READER_HEADER_ITEMS,
): Int {
    if (verses.isEmpty()) return 0
    val target = nearestVerseNumber(verses, verseNumber) ?: return 0
    val verseIdx = verses.indexOfFirst { it.number == target }
    return if (verseIdx >= 0) verseIdx + headerItems else 0
}

/** Номер стиха по индексу LazyColumn. Заголовок списка стихом не считается. */
internal fun verseNumberForListIndex(
    verses: List<BibleVerse>,
    listIndex: Int,
    headerItems: Int = DUAL_READER_HEADER_ITEMS,
): Int? {
    val verseIdx = listIndex - headerItems
    return verses.getOrNull(verseIdx)?.number
}

internal data class DualVisibleListItem(
    val index: Int,
    val offset: Int,
)

/**
 * Стих у верхней границы окна. Частично уехавший вверх стих остаётся текущим:
 * иначе нижняя панель встаёт на следующий стих.
 */
internal fun verseNumberAtViewportTop(
    verses: List<BibleVerse>,
    visibleItems: List<DualVisibleListItem>,
    headerItems: Int = DUAL_READER_HEADER_ITEMS,
): Int? {
    if (verses.isEmpty() || visibleItems.isEmpty()) return null
    for (item in visibleItems.sortedBy { it.index }) {
        verseNumberForListIndex(verses, item.index, headerItems)?.let { return it }
    }
    return null
}

/** Исходное окно сообщает стих только пока пользователь сам его листает. */
internal fun shouldPublishDualScroll(
    linked: Boolean,
    userScrollInProgress: Boolean,
    applyingRemoteScroll: Boolean,
    verse: Int,
): Boolean = linked && userScrollInProgress && !applyingRemoteScroll && verse >= 1

/** Второе окно следует за чужим стихом и не повторяет собственную прокрутку. */
internal fun shouldFollowDualScroll(
    linked: Boolean,
    sourcePane: Int,
    paneIndex: Int,
    verse: Int,
): Boolean = linked && sourcePane >= 0 && sourcePane != paneIndex && verse >= 1

internal fun dualVerseScrollRequest(
    bookId: String,
    chapter: Int,
    verse: Int,
    nonce: Long = System.currentTimeMillis(),
): VerseScrollRequest = VerseScrollRequest(
    bookId = bookId,
    chapter = chapter,
    verses = setOf(verse.coerceAtLeast(1)),
    showFullChapter = true,
    nonce = nonce,
)
