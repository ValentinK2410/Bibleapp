package com.example.bible.ui

import com.example.bible.data.BibleCanon

/**
 * Состояние выбора книги → главы → стиха на экране «books».
 * [highlightBookId] — книга, к которой нужно вернуться в списке после выхода из глав.
 */
data class PassagePickerNavState(
    val bookId: String? = null,
    val chapter: Int = 0,
    val highlightBookId: String? = null,
)

fun PassagePickerNavState.selectBook(bookId: String): PassagePickerNavState =
    copy(bookId = bookId, chapter = 0, highlightBookId = null)

fun PassagePickerNavState.selectChapter(chapter: Int): PassagePickerNavState =
    copy(chapter = chapter)

fun PassagePickerNavState.goTo(bookId: String, chapter: Int): PassagePickerNavState =
    copy(bookId = bookId, chapter = chapter.coerceAtLeast(0), highlightBookId = null)

fun PassagePickerNavState.reset(): PassagePickerNavState =
    PassagePickerNavState()

/**
 * Шаг системной/экранной кнопки «Назад» внутри выбора отрывка.
 * @return новое состояние и признак, что событие обработано (не нужно закрывать экран).
 */
fun PassagePickerNavState.back(): Pair<PassagePickerNavState, Boolean> = when {
    chapter > 0 -> copy(chapter = 0) to true
    bookId != null -> PassagePickerNavState(highlightBookId = bookId) to true
    else -> this to false
}

fun PassagePickerNavState.clearHighlight(): PassagePickerNavState =
    copy(highlightBookId = null)

/** Маршрут глав текущей книги для нажатия на заголовок читалки. */
fun readerTitleChaptersRoute(bookId: String): String? =
    BibleCanon.byId(bookId)?.let { "chapters/${it.id}" }

/**
 * Индекс элемента Lazy-списка/сетки книг, чтобы прокрутить выбранную книгу в видимую область.
 * Сетка и список используют одну и ту же последовательность: завет, раздел, книги.
 */
fun bookPickerItemIndex(
    bookId: String,
    sections: List<CanonBookSection> = canonBookSections,
): Int? {
    var index = 0
    sections.forEachIndexed { sectionIndex, section ->
        val firstOfTestament = sectionIndex == 0 ||
            sections[sectionIndex - 1].isOldTestament != section.isOldTestament
        if (firstOfTestament) index++
        index++
        val bookIndex = section.books.indexOfFirst { it.id == bookId }
        if (bookIndex >= 0) return index + bookIndex
        index += section.books.size
    }
    return null
}
