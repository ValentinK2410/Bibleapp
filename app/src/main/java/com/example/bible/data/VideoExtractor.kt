package com.example.bible.data

import android.content.Context
import android.os.Environment
import android.text.Html
import android.util.Log
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoInfo as YtVideoInfo
import com.yausername.ffmpeg.FFmpeg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.Charset

private const val TAG = "VideoExtractor"
private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

data class PlaylistMediaItem(
    /** Устойчивый ключ для UI и выборки */
    val stableId: String,
    val title: String,
    /** Страница ролика (для yt-dlp и предпросмотра во внешнем приложении) */
    val pageUrl: String,
    val thumbnail: String?,
    val durationSec: Long?,
)

data class PlaylistInspection(
    val playlistTitle: String?,
    val items: List<PlaylistMediaItem>,
)

data class VideoInfo(
    val title: String,
    val filename: String,
    val platform: String,
)

object VideoExtractor {

    private fun isYouTubeUrl(url: String): Boolean = YoutubeDownloadSupport.isYouTubeUrl(url)

    private fun isVkUrl(url: String): Boolean {
        val l = url.lowercase()
        return "vkvideo.ru" in l || "vk.com" in l || "vk.ru" in l
    }

    private val vkPlaylistRegexes = listOf(
        Regex("""(?:vkvideo\.ru|vk\.com|vk\.ru)/(?:video/)?playlist/(-?\d+)_(-?\d+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:vkvideo\.ru|vk\.com|vk\.ru)/videos(-?\d+).*?[?&]section=album_(-?\d+)""", RegexOption.IGNORE_CASE),
        Regex("""[?&]z=album(-?\d+)_(-?\d+)""", RegexOption.IGNORE_CASE),
    )

    private val vkSingleVideoRegex =
        Regex("""(?:vkvideo\.ru|vk\.ru)/(?:.+?\?.*?z=)?(video|clip)(-?\d+_\d+)""", RegexOption.IGNORE_CASE)

    private val vkChannelRegex =
        Regex("""(?:m\.|new\.)?vkvideo\.ru/(?:video/)?(@[^/?#]+)""", RegexOption.IGNORE_CASE)

    /**
     * Извлекает `(ownerId, playlistId)` из ссылок вида:
     * - `https://vkvideo.ru/video/playlist/-211185652_40`
     * - `https://vkvideo.ru/playlist/-211185652_40`
     * - `https://vk.com/video/playlist/-211185652_40`
     * - `https://vk.com/videos-211185652?section=album_40`
     */
    fun extractVkPlaylistIds(url: String): Pair<String, String>? {
        val trimmed = url.trim()
        for (regex in vkPlaylistRegexes) {
            val match = regex.find(trimmed)
            if (match != null) {
                return match.groupValues[1] to match.groupValues[2]
            }
        }
        return null
    }

