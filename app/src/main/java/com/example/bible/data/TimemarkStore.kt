package com.example.bible.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * Сохранение проектов таймкодов в каталоге timemark_projects (JSON-файлы).
 */
object TimemarkStore {

    private data class PresenceCache(
        val epoch: Int,
        val dirPath: String,
        val index: TimemarkPresenceIndex,
    )

    private val presenceEpoch = AtomicInteger(0)

    @Volatile
    private var presenceCache: PresenceCache? = null

    private val projectLock = Any()

    @Volatile
    private var projectFileIndex: ProjectFileIndex? = null

    private val parsedProjects = HashMap<String, TimemarkProject>()
    private val bundledProjectCache = HashMap<String, TimemarkProject?>()
    private val overrideProjectCache = HashMap<String, TimemarkProject?>()
    private var cacheDirPath: String? = null

    /** Сколько раз разобрали JSON проекта. Нужен unit-тестам кэша. */
    @Volatile
    internal var debugProjectParseCount: Int = 0
        private set

    private data class ProjectFileIndex(
        val epoch: Int,
        val dirPath: String,
        val idsByChapter: Map<String, List<String>>,
    )

    private fun dir(context: Context): File =
        File(context.filesDir, "timemark_projects").also { it.mkdirs() }

    private fun overrideDir(context: Context): File =
        File(context.filesDir, "timemark_overrides").also { it.mkdirs() }

    private fun invalidatePresenceCache() {
        presenceEpoch.incrementAndGet()
        synchronized(projectLock) {
            projectFileIndex = null
            parsedProjects.clear()
            bundledProjectCache.clear()
            overrideProjectCache.clear()
        }
    }

    private fun bindCacheDir(context: Context) {
        val path = dir(context).absolutePath
        if (cacheDirPath == path) return
        synchronized(projectLock) {
            if (cacheDirPath == path) return
            projectFileIndex = null
            parsedProjects.clear()
            bundledProjectCache.clear()
            overrideProjectCache.clear()
            cacheDirPath = path
        }
    }

    internal fun debugResetParseCount() {
        debugProjectParseCount = 0
    }

    /**
     * Прогревает индекс файлов таймкодов в фоне, чтобы читалка не сканировала
     * тысячи JSON на главном потоке при открытии главы или смене перевода.
     */
    fun warmCaches(context: Context) {
        presenceIndex(context)
        ensureProjectFileIndex(context)
    }

    /**
     * Копирует готовые таймкоды из assets.
     * Уже лежащий на телефоне файл заменяется, только если в комплекте метка новее.
     * Правка пользователя новее комплекта и поэтому сохраняется.
     */
    fun importBundled(context: Context) {
        val names = context.assets.list("timemark_projects") ?: return
        val out = dir(context)
        var changed = false
        for (name in names) {
            if (!name.endsWith(".json")) continue
            val dest = File(out, name)
            context.assets.open("timemark_projects/$name").use { input ->
                val bytes = input.readBytes()
                val assetJson = bytes.toString(Charsets.UTF_8)
                val existing = if (dest.isFile) runCatching { dest.readText() }.getOrNull() else null
                if (!shouldReplaceBundled(existing, assetJson)) return@use
                dest.writeBytes(bytes)
                changed = true
            }
        }
        if (changed) invalidatePresenceCache()
    }

    /** Комплектный JSON заменяет местный, если его updatedAt новее или местный файл не читается. */
    fun shouldReplaceBundled(existingJson: String?, assetJson: String): Boolean {
        if (existingJson.isNullOrBlank()) return true
        val assetUpdated = updatedAtOrNull(assetJson) ?: return existingJson != assetJson
        val existingUpdated = updatedAtOrNull(existingJson) ?: return true
        return assetUpdated > existingUpdated
    }

    private fun updatedAtOrNull(json: String): Long? = runCatching {
        val obj = JSONObject(json)
        if (!obj.has("updatedAt")) null else obj.getLong("updatedAt")
    }.getOrNull()

