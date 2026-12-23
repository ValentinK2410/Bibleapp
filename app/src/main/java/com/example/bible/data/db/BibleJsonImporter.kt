package com.example.bible.data.db

import android.content.Context
import com.example.bible.data.TranslationId
import com.example.bible.data.verseSearchNormForStored
import org.json.JSONArray
import org.json.JSONObject

/**
 * Первичное заполнение [BibleDatabase] из тех же JSON в [android.content.res.AssetManager], что и в проекте на JSON.
 */
object BibleJsonImporter {
    private val importLock = Any()

    /** Увеличивать при смене JSON в assets/bible/NRT/ — перезапишет НРП в Room у установленных пользователей. */
    private const val NRT_ASSET_REVISION = 2

    /** Увеличивать при смене JSON Подстрочника Алексеева — перезапишет PODSTR_ALEX у установленных пользователей. */
    private const val ALEX_ASSET_REVISION = 2

    /** Увеличивать при смене JSON подстрочника Винокурова. */
    private const val PODSTR_ASSET_REVISION = 1

    /** Увеличивать при смене JSON подстрочника Журомского. */
    private const val ZHU_ASSET_REVISION = 1

    private const val INSERT_CHUNK = 400

    fun importFromAssetsIfNeeded(context: Context, database: BibleDatabase) {
        synchronized(importLock) {
            val dao = database.bibleDao()
            if (dao.countAllVerses() > 0) {
                reimportNrtIfNeeded(context, database)
                reimportAlexIfNeeded(context, database)
                reimportPodstrIfNeeded(context, database)
                reimportZhuIfNeeded(context, database)
                return
            }
            importAllFromAssets(context, database)
        }
    }

    private fun importAllFromAssets(context: Context, database: BibleDatabase) {
        val dao = database.bibleDao()
        val hadPerBook = TranslationId.entries.any { hasTranslationFolder(context, it) }
        if (hadPerBook) {
            for (t in TranslationId.entries) {
                importTranslationSafely(context, database, t)
            }
        } else {
            database.runInTransaction {
                if (dao.countAllVerses() > 0) return@runInTransaction
                importLegacyIfPresent(context, TranslationId.WEB, "bible_web_sample.json", dao)
                importLegacyIfPresent(context, TranslationId.SYNODAL, "bible_synodal_sample.json", dao)
            }
        }
        markNrtAssetRevisionApplied(context)
        markAlexAssetRevisionApplied(context)
        markRevisionApplied(context, KEY_PODSTR_REVISION, PODSTR_ASSET_REVISION)
        markRevisionApplied(context, KEY_ZHU_REVISION, ZHU_ASSET_REVISION)
    }

    private fun importTranslationSafely(
        context: Context,
        database: BibleDatabase,
        translation: TranslationId,
    ) {
        try {
            database.runInTransaction {
                importTranslationFromAssets(context, database.bibleDao(), translation)
            }
        } catch (_: Exception) {
            // Один повреждённый перевод не должен откатывать остальные и ронять запуск.
        }
    }

