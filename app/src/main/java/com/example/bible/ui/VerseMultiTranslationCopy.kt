package com.example.bible.ui

import android.content.Context
import com.example.bible.data.TranslationId

/** Диапазон стихов внутри одной главы: от [from] до [to] включительно. */
data class VerseCopyRange(
    val from: Int,
    val to: Int,
) {
    val verseNumbers: List<Int> get() = (from..to).toList()
    val count: Int get() = (to - from + 1).coerceAtLeast(0)
}

/** Блок одного перевода для копирования: тексты стихов или пометка, что главы нет. */
data class TranslationCopyBlock(
    val translation: TranslationId,
    val verseTexts: Map<Int, String>?,
)

/**
 * Копирование стиха или диапазона сразу в нескольких переводах:
 * проверка диапазона, выбор переводов и сборка читаемого текста.
 */
object VerseMultiTranslationCopy {

    val textTranslations: List<TranslationId> = listOf(
        TranslationId.SYNODAL,
        TranslationId.NRT,
        TranslationId.RBO,
        TranslationId.BTI,
        TranslationId.WEB,
    )

    val interlinearTranslations: List<TranslationId> = listOf(
        TranslationId.INTERLINEAR,
        TranslationId.INTERLINEAR_ALEXEEV,
        TranslationId.INTERLINEAR_ZHUROMSKY,
    )

    val allTranslations: List<TranslationId> = textTranslations + interlinearTranslations

    fun defaultTextSelection(): Set<TranslationId> = textTranslations.toSet()

    fun defaultRange(
        currentVerse: Int,
        selectedVerses: Collection<Int> = emptySet(),
        chapterVerseCount: Int,
    ): VerseCopyRange {
        val maxV = maxVerse(chapterVerseCount, currentVerse)
        val selected = selectedVerses.filter { it in 1..maxV }
        if (selected.isNotEmpty()) {
            return VerseCopyRange(selected.min(), selected.max())
        }
        val verse = currentVerse.coerceIn(1, maxV)
        return VerseCopyRange(verse, verse)
    }

    /**
     * Разбирает поля «от» и «до». Пустые и нечисловые значения дают null.
     * Числа вне главы прижимаются к 1…[chapterVerseCount]; если «от» больше «до», границы меняются местами.
     */
    fun normalizeRange(
        fromRaw: String,
        toRaw: String,
        chapterVerseCount: Int,
        fallbackVerse: Int,
    ): VerseCopyRange? {
        val fromParsed = fromRaw.trim().toIntOrNull() ?: return null
        val toParsed = toRaw.trim().toIntOrNull() ?: return null
        if (fromParsed < 1 || toParsed < 1) return null
        val maxV = maxVerse(chapterVerseCount, fallbackVerse)
        val a = fromParsed.coerceIn(1, maxV)
        val b = toParsed.coerceIn(1, maxV)
        return if (a <= b) VerseCopyRange(a, b) else VerseCopyRange(b, a)
    }

    fun parseSavedTranslations(codes: Collection<String>?): Set<TranslationId> {
        if (codes.isNullOrEmpty()) return defaultTextSelection()
        val parsed = codes.mapNotNull { code ->
            TranslationId.entries.find { it.code.equals(code.trim(), ignoreCase = true) }
        }.toSet()
        return parsed.ifEmpty { defaultTextSelection() }
    }

    fun orderedSelection(selected: Collection<TranslationId>): List<TranslationId> =
        allTranslations.filter { it in selected }

    fun referenceLabel(bookName: String, chapter: Int, range: VerseCopyRange): String =
        if (range.from == range.to) {
            "$bookName $chapter:${range.from}"
        } else {
            "$bookName $chapter:${range.from}–${range.to}"
        }

    fun format(
        bookName: String,
        chapter: Int,
        range: VerseCopyRange,
        blocks: List<TranslationCopyBlock>,
        missingVerseText: String,
        missingChapterText: String,
    ): String {
        if (blocks.isEmpty() || range.count <= 0) return ""
        val header = referenceLabel(bookName, chapter, range)
        val body = blocks.joinToString("\n\n") { block ->
            formatBlock(block, range, missingVerseText, missingChapterText)
        }
        return "$header\n\n$body"
    }

    fun hasAnyVerseText(blocks: List<TranslationCopyBlock>, range: VerseCopyRange): Boolean =
        blocks.any { block ->
            val texts = block.verseTexts ?: return@any false
            range.verseNumbers.any { n -> texts[n].orEmpty().isNotBlank() }
        }

    private fun formatBlock(
        block: TranslationCopyBlock,
        range: VerseCopyRange,
        missingVerseText: String,
        missingChapterText: String,
    ): String {
        val title = block.translation.labelRu
        val texts = block.verseTexts
        if (texts == null) {
            return "$title\n$missingChapterText"
        }
        if (range.from == range.to) {
            val text = texts[range.from].orEmpty().trim()
            return if (text.isEmpty()) "$title\n$missingVerseText" else "$title\n$text"
        }
        val lines = range.verseNumbers.joinToString("\n") { n ->
            val text = texts[n].orEmpty().trim()
            if (text.isEmpty()) "$n. $missingVerseText" else "$n. $text"
        }
        return "$title\n$lines"
    }

    private fun maxVerse(chapterVerseCount: Int, fallbackVerse: Int): Int =
        chapterVerseCount.coerceAtLeast(fallbackVerse).coerceAtLeast(1)
}

internal object VerseMultiTranslationCopyPrefs {
    private const val PREFS = "verse_multi_translation_copy"
    private const val KEY_TRANSLATIONS = "translations"

    fun load(context: Context): Set<TranslationId> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TRANSLATIONS, null)
        val codes = raw?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
        return VerseMultiTranslationCopy.parseSavedTranslations(codes)
    }

    fun save(context: Context, selected: Collection<TranslationId>) {
        val codes = VerseMultiTranslationCopy.orderedSelection(selected).joinToString(",") { it.code }
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TRANSLATIONS, codes)
            .apply()
    }
}