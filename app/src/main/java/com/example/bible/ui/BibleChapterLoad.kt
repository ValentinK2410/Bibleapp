package com.example.bible.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.bible.data.BibleBook
import com.example.bible.data.BibleCanon
import com.example.bible.data.BibleChapter
import com.example.bible.data.BibleLibrary
import com.example.bible.data.TimemarkProject
import com.example.bible.data.TimemarkStore
import com.example.bible.data.TranslationId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
sealed interface BibleChapterLoadState {
    data object Loading : BibleChapterLoadState
    data class Ready(val chapter: BibleChapter, val bookName: String) : BibleChapterLoadState
    data object NotFound : BibleChapterLoadState
}

@Immutable
sealed interface BibleBookShellState {
    data object Loading : BibleBookShellState
    data class Ready(val book: BibleBook) : BibleBookShellState
    /** Локального текста нет — онлайн-перевод или legacy. */
    data class Fallback(val book: BibleBook, val isOnlineOnly: Boolean) : BibleBookShellState
}

internal fun cachedChapterLoadState(
    library: BibleLibrary,
    translation: TranslationId,
    bookId: String,
    chapterNum: Int,
): BibleChapterLoadState? {
    if (!library.isChapterCached(translation, bookId, chapterNum)) return null
    val chapter = library.peekChapter(translation, bookId, chapterNum) ?: return BibleChapterLoadState.NotFound
    val name = library.peekBookName(translation, bookId)
        ?: BibleCanon.displayName(
            BibleCanon.byId(bookId) ?: BibleCanon.allBooks.first(),
            translation,
        )
    return BibleChapterLoadState.Ready(chapter, name)
}

internal fun cachedBookShellState(
    library: BibleLibrary,
    translation: TranslationId,
    bookId: String,
): BibleBookShellState? {
    if (!library.isBookShellCached(translation, bookId)) return null
    val shell = library.peekBookShell(translation, bookId)
    if (shell != null) return BibleBookShellState.Ready(shell)
    return fallbackBookShell(library, translation, bookId)
}

private fun fallbackBookShell(
    library: BibleLibrary,
    translation: TranslationId,
    bookId: String,
): BibleBookShellState {
    val canon = BibleCanon.byId(bookId)
    return if (canon != null) {
        val book = BibleBook(
            id = canon.id,
            name = BibleCanon.displayName(canon, translation),
            chapters = (1..canon.chapters).map { n ->
                BibleChapter(number = n, verses = emptyList())
            },
        )
        BibleBookShellState.Fallback(book, library.isOnlineOnly(translation, bookId))
    } else {
        BibleBookShellState.Fallback(
            BibleBook(id = bookId, name = bookId, chapters = emptyList()),
            isOnlineOnly = translation.onlineCode != null,
        )
    }
}

private fun loadChapterState(
    library: BibleLibrary,
    translation: TranslationId,
    bookId: String,
    chapterNum: Int,
): BibleChapterLoadState {
    val chapter = library.loadChapter(translation, bookId, chapterNum)
    return if (chapter != null) {
        val name = library.bookName(translation, bookId)
            ?: BibleCanon.displayName(
                BibleCanon.byId(bookId) ?: BibleCanon.allBooks.first(),
                translation,
            )
        BibleChapterLoadState.Ready(chapter, name)
    } else {
        BibleChapterLoadState.NotFound
    }
}

private fun loadBookShellState(
    library: BibleLibrary,
    translation: TranslationId,
    bookId: String,
): BibleBookShellState {
    val shell = library.loadBookShell(translation, bookId)
    return if (shell != null) {
        BibleBookShellState.Ready(shell)
    } else {
        fallbackBookShell(library, translation, bookId)
    }
}

@Composable
fun rememberLoadedChapter(
    library: BibleLibrary,
    translation: TranslationId,
    bookId: String,
    chapterNum: Int,
): BibleChapterLoadState {
    var state by remember(translation, bookId, chapterNum) {
        mutableStateOf(
            cachedChapterLoadState(library, translation, bookId, chapterNum)
                ?: BibleChapterLoadState.Loading,
        )
    }
    LaunchedEffect(library, translation, bookId, chapterNum) {
        cachedChapterLoadState(library, translation, bookId, chapterNum)?.let { cached ->
            state = cached
            return@LaunchedEffect
        }
        if (state !is BibleChapterLoadState.Ready) {
            state = BibleChapterLoadState.Loading
        }
        state = withContext(Dispatchers.IO) {
            loadChapterState(library, translation, bookId, chapterNum)
        }
    }
    return state
}

@Composable
fun rememberBookShell(
    library: BibleLibrary,
    translation: TranslationId,
    bookId: String,
): BibleBookShellState {
    var state by remember(translation, bookId) {
        mutableStateOf(
            cachedBookShellState(library, translation, bookId)
                ?: BibleBookShellState.Loading,
        )
    }
    LaunchedEffect(library, translation, bookId) {
        cachedBookShellState(library, translation, bookId)?.let { cached ->
            state = cached
            return@LaunchedEffect
        }
        if (state !is BibleBookShellState.Ready && state !is BibleBookShellState.Fallback) {
            state = BibleBookShellState.Loading
        }
        state = withContext(Dispatchers.IO) {
            loadBookShellState(library, translation, bookId)
        }
    }
    return state
}

@Composable
fun rememberBookName(
    library: BibleLibrary,
    translation: TranslationId,
    bookId: String,
): String? {
    var name by remember(translation, bookId) {
        mutableStateOf(library.peekBookName(translation, bookId))
    }
    LaunchedEffect(library, translation, bookId) {
        library.peekBookName(translation, bookId)?.let { cached ->
            name = cached
            return@LaunchedEffect
        }
        name = withContext(Dispatchers.IO) {
            library.bookName(translation, bookId)
                ?: BibleCanon.byId(bookId)?.let { BibleCanon.displayName(it, translation) }
        }
    }
    return name
}

@Composable
fun rememberChapterHasTimemarks(
    context: Context,
    translationCode: String,
    bookId: String,
    chapter: Int,
    refreshTick: Int = 0,
): Boolean {
    val present by produceState(false, context, translationCode, bookId, chapter, refreshTick) {
        value = withContext(Dispatchers.IO) {
            TimemarkStore.hasTimemarksForChapter(context, translationCode, bookId, chapter)
        }
    }
    return present
}

@Composable
fun rememberMatchingTimemarkProject(
    context: Context,
    translationCode: String,
    bookId: String,
    chapter: Int,
    narratorId: String,
    refreshTick: Int = 0,
): TimemarkProject? {
    val project by produceState<TimemarkProject?>(
        null,
        context,
        translationCode,
        bookId,
        chapter,
        narratorId,
        refreshTick,
    ) {
        value = withContext(Dispatchers.IO) {
            TimemarkStore.findProjectMatchingNarration(
                context,
                translationCode,
                bookId,
                chapter,
                narratorId,
            )
        }
    }
    return project
}

@Composable
fun PrefetchReaderNeighborhood(
    library: BibleLibrary,
    translation: TranslationId,
    bookId: String,
    chapterNum: Int,
) {
    LaunchedEffect(library, translation, bookId, chapterNum) {
        withContext(Dispatchers.IO) {
            library.prefetchReaderNeighborhood(translation, bookId, chapterNum)
        }
    }
}