    private fun reimportNrtIfNeeded(context: Context, database: BibleDatabase) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_NRT_REVISION, 0) >= NRT_ASSET_REVISION) return
        if (!hasTranslationFolder(context, TranslationId.NRT)) return
        database.runInTransaction {
            val dao = database.bibleDao()
            dao.deleteTranslation(TranslationId.NRT.code)
            importTranslationFromAssets(context, dao, TranslationId.NRT)
        }
        markNrtAssetRevisionApplied(context)
    }

    private fun reimportAlexIfNeeded(context: Context, database: BibleDatabase) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dao = database.bibleDao()
        val revisionOk = prefs.getInt(KEY_ALEX_REVISION, 0) >= ALEX_ASSET_REVISION
        val booksOk = dao.countBooksForTranslation(TranslationId.INTERLINEAR_ALEXEEV.code) >= 27
        if (revisionOk && booksOk) return
        if (!hasTranslationFolder(context, TranslationId.INTERLINEAR_ALEXEEV)) return
        try {
            database.runInTransaction {
                dao.deleteTranslation(TranslationId.INTERLINEAR_ALEXEEV.code)
                importTranslationFromAssets(context, dao, TranslationId.INTERLINEAR_ALEXEEV)
            }
            markAlexAssetRevisionApplied(context)
        } catch (_: Exception) {
            // Повторная попытка при следующем запуске: ревизию не помечаем.
        }
    }

    private fun markNrtAssetRevisionApplied(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_NRT_REVISION, NRT_ASSET_REVISION)
            .apply()
    }

    private fun markAlexAssetRevisionApplied(context: Context) {
        markRevisionApplied(context, KEY_ALEX_REVISION, ALEX_ASSET_REVISION)
    }

    private fun reimportPodstrIfNeeded(context: Context, database: BibleDatabase) {
        reimportTranslationIfNeeded(
            context,
            database,
            TranslationId.INTERLINEAR,
            KEY_PODSTR_REVISION,
            PODSTR_ASSET_REVISION,
            minBooks = 66,
        )
    }

    private fun reimportZhuIfNeeded(context: Context, database: BibleDatabase) {
        reimportTranslationIfNeeded(
            context,
            database,
            TranslationId.INTERLINEAR_ZHUROMSKY,
            KEY_ZHU_REVISION,
            ZHU_ASSET_REVISION,
            minBooks = 65,
        )
    }

    private fun reimportTranslationIfNeeded(
        context: Context,
        database: BibleDatabase,
        translation: TranslationId,
        revisionKey: String,
        revision: Int,
        minBooks: Int,
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dao = database.bibleDao()
        val revisionOk = prefs.getInt(revisionKey, 0) >= revision
        val booksOk = dao.countBooksForTranslation(translation.code) >= minBooks
        if (revisionOk && booksOk) return
        if (!hasTranslationFolder(context, translation)) return
        try {
            database.runInTransaction {
                dao.deleteTranslation(translation.code)
                importTranslationFromAssets(context, dao, translation)
            }
            markRevisionApplied(context, revisionKey, revision)
        } catch (_: Exception) {
            // Повторная попытка при следующем запуске: ревизию не помечаем.
        }
    }

    private fun markRevisionApplied(context: Context, key: String, revision: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(key, revision)
            .apply()
    }

    private fun importTranslationFromAssets(context: Context, dao: BibleDao, translation: TranslationId) {
        val books = listBookAssets(context, translation) ?: return
        for (book in books) {
            val json = readAssetString(context, book.assetPath) ?: continue
            val parsed = parseSingleBookToRows(translation, json) ?: continue
            replaceBookChunked(dao, parsed)
        }
    }

    private fun replaceBookChunked(dao: BibleDao, parsed: BookRows) {
        val code = parsed.book.translationCode
        val id = parsed.book.bookId
        dao.deleteInterlinearForBook(code, id)
        dao.deleteVersesForBook(code, id)
        dao.deleteBook(code, id)
        dao.insertBook(parsed.book)
        parsed.verses.chunked(INSERT_CHUNK).forEach { chunk ->
            if (chunk.isNotEmpty()) dao.insertVerses(chunk)
        }
        parsed.interlinear.chunked(INSERT_CHUNK).forEach { chunk ->
            if (chunk.isNotEmpty()) dao.insertInterlinear(chunk)
        }
    }

    private fun importLegacyIfPresent(
        context: Context,
        translation: TranslationId,
        assetName: String,
        dao: BibleDao,
    ) {
        if (hasTranslationFolder(context, translation)) return
        val data = readAssetString(context, assetName) ?: return
        val books = parseLegacyWholeToBooks(translation, data) ?: return
        for (b in books) {
            replaceBookChunked(dao, b)
        }
    }

    private data class BookRows(
        val book: BibleBookEntity,
        val verses: List<BibleVerseEntity>,
        val interlinear: List<BibleInterlinearWordEntity>,
    )

    private data class BookAsset(
        val bookId: String,
        val assetPath: String,
    )

    private fun parseSingleBookToRows(translation: TranslationId, json: String): BookRows? {
        return runCatching {
            val code = translation.code
            val root = JSONObject(json)
            val b = root.getJSONObject("book")
            val bookId = BibleAssetBooks.canonicalBibleBookId(b.getString("id"))
            val name = b.getString("name")
            val book = BibleBookEntity(code, bookId, name)
            val chaptersArray = b.getJSONArray("chapters")
            val verses = ArrayList<BibleVerseEntity>(512)
            val interlinear = ArrayList<BibleInterlinearWordEntity>(256)
            for (c in 0 until chaptersArray.length()) {
                val ch = chaptersArray.getJSONObject(c)
                val chNum = ch.getInt("number")
                val versesArray = ch.getJSONArray("verses")
                for (v in 0 until versesArray.length()) {
                    val verse = versesArray.getJSONObject(v)
                    val vNum = verse.getInt("number")
                    val text = verse.getString("text")
                    val imageUrl = if (verse.has("imageUrl")) verse.getString("imageUrl") else null
                    verses.add(
                        BibleVerseEntity(
                            code, bookId, chNum, vNum, text, imageUrl,
                            searchNorm = verseSearchNormForStored(text),
                        ),
                    )
                    val words = verse.optJSONArray("words")
                    if (words != null && words.length() > 0) {
                        for (i in 0 until words.length()) {
                            val w = words.getJSONObject(i)
                            interlinear.add(
                                BibleInterlinearWordEntity(
                                    translationCode = code,
                                    bookId = bookId,
                                    chapterNumber = chNum,
                                    verseNumber = vNum,
                                    wordIndex = i,
                                    original = w.optString("o"),
                                    transliteration = w.optString("t"),
                                    gloss = w.optString("r"),
                                    strong = w.optString("s").takeIf { it.isNotBlank() && it != "null" },
                                    morph = w.optString("m").takeIf { it.isNotBlank() && it != "null" },
                                ),
                            )
                        }
                    }
                }
            }
            BookRows(book, verses, interlinear)
        }.getOrNull()
    }

    private fun parseLegacyWholeToBooks(translation: TranslationId, json: String): List<BookRows>? {
        return runCatching {
            val code = translation.code
            val root = JSONObject(json)
            val booksArray = root.getJSONArray("books")
            val out = ArrayList<BookRows>(booksArray.length())
            for (i in 0 until booksArray.length()) {
                val b = booksArray.getJSONObject(i)
                val bookId = BibleAssetBooks.canonicalBibleBookId(b.getString("id"))
                val name = b.getString("name")
                val book = BibleBookEntity(code, bookId, name)
                val chaptersArray = b.getJSONArray("chapters")
                val verses = ArrayList<BibleVerseEntity>(256)
                for (c in 0 until chaptersArray.length()) {
                    val ch = chaptersArray.getJSONObject(c)
                    val chNum = ch.getInt("number")
                    val versesArray = ch.getJSONArray("verses")
                    for (v in 0 until versesArray.length()) {
                        val verse = versesArray.getJSONObject(v)
                        val vNum = verse.getInt("number")
                        val text = verse.getString("text")
                        val imageUrl = if (verse.has("imageUrl")) verse.getString("imageUrl") else null
                        verses.add(
                            BibleVerseEntity(
                                code, bookId, chNum, vNum, text, imageUrl,
                                searchNorm = verseSearchNormForStored(text),
                            ),
                        )
                    }
                }
                out.add(BookRows(book, verses, interlinear = emptyList()))
            }
            out
        }.getOrNull()
    }

    private fun hasTranslationFolder(context: Context, translation: TranslationId): Boolean =
        try {
            context.assets.list("bible/${translation.assetsFolder}")?.isNotEmpty() == true
        } catch (_: Exception) {
            false
        }

    private fun listBookAssets(context: Context, translation: TranslationId): List<BookAsset>? {
        val folder = "bible/${translation.assetsFolder}"
        return try {
            val names = context.assets.list(folder) ?: return null
            val byId = LinkedHashMap<String, BookAsset>()
            for (name in names) {
                val bookId = BibleAssetBooks.bookIdFromAssetFileName(name) ?: continue
                val path = "$folder/$name"
                val existing = byId[bookId]
                if (existing == null || name.endsWith(".json")) {
                    byId[bookId] = BookAsset(bookId, path)
                }
            }
            byId.values.toList().takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    private fun readAssetString(context: Context, name: String): String? {
        val candidates = LinkedHashSet<String>()
        candidates += name
        if (name.endsWith(".json")) {
            candidates += "$name.gz"
        } else if (name.endsWith(".json.gz")) {
            candidates += name.removeSuffix(".gz")
        }
        for (candidate in candidates) {
            try {
                val bytes = context.assets.open(candidate).use { it.readBytes() }
                if (bytes.isNotEmpty()) return BibleAssetBooks.decodeAssetText(bytes)
            } catch (_: Exception) {
                // Пробуем запасное имя: AAPT2 мог снять или оставить .gz.
            }
        }
        return null
    }

    private const val PREFS_NAME = "bible_json_import"
    private const val KEY_NRT_REVISION = "nrt_asset_revision"
    private const val KEY_ALEX_REVISION = "podstr_alex_asset_revision"
    private const val KEY_PODSTR_REVISION = "podstr_asset_revision"
    private const val KEY_ZHU_REVISION = "podstr_zhu_asset_revision"
}
