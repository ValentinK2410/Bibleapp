package com.example.bible.data

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.PlaybackParams
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val TAG = "BibleAudio"

/**
 * Короткий «Mozilla/5.0» даёт HTTP 406 на wordpocket.org (WEB); MediaPlayer не шлёт такой UA — стрим работает.
 */
private const val AUDIO_DOWNLOAD_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

data class AudioNarrator(
    val id: String,
    val name: String,
    val urlFolder: String,
    /** Короткое имя для списка скачивания. */
    val pickerTitle: String = name,
    /** Перевод или язык, чтобы в списке было понятно, что именно скачивается. */
    val translationLabel: String = "",
)

object BibleAudioNarrators {
    val all = listOf(
        AudioNarrator("bondarenko", "Бондаренко · Синодальный", "syn-bondarenko", "Бондаренко", "Синодальный перевод"),
        AudioNarrator("kozlov", "Козлов · Синодальный", "syn-kozlov", "Козлов", "Синодальный перевод"),
        AudioNarrator("efimov", "Ефимов · Синодальный", "syn-efimov", "Ефимов", "Синодальный перевод"),
        AudioNarrator("jbl", "Свет на Востоке · Синодальный", "syn-jbl", "Свет на Востоке", "Синодальный перевод"),
        AudioNarrator("new-russian", "Новый русский перевод", "new-russian", "Новый русский перевод", "Современный перевод НРП"),
        AudioNarrator("rbo", "РБО · современный перевод", "rbo-orgin", "Дмитрий Оргин", "Современный перевод РБО"),
        AudioNarrator("bti", "Кулаковых · Прозоровский", "bti-prozorovsky", "Никита Прозоровский", "Перевод Кулаковых"),
        /** Англ. WEB: публичные MP3 (WordProject → wordpocket.org), кэш в bible_audio/web/ */
        AudioNarrator("web", "WEB · английский", "", "World English Bible", "Английский перевод WEB"),
    )

    /** Иврит ВЗ: Talking Bibles / Mechon Mamre (порядок книг как на сайте, не как в сетке 1…39). */
    val hebrewOt = AudioNarrator(
        "hebrew-ot",
        "Иврит · Ветхий Завет",
        "",
        "Чтение на иврите",
        "Ветхий Завет, язык оригинала",
    )

    /** Koine НЗ: WordProAudio (нумерация книг 40…66 как у KJV audio). */
    val greekNt = AudioNarrator(
        "greek-nt",
        "Греческий · Новый Завет",
        "",
        "Чтение на греческом",
        "Новый Завет, язык оригинала",
    )

    /** Все дикторы + языки оригинала для диалога выбора озвучки. */
    val forPicker: List<AudioNarrator> by lazy {
        buildList {
            addAll(all)
            add(hebrewOt)
            add(greekNt)
        }
    }

    fun byId(id: String): AudioNarrator = when (id) {
        hebrewOt.id -> hebrewOt
        greekNt.id -> greekNt
        else -> all.find { it.id == id } ?: all.first()
    }
}

/**
 * Привязка озвучки к переводу:
 * - **WEB** — англ. дорожка `web`;
 * - **РБО** — `rbo`; **Кулаковых** — `bti`; **Новый русский** — `new-russian`;
 * - **Синодальный**, **Подстрочный** — диктор из настроек ([preferredNarratorId]),
 *   по умолчанию **Бондаренко** (см. [BiblePreferences.audioNarratorId]).
 * Идентификатор `web` в настройках для русских переводов подменяется на `bondarenko`.
 * Выбор **На иврите (ВЗ)** / **На греческом (НЗ)** в настройках имеет приоритет над привязкой к переводу.
 */
fun narratorForTranslation(
    translation: TranslationId,
    preferredNarratorId: String,
): AudioNarrator {
    when (preferredNarratorId) {
        BibleAudioNarrators.hebrewOt.id -> return BibleAudioNarrators.hebrewOt
        BibleAudioNarrators.greekNt.id -> return BibleAudioNarrators.greekNt
    }
    return when (translation) {
        TranslationId.WEB -> BibleAudioNarrators.byId("web")
        TranslationId.RBO -> BibleAudioNarrators.byId("rbo")
        TranslationId.BTI -> BibleAudioNarrators.byId("bti")
        TranslationId.NRT -> BibleAudioNarrators.byId("new-russian")
        TranslationId.SYNODAL,
        TranslationId.INTERLINEAR,
        TranslationId.INTERLINEAR_ALEXEEV,
        TranslationId.INTERLINEAR_ZHUROMSKY,
        -> {
            val id = if (preferredNarratorId == "web") "bondarenko" else preferredNarratorId
            BibleAudioNarrators.byId(id)
        }
    }
}

/** Озвучка оригинала для подстрочника: ВЗ — иврит, НЗ — греческий. */
fun originalLanguageNarratorForBook(bookId: String): AudioNarrator? = when {
    BibleCanon.isOldTestament(bookId) -> BibleAudioNarrators.hebrewOt
    BibleCanon.isNewTestament(bookId) -> BibleAudioNarrators.greekNt
    else -> null
}

/**
 * Озвучка в читалке: для [TranslationId.INTERLINEAR] — дорожка оригинала (иврит/греческий),
 * иначе [narratorForTranslation].
 */
fun narratorForReading(
    translation: TranslationId,
    bookId: String,
    preferredNarratorId: String,
): AudioNarrator =
    if (translation.isInterlinear) {
        originalLanguageNarratorForBook(bookId) ?: narratorForTranslation(translation, preferredNarratorId)
    } else {
        narratorForTranslation(translation, preferredNarratorId)
    }

/** Дикторы Синодального перевода — для компактного переключения в листе копирования. */
val synodalNarratorIds: List<String> = listOf("bondarenko", "kozlov", "efimov", "jbl")

/**
 * Озвучка перевода в листе «Скопировать в переводах»:
 * текстовые переводы звучат своей дорожкой, подстрочник — языком оригинала.
 * Глобальный выбор иврита/греческого здесь не подменяет русские и английский переводы.
 */
fun narratorForCopySheet(
    translation: TranslationId,
    bookId: String,
    preferredNarratorId: String,
    synodalNarratorId: String? = null,
): AudioNarrator? {
    if (translation.isInterlinear) {
        return originalLanguageNarratorForBook(bookId)
    }
    if (translation == TranslationId.SYNODAL) {
        val requested = synodalNarratorId?.takeIf { it in synodalNarratorIds }
            ?: preferredNarratorId.takeIf { it in synodalNarratorIds }
            ?: "bondarenko"
        return BibleAudioNarrators.byId(requested)
    }
    return narratorForTranslation(translation, "bondarenko")
}

/** Есть ли рабочий адрес озвучки главы для перевода в листе копирования. */
fun translationHasCopySheetAudio(
    translation: TranslationId,
    bookId: String,
    chapter: Int,
    preferredNarratorId: String = "bondarenko",
    synodalNarratorId: String? = null,
): Boolean {
    val narrator = narratorForCopySheet(
        translation = translation,
        bookId = bookId,
        preferredNarratorId = preferredNarratorId,
        synodalNarratorId = synodalNarratorId,
    ) ?: return false
    return chapterAudioUrlCandidates(narrator, bookId, chapter).isNotEmpty()
}

/**
 * Озвучка главы WEB (англ.): публичные MP3 WordProject (KJV), нумерация книг **1…66 в классическом протестантском порядке**
 * (НЗ: Евангелия → Деяния → послания Павла → Евреям → соборные → Откр.), **не** как порядок в сетке [BibleCanon].
 */
fun webChapterAudioUrl(bookId: String, chapter: Int): String? {
    val bookNum = WORDPROJECT_BOOK_NUMBER[bookId] ?: return null
    return "https://www.wordpocket.org/bibles/app/audio/1/$bookNum/$chapter.mp3"
}

/** Нумерация книг 1…66 для русских дорожек bible.by — совпадает с порядком [BibleCanon.allBooks]. */
private val CANON_GRID_BOOK_NUMBER: Map<String, Int> by lazy {
    BibleCanon.allBooks.mapIndexed { index, entry ->
        entry.id to (index + 1)
    }.toMap()
}