    fun listProjectFiles(context: Context): List<File> =
        dir(context).listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    fun load(context: Context, id: String): TimemarkProject? {
        bindCacheDir(context)
        synchronized(projectLock) {
            parsedProjects[id]?.let { return it }
        }
        val f = File(dir(context), "$id.json")
        if (!f.exists()) return null
        val parsed = runCatching { parseJson(f.readText()) }.getOrNull() ?: return null
        synchronized(projectLock) {
            parsedProjects[id] = parsed
        }
        return parsed
    }

    fun save(context: Context, project: TimemarkProject) {
        val f = File(dir(context), "${project.id}.json")
        f.writeText(toJson(project.copy(updatedAt = System.currentTimeMillis())))
        invalidatePresenceCache()
    }

    fun delete(context: Context, id: String) {
        File(dir(context), "$id.json").delete()
        invalidatePresenceCache()
    }

    /** Удаляет все сохранённые проекты таймкодов для данной книги (любой перевод, любая глава). */
    fun deleteAllProjectsForBook(context: Context, bookId: String): Int {
        var n = 0
        for (f in listProjectFiles(context).toList()) {
            val p = load(context, f.nameWithoutExtension) ?: continue
            if (p.bookId == bookId && !TimemarkEffective.isBundledProjectId(p.id)) {
                delete(context, p.id)
                n++
            }
        }
        n += deleteOverrides(context) { it.bookId == bookId }
        return n
    }

    /** Удаляет все проекты для главы (перевод + книга + номер главы). */
    fun deleteAllProjectsForChapter(
        context: Context,
        translationCode: String,
        bookId: String,
        chapter: Int,
    ): Int {
        var n = 0
        for (f in listProjectFiles(context).toList()) {
            val p = load(context, f.nameWithoutExtension) ?: continue
            if (p.translationCode == translationCode && p.bookId == bookId && p.chapter == chapter &&
                !TimemarkEffective.isBundledProjectId(p.id)
            ) {
                delete(context, p.id)
                n++
            }
        }
        n += deleteOverrides(context) {
            it.translationCode == translationCode && it.bookId == bookId && it.chapter == chapter
        }
        return n
    }

    /**
     * Все проекты таймкодов для главы и перевода (новые сверху).
     */
    fun listProjectsForChapter(
        context: Context,
        translationCode: String,
        bookId: String,
        chapter: Int,
    ): List<TimemarkProject> {
        val ids = ensureProjectFileIndex(context).idsByChapter[chapterIndexKey(translationCode, bookId, chapter)]
            .orEmpty()
        return ids.mapNotNull { load(context, it) }
            .sortedByDescending { it.updatedAt }
    }

    fun listAllProjects(context: Context): List<TimemarkProject> =
        listProjectFiles(context).mapNotNull { f ->
            load(context, f.nameWithoutExtension)
        }.sortedByDescending { it.updatedAt }

    fun listProjectsForBook(context: Context, bookId: String): List<TimemarkProject> =
        listAllProjects(context).filter { it.bookId == bookId }

    /** Есть ли метки главы: комплект, своя правка или сохранённый проект. */
    fun hasTimemarksForChapter(
        context: Context,
        translationCode: String,
        bookId: String,
        chapter: Int,
    ): Boolean {
        val bundled = loadBundledProject(context, translationCode, bookId, chapter)
        if (bundled != null && bundled.cues.isNotEmpty()) return true
        return translationCode in presenceIndex(context).forChapter(bookId, chapter)
    }

    /** Номера глав книги, для которых есть метки в данном переводе. */
    fun chaptersWithTimemarksForBook(
        context: Context,
        translationCode: String,
        bookId: String,
    ): Set<Int> {
        val byChapter = presenceIndex(context).translationsByChapter[bookId].orEmpty()
        return byChapter.mapNotNull { (chapter, translations) ->
            chapter.takeIf { translationCode in translations }
        }.toSet()
    }

    /** Id книг, у которых есть хотя бы одна глава с метками в данном переводе. */
    fun booksWithTimemarks(
        context: Context,
        translationCode: String,
    ): Set<String> = presenceIndex(context).translationsByBook
        .mapNotNull { (bookId, translations) ->
            bookId.takeIf { translationCode in translations }
        }
        .toSet()

