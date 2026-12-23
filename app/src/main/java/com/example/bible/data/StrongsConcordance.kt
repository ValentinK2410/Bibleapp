package com.example.bible.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Употребления номера Стронга в подстрочнике.
 * Индекс читается только по запросу (тап по слову), не при старте приложения.
 * При генерации на один номер ограничено число вхождений.
 */
data class StrongVerseRef(
    val bookId: String,
    val chapter: Int,
    val verse: Int,
)

class StrongsConcordance(
    private val context: Context,
    private val translation: TranslationId = TranslationId.INTERLINEAR,
) {

    /**
     * Синхронная загрузка (вызывать с [Dispatchers.IO]).
     */
    fun occurrencesSync(strongCode: String?): List<StrongVerseRef> {
        if (strongCode.isNullOrBlank()) return emptyList()
        val root = rootFor(translation) ?: return emptyList()
        val key = StrongsDictionary.normalizeStrongCode(strongCode)
        val arr = root.optJSONArray(key) ?: return emptyList()
        val out = ArrayList<StrongVerseRef>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                StrongVerseRef(
                    bookId = o.optString("b", ""),
                    chapter = o.optInt("c", 0),
                    verse = o.optInt("v", 0),
                ),
            )
        }
        return out
    }

    private fun rootFor(translation: TranslationId): JSONObject? {
        val asset = assetNameFor(translation)
        synchronized(cacheLock) {
            cache[asset]?.let { return it }
        }
        val loaded = try {
            val text = context.assets.open(asset).bufferedReader().use { it.readText() }
            JSONObject(text)
        } catch (_: Exception) {
            JSONObject()
        }
        synchronized(cacheLock) {
            cache[asset] = loaded
        }
        return loaded
    }

    companion object {
        private const val ASSET_PODSTR = "strongs_concordance_podstr.json"
        private const val ASSET_ALEX = "strongs_concordance_podstr_alexeev.json"
        private const val ASSET_ZHU = "strongs_concordance_podstr_zhuromsky.json"
        private val cacheLock = Any()
        private val cache = HashMap<String, JSONObject>()

        fun assetNameFor(translation: TranslationId): String = when (translation) {
            TranslationId.INTERLINEAR_ALEXEEV -> ASSET_ALEX
            TranslationId.INTERLINEAR_ZHUROMSKY -> ASSET_ZHU
            else -> ASSET_PODSTR
        }

        suspend fun loadOccurrences(
            context: Context,
            strongCode: String?,
            translation: TranslationId = TranslationId.INTERLINEAR,
        ): List<StrongVerseRef> =
            withContext(Dispatchers.IO) {
                StrongsConcordance(context.applicationContext, translation).occurrencesSync(strongCode)
            }
    }
}