/**
 * Стандартный протестантский порядок 1…66 (как у WordProject / KJV audio): ВЗ как в каноне приложения,
 * НЗ — Мф…Деян → Рим…Флм → Евр → Иак…Иуд → Откр.
 */
private val WORDPROJECT_BOOK_NUMBER: Map<String, Int> by lazy {
    val ot = BibleCanon.allBooks.take(39).map { it.id }
    val nt = listOf(
        "matthew", "mark", "luke", "john", "acts",
        "romans", "1_corinthians", "2_corinthians", "galatians", "ephesians", "philippians", "colossians",
        "1_thessalonians", "2_thessalonians", "1_timothy", "2_timothy", "titus", "philemon", "hebrews",
        "james", "1_peter", "2_peter", "1_john", "2_john", "3_john", "jude", "revelation",
    )
    check(ot.size == 39 && nt.size == 27)
    (ot + nt).mapIndexed { i, id -> id to (i + 1) }.toMap()
}

/**
 * Префикс имени файла после `t` на mechon-mamre.org (Tanach / Talking Bibles), см. ptmp3prq.htm.
 * Отличается от протестантского порядка книг (напр. Псалтирь — 26, а не 19).
 */
private val MECHON_BOOK_PREFIX: Map<String, String> = mapOf(
    "genesis" to "01",
    "exodus" to "02",
    "leviticus" to "03",
    "numbers" to "04",
    "deuteronomy" to "05",
    "joshua" to "06",
    "judges" to "07",
    "1_samuel" to "08a",
    "2_samuel" to "08b",
    "1_kings" to "09a",
    "2_kings" to "09b",
    "isaiah" to "10",
    "jeremiah" to "11",
    "ezekiel" to "12",
    "hosea" to "13",
    "joel" to "14",
    "amos" to "15",
    "obadiah" to "16",
    "jonah" to "17",
    "micah" to "18",
    "nahum" to "19",
    "habakkuk" to "20",
    "zephaniah" to "21",
    "haggai" to "22",
    "zechariah" to "23",
    "malachi" to "24",
    "1_chronicles" to "25a",
    "2_chronicles" to "25b",
    "psalms" to "26",
    "job" to "27",
    "proverbs" to "28",
    "ruth" to "29",
    "song_of_solomon" to "30",
    "ecclesiastes" to "31",
    "lamentations" to "32",
    "esther" to "33",
    "daniel" to "34",
    "ezra" to "35a",
    "nehemiah" to "35b",
)

/** Главы Псалмов 100–150: на Mechon не `t26100`, а `t26a0` … `t26f0`. */
private fun mechonPsalmsChapterSuffix(chapter: Int): String {
    require(chapter in 1..150) { "psalms chapter $chapter" }
    return when {
        chapter <= 99 -> "%02d".format(chapter)
        chapter == 150 -> "f0"
        else -> {
            val idx = chapter - 100
            val letter = 'a' + idx / 10
            val digit = idx % 10
            "$letter$digit"
        }
    }
}

/** Озвучка ивритом (ВЗ): прямые MP3 Mechon Mamre. */
fun hebrewOtChapterAudioUrl(bookId: String, chapter: Int): String? {
    if (!BibleCanon.isOldTestament(bookId)) return null
    val prefix = MECHON_BOOK_PREFIX[bookId] ?: return null
    val body = if (bookId == "psalms") mechonPsalmsChapterSuffix(chapter) else "%02d".format(chapter)
    return "https://www.mechon-mamre.org/mp3/t$prefix$body.mp3"
}

/** Озвучка греческим текстом НЗ (Koine): WordProAudio, та же нумерация 40…66, что у [webChapterAudioUrl]. */
fun greekNtChapterAudioUrl(bookId: String, chapter: Int): String? {
    if (!BibleCanon.isNewTestament(bookId)) return null
    val n = WORDPROJECT_BOOK_NUMBER[bookId] ?: return null
    if (n < 40) return null
    return "https://www.wordproaudio.net/bibles/app/audio/58/$n/$chapter.mp3"
}

/** Книги для [BibleAudioPlayer.downloadEntireBible]: весь канон, только ВЗ или только НЗ. */
fun booksForDownloadEntireBible(narrator: AudioNarrator): List<CanonBookEntry> = when (narrator.id) {
    "hebrew-ot" -> BibleCanon.allBooks.filter { BibleCanon.isOldTestament(it.id) }
    "greek-nt" -> BibleCanon.allBooks.filter { BibleCanon.isNewTestament(it.id) }
    else -> BibleCanon.allBooks
}

fun chapterCountForDownloadEntireBible(narrator: AudioNarrator): Int =
    booksForDownloadEntireBible(narrator).sumOf { it.chapters }

private fun bookNumberForNarrator(narratorId: String, bookId: String): Int? =
    when (narratorId) {
        "web" -> WORDPROJECT_BOOK_NUMBER[bookId]
        "greek-nt" -> WORDPROJECT_BOOK_NUMBER[bookId]?.takeIf { BibleCanon.isNewTestament(bookId) }
        "hebrew-ot" -> CANON_GRID_BOOK_NUMBER[bookId]?.takeIf { BibleCanon.isOldTestament(bookId) }
        else -> CANON_GRID_BOOK_NUMBER[bookId]
    }

fun bookAudioNumber(narratorId: String, bookId: String): String? {
    val num = bookNumberForNarrator(narratorId, bookId) ?: return null
    return "%02d".format(num)
}

/**
 * Основной URL главы. Русские дорожки раньше брались с 4bbl.ru/data/… — эти файлы
 * больше не отдаются (HTTP 404). Актуальный поток — bible.by, нумерация книг как в [BibleCanon].
 * Запись Ефимова на bible.by сейчас снята, поэтому для неё основной источник — AudioPower.
 */
fun chapterAudioUrl(narrator: AudioNarrator, bookId: String, chapter: Int): String? =
    chapterAudioUrlCandidates(narrator, bookId, chapter).firstOrNull()

/** Все рабочие адреса главы: основной и запасные, без пустых значений. */
fun chapterAudioUrlCandidates(narrator: AudioNarrator, bookId: String, chapter: Int): List<String> {
    val urls = when (narrator.id) {
        "web" -> listOfNotNull(webChapterAudioUrl(bookId, chapter))
        "hebrew-ot" -> listOfNotNull(hebrewOtChapterAudioUrl(bookId, chapter))
        "greek-nt" -> listOfNotNull(greekNtChapterAudioUrl(bookId, chapter))
        "efimov" -> listOfNotNull(
            efimovChapterAudioUrl(bookId, chapter),
            efimovWordProjectChapterAudioUrl(bookId, chapter),
            bibleByChapterAudioUrl(narrator, bookId, chapter),
        )
        else -> listOfNotNull(bibleByChapterAudioUrl(narrator, bookId, chapter))
    }
    return urls.distinct()
}

/** Поток bible.by: `/i/php/audio-stream.php?audio=syn-bondarenko&book=1&chapter=1`. */
fun bibleByChapterAudioUrl(narrator: AudioNarrator, bookId: String, chapter: Int): String? {
    if (narrator.urlFolder.isBlank()) return null
    val bookNum = CANON_GRID_BOOK_NUMBER[bookId] ?: return null
    if (chapter < 1) return null
    return "https://bible.by/i/php/audio-stream.php?audio=${narrator.urlFolder}&book=$bookNum&chapter=$chapter"
}

/**
 * Ефимов, Синодальный: прямые MP3 AudioPower (RUSV).
 * Имена файлов на сайте русские, у одноглавных книг номер главы не пишется.
 */
fun efimovChapterAudioUrl(bookId: String, chapter: Int): String? {
    val prefix = EFIMOV_BOOK_FILE[bookId] ?: return null
    val chapters = BibleCanon.byId(bookId)?.chapters ?: return null
    if (chapter !in 1..chapters) return null
    val fileName = if (bookId in EFIMOV_SINGLE_CHAPTER_BOOKS) "$prefix.mp3" else "$prefix $chapter.mp3"
    return "https://theaudiopower.org/RUSV/Recordings/${encodeAudioPathSegment(fileName)}"
}

/** Запасная русская дорожка WordProject, нумерация книг протестантская 1…66. */
fun efimovWordProjectChapterAudioUrl(bookId: String, chapter: Int): String? {
    val bookNum = WORDPROJECT_BOOK_NUMBER[bookId] ?: return null
    if (chapter < 1) return null
    return "https://www.wordproaudio.net/bibles/app/audio/8/$bookNum/$chapter.mp3"
}