    /**
     * Книги и главы с непустыми таймкодами сразу по всем переводам.
     * Открытый перевод не должен скрывать чужие метки.
     * Последний посчитанный индекс можно взять сразу, не читая файлы.
     */
    fun peekPresenceIndex(context: Context): TimemarkPresenceIndex {
        val cached = presenceCache ?: return TimemarkPresenceIndex.Empty
        if (cached.dirPath != dir(context).absolutePath) return TimemarkPresenceIndex.Empty
        return cached.index
    }

    /**
     * Индекс из памяти, если проекты с прошлого построения не сохраняли, не удаляли и не импортировали.
     * Иначе читает каталог заново.
     */
    fun presenceIndex(context: Context): TimemarkPresenceIndex {
        val dirPath = dir(context).absolutePath
        val epoch = presenceEpoch.get()
        val cached = presenceCache
        if (cached != null && cached.epoch == epoch && cached.dirPath == dirPath) {
            return cached.index
        }
        return reloadPresenceIndex(context)
    }

    /** Всегда перечитывает каталог. Экран вызывает это в фоне при возврате на передний план. */
    fun reloadPresenceIndex(context: Context): TimemarkPresenceIndex {
        val dirPath = dir(context).absolutePath
        val epoch = presenceEpoch.get()
        val index = buildPresenceIndex(context)
        if (presenceEpoch.get() == epoch) {
            presenceCache = PresenceCache(epoch, dirPath, index)
        }
        return index
    }

    private fun buildPresenceIndex(context: Context): TimemarkPresenceIndex {
        val byBook = mutableMapOf<String, MutableSet<String>>()
        val byChapter = mutableMapOf<String, MutableMap<Int, MutableSet<String>>>()
        val files = listProjectFiles(context) + listOverrideFiles(context)
        for (file in files) {
            val header = readPresenceHeader(file) ?: continue
            if (!header.hasCues) continue
            byBook.getOrPut(header.bookId) { mutableSetOf() }.add(header.translationCode)
            byChapter.getOrPut(header.bookId) { mutableMapOf() }
                .getOrPut(header.chapter) { mutableSetOf() }
                .add(header.translationCode)
        }
        return TimemarkPresenceIndex(
            translationsByBook = byBook.mapValues { it.value.toSet() },
            translationsByChapter = byChapter.mapValues { bookMap ->
                bookMap.value.mapValues { it.value.toSet() }
            },
        )
    }

    private fun readPresenceHeader(file: File): TimemarkPresenceHeader? =
        runCatching {
            file.bufferedReader(Charsets.UTF_8).use { reader -> scanTimemarkPresence(reader) }
        }.getOrNull()

    /**
     * Один проект (самый свежий), если нужна обратная совместимость.
     */
    fun findProjectForChapter(
        context: Context,
        translationCode: String,
        bookId: String,
        chapter: Int,
    ): TimemarkProject? =
        listProjectsForChapter(context, translationCode, bookId, chapter).firstOrNull()

    fun chapterOverrideId(
        translationCode: String,
        bookId: String,
        chapter: Int,
        narratorId: String,
    ): String {
        val narrator = narratorId.ifBlank { "default" }
        return "ov_${translationCode}_${bookId}_${chapter}_$narrator"
    }

    /** Комплект из assets. Если assets недоступны — копия в timemark_projects с тем же именем. */
    fun loadBundledProject(
        context: Context,
        translationCode: String,
        bookId: String,
        chapter: Int,
    ): TimemarkProject? {
        val track = TimemarkEffective.bundledTrackForTranslation(translationCode) ?: return null
        bindCacheDir(context)
        val cacheKey = "$translationCode|$bookId|$chapter"
        synchronized(projectLock) {
            if (bundledProjectCache.containsKey(cacheKey)) return bundledProjectCache[cacheKey]
        }
        val name = TimemarkEffective.bundledAssetFileName(bookId, track, chapter)
        val fromAsset = readAssetText(context, "timemark_projects/$name")
        val parsed = if (fromAsset != null) {
            runCatching { parseJson(fromAsset) }.getOrNull()
        } else {
            val file = File(dir(context), name)
            if (!file.isFile) null else runCatching { parseJson(file.readText()) }.getOrNull()
        }
        synchronized(projectLock) {
            bundledProjectCache[cacheKey] = parsed
        }
        return parsed
    }