    /**
     * Приводит ссылки `vkvideo.ru` (особенно `vkvideo.ru/video/playlist/...`, которую
     * внутренний регулярный фильтр yt-dlp отклоняет с `Unsupported URL`) к каноническому виду `vk.com`,
     * поддерживаемому всеми версиями yt-dlp.
     */
    fun normalizeInputUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        extractVkPlaylistIds(trimmed)?.let { (ownerId, playlistId) ->
            return "https://vk.com/video/playlist/${ownerId}_${playlistId}"
        }
        vkSingleVideoRegex.find(trimmed)?.let { m ->
            val kind = m.groupValues[1].lowercase()
            val id = m.groupValues[2]
            val listParam = Regex("""[?&]list=([\da-fA-F-]+)""").find(trimmed)?.groupValues?.get(1)
            return if (!listParam.isNullOrBlank()) {
                "https://vk.com/${kind}${id}?list=$listParam"
            } else {
                "https://vk.com/${kind}${id}"
            }
        }
        vkChannelRegex.find(trimmed)?.let { m ->
            val handle = m.groupValues[1]
            return "https://vk.com/video/$handle"
        }
        if ("vkvideo.ru/video_ext.php" in trimmed.lowercase()) {
            return trimmed.replace(Regex("""https?://(?:m\.)?vkvideo\.ru/video_ext\.php""", RegexOption.IGNORE_CASE), "https://vk.com/video_ext.php")
        }
        if (YoutubeDownloadSupport.isYouTubeUrl(trimmed)) {
            return YoutubeDownloadSupport.normalizeUrl(trimmed)
        }
        return trimmed
    }

    private val YoutubeClientStrategies: List<String?>
        get() = YoutubeDownloadSupport.clientStrategies

    private fun YoutubeDLRequest.addYoutubeClient(url: String, strategy: String?) {
        if (!isYouTubeUrl(url) || strategy == null) return
        addOption("--extractor-args", strategy)
    }

    /** Ошибка, при которой стоит попробовать другой клиент YouTube или обновить yt-dlp. */
    private fun isClientProblem(msg: String): Boolean = YoutubeDownloadSupport.isRetryableError(msg)

    /** Обрыв связи: повторяем ту же попытку через IPv4. */
    private fun isNetworkGlitch(msg: String): Boolean = YoutubeDownloadSupport.isNetworkGlitch(msg)

    fun isPlaylistUrl(url: String): Boolean {
        val l = url.trim().lowercase()
        if (isYouTubeUrl(url)) {
            return YoutubeDownloadSupport.isPlaylistUrl(url)
        }
        if (extractVkPlaylistIds(url) != null) return true
        if (isVkUrl(l) && ("/playlist/" in l || "section=album_" in l || "/@" in l)) return true
        if ("rutube.ru/plst/" in l) return true
        return false
    }

    @Volatile
    private var initialized = false

    @Volatile
    private var updated = false

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var retriedAfterUpdate = false

    fun init(context: Context) {
        appContext = context.applicationContext
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            try {
                YoutubeDL.getInstance().init(context)
                FFmpeg.getInstance().init(context)
                initialized = true
            } catch (e: YoutubeDLException) {
                throw RuntimeException("Не удалось инициализировать yt-dlp: ${e.message}", e)
            }
        }
    }

    private const val UPDATE_INTERVAL_MS = 6L * 60 * 60 * 1000

    /** Обновляет yt-dlp, если сборка устарела для YouTube или прошло несколько часов. */
    suspend fun ensureUpdated(context: Context) = withContext(Dispatchers.IO) {
        if (updated) return@withContext
        init(context)
        val prefs = context.applicationContext.getSharedPreferences("ytdlp", Context.MODE_PRIVATE)
        val last = prefs.getLong("last_update", 0L)
        val version = YoutubeDL.versionName(context.applicationContext)
        val stale = YoutubeDownloadSupport.isYtDlpTooOld(version)
        if (stale || System.currentTimeMillis() - last > UPDATE_INTERVAL_MS) {
            runCatching { updateWithFallback(context) }
                .onSuccess { prefs.edit().putLong("last_update", System.currentTimeMillis()).apply() }
                .onFailure { Log.w(TAG, "yt-dlp update failed: ${it.message}") }
        }
        updated = true
    }

    /**
     * Ночная сборка yt-dlp быстрее получает исправления для YouTube.
     * Если GitHub API или короткий таймаут библиотеки не сработали — качаем бинарник напрямую.
     */
    private fun updateWithFallback(context: Context): YoutubeDL.UpdateStatus? {
        val libraryResult = runCatching {
            YoutubeDL.getInstance().updateYoutubeDL(context, YoutubeDL.UpdateChannel.NIGHTLY)
        }.recoverCatching {
            Log.w(TAG, "nightly update failed, trying stable: ${it.message}")
            YoutubeDL.getInstance().updateYoutubeDL(context, YoutubeDL.UpdateChannel.STABLE)
        }
        val version = YoutubeDL.versionName(context.applicationContext)
        if (libraryResult.isSuccess && !YoutubeDownloadSupport.isYtDlpTooOld(version)) {
            return libraryResult.getOrNull()
        }
        libraryResult.exceptionOrNull()?.let {
            Log.w(TAG, "library yt-dlp update failed: ${it.message}")
        }
        if (YtDlpBinaryUpdater.installLatest(context)) {
            return YoutubeDL.UpdateStatus.DONE
        }
        libraryResult.getOrThrow()
        return libraryResult.getOrNull()
    }

    suspend fun updateYtDlp(context: Context): YoutubeDL.UpdateStatus? = withContext(Dispatchers.IO) {
        init(context)
        val result = updateWithFallback(context)
        context.applicationContext.getSharedPreferences("ytdlp", Context.MODE_PRIVATE)
            .edit().putLong("last_update", System.currentTimeMillis()).apply()
        updated = true
        result
    }

    suspend fun fetchInfo(url: String): VideoInfo = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeInputUrl(url)
        val info: YtVideoInfo = if (isYouTubeUrl(normalizedUrl)) {
            var lastError: Exception? = null
            var found: YtVideoInfo? = null
            for (strategy in YoutubeClientStrategies) {
                try {
                    val req = YoutubeDLRequest(normalizedUrl)
                    req.addYoutubeClient(normalizedUrl, strategy)
                    req.addOption("--no-playlist")
                    found = YoutubeDL.getInstance().getInfo(req)
                    break
                } catch (e: Exception) {
                    lastError = e
                    val ctx = appContext
                    if (ctx != null && !retriedAfterUpdate && isClientProblem(e.message.orEmpty())) {
                        retriedAfterUpdate = true
                        runCatching { updateYtDlp(ctx) }
                    }
                }
            }
            found ?: throw (lastError ?: RuntimeException("Не удалось получить сведения о ролике"))
        } else {
            val req = YoutubeDLRequest(normalizedUrl)
            if (isVkUrl(normalizedUrl)) {
                req.addOption("--user-agent", DESKTOP_USER_AGENT)
            }
            YoutubeDL.getInstance().getInfo(req)
        }
        val title = info.title ?: "media_${System.currentTimeMillis()}"
        val ext = info.ext ?: "mp4"
        VideoInfo(
            title = title,
            filename = "$title.$ext",
            platform = detectPlatform(url),
        )
    }

    /**
     * Прямая загрузка содержимого плейлиста VK / VK Video через `al_video.php` (`load_videos_silent`).
     * Возвращает полные названия лекций/роликов, обложки и длительность без ошибок `vkvideo.ru/video/playlist/...`.
     */
    private fun inspectVkPlaylistDirect(ownerId: String, playlistId: String): PlaylistInspection? {
        return try {
            val section = "playlist_$playlistId"
            val items = ArrayList<PlaylistMediaItem>()
            var offset = 0
            var total = Int.MAX_VALUE
            var channelTitle: String? = null
            val win1251 = runCatching { Charset.forName("windows-1251") }.getOrElse { Charsets.UTF_8 }

            while (offset < total && offset < 2000) {
                val postBody = buildString {
                    append("act=load_videos_silent")
                    append("&offset=").append(offset)
                    append("&oid=").append(URLEncoder.encode(ownerId, "UTF-8"))
                    append("&section=").append(URLEncoder.encode(section, "UTF-8"))
                    append("&al=1")
                }.toByteArray(Charsets.UTF_8)

                val conn = (URL("https://vk.com/al_video.php").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("User-Agent", DESKTOP_USER_AGENT)
                    setRequestProperty("X-Requested-With", "XMLHttpRequest")
                    setRequestProperty("Referer", "https://vk.com/al_video.php")
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                }
                conn.outputStream.use { it.write(postBody) }
                val contentType = conn.contentType.orEmpty().lowercase()
                val charset = if ("utf-8" in contentType) Charsets.UTF_8 else win1251
                val raw = conn.inputStream.bufferedReader(charset).use { it.readText() }
                conn.disconnect()

                val jsonStart = raw.indexOf('{')
                if (jsonStart < 0) break
                val root = JSONObject(raw.substring(jsonStart))
                val payload = root.optJSONArray("payload") ?: break
                val dataArr = payload.optJSONArray(1) ?: break
                val wrapper = dataArr.optJSONObject(0) ?: break
                val secObj = wrapper.optJSONObject(section) ?: break

                total = secObj.optInt("total", 0)
                val list = secObj.optJSONArray("list") ?: break
                if (list.length() == 0) break

                for (i in 0 until list.length()) {
                    val row = list.optJSONArray(i) ?: continue
                    if (row.length() < 4) continue
                    val vOwner = row.optLong(0, 0L)
                    val vId = row.optLong(1, 0L)
                    if (vOwner == 0L || vId == 0L) continue
                    val thumb = row.optString(2, "").takeIf { it.startsWith("http") }
                    val rawTitle = row.optString(3, "")
                    val cleanTitle = Html.fromHtml(rawTitle, Html.FROM_HTML_MODE_LEGACY).toString().trim()
                        .ifBlank { "Видео ${items.size + 1}" }
                    val durStr = row.optString(5, "")
                    val durSecFromField = if (row.length() > 19) row.optLong(19, 0L).takeIf { it > 0L } else null
                    val durationSec = durSecFromField ?: parseColonDurationSeconds(durStr)

                    if (channelTitle == null && row.length() > 8) {
                        val ownerHtml = row.optString(8, "")
                        val parsedOwner = Html.fromHtml(ownerHtml, Html.FROM_HTML_MODE_LEGACY).toString().trim()
                        if (parsedOwner.isNotBlank()) {
                            channelTitle = parsedOwner
                        }
                    }

                    val pageUrl = "https://vk.com/video${vOwner}_${vId}"
                    val stableId = "vk_${vOwner}_${vId}"
                    if (items.none { it.stableId == stableId }) {
                        items += PlaylistMediaItem(
                            stableId = stableId,
                            title = cleanTitle,
                            pageUrl = pageUrl,
                            thumbnail = thumb,
                            durationSec = durationSec,
                        )
                    }
                }

                val newCount = secObj.optInt("count", offset + list.length())
                if (newCount <= offset) {
                    offset += list.length()
                } else {
                    offset = newCount
                }
            }

            if (items.isEmpty()) {
                null
            } else {
                val plTitle = channelTitle?.let { "$it · Плейлист #$playlistId" } ?: "Плейлист VK #$playlistId"
                PlaylistInspection(playlistTitle = plTitle, items = items)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "inspectVkPlaylistDirect failed for ${ownerId}_${playlistId}: ${e.message}")
            null
        }
    }

    private fun parseColonDurationSeconds(raw: String): Long? {
        val parts = raw.trim().split(':').mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> null
        }?.takeIf { it > 0L }
    }

    /**
     * Список элементов плейлиста или один ролик по ссылке.
     * [flatPlaylist] без полной загрузки метаданных каждого ролика — быстрее для длинных списков.
     */
    suspend fun inspectPlaylist(url: String, flatPlaylist: Boolean = true): PlaylistInspection =
        withContext(Dispatchers.IO) {
            val trimmed = url.trim()
            extractVkPlaylistIds(trimmed)?.let { (ownerId, playlistId) ->
                inspectVkPlaylistDirect(ownerId, playlistId)?.let { direct ->
                    if (direct.items.isNotEmpty()) {
                        return@withContext direct
                    }
                }
            }

            val normalized = if (YoutubeDownloadSupport.isPlaylistUrl(trimmed)) {
                trimmed
            } else {
                normalizeInputUrl(trimmed)
            }
            val strategies = if (isYouTubeUrl(normalized) || isYouTubeUrl(trimmed)) {
                YoutubeClientStrategies
            } else {
                listOf(null)
            }
            var lastError: Throwable? = null
            var response: com.yausername.youtubedl_android.YoutubeDLResponse? = null
            strategyLoop@ for (strategy in strategies) {
                val req = YoutubeDLRequest(normalized)
                req.addYoutubeClient(normalized, strategy)
                req.addOption("--dump-single-json")
                req.addOption("--no-warnings")
                req.addOption("--skip-download")
                if (flatPlaylist) {
                    req.addOption("--flat-playlist")
                }
                if (!isYouTubeUrl(normalized)) {
                    req.addOption("--force-ipv4")
                }
                if (isVkUrl(normalized)) {
                    req.addOption("--user-agent", DESKTOP_USER_AGENT)
                }
                req.addOption("--socket-timeout", "60")
                req.addOption("--retries", "3")

                Log.d(TAG, "inspectPlaylist: $normalized (raw=$trimmed) flat=$flatPlaylist client=$strategy")
                try {
                    response = YoutubeDL.getInstance().execute(req, null, null)
                    break@strategyLoop
                } catch (e: YoutubeDLException) {
                    Log.e(TAG, "inspectPlaylist YoutubeDLException", e)
                    lastError = e
                    val ctx = appContext
                    if (ctx != null && !retriedAfterUpdate && isClientProblem(e.message.orEmpty())) {
                        retriedAfterUpdate = true
                        runCatching { updateYtDlp(ctx) }
                    }
                    if (!isYouTubeUrl(normalized) && !isYouTubeUrl(trimmed)) {
                        throw RuntimeException(e.message ?: "Не удалось прочитать список", e)
                    }
                } catch (e: InterruptedException) {
                    Log.e(TAG, "inspectPlaylist interrupted", e)
                    throw RuntimeException("Операция прервана", e)
                }
            }
            val dump = response ?: throw RuntimeException(
                lastError?.message ?: "Не удалось прочитать список",
                lastError,
            )
            try {
                parsePlaylistDumpJson(dump.out.trim(), pageUrlFallback = normalized)
            } catch (e: JSONException) {
                Log.e(TAG, "Playlist JSON parse failed", e)
                throw RuntimeException("Не удалось разобрать ответ yt-dlp", e)
            }
        }

    fun parsePlaylistDumpJson(json: String, pageUrlFallback: String): PlaylistInspection {
        val root = JSONObject(json)
        val playlistTitle = root.optString("title").takeIf { it.isNotBlank() }
        val type = root.optString("_type", "").ifBlank { "" }

        return when {
            type == "playlist" ->
                PlaylistInspection(
                    playlistTitle = playlistTitle,
                    items = entriesFromPlaylistArray(root.optJSONArray("entries")),
                )

            root.optString("id").isNotBlank() ||
                root.optString("webpage_url").isNotBlank() ||
                root.optString("title").isNotBlank() ->
                PlaylistInspection(
                    playlistTitle = playlistTitle,
                    items = singleVideoAsItemList(root, pageUrlFallback),
                )

            else -> PlaylistInspection(null, emptyList())
        }
    }

    private fun entriesFromPlaylistArray(entries: JSONArray?): List<PlaylistMediaItem> {
        if (entries == null || entries.length() == 0) return emptyList()
        val out = ArrayList<PlaylistMediaItem>(entries.length())
        for (i in 0 until entries.length()) {
            val entry = entries.optJSONObject(i) ?: continue
            toPlaylistMediaItem(entry, i)?.let { out += it }
        }
        return out
    }

    private fun singleVideoAsItemList(video: JSONObject, pageUrlFallback: String): List<PlaylistMediaItem> {
        val item =
            toPlaylistMediaItem(video, 0)
                ?: run {
                    val urlGuess = normalizeMediaPageUrlObj(video, pageUrlFallback) ?: pageUrlFallback
                    val idForKey = video.optString("id", "")
                    PlaylistMediaItem(
                        stableId = "${idForKey}_${urlGuess.hashCode()}",
                        title = video.optString("title", "").takeIf { it.isNotBlank() } ?: urlGuess,
                        pageUrl = urlGuess,
                        thumbnail = pickThumbnailObj(video),
                        durationSec = optDurationSeconds(video),
                    )
                }
        return listOf(item)
    }

    private fun optDurationSeconds(o: JSONObject): Long? {
        if (!o.has("duration") || o.isNull("duration")) return null
        val d = o.optDouble("duration", 0.0)
        if (d < 1.0) return null
        return d.toLong()
    }

    private fun toPlaylistMediaItem(o: JSONObject, fallbackOrdinal: Int): PlaylistMediaItem? {
        val avail = o.optString("availability", "")
        if (avail == "private" || avail == "subscriber_only") return null

        val id = o.optString("id", "")
        val rawTitle = o.optString("title", "").takeIf { it.isNotBlank() }
        val normalizedUrl =
            normalizeMediaPageUrlObj(o, "")
                ?: if (looksLikeYoutubeId(id)) {
                    "https://www.youtube.com/watch?v=$id"
                } else {
                    id.takeIf { it.startsWith("http://") || it.startsWith("https://") }.orEmpty()
                }

        if (normalizedUrl.isBlank()) return null

        val title = rawTitle ?: id.ifBlank { "Элемент ${fallbackOrdinal + 1}" }
        val stableId = "${id}_${normalizedUrl}_${title}".hashCode().toString()
        return PlaylistMediaItem(
            stableId = stableId,
            title = title,
            pageUrl = normalizedUrl,
            thumbnail = pickThumbnailObj(o)
                ?: id.takeIf { looksLikeYoutubeId(it) }?.let { "https://i.ytimg.com/vi/$it/mqdefault.jpg" },
            durationSec = optDurationSeconds(o),
        )
    }

    private fun looksLikeYoutubeId(id: String): Boolean =
        id.length in 10..13 && id.all { it.isLetterOrDigit() || it == '-' || it == '_' }

    private fun normalizeMediaPageUrlObj(o: JSONObject, fallback: String): String? {
        o.optString("webpage_url").takeIf { it.startsWith("http") }?.let { return it }
        o.optString("original_url").takeIf { it.startsWith("http") }?.let { return it }

        val u = o.optString("url", "")
        if (u.startsWith("http")) return u
        if (u.startsWith("vk:")) {
            val vkId = u.removePrefix("vk:").trim()
            if (vkId.isNotBlank()) return "https://vk.com/video$vkId"
        }

        val id = o.optString("id", "")
        val ie = o.optString("ie_key", "").lowercase()
        if ("vk" in ie && id.matches(Regex("""-?\d+_\d+"""))) {
            return "https://vk.com/video$id"
        }
        val explicitHost =
            o.optString("url_host").takeIf { it.startsWith("http") }.orEmpty()
        val host = explicitHost.takeIf { it.isNotBlank() } ?: inferHostFromIe(ie).orEmpty()

        if (host.isNotBlank() && id.isNotBlank() &&
            ("youtube" in host || "youtu.be" in host || "youtube" in ie)
        ) {
            return "https://www.youtube.com/watch?v=$id"
        }
        if (host.isNotBlank() && ("/watch" in u || u.startsWith("watch"))) {
            return host.trimEnd('/') + if (u.startsWith("/")) u else "/$u"
        }
        if (looksLikeYoutubeId(id)) {
            return "https://www.youtube.com/watch?v=$id"
        }
        return fallback.trim().takeIf { it.startsWith("http") }
    }

    private fun inferHostFromIe(ie: String): String? = when {
        "youtube" in ie -> "https://www.youtube.com"
        "vk" in ie -> "https://vk.com"
        else -> null
    }

    private fun pickThumbnailObj(o: JSONObject): String? {
        o.optString("thumbnail").takeIf { it.startsWith("http") }?.let { return it }
        val thumbs = o.optJSONArray("thumbnails") ?: return null
        if (thumbs.length() == 0) return null
        val last = thumbs.optJSONObject(thumbs.length() - 1)
        return last?.optString("url")?.takeIf { it.startsWith("http") }
    }

    /**
     * Останавливает работающий процесс yt-dlp по его [processId] — так делаются пауза и отмена.
     * Недокачанный файл остаётся на диске, повторный запуск продолжит его с того же места.
     */
    fun cancelProcess(processId: String): Boolean =
        runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }.getOrDefault(false)

    suspend fun download(
        url: String,
        audioOnly: Boolean = false,
        videoQuality: Int = 720,
        skipIfFileExists: Boolean = true,
        /** Метка процесса: по ней [cancelProcess] ставит эту загрузку на паузу. */
        processId: String? = null,
        onProgress: (Float, Long) -> Unit = { _, _ -> },
        onTotalBytes: (Long) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Bible",
        )
        dir.mkdirs()

        val normalizedUrl = normalizeInputUrl(url)

        fun buildRequest(strategy: String?, forceIpv4: Boolean, simpleFormat: Boolean): YoutubeDLRequest {
            val request = YoutubeDLRequest(normalizedUrl)
            request.addYoutubeClient(normalizedUrl, strategy)
            request.addOption("-o", dir.absolutePath + "/%(title).100s.%(ext)s")
            if (skipIfFileExists) {
                request.addOption("--no-overwrites")
            }
            request.addOption("--no-mtime")
            request.addOption("--no-check-certificates")
            request.addOption("--no-warnings")
            request.addOption("--no-playlist")
            if (forceIpv4 || !isYouTubeUrl(normalizedUrl)) {
                request.addOption("--force-ipv4")
            }
            if (isVkUrl(normalizedUrl)) {
                request.addOption("--user-agent", DESKTOP_USER_AGENT)
            }
            request.addOption("--socket-timeout", "30")
            request.addOption("--retries", "10")
            request.addOption("--fragment-retries", "10")
            request.addOption("--extractor-retries", "3")
            request.addOption("--retry-sleep", "3")
            // Докачиваем прерванный файл вместо повторного скачивания с нуля — нужно для паузы.
            request.addOption("--continue")
            if (audioOnly) {
                val format = if (simpleFormat) {
                    YoutubeDownloadSupport.fallbackAudioFormatSelector()
                } else {
                    YoutubeDownloadSupport.audioFormatSelector()
                }
                request.addOption("-f", format)
                request.addOption("-x")
                request.addOption("--audio-format", "mp3")
                request.addOption("--audio-quality", "0")
            } else {
                val q = videoQuality
                val format = if (simpleFormat) {
                    YoutubeDownloadSupport.fallbackVideoFormatSelector()
                } else {
                    YoutubeDownloadSupport.videoFormatSelector(q)
                }
                request.addOption("-f", format)
                request.addOption("-S", "res:$q,ext:mp4:m4a")
                request.addOption("--merge-output-format", "mp4")
            }
            return request
        }

        val strategies = if (isYouTubeUrl(normalizedUrl)) YoutubeClientStrategies else listOf(null)
        var attempt: com.yausername.youtubedl_android.YoutubeDLResponse? = null
        var lastError: Throwable? = null
        loop@ for (simpleFormat in listOf(false, true)) {
            if (simpleFormat && !isYouTubeUrl(normalizedUrl)) break
            for (strategy in strategies) {
                for ((attemptNo, forceIpv4) in listOf(false, true, true, true, true).withIndex()) {
                    if (attemptNo > 1) Thread.sleep(attemptNo * 8_000L)
                    Log.d(
                        TAG,
                        "yt-dlp: $normalizedUrl (raw=$url) audioOnly=$audioOnly q=$videoQuality " +
                            "client=$strategy ipv4=$forceIpv4 simple=$simpleFormat",
                    )
                    try {
                        attempt = YoutubeDL.getInstance().execute(
                            buildRequest(strategy, forceIpv4, simpleFormat),
                            processId,
                        ) { progress, etaInSeconds, line ->
                            try {
                                onProgress(progress, etaInSeconds)
                                val total = MediaDownloadSize.totalBytesFromYtDlp(line?.toString())
                                if (total > 0L) onTotalBytes(total)
                            } catch (t: Throwable) {
                                Log.w(TAG, "onProgress error: ${t.message}")
                            }
                        }
                        break@loop
                    } catch (e: InterruptedException) {
                        throw RuntimeException("Скачивание прервано", e)
                    } catch (e: YoutubeDL.CanceledException) {
                        throw RuntimeException("Скачивание прервано", e)
                    } catch (e: Throwable) {
                        Log.w(TAG, "yt-dlp attempt failed: ${e.message?.take(300)}")
                        lastError = e
                        val msg = e.message.orEmpty()
                        when {
                            isNetworkGlitch(msg) -> continue
                            isYouTubeUrl(normalizedUrl) -> {
                                val ctx = appContext
                                if (ctx != null && !retriedAfterUpdate) {
                                    retriedAfterUpdate = true
                                    runCatching { updateYtDlp(ctx) }
                                    continue
                                }
                                break
                            }
                            isClientProblem(msg) -> {
                                val ctx = appContext
                                if (ctx != null && !retriedAfterUpdate) {
                                    retriedAfterUpdate = true
                                    runCatching { updateYtDlp(ctx) }
                                    continue
                                }
                                break
                            }
                            else -> break@loop
                        }
                    }
                }
            }
        }
        val response = attempt ?: throw RuntimeException(lastError?.message ?: "Ошибка yt-dlp", lastError)
        Log.d(TAG, "yt-dlp finished. exitCode=${response.exitCode} outLen=${response.out.length}")

        val outputLine = response.out
            .lineSequence()
            .lastOrNull { it.contains("[download]") && it.contains("Destination:") }

        val downloadedFile = outputLine
            ?.substringAfter("Destination:")
            ?.trim()
            ?.let { File(it) }
            ?.takeIf { it.exists() }

        if (downloadedFile != null) return@withContext downloadedFile

        val mergedLine = response.out
            .lineSequence()
            .lastOrNull { it.contains("[Merger]") || it.contains("[ExtractAudio]") }

        val mergedFile = mergedLine
            ?.substringAfter("Merging formats into \"")
            ?.substringBefore("\"")
            ?.let { File(it) }
            ?.takeIf { it.exists() }
            ?: mergedLine
                ?.substringAfter("Destination: ")
                ?.trim()
                ?.let { File(it) }
                ?.takeIf { it.exists() }

        if (mergedFile != null) return@withContext mergedFile

        val newest = dir.listFiles()
            ?.filter { it.isFile }
            ?.maxByOrNull { it.lastModified() }

        newest ?: throw RuntimeException("Файл не найден после скачивания. Лог:\n${response.out}")
    }

    /** Человеческий текст вместо технического вывода yt-dlp. */
    fun userMessage(msg: String): String = when {
        "No address associated with hostname" in msg ||
            "Unable to resolve host" in msg || "DNS" in msg.uppercase() ||
            "Network is unreachable" in msg || "Connection refused" in msg ->
            "Пожалуйста, подключитесь к сети Интернет"
        "Requested format is not available" in msg ->
            "YouTube не отдал этот ролик ни в одном формате. Обновите yt-dlp (↻) и повторите — или выберите «Аудио»."
        "UNEXPECTED_EOF" in msg || "EOF occurred" in msg || "timed out" in msg.lowercase() ||
            "handshake" in msg.lowercase() ->
            "Связь с YouTube постоянно обрывается — похоже, сеть замедляет YouTube. Нажмите «Повторить ошибки» позже, " +
                "попробуйте другую сеть (Wi\u2011Fi / мобильный интернет) или включите VPN."
        "HTTP Error 403" in msg ->
            "YouTube отклонил ссылку на файл (403). Нажмите ↻, обновите yt-dlp и повторите."
        "HTTP Error 404" in msg ->
            "Видео не найдено (404). Проверьте ссылку."
        "is not a valid URL" in msg || "Unsupported URL" in msg ->
            "Неподдерживаемая ссылка."
        "Unable to extract" in msg || "please report this issue" in msg ->
            "Эта платформа временно не поддерживается.\nНажмите ↻ для обновления yt-dlp."
        "yt-dlp -U" in msg ->
            "Требуется обновление. Нажмите ↻ в правом верхнем углу."
        "not a bot" in msg.lowercase() || "sign in to confirm" in msg.lowercase() ->
            "YouTube запросил проверку (бот). Нажмите ↻ и обновите yt-dlp, затем повторите. " +
                "Если снова ошибка — попробуйте позже или другую сеть (Wi\u2011Fi / мобильный интернет)."
        else -> msg
    }

    fun detectPlatform(url: String): String {
        val lower = url.lowercase()
        return when {
            YoutubeDownloadSupport.isYouTubeUrl(url) -> "YouTube"
            "rutube.ru" in lower -> "Rutube"
            "vk.com/video" in lower || "vkvideo" in lower || "vk.com/clip" in lower -> "VK Video"
            "dailymotion" in lower -> "Dailymotion"
            "vimeo.com" in lower -> "Vimeo"
            "tiktok.com" in lower -> "TikTok"
            "instagram.com" in lower -> "Instagram"
            "twitter.com" in lower || "x.com" in lower -> "X (Twitter)"
            "ok.ru" in lower -> "Одноклассники"
            "dzen.ru" in lower || "zen.yandex" in lower -> "Дзен"
            "soundcloud.com" in lower -> "SoundCloud"
            else -> "Медиа"
        }
    }
}