fun bibleAudioHttpHeaders(url: String): Map<String, String> {
    val headers = linkedMapOf(
        "User-Agent" to AUDIO_DOWNLOAD_USER_AGENT,
        "Accept" to "*/*",
    )
    when {
        "bible.by" in url -> {
            headers["Referer"] = "https://bible.by/"
            headers["Sec-Fetch-Dest"] = "audio"
            headers["Sec-Fetch-Mode"] = "no-cors"
            headers["Sec-Fetch-Site"] = "same-origin"
        }
        "wordpocket.org" in url -> headers["Referer"] = "https://www.wordpocket.org/"
        "wordproaudio.net" in url -> headers["Referer"] = "https://www.wordproaudio.net/"
        "mechon-mamre.org" in url -> headers["Referer"] = "https://www.mechon-mamre.org/"
        "theaudiopower.org" in url -> headers["Referer"] = "https://theaudiopower.org/"
    }
    return headers
}

fun MediaPlayer.setBibleAudioRemoteDataSource(context: Context, url: String) {
    setDataSource(context.applicationContext, Uri.parse(url), bibleAudioHttpHeaders(url))
}

private fun encodeAudioPathSegment(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

private val EFIMOV_SINGLE_CHAPTER_BOOKS = setOf(
    "obadiah", "2_john", "3_john", "jude", "philemon",
)

private val EFIMOV_BOOK_FILE: Map<String, String> = mapOf(
    "genesis" to "Бытие",
    "exodus" to "Исход",
    "leviticus" to "Левит",
    "numbers" to "Числа",
    "deuteronomy" to "Второзаконие",
    "joshua" to "Иисус Навин",
    "judges" to "Книга Судей",
    "ruth" to "Руфь",
    "1_samuel" to "1-я Царств",
    "2_samuel" to "2-я Царств",
    "1_kings" to "3-я Царств",
    "2_kings" to "4-я Царств",
    "1_chronicles" to "1-я Паралипоменон",
    "2_chronicles" to "2-я Паралипоменон",
    "ezra" to "Ездра",
    "nehemiah" to "Неемия",
    "esther" to "Есфирь",
    "job" to "Иов",
    "psalms" to "Псалтирь",
    "proverbs" to "Притчи",
    "ecclesiastes" to "Екклесиаст",
    "song_of_solomon" to "Песни Песней",
    "isaiah" to "Исаия",
    "jeremiah" to "Иеремия",
    "lamentations" to "Плач Иеремии",
    "ezekiel" to "Иезекииль",
    "daniel" to "Даниил",
    "hosea" to "Осия",
    "joel" to "Иоиль",
    "amos" to "Амос",
    "obadiah" to "Авдия",
    "jonah" to "Иона",
    "micah" to "Михей",
    "nahum" to "Наум",
    "habakkuk" to "Аввакум",
    "zephaniah" to "Софония",
    "haggai" to "Аггей",
    "zechariah" to "Захария",
    "malachi" to "Малахия",
    "matthew" to "Матфея",
    "mark" to "Марка",
    "luke" to "Луки",
    "john" to "Иоанна",
    "acts" to "Деяния",
    "james" to "Иакова",
    "1_peter" to "1-e Петра",
    "2_peter" to "2-e Петра",
    "1_john" to "1-e Иоанна",
    "2_john" to "2-e Иоанна",
    "3_john" to "3-e Иоанна",
    "jude" to "Иуда",
    "romans" to "Римлянам",
    "1_corinthians" to "1-е Коринфянам",
    "2_corinthians" to "2-е Коринфянам",
    "galatians" to "Галатам",
    "ephesians" to "Ефесянам",
    "philippians" to "Филиппийцам",
    "colossians" to "Колоссянам",
    "1_thessalonians" to "1-е Фессалоникийцам",
    "2_thessalonians" to "2-е Фессалоникийцам",
    "1_timothy" to "1-е Тимофею",
    "2_timothy" to "2-е Тимофею",
    "titus" to "Титу",
    "philemon" to "Филимону",
    "hebrews" to "Евреям",
    "revelation" to "Откровение",
)

fun localAudioFile(context: Context, narratorId: String, bookId: String, chapter: Int): File {
    val dir = File(context.filesDir, "bible_audio/$narratorId")
    dir.mkdirs()
    val bookNum = bookAudioNumber(narratorId, bookId) ?: "00"
    val chapNum = "%02d".format(chapter)
    return File(dir, "${bookNum}_${chapNum}.mp3")
}

/**
 * Путь к MP3 в assets: `bible_audio/{narratorId}/{bookNum}_{chapter}.mp3` — как у кэша в [localAudioFile].
 * Положите файлы в `app/src/main/assets/…` перед сборкой релиза, чтобы озвучка шла без скачивания.
 */
fun bibleChapterAudioAssetPath(narratorId: String, bookId: String, chapter: Int): String? {
    val bookNum = bookAudioNumber(narratorId, bookId) ?: return null
    val chapNum = "%02d".format(chapter)
    return "bible_audio/$narratorId/${bookNum}_$chapNum.mp3"
}

fun openBundledBibleChapterAudio(
    context: Context,
    narratorId: String,
    bookId: String,
    chapter: Int,
): AssetFileDescriptor? {
    val path = bibleChapterAudioAssetPath(narratorId, bookId, chapter) ?: return null
    return try {
        context.assets.openFd(path)
    } catch (_: Exception) {
        null
    }
}

fun isChapterDownloaded(context: Context, narratorId: String, bookId: String, chapter: Int): Boolean {
    val f = localAudioFile(context, narratorId, bookId, chapter)
    if (f.exists() && f.length() > 1024) return true
    return openBundledBibleChapterAudio(context, narratorId, bookId, chapter)?.use { true } ?: false
}

fun downloadedChapters(context: Context, narratorId: String, bookId: String): Set<Int> {
    val bookNum = bookAudioNumber(narratorId, bookId) ?: return emptySet()
    val dir = File(context.filesDir, "bible_audio/$narratorId")
    if (!dir.exists()) return emptySet()
    val prefix = "${bookNum}_"
    return dir.listFiles()
        ?.filter { it.name.startsWith(prefix) && it.name.endsWith(".mp3") && it.length() > 1024 }
        ?.mapNotNull {
            it.name.removePrefix(prefix).removeSuffix(".mp3").toIntOrNull()
        }
        ?.toSet()
        ?: emptySet()
}

fun isBookFullyDownloaded(context: Context, narratorId: String, bookId: String, totalChapters: Int): Boolean {
    if (totalChapters <= 0) return false
    val downloaded = downloadedChapters(context, narratorId, bookId)
    return downloaded.size >= totalChapters
}

fun booksWithDownloadedAudio(context: Context, narratorId: String): Set<String> {
    val dir = File(context.filesDir, "bible_audio/$narratorId")
    if (!dir.exists()) return emptySet()
    val files = dir.listFiles() ?: return emptySet()
    val bookNums = files
        .filter { it.name.endsWith(".mp3") && it.length() > 1024 }
        .mapNotNull { it.name.split("_").firstOrNull()?.toIntOrNull() }
        .toSet()
    return when (narratorId) {
        "web",
        "greek-nt",
        -> {
            val numToId = WORDPROJECT_BOOK_NUMBER.entries.associate { (id, n) -> n to id }
            bookNums.mapNotNull { numToId[it] }.toSet()
        }
        else -> BibleCanon.allBooks.mapIndexedNotNull { index, entry ->
            if ((index + 1) in bookNums) entry.id else null
        }.toSet()
    }
}

data class ChapterAudioFinished(
    val narratorId: String,
    val bookId: String,
    val chapter: Int,
)

/** Сколько аудио реально прошло, пока глава играла, включая обрыв на паузе. */
data class ChapterListenProgress(
    val narratorId: String,
    val bookId: String,
    val chapter: Int,
    val listenedMs: Long,
    val ranges: List<Pair<Long, Long>>,
    val durationMs: Int,
    /** Пауза, смена главы или конец файла. Промежуточные отметки счётчик раз не увеличивают. */
    val closed: Boolean = false,
)

/** Режим повтора озвучки в читалке Библии. */
enum class BibleAudioRepeatMode(val labelRu: String, val shortRu: String) {
    /** Без повтора (по окончании главы — стоп или переход к следующей главе, если включён «Подряд»). */
    OFF("Без повтора", "Выкл"),
    /** Повторять текущую главу по кругу. */
    CHAPTER("Повтор главы", "Глава"),
    /** Воспроизводить все главы книги подряд и после последней главы начинать книгу сначала (с 1-й главы). */
    BOOK("Повтор всей книги", "Книга"),
    /** Повторять выбранные стихи (диапазон или набор стихов) по кругу. */
    VERSES("Повтор стихов", "Стихи"),
}

/** Настройка прослушивания / повтора выбранных стихов внутри главы. */
data class BibleVerseRepeatConfig(
    val startVerse: Int = 1,
    val endVerse: Int = 1,
    /** Спецификация сегментов (например "1-3,7-9"), если выбраны несмежные стихи. */
    val segmentSpec: String? = null,
    /** Общее число стихов в главе (для расчёта пропорции времени без таймкодов). */
    val chapterVerseCount: Int = 0,
    /** Код перевода для поиска таймкодов. */
    val translationCode: String = TranslationId.SYNODAL.code,
) {
    val labelRu: String
        get() = when {
            !segmentSpec.isNullOrBlank() && (',' in segmentSpec || '*' in segmentSpec) ->
                "ст. $segmentSpec"
            startVerse == endVerse ->
                "ст. $startVerse"
            else ->
                "ст. $startVerse–$endVerse"
        }
}

data class BiblePlayerState(
    val isPlaying: Boolean = false,
    val bookId: String = "",
    val chapter: Int = 0,
    val narratorId: String = "",
    val translationCode: String = "",
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
)

object BibleAudioPlayer {

    private var player: MediaPlayer? = null
    /** Растёт при каждом [release], чтобы отложенный перезапуск после свайпа не перебивал стоп пользователя. */
    private var playbackGeneration = 0

    internal fun playbackGeneration(): Int = playbackGeneration
    private var currentKey: String = ""
    private var appContext: Context? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val sleepTickRunnable = Runnable { tickSleepTimer() }
    private var sleepEndAtMs: Long = 0L
    private var pendingSleepStopAfterChapter = false
    private var stopAtPositionMs: Int? = null
    private var segmentStopEndVerse: Int? = null
    private var segmentStopChapterVerseCount: Int = 0
    private var segmentStopTimemarkMs: Int? = null
    private var segmentStopListener: (() -> Unit)? = null
    /** Не останавливать сразу после seek на границе предыдущего сегмента. */
    private var segmentStopGraceUntilElapsed: Long = 0L
    /** Старт текущего стиха: позиция прошлого перевода не должна считаться концом нового. */
    private var segmentStartMs: Int? = null
    /** Проверку конца стиха включаем только после подготовки и seek новой дорожки. */
    private var segmentStopChecksArmed: Boolean = false
    private var currentTranslationCode: String = ""

    private val segmentStopPollRunnable = object : Runnable {
        override fun run() {
            try {
                player?.let { mp ->
                    if (mp.isPlaying) {
                        val pos = mp.currentPosition
                        _state.value = _state.value.copy(positionMs = pos)
                        checkSegmentStopPosition(pos)
                    }
                }
            } catch (_: Exception) {
            }
            if (stopAtPositionMs != null && _state.value.isPlaying && segmentStopChecksArmed) {
                mainHandler.postDelayed(this, 250)
            }
        }
    }

    fun setSegmentStopListener(listener: (() -> Unit)?) {
        segmentStopListener = listener
    }

    /** Сообщить очереди сегментов или заметки, что текущий отрывок закончился или не открылся. */
    fun dispatchSegmentStopListener() {
        stopAtPositionMs = null
        stopSegmentStopPolling()
        val listener = segmentStopListener
        segmentStopListener = null
        if (listener != null) {
            mainHandler.post(listener)
        }
    }

    private val _state = MutableStateFlow(BiblePlayerState())
    val state: StateFlow<BiblePlayerState> = _state.asStateFlow()

    private val _downloadTick = MutableStateFlow(0)
    val downloadTick: StateFlow<Int> = _downloadTick.asStateFlow()

    /** Автоматически переходить к следующей главе той же книги после окончания текущей. */
    private val _continueChapters = MutableStateFlow(false)
    val continueChapters: StateFlow<Boolean> = _continueChapters.asStateFlow()

    /** Режим повтора: выкл / повтор главы / повтор всей книги / повтор стихов. */
    private val _repeatMode = MutableStateFlow(BibleAudioRepeatMode.OFF)
    val repeatMode: StateFlow<BibleAudioRepeatMode> = _repeatMode.asStateFlow()

    /** Целевое число повторов: 0 = бесконечно (∞), >0 = сколько раз проиграть (например 2, 3, 5, 10). */
    private val _repeatTargetCount = MutableStateFlow(0)
    val repeatTargetCount: StateFlow<Int> = _repeatTargetCount.asStateFlow()

    /** Сколько полных циклов уже проиграно в текущей сессии повтора. */
    private val _repeatCompletedCount = MutableStateFlow(0)
    val repeatCompletedCount: StateFlow<Int> = _repeatCompletedCount.asStateFlow()

    /** Конфигурация выбранных стихов (диапазон или список сегментов) при прослушивании/повторе стихов. */
    private val _verseRepeatConfig = MutableStateFlow<BibleVerseRepeatConfig?>(null)
    val verseRepeatConfig: StateFlow<BibleVerseRepeatConfig?> = _verseRepeatConfig.asStateFlow()

    /** Ручная подстройка начала и конца зацикленного отрезка стихов (мс), шаг ±2000 мс. */
    private val _segmentLoopStartOffsetMs = MutableStateFlow(0)
    val segmentLoopStartOffsetMs: StateFlow<Int> = _segmentLoopStartOffsetMs.asStateFlow()

    private val _segmentLoopEndOffsetMs = MutableStateFlow(0)
    val segmentLoopEndOffsetMs: StateFlow<Int> = _segmentLoopEndOffsetMs.asStateFlow()

    /**
     * Событие при переходе озвучки на следующую главу (той же книги): номер новой главы.
     * Экран чтения подписывается и открывает тот же текст, если пользователь смотрел предыдущую главу.
     */
    private val _chapterContinueNavigation = MutableSharedFlow<Pair<String, Int>>(extraBufferCapacity = 1)
    val chapterContinueNavigation: SharedFlow<Pair<String, Int>> = _chapterContinueNavigation.asSharedFlow()

    private val _chapterFinished = MutableSharedFlow<ChapterAudioFinished>(extraBufferCapacity = 16)
    /** Глава доиграла до конца или до неё осталось меньше 10%, и включили другую. */
    val chapterFinished: SharedFlow<ChapterAudioFinished> = _chapterFinished.asSharedFlow()

    private val _chapterStarted = MutableSharedFlow<ChapterAudioFinished>(extraBufferCapacity = 16)
    /** Озвучка главы запущена. */
    val chapterStarted: SharedFlow<ChapterAudioFinished> = _chapterStarted.asSharedFlow()

    private val _listenProgress = MutableSharedFlow<ChapterListenProgress>(extraBufferCapacity = 16)
    /** Накопленное время прослушивания: пауза, смена главы или конец файла. */
    val listenProgress: SharedFlow<ChapterListenProgress> = _listenProgress.asSharedFlow()

    private val listenLock = Any()
    private var listenBook: String = ""
    private var listenChapter: Int = 0
    private var listenNarrator: String = ""
    private var listenDurationMs: Int = 0
    private var listenAccumulatedMs: Long = 0L
    private var listenLastPos: Int = -1
    private var listenRangeStart: Long = -1L
    private val listenRanges = ArrayList<Pair<Long, Long>>()

    private val listenTickRunnable = object : Runnable {
        override fun run() {
            if (!_state.value.isPlaying) return
            try {
                player?.let { noteListenPosition(it.currentPosition) }
            } catch (_: Exception) {
            }
            checkpointListenProgress()
            if (_state.value.isPlaying) {
                mainHandler.postDelayed(this, 500)
            }
        }
    }

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    /** Оставшееся время таймера сна, мс; null — таймер выключен. */
    private val _sleepTimerRemainingMs = MutableStateFlow<Long?>(null)
    val sleepTimerRemainingMs: StateFlow<Long?> = _sleepTimerRemainingMs.asStateFlow()

    /** Если true, после срабатывания таймера воспроизведение останавливается в конце текущей главы. */
    private val _sleepStopAtChapterEnd = MutableStateFlow(false)
    val sleepStopAtChapterEnd: StateFlow<Boolean> = _sleepStopAtChapterEnd.asStateFlow()

    /** Таймер сработал, ждём конца главы перед остановкой. */
    private val _sleepAwaitingChapterEnd = MutableStateFlow(false)
    val sleepAwaitingChapterEnd: StateFlow<Boolean> = _sleepAwaitingChapterEnd.asStateFlow()

    fun setContinueChapters(enabled: Boolean) {
        _continueChapters.value = enabled
        if (enabled && _repeatMode.value == BibleAudioRepeatMode.CHAPTER) {
            _repeatMode.value = BibleAudioRepeatMode.OFF
        }
    }

    fun setRepeatMode(mode: BibleAudioRepeatMode, targetCount: Int = _repeatTargetCount.value) {
        _repeatMode.value = mode
        _repeatTargetCount.value = targetCount.coerceAtLeast(0)
        _repeatCompletedCount.value = 0
        when (mode) {
            BibleAudioRepeatMode.BOOK -> {
                _continueChapters.value = true
                _verseRepeatConfig.value = null
                resetSegmentOffsets()
                clearSegmentStop()
            }
            BibleAudioRepeatMode.CHAPTER -> {
                _verseRepeatConfig.value = null
                resetSegmentOffsets()
                clearSegmentStop()
            }
            BibleAudioRepeatMode.OFF -> {
                _verseRepeatConfig.value = null
                resetSegmentOffsets()
                clearSegmentStop()
            }
            BibleAudioRepeatMode.VERSES -> {
                // Конфигурация стихов задаётся через setVerseRepeatConfig / startReaderVerseRepeat
            }
        }
    }

    fun setRepeatTargetCount(count: Int) {
        _repeatTargetCount.value = count.coerceAtLeast(0)
        _repeatCompletedCount.value = 0
    }

    fun incrementRepeatCompletedCount(): Int {
        val next = _repeatCompletedCount.value + 1
        _repeatCompletedCount.value = next
        return next
    }

    fun resetRepeatCompletedCount() {
        _repeatCompletedCount.value = 0
    }

    fun setVerseRepeatConfig(config: BibleVerseRepeatConfig?) {
        _verseRepeatConfig.value = config
        if (config == null && _repeatMode.value == BibleAudioRepeatMode.VERSES) {
            _repeatMode.value = BibleAudioRepeatMode.OFF
        }
    }

    fun resetSegmentOffsets() {
        _segmentLoopStartOffsetMs.value = 0
        _segmentLoopEndOffsetMs.value = 0
    }

    fun adjustSegmentLoopStartOffsetMs(deltaMs: Int) {
        _segmentLoopStartOffsetMs.value = (_segmentLoopStartOffsetMs.value + deltaMs).coerceIn(-60_000, 60_000)
    }

    fun adjustSegmentLoopEndOffsetMs(deltaMs: Int) {
        _segmentLoopEndOffsetMs.value = (_segmentLoopEndOffsetMs.value + deltaMs).coerceIn(-60_000, 60_000)
        resolveSegmentStopMs(_state.value.durationMs)
    }

    fun setStopAtPositionMs(ms: Int?) {
        stopAtPositionMs = ms?.coerceAtLeast(0)
        if (stopAtPositionMs != null && _state.value.isPlaying && segmentStopChecksArmed) {
            startSegmentStopPolling()
        } else if (stopAtPositionMs == null) {
            stopSegmentStopPolling()
        }
    }

    fun clearStopAtPosition() {
        stopAtPositionMs = null
        stopSegmentStopPolling()
    }

    /** Настроить автопаузу после [endVerse] (с таймкодами или оценкой по длительности главы). */
    fun applySegmentStop(
        endVerse: Int?,
        chapterVerseCount: Int,
        timemarkStopMs: Int?,
        chapterDurationMs: Int? = null,
        startMs: Int? = null,
    ) {
        segmentStopEndVerse = endVerse
        segmentStopChapterVerseCount = chapterVerseCount.coerceAtLeast(0)
        segmentStopTimemarkMs = timemarkStopMs?.takeIf { it > 0 }
        segmentStartMs = startMs?.takeIf { it >= 0 }
        segmentStopChecksArmed = false
        // Длительность прошлого перевода нельзя подставлять: иначе стоп нового стиха считается по чужой шкале.
        resolveSegmentStopMs(chapterDurationMs ?: 0)
    }

    fun armSegmentStopChecks() {
        segmentStopChecksArmed = true
        if (stopAtPositionMs != null && _state.value.isPlaying) {
            startSegmentStopPolling()
        }
    }

    fun clearSegmentStop() {
        segmentStopEndVerse = null
        segmentStopChapterVerseCount = 0
        segmentStopTimemarkMs = null
        segmentStartMs = null
        segmentStopChecksArmed = false
        clearStopAtPosition()
    }

    private fun resolveSegmentStopMs(durationMs: Int) {
        val end = segmentStopEndVerse ?: run {
            clearStopAtPosition()
            return
        }
        val baseStop = segmentStopTimemarkMs?.takeIf { it > 0 }
            ?: com.example.bible.data.estimatedPlaybackStopAfterMs(
                endVerse = end,
                chapterVerseCount = segmentStopChapterVerseCount,
                chapterDurationMs = durationMs,
            )
        val stop = baseStop?.let { raw ->
            val withOffset = raw + _segmentLoopEndOffsetMs.value
            if (durationMs > 0) withOffset.coerceIn(500, durationMs) else withOffset.coerceAtLeast(500)
        }
        if (stop != null && stop > 0) {
            segmentStopGraceUntilElapsed = SystemClock.elapsedRealtime() + 400L
            setStopAtPositionMs(stop)
        }
    }

    fun currentTrackId(): NoteAudioTrackId? {
        val st = _state.value
        if (st.bookId.isBlank() || st.chapter <= 0 || st.narratorId.isBlank()) return null
        return NoteAudioTrackId(
            translationCode = st.translationCode.ifBlank { currentTranslationCode },
            narratorId = st.narratorId,
            bookId = st.bookId,
            chapter = st.chapter,
        )
    }

    private fun startSegmentStopPolling() {
        mainHandler.removeCallbacks(segmentStopPollRunnable)
        mainHandler.post(segmentStopPollRunnable)
    }

    private fun stopSegmentStopPolling() {
        mainHandler.removeCallbacks(segmentStopPollRunnable)
    }

    private fun checkSegmentStopPosition(positionMs: Int) {
        val stop = stopAtPositionMs ?: return
        if (
            NoteAudioTrackSwitch.shouldIgnoreVerseEnd(
                positionMs = positionMs,
                newStartMs = segmentStartMs,
                newTrackPrepared = _state.value.durationMs > 0 && !_state.value.isLoading,
                stopChecksArmed = segmentStopChecksArmed,
            )
        ) {
            return
        }
        if (SystemClock.elapsedRealtime() < segmentStopGraceUntilElapsed) return
        if (positionMs < stop - 150) return
        try {
            player?.let { mp ->
                if (mp.isPlaying) {
                    noteListenPosition(positionMs)
                    flushListenProgress()
                    mp.pause()
                    _state.value = _state.value.copy(isPlaying = false, positionMs = stop.coerceAtMost(positionMs))
                }
            }
        } catch (_: Exception) {
        }
        dispatchSegmentStopListener()
    }

    fun setPlaybackSpeed(speed: Float) {
        val s = speed.coerceIn(0.5f, 2f)
        _playbackSpeed.value = s
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                player?.let { p ->
                    p.playbackParams = p.playbackParams.setSpeed(s)
                }
            }
        } catch (_: Exception) {}
    }

    /**
     * @param minutes 0 — выключить таймер
     * @param stopAtChapterEnd остановить в конце главы вместо немедленной остановки
     */
    fun setSleepTimer(minutes: Int, stopAtChapterEnd: Boolean) {
        cancelSleepTimerInternal()
        if (minutes <= 0) return
        _sleepStopAtChapterEnd.value = stopAtChapterEnd
        sleepEndAtMs = System.currentTimeMillis() + minutes * 60_000L
        _sleepTimerRemainingMs.value = minutes * 60_000L
        mainHandler.postDelayed(sleepTickRunnable, 1000)
    }

    fun cancelSleepTimer() {
        cancelSleepTimerInternal()
    }

    private fun cancelSleepTimerInternal() {
        mainHandler.removeCallbacks(sleepTickRunnable)
        sleepEndAtMs = 0L
        pendingSleepStopAfterChapter = false
        _sleepTimerRemainingMs.value = null
        _sleepAwaitingChapterEnd.value = false
    }

    private fun tickSleepTimer() {
        val rem = sleepEndAtMs - System.currentTimeMillis()
        if (rem <= 0) {
            _sleepTimerRemainingMs.value = null
            onSleepTimerFired()
            return
        }
        _sleepTimerRemainingMs.value = rem
        mainHandler.postDelayed(sleepTickRunnable, 1000)
    }

    private fun onSleepTimerFired() {
        mainHandler.removeCallbacks(sleepTickRunnable)
        sleepEndAtMs = 0L
        _sleepTimerRemainingMs.value = null
        val stopAtEnd = _sleepStopAtChapterEnd.value
        if (stopAtEnd && player != null) {
            pendingSleepStopAfterChapter = true
            _sleepAwaitingChapterEnd.value = true
        } else {
            applySleepStop()
        }
    }

    private fun applySleepStop() {
        pendingSleepStopAfterChapter = false
        _sleepAwaitingChapterEnd.value = false
        try {
            player?.pause()
            _state.value = _state.value.copy(isPlaying = false)
        } catch (_: Exception) {}
        release()
    }

    private fun applyPlaybackSpeed(mp: MediaPlayer) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        try {
            mp.playbackParams = mp.playbackParams.setSpeed(_playbackSpeed.value)
        } catch (_: Exception) {
            try {
                mp.playbackParams = PlaybackParams().setSpeed(_playbackSpeed.value)
            } catch (_: Exception) {}
        }
    }

    private fun startListenTick() {
        mainHandler.removeCallbacks(listenTickRunnable)
        mainHandler.post(listenTickRunnable)
    }

    private fun stopListenTick() {
        mainHandler.removeCallbacks(listenTickRunnable)
    }

    private fun bindListenChapterLocked(st: BiblePlayerState) {
        if (listenBook.isEmpty()) {
            listenBook = st.bookId
            listenChapter = st.chapter
            listenNarrator = st.narratorId
        }
        if (st.durationMs > 0) listenDurationMs = st.durationMs
    }

    private fun closeListenRangeLocked() {
        if (listenRangeStart >= 0 && listenLastPos > listenRangeStart) {
            listenRanges.add(listenRangeStart to listenLastPos.toLong())
        }
        listenRangeStart = -1L
    }

    private fun takeListenSnapshotLocked(): ChapterListenProgress? {
        closeListenRangeLocked()
        val progress = if (
            listenAccumulatedMs >= 1_000L &&
            listenBook.isNotBlank() &&
            listenNarrator.isNotBlank() &&
            listenChapter > 0
        ) {
            ChapterListenProgress(
                narratorId = listenNarrator,
                bookId = listenBook,
                chapter = listenChapter,
                listenedMs = listenAccumulatedMs,
                ranges = listenRanges.toList(),
                durationMs = listenDurationMs,
            )
        } else {
            null
        }
        listenAccumulatedMs = 0L
        listenRanges.clear()
        listenLastPos = -1
        listenRangeStart = -1L
        listenBook = ""
        listenChapter = 0
        listenNarrator = ""
        listenDurationMs = 0
        return progress
    }

    private fun noteListenPosition(pos: Int) {
        val pending = synchronized(listenLock) {
            val st = _state.value
            if (st.bookId.isBlank() || st.chapter <= 0 || st.narratorId.isBlank()) return
            val switched = listenBook.isNotEmpty() &&
                (st.bookId != listenBook || st.chapter != listenChapter || st.narratorId != listenNarrator)
            val flushed = if (switched) takeListenSnapshotLocked() else null
            bindListenChapterLocked(st)
            if (listenLastPos < 0) {
                listenLastPos = pos
                listenRangeStart = pos.toLong()
                return@synchronized flushed
            }
            val delta = pos - listenLastPos
            if (delta in 1..60_000) {
                listenAccumulatedMs += delta
                listenLastPos = pos
                if (listenRangeStart < 0) listenRangeStart = (pos - delta).toLong()
            } else if (delta != 0) {
                closeListenRangeLocked()
                listenLastPos = pos
                listenRangeStart = pos.toLong()
            }
            flushed
        }
        if (pending != null) _listenProgress.tryEmit(pending.copy(closed = true))
    }

    private fun noteListenDiscontinuity(pos: Int) {
        synchronized(listenLock) {
            val st = _state.value
            if (st.bookId.isNotBlank() && st.chapter > 0) bindListenChapterLocked(st)
            closeListenRangeLocked()
            listenLastPos = pos
            listenRangeStart = pos.toLong()
        }
    }

    /**
     * Пока глава играет, раз в несколько секунд отдаём уже прослушанный кусок,
     * чтобы стихи появились в сетке книги до паузы.
     */
    private fun checkpointListenProgress() {
        val pos = runCatching { player?.currentPosition }.getOrNull() ?: return
        val pending = synchronized(listenLock) {
            if (listenAccumulatedMs < 5_000L) return
            val snap = takeListenSnapshotLocked()
            val st = _state.value
            if (st.bookId.isNotBlank() && st.chapter > 0 && st.narratorId.isNotBlank()) {
                listenBook = st.bookId
                listenChapter = st.chapter
                listenNarrator = st.narratorId
                if (st.durationMs > 0) listenDurationMs = st.durationMs
                listenLastPos = pos
                listenRangeStart = pos.toLong()
            }
            snap
        }
        if (pending != null) _listenProgress.tryEmit(pending.copy(closed = false))
    }

    /** Сохранить уже прослушанный кусок: пауза, уход с главы, конец файла. */
    fun flushListenProgress() {
        stopListenTick()
        val pending = synchronized(listenLock) { takeListenSnapshotLocked() }
        if (pending != null) _listenProgress.tryEmit(pending.copy(closed = true))
    }

    private fun emitChapterStarted(st: BiblePlayerState) {
        if (st.bookId.isBlank() || st.narratorId.isBlank() || st.chapter <= 0) return
        _chapterStarted.tryEmit(
            ChapterAudioFinished(
                narratorId = st.narratorId,
                bookId = st.bookId,
                chapter = st.chapter,
            ),
        )
    }

    private fun emitChapterFinished(st: BiblePlayerState) {
        if (st.bookId.isBlank() || st.narratorId.isBlank() || st.chapter <= 0) return
        _chapterFinished.tryEmit(
            ChapterAudioFinished(
                narratorId = st.narratorId,
                bookId = st.bookId,
                chapter = st.chapter,
            ),
        )
    }

    /** Если ушли на другую главу, когда до конца осталось меньше 10%. */
    private fun creditChapterIfAlmostFinished() {
        val st = _state.value
        val duration = st.durationMs
        if (duration < 5_000) return
        if (st.positionMs < (duration * 0.9f).toInt()) return
        emitChapterFinished(st)
    }

    fun playChapter(
        context: Context,
        narrator: AudioNarrator,
        bookId: String,
        chapter: Int,
        startPositionMs: Int? = null,
        /** Если точной метки нет, после подготовки файла встать на этот стих. */
        startVerse: Int = 0,
        chapterVerseCount: Int = 0,
        stopAtPositionMs: Int? = null,
        /** true после [applySegmentStop] — не сбрасывать сегмент при перезапуске MediaPlayer */
        preserveSegmentStop: Boolean = false,
        translationCode: String = "",
    ) {
        if (!preserveSegmentStop) {
            clearSegmentStop()
        }
        val trackCode = translationCode.trim()
        val key = "${narrator.id}/${trackCode.ifBlank { "_" }}/$bookId/$chapter"
        if (stopAtPositionMs != null) {
            setStopAtPositionMs(stopAtPositionMs)
        } else if (key != currentKey && segmentStopEndVerse == null) {
            clearStopAtPosition()
        }
        if (key != currentKey) {
            creditChapterIfAlmostFinished()
        }
        val playerReady = player != null &&
            !_state.value.isLoading &&
            _state.value.durationMs > 0
        if (key == currentKey && playerReady) {
            appContext = context.applicationContext
            try {
                val seekMs = startPositionMs
                    ?: estimatedPlaybackStartMs(startVerse, chapterVerseCount, _state.value.durationMs)
                if (seekMs != null && (startPositionMs != null || startVerse > 1)) {
                    val at = seekMs.coerceAtLeast(0)
                    noteListenDiscontinuity(at)
                    player!!.seekTo(at)
                    _state.value = _state.value.copy(positionMs = at)
                    segmentStartMs = at
                }
                applyPlaybackSpeed(player!!)
                player!!.start()
                startListenTick()
                applyPlaybackSpeed(player!!)
                _state.value = _state.value.copy(isPlaying = true, error = null)
                resolveSegmentStopMs(_state.value.durationMs)
                armSegmentStopChecks()
                AppMediaButtonSession.refreshPlaybackState()
            } catch (e: Exception) {
                Log.e(TAG, "resume failed", e)
            }
            return
        }

        release(clearSegmentConfig = !preserveSegmentStop)
        appContext = context.applicationContext
        currentKey = key
        currentTranslationCode = trackCode
        segmentStopChecksArmed = false
        _state.value = BiblePlayerState(
            bookId = bookId,
            chapter = chapter,
            narratorId = narrator.id,
            translationCode = trackCode,
            isLoading = true,
        )

        val local = localAudioFile(context, narrator.id, bookId, chapter)
        val bundledAfd = if (local.exists() && local.length() > 1024) {
            null
        } else {
            openBundledBibleChapterAudio(context, narrator.id, bookId, chapter)
        }
        val remoteUrl: String? = if ((local.exists() && local.length() > 1024) || bundledAfd != null) {
            null
        } else {
            chapterAudioUrl(narrator, bookId, chapter)
        }

        if (!local.exists() || local.length() <= 1024) {
            if (bundledAfd == null && remoteUrl == null) {
                _state.value = _state.value.copy(isLoading = false, error = "Аудио недоступно")
                return
            }
        }

        try {
            val mp = MediaPlayer()
            player = mp
            when {
                local.exists() && local.length() > 1024 -> mp.setDataSource(local.absolutePath)
                bundledAfd != null -> bundledAfd.use {
                    mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
                else -> mp.setBibleAudioRemoteDataSource(context, remoteUrl!!)
            }
            mp.setOnPreparedListener { prepared ->
                if (player !== mp) {
                    try {
                        prepared.release()
                    } catch (_: Exception) {}
                    return@setOnPreparedListener
                }
                applyPlaybackSpeed(prepared)
                val duration = prepared.duration.coerceAtLeast(0)
                val estimated = if (startPositionMs == null && startVerse > 1) {
                    estimatedPlaybackStartMs(startVerse, chapterVerseCount, duration)
                } else {
                    null
                }
                val seekMs = (startPositionMs ?: estimated)?.coerceIn(0, duration) ?: 0
                if (seekMs > 0) {
                    prepared.seekTo(seekMs)
                }
                prepared.start()
                noteListenDiscontinuity(seekMs)
                startListenTick()
                emitChapterStarted(_state.value)
                _state.value = _state.value.copy(
                    isPlaying = true,
                    isLoading = false,
                    durationMs = prepared.duration,
                    positionMs = seekMs,
                    translationCode = currentTranslationCode,
                )
                if (startPositionMs != null || startVerse > 0) {
                    segmentStartMs = seekMs
                }
                stopAtPositionMs?.let { setStopAtPositionMs(it) }
                resolveSegmentStopMs(prepared.duration)
                armSegmentStopChecks()
                AppMediaButtonSession.refreshPlaybackState()
            }
            mp.setOnCompletionListener {
                if (player !== mp) return@setOnCompletionListener
                val endPos = runCatching { mp.duration.coerceAtLeast(mp.currentPosition) }.getOrDefault(mp.currentPosition)
                noteListenPosition(endPos)
                flushListenProgress()
                emitChapterFinished(_state.value)
                if (pendingSleepStopAfterChapter) {
                    applySleepStop()
                    return@setOnCompletionListener
                }
                if (segmentStopListener != null) {
                    clearStopAtPosition()
                    _state.value = _state.value.copy(isPlaying = false, positionMs = endPos)
                    dispatchSegmentStopListener()
                    return@setOnCompletionListener
                }
                val mode = _repeatMode.value
                if (mode == BibleAudioRepeatMode.CHAPTER) {
                    val target = _repeatTargetCount.value
                    val done = incrementRepeatCompletedCount()
                    if (target <= 0 || done < target) {
                        try {
                            noteListenDiscontinuity(0)
                            mp.seekTo(0)
                            applyPlaybackSpeed(mp)
                            mp.start()
                            startListenTick()
                            emitChapterStarted(_state.value)
                            _state.value = _state.value.copy(isPlaying = true, positionMs = 0)
                            AppMediaButtonSession.refreshPlaybackState()
                            return@setOnCompletionListener
                        } catch (e: Exception) {
                            Log.e(TAG, "chapter repeat failed", e)
                        }
                    } else {
                        resetRepeatCompletedCount()
                        _state.value = _state.value.copy(isPlaying = false, positionMs = 0)
                        AppMediaButtonSession.refreshPlaybackState()
                        return@setOnCompletionListener
                    }
                }
                val ctx = appContext
                val st = _state.value
                if (
                    (_continueChapters.value || mode == BibleAudioRepeatMode.BOOK) &&
                    ctx != null &&
                    st.bookId.isNotBlank() &&
                    st.narratorId.isNotBlank()
                ) {
                    val canon = BibleCanon.byId(st.bookId)
                    val narrator = BibleAudioNarrators.byId(st.narratorId)
                    if (canon != null) {
                        if (st.chapter < canon.chapters) {
                            val nextCh = st.chapter + 1
                            _chapterContinueNavigation.tryEmit(st.bookId to nextCh)
                            playChapter(ctx, narrator, st.bookId, nextCh)
                            return@setOnCompletionListener
                        } else if (mode == BibleAudioRepeatMode.BOOK) {
                            val target = _repeatTargetCount.value
                            val done = incrementRepeatCompletedCount()
                            if (target <= 0 || done < target) {
                                _chapterContinueNavigation.tryEmit(st.bookId to 1)
                                playChapter(ctx, narrator, st.bookId, 1)
                                return@setOnCompletionListener
                            } else {
                                resetRepeatCompletedCount()
                            }
                        }
                    }
                }
                _state.value = _state.value.copy(isPlaying = false, positionMs = 0)
            }
            mp.setOnErrorListener { _, what, extra ->
                if (player !== mp) return@setOnErrorListener true
                flushListenProgress()
                Log.e(TAG, "MediaPlayer error: what=$what extra=$extra")
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isLoading = false,
                    error = "Ошибка воспроизведения",
                )
                dispatchSegmentStopListener()
                true
            }
            mp.prepareAsync()
            player = mp
        } catch (e: Exception) {
            Log.e(TAG, "playChapter failed", e)
            _state.value = _state.value.copy(isLoading = false, error = e.message)
        }
    }

    fun togglePlay() {
        val mp = player ?: return
        try {
            if (mp.isPlaying) {
                val pos = runCatching { mp.currentPosition }.getOrDefault(_state.value.positionMs)
                noteListenPosition(pos)
                flushListenProgress()
                mp.pause()
                _state.value = _state.value.copy(isPlaying = false, positionMs = pos)
                AppMediaButtonSession.refreshPlaybackState()
            } else {
                applyPlaybackSpeed(mp)
                mp.start()
                startListenTick()
                _state.value = _state.value.copy(isPlaying = true)
                resolveSegmentStopMs(_state.value.durationMs)
                armSegmentStopChecks()
                AppMediaButtonSession.refreshPlaybackState()
            }
        } catch (e: Exception) {
            Log.e(TAG, "togglePlay failed", e)
        }
    }

    /** Пауза озвучки главы (например перед воспроизведением пользовательского трека таймкодов). */
    fun pauseIfPlaying() {
        val mp = player ?: return
        try {
            if (mp.isPlaying) {
                val pos = runCatching { mp.currentPosition }.getOrDefault(_state.value.positionMs)
                noteListenPosition(pos)
                flushListenProgress()
                mp.pause()
                _state.value = _state.value.copy(isPlaying = false, positionMs = pos)
                AppMediaButtonSession.refreshPlaybackState()
            }
        } catch (_: Exception) {}
    }

    /** Продолжить после отключения наушников / звонка, если дорожка была на паузе автоматически. */
    fun resumeAfterInterruption() {
        val mp = player ?: return
        if (_state.value.bookId.isBlank()) return
        try {
            if (!mp.isPlaying) {
                applyPlaybackSpeed(mp)
                mp.start()
                startListenTick()
                _state.value = _state.value.copy(isPlaying = true)
                resolveSegmentStopMs(_state.value.durationMs)
                armSegmentStopChecks()
                AppMediaButtonSession.refreshPlaybackState()
            }
        } catch (e: Exception) {
            Log.e(TAG, "resumeAfterInterruption failed", e)
        }
    }

    /** Следующая глава той же книги (кнопка «далее» на наушниках). */
    fun skipToNextChapter() {
        val ctx = appContext ?: return
        val st = _state.value
        if (st.bookId.isBlank() || st.narratorId.isBlank()) return
        val canon = BibleCanon.byId(st.bookId) ?: return
        val narrator = BibleAudioNarrators.byId(st.narratorId) ?: return
        val nextCh = when {
            st.chapter < canon.chapters -> st.chapter + 1
            _repeatMode.value == BibleAudioRepeatMode.BOOK -> 1
            else -> return
        }
        _chapterContinueNavigation.tryEmit(st.bookId to nextCh)
        playChapter(ctx, narrator, st.bookId, nextCh)
        AppMediaButtonSession.refreshPlaybackState()
    }

    /** Полная остановка при уходе с чтения или смене книги — отменяет и загрузку дорожки. */
    fun stopForNavigation() {
        if (player != null || _state.value.isLoading || _state.value.bookId.isNotBlank()) {
            release()
        }
    }

    fun seekTo(ms: Int) {
        try {
            noteListenDiscontinuity(ms)
            player?.seekTo(ms)
            _state.value = _state.value.copy(positionMs = ms)
        } catch (_: Exception) {}
    }

    fun updatePosition() {
        if (_state.value.isPlaying) {
            try {
                player?.let {
                    val pos = it.currentPosition
                    _state.value = _state.value.copy(positionMs = pos)
                    noteListenPosition(pos)
                    checkSegmentStopPosition(pos)
                }
            } catch (_: Exception) {}
        }
    }

    fun release(clearSegmentConfig: Boolean = true) {
        playbackGeneration++
        flushListenProgress()
        cancelSleepTimerInternal()
        stopSegmentStopPolling()
        stopAtPositionMs = null
        segmentStopChecksArmed = false
        if (clearSegmentConfig) {
            segmentStopListener = null
            segmentStopEndVerse = null
            segmentStopChapterVerseCount = 0
            segmentStopTimemarkMs = null
            segmentStopGraceUntilElapsed = 0L
            segmentStartMs = null
            currentTranslationCode = ""
            _verseRepeatConfig.value = null
            resetSegmentOffsets()
            resetRepeatCompletedCount()
        }
        try {
            player?.stop()
            player?.release()
        } catch (_: Exception) {}
        player = null
        currentKey = ""
        appContext = null
        _state.value = BiblePlayerState()
        AppMediaButtonSession.refreshPlaybackState()
    }

    suspend fun downloadChapter(
        context: Context,
        narrator: AudioNarrator,
        bookId: String,
        chapter: Int,
        onProgress: (Int) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        val dest = localAudioFile(context, narrator.id, bookId, chapter)
        if (dest.exists() && dest.length() > 1024) {
            onProgress(100)
            return@withContext dest
        }

        val assetPath = bibleChapterAudioAssetPath(narrator.id, bookId, chapter)
        if (assetPath != null) {
            try {
                dest.parentFile?.mkdirs()
                context.assets.open(assetPath).use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                if (dest.length() > 1024) {
                    onProgress(100)
                    _downloadTick.value++
                    return@withContext dest
                }
            } catch (_: Exception) {
                runCatching { dest.delete() }
            }
        }

        val urls = chapterAudioUrlCandidates(narrator, bookId, chapter)
        if (urls.isEmpty()) throw IllegalArgumentException("Unknown book: $bookId")

        var lastError: Exception? = null
        for (url in urls) {
            try {
                downloadChapterFromUrl(url, dest, onProgress)
                _downloadTick.value++
                return@withContext dest
            } catch (e: Exception) {
                lastError = e
                runCatching { File(dest.parentFile, "${dest.name}.tmp").delete() }
            }
        }
        throw lastError ?: IllegalStateException("Не удалось скачать главу")
    }

    private fun downloadChapterFromUrl(
        url: String,
        dest: File,
        onProgress: (Int) -> Unit,
    ) {
        var lastError: Exception? = null
        repeat(3) { attempt ->
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                bibleAudioHttpHeaders(url).forEach { (key, value) -> setRequestProperty(key, value) }
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            try {
                conn.connect()
                val code = conn.responseCode
                if (code == 503 || code == 502) {
                    lastError = Exception("HTTP $code")
                    if (attempt < 2) {
                        Thread.sleep(400L * (attempt + 1))
                        return@repeat
                    }
                    throw lastError!!
                }
                if (code != 200) {
                    throw Exception("HTTP $code")
                }
                val contentType = conn.contentType.orEmpty()
                if (contentType.contains("text/html", ignoreCase = true)) {
                    throw Exception("HTTP $code")
                }

                val total = conn.contentLength
                var downloaded = 0
                dest.parentFile?.mkdirs()
                val tmp = File(dest.parentFile, "${dest.name}.tmp")
                conn.inputStream.use { input ->
                    tmp.outputStream().use { output ->
                        val buf = ByteArray(8192)
                        var n: Int
                        while (input.read(buf).also { n = it } != -1) {
                            output.write(buf, 0, n)
                            downloaded += n
                            if (total > 0) onProgress((downloaded * 100L / total).toInt())
                        }
                    }
                }
                if (tmp.length() <= 1024 || looksLikeHtmlFile(tmp)) {
                    tmp.delete()
                    throw Exception("Пустой или повреждённый файл")
                }
                if (dest.exists()) dest.delete()
                if (!tmp.renameTo(dest)) {
                    tmp.copyTo(dest, overwrite = true)
                    tmp.delete()
                }
                onProgress(100)
                return
            } catch (e: Exception) {
                lastError = e
                if (attempt < 2 && (e.message?.contains("HTTP 503") == true || e.message?.contains("HTTP 502") == true)) {
                    Thread.sleep(400L * (attempt + 1))
                } else {
                    throw e
                }
            } finally {
                conn.disconnect()
            }
        }
        throw lastError ?: IllegalStateException("Не удалось скачать главу")
    }

    private fun looksLikeHtmlFile(file: File): Boolean {
        val head = ByteArray(16)
        val read = file.inputStream().use { it.read(head) }
        if (read <= 0) return true
        val text = head.decodeToString(0, read).trimStart().lowercase()
        return text.startsWith("<!doctyp") || text.startsWith("<html")
    }

    /**
     * Скачивает все главы Библии для выбранного диктора (РБО, Кулаковых и т.д.).
     * Уже скачанные файлы пропускаются ([downloadChapter]).
     */
    suspend fun downloadEntireBible(
        context: Context,
        narrator: AudioNarrator,
        onProgress: (done: Int, total: Int, label: String) -> Unit,
    ) {
        val books = booksForDownloadEntireBible(narrator)
        val total = books.sumOf { it.chapters }
        var done = 0
        for (book in books) {
            for (ch in 1..book.chapters) {
                val label = "${book.abbrRu} $ch"
                withContext(Dispatchers.IO) {
                    try {
                        downloadChapter(context, narrator, book.id, ch)
                    } catch (_: Exception) {
                        // пропускаем недоступные главы
                    }
                }
                done++
                withContext(Dispatchers.Main) {
                    onProgress(done, total, label)
                }
            }
        }
    }
}