    /**
     * Что показать в редакторе и что слышит плеер:
     * своя правка этой озвучки, иначе неполный старый проект поверх комплекта, иначе комплект.
     */
    fun editorSeed(
        context: Context,
        translationCode: String,
        bookId: String,
        chapter: Int,
        narratorId: String,
    ): TimemarkEditorSeed {
        val bundled = loadBundledProject(context, translationCode, bookId, chapter)
        val effective = findProjectMatchingNarration(
            context,
            translationCode,
            bookId,
            chapter,
            narratorId,
        )
        return TimemarkEditorSeed(
            cues = effective?.cues.orEmpty(),
            bundledCues = bundled?.cues.orEmpty(),
            hasBundled = !bundled?.cues.isNullOrEmpty(),
            title = effective?.title.orEmpty(),
            audioFilePath = effective?.audioFilePath.orEmpty(),
        )
    }

    /**
     * Сохраняет правку отдельно от комплекта. Файл assets и его копия не перезаписываются.
     * [cues] уже должны быть полным набором главы.
     */
    fun saveChapterOverride(
        context: Context,
        translationCode: String,
        bookId: String,
        chapter: Int,
        narratorId: String,
        title: String,
        audioFilePath: String,
        cues: List<TimemarkCue>,
    ): TimemarkProject {
        val id = chapterOverrideId(translationCode, bookId, chapter, narratorId)
        val project = TimemarkProject(
            id = id,
            translationCode = translationCode,
            bookId = bookId,
            chapter = chapter,
            title = title,
            audioFilePath = audioFilePath,
            cues = cues,
            updatedAt = System.currentTimeMillis(),
            cueOverlay = "complete",
        )
        File(overrideDir(context), "$id.json").writeText(toJson(project))
        invalidatePresenceCache()
        return project
    }

    /** Убирает свои правки главы. Комплектные файлы остаются. */
    fun resetChapterToBundled(
        context: Context,
        translationCode: String,
        bookId: String,
        chapter: Int,
    ): TimemarkProject? {
        deleteOverrides(context) {
            it.translationCode == translationCode && it.bookId == bookId && it.chapter == chapter
        }
        for (project in listProjectsForChapter(context, translationCode, bookId, chapter)) {
            if (!TimemarkEffective.isBundledProjectId(project.id)) {
                delete(context, project.id)
            }
        }
        return loadBundledProject(context, translationCode, bookId, chapter)
    }

    fun listOverrideProjects(context: Context): List<TimemarkProject> =
        listOverrideFiles(context).mapNotNull { file ->
            runCatching { parseJson(file.readText()) }.getOrNull()
        }

    /**
     * Проект таймкодов для главы и диктора.
     * Своя правка и неполный старый файл не затирают стихи комплекта, которых в них нет.
     */
    fun findProjectMatchingNarration(
        context: Context,
        translationCode: String,
        bookId: String,
        chapter: Int,
        narratorId: String,
    ): TimemarkProject? {
        val bundled = loadBundledProject(context, translationCode, bookId, chapter)
        val override = loadUserOverride(context, translationCode, bookId, chapter, narratorId)
        if (override != null) {
            val cues = TimemarkEffective.mergeCues(
                bundled?.cues.orEmpty(),
                override.cues,
                overlayComplete = override.cueOverlay == "complete",
            )
            return override.copy(cues = cues)
        }

        val userProjects = listProjectsForChapter(context, translationCode, bookId, chapter)
            .filter { it.cues.isNotEmpty() && !TimemarkEffective.isBundledProjectId(it.id) }
        val matched = pickNarrationProject(context, narratorId, bookId, chapter, userProjects)
        if (matched == null) return bundled
        if (bundled == null) return matched
        val complete = matched.cueOverlay == "complete" ||
            TimemarkEffective.coversBundledVerses(matched.cues, bundled.cues)
        val cues = TimemarkEffective.mergeCues(bundled.cues, matched.cues, overlayComplete = complete)
        return matched.copy(cues = cues)
    }

