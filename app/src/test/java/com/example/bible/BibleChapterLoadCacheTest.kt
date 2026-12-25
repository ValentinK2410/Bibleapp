package com.example.bible

import com.example.bible.data.BibleChapter
import com.example.bible.data.BibleLibrary
import com.example.bible.data.BibleVerse
import com.example.bible.data.TranslationId
import com.example.bible.ui.BibleChapterLoadState
import com.example.bible.ui.cachedChapterLoadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BibleChapterLoadCacheTest {

    @Test
    fun cachedChapterLoadState_nullUntilChapterIsInMemory() {
        val library = BibleLibrary(FakeBibleRepository())
        assertNull(
            cachedChapterLoadState(library, TranslationId.SYNODAL, "genesis", 1),
        )
    }

    @Test
    fun cachedChapterLoadState_readyAfterLoadChapter() {
        val repo = FakeBibleRepository()
        val library = BibleLibrary(repo)
        val loaded = library.loadChapter(TranslationId.SYNODAL, "genesis", 1)
        assertEquals(1, loaded?.verses?.size)
        val cached = cachedChapterLoadState(library, TranslationId.SYNODAL, "genesis", 1)
        assertTrue(cached is BibleChapterLoadState.Ready)
        val ready = cached as BibleChapterLoadState.Ready
        assertEquals("Бытие", ready.bookName)
        assertEquals("В начале", ready.chapter.verses.single().text)
        assertEquals(1, repo.chapterLoads)
        library.loadChapter(TranslationId.SYNODAL, "genesis", 1)
        assertEquals(1, repo.chapterLoads)
    }

    @Test
    fun prefetchReaderNeighborhood_loadsSameChapterInOtherTranslations() {
        val repo = FakeBibleRepository()
        val library = BibleLibrary(repo)
        library.prefetchReaderNeighborhood(TranslationId.SYNODAL, "genesis", 1)
        assertTrue(library.isChapterCached(TranslationId.SYNODAL, "genesis", 1))
        assertTrue(library.isChapterCached(TranslationId.NRT, "genesis", 1))
        assertTrue(library.isChapterCached(TranslationId.INTERLINEAR, "genesis", 1))
        assertTrue(library.isChapterCached(TranslationId.SYNODAL, "genesis", 2))
        val loadsAfterPrefetch = repo.chapterLoads
        library.loadChapter(TranslationId.NRT, "genesis", 1)
        library.loadChapter(TranslationId.INTERLINEAR_ALEXEEV, "genesis", 1)
        assertEquals(loadsAfterPrefetch, repo.chapterLoads)
    }

    /** Подмена репозитория: считает обращения к главе и отдаёт короткий текст. */
    private class FakeBibleRepository : com.example.bible.data.BibleRepository(FakeAppContext()) {
        var chapterLoads: Int = 0
            private set

        override fun hasBookAsset(translation: TranslationId, bookId: String): Boolean =
            bookId == "genesis"

        override fun loadBookShell(translation: TranslationId, bookId: String): com.example.bible.data.BibleBook? {
            if (bookId != "genesis") return null
            return com.example.bible.data.BibleBook(
                id = "genesis",
                name = "Бытие",
                chapters = (1..3).map { BibleChapter(it, emptyList()) },
            )
        }

        override fun loadChapter(
            translation: TranslationId,
            bookId: String,
            chapterNum: Int,
        ): BibleChapter? {
            chapterLoads++
            if (bookId != "genesis") return null
            return BibleChapter(
                number = chapterNum,
                verses = listOf(BibleVerse(number = 1, text = "В начале")),
            )
        }
    }

    private class FakeAppContext : android.content.ContextWrapper(null) {
        override fun getApplicationContext(): android.content.Context = this
    }
}