    private fun pickNarrationProject(
        context: Context,
        narratorId: String,
        bookId: String,
        chapter: Int,
        candidates: List<TimemarkProject>,
    ): TimemarkProject? {
        if (candidates.isEmpty()) return null
        candidates
            .filter { audioFileMatchesChapterNarration(context, narratorId, bookId, chapter, it.audioFilePath) }
            .maxByOrNull { it.updatedAt }
            ?.let { return it }
        val expectedName = localAudioFile(context, narratorId, bookId, chapter).name
        return candidates
            .filter { chapterNarrationCompatible(it, expectedName) }
            .maxByOrNull { it.updatedAt }
    }

    private fun loadUserOverride(
        context: Context,
        translationCode: String,
        bookId: String,
        chapter: Int,
        narratorId: String,
    ): TimemarkProject? {
        bindCacheDir(context)
        val id = chapterOverrideId(translationCode, bookId, chapter, narratorId)
        synchronized(projectLock) {
            if (overrideProjectCache.containsKey(id)) return overrideProjectCache[id]
        }
        val file = File(overrideDir(context), "$id.json")
        val parsed = if (!file.isFile) {
            null
        } else {
            runCatching { parseJson(file.readText()) }.getOrNull()
        }
        synchronized(projectLock) {
            overrideProjectCache[id] = parsed
        }
        return parsed
    }

    private fun chapterIndexKey(translationCode: String, bookId: String, chapter: Int): String =
        "$translationCode|$bookId|$chapter"

    private fun ensureProjectFileIndex(context: Context): ProjectFileIndex {
        bindCacheDir(context)
        val dirPath = dir(context).absolutePath
        val epoch = presenceEpoch.get()
        projectFileIndex?.let { cached ->
            if (cached.epoch == epoch && cached.dirPath == dirPath) return cached
        }
        synchronized(projectLock) {
            projectFileIndex?.let { cached ->
                if (cached.epoch == epoch && cached.dirPath == dirPath) return cached
            }
            val idsByChapter = mutableMapOf<String, MutableList<String>>()
            for (file in listProjectFiles(context)) {
                val header = readPresenceHeader(file)
                val translation: String
                val bookId: String
                val chapter: Int
                if (header != null && header.bookId.isNotBlank() && header.translationCode.isNotBlank()) {
                    translation = header.translationCode
                    bookId = header.bookId
                    chapter = header.chapter
                } else {
                    val parsed = load(context, file.nameWithoutExtension) ?: continue
                    translation = parsed.translationCode
                    bookId = parsed.bookId
                    chapter = parsed.chapter
                }
                idsByChapter.getOrPut(chapterIndexKey(translation, bookId, chapter)) { mutableListOf() }
                    .add(file.nameWithoutExtension)
            }
            val built = ProjectFileIndex(
                epoch = epoch,
                dirPath = dirPath,
                idsByChapter = idsByChapter.mapValues { it.value.toList() },
            )
            if (presenceEpoch.get() == epoch) {
                projectFileIndex = built
            }
            return built
        }
    }

    private fun listOverrideFiles(context: Context): List<File> =
        overrideDir(context).listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json") }
            ?: emptyList()

    private fun deleteOverrides(context: Context, match: (TimemarkProject) -> Boolean): Int {
        var removed = 0
        for (file in listOverrideFiles(context)) {
            val project = runCatching { parseJson(file.readText()) }.getOrNull() ?: continue
            if (match(project) && file.delete()) removed++
        }
        if (removed > 0) invalidatePresenceCache()
        return removed
    }

    private fun readAssetText(context: Context, path: String): String? =
        runCatching {
            context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull()

    /** Метки можно накладывать на озвучку главы, даже если файл лежит не в bible_audio. */
    private fun chapterNarrationCompatible(project: TimemarkProject, expectedAudioName: String): Boolean {
        val path = project.audioFilePath
        if (path.isBlank()) return true
        val file = File(path)
        if (!file.isFile) return true
        return file.name.equals(expectedAudioName, ignoreCase = true)
    }

    fun audioFileMatchesChapterNarration(
        context: Context,
        narratorId: String,
        bookId: String,
        chapter: Int,
        projectAudioPath: String,
    ): Boolean {
        if (projectAudioPath.isBlank()) return false
        val projectFile = File(projectAudioPath)
        if (!projectFile.isFile) return false
        val expected = localAudioFile(context, narratorId, bookId, chapter)
        if (projectFile.name.equals(expected.name, ignoreCase = true)) return true
        return sameChapterAudioFile(projectFile, expected)
    }

    private fun sameChapterAudioFile(projectFile: File, expected: File): Boolean {
        if (projectFile.exists() && expected.exists()) {
            return try {
                projectFile.canonicalPath == expected.canonicalPath
            } catch (_: Exception) {
                projectFile.absolutePath == expected.absolutePath
            }
        }
        return projectFile.name == expected.name &&
            projectFile.parentFile?.name == expected.parentFile?.name
    }

    private fun toJson(p: TimemarkProject): String {
        val o = JSONObject()
        o.put("id", p.id)
        o.put("translationCode", p.translationCode)
        o.put("bookId", p.bookId)
        o.put("chapter", p.chapter)
        o.put("title", p.title)
        o.put("audioFilePath", p.audioFilePath)
        o.put("updatedAt", p.updatedAt)
        if (!p.cueOverlay.isNullOrBlank()) o.put("cueOverlay", p.cueOverlay)
        val arr = JSONArray()
        for (c in p.cues) {
            val co = JSONObject()
            co.put("timeMs", c.timeMs)
            co.put("verseStart", c.verseStart)
            if (c.verseEnd != null) co.put("verseEnd", c.verseEnd)
            if (!c.note.isNullOrBlank()) co.put("note", c.note)
            val attArr = JSONArray()
            for (a in c.attachments) {
                val ao = JSONObject()
                ao.put("kind", a.kind)
                a.path?.let { ao.put("path", it) }
                a.text?.let { ao.put("text", it) }
                attArr.put(ao)
            }
            co.put("attachments", attArr)
            arr.put(co)
        }
        o.put("cues", arr)
        return o.toString(2)
    }

    private fun parseJson(s: String): TimemarkProject {
        val o = JSONObject(s)
        val cuesJson = o.optJSONArray("cues") ?: JSONArray()
        val cues = buildList {
            for (i in 0 until cuesJson.length()) {
                val co = cuesJson.getJSONObject(i)
                val attArr = co.optJSONArray("attachments") ?: JSONArray()
                val atts = buildList {
                    for (j in 0 until attArr.length()) {
                        val ao = attArr.getJSONObject(j)
                        add(
                            TimemarkAttachment(
                                kind = ao.optString("kind", "text"),
                                path = ao.optString("path", "").takeIf { it.isNotEmpty() },
                                text = ao.optString("text", "").takeIf { it.isNotEmpty() },
                            ),
                        )
                    }
                }
                add(
                    TimemarkCue(
                        timeMs = co.getLong("timeMs"),
                        verseStart = co.getInt("verseStart"),
                        verseEnd = if (co.has("verseEnd")) co.getInt("verseEnd") else null,
                        note = co.optString("note", "").takeIf { it.isNotBlank() },
                        attachments = atts,
                    ),
                )
            }
        }
        debugProjectParseCount++
        return TimemarkProject(
            id = o.getString("id"),
            translationCode = o.getString("translationCode"),
            bookId = o.getString("bookId"),
            chapter = o.getInt("chapter"),
            title = o.optString("title", ""),
            audioFilePath = o.getString("audioFilePath"),
            cues = cues,
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            cueOverlay = o.optString("cueOverlay", "").takeIf { it.isNotBlank() },
        )
    }
}
