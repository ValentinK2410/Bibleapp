package com.example.bible.data

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Правила скачивания YouTube: канонический адрес ролика, запасные клиенты плеера
 * и ошибки, после которых имеет смысл сменить клиент или обновить yt-dlp.
 *
 * Набор клиентов совпадает с тем, что yt-dlp реально умеет в конце 2026 года.
 * Старые `tv`, `web_safari`, `android` и `android_vr` больше не отдают рабочие ссылки.
 */
internal object YoutubeDownloadSupport {

    /** yt-dlp 2026.12.06 сменил клиенты по умолчанию и разбор player JS. */
    const val MIN_YTDLP_DAY = "2026.12.06"

    const val NIGHTLY_BINARY_URL =
        "https://github.com/yt-dlp/yt-dlp-nightly-builds/releases/latest/download/yt-dlp"
    const val STABLE_BINARY_URL =
        "https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp"

    /**
     * Сначала выбор самого yt-dlp, затем клиенты, которые ещё отдают HTTPS-форматы.
     * `ios_producer` нужен для роликов «для детей»: `visionos` отвечает на них UNPLAYABLE.
     */
    val clientStrategies: List<String?> = listOf(
        null,
        "youtube:player_client=default,web_embedded,mweb",
        "youtube:player_client=tv_samsung,visionos,ios_producer",
        "youtube:player_client=web_embedded,mweb,tv_simply",
        "youtube:player_client=ios_producer",
        "youtube:player_client=tv_simply,visionos",
    )

    private val videoIdRegex = Regex("""^[0-9A-Za-z_-]{11}$""")
    private val pathIdRegex = Regex(
        """/(?:shorts|live|embed|v|e)/([0-9A-Za-z_-]{11})(?:[/?#]|$)""",
        RegexOption.IGNORE_CASE,
    )
    private val watchIdRegex = Regex(
        """(?:^|[?&/])(?:v|vi)=([0-9A-Za-z_-]{11})(?:[&#]|$)""",
        RegexOption.IGNORE_CASE,
    )

    fun isYouTubeUrl(url: String): Boolean {
        val host = hostOf(url) ?: return fallbackHostHint(url)
        return host == "youtu.be" ||
            host == "youtube.com" ||
            host.endsWith(".youtube.com") ||
            host == "youtube-nocookie.com" ||
            host.endsWith(".youtube-nocookie.com") ||
            host == "youtubekids.com" ||
            host.endsWith(".youtubekids.com")
    }

    fun isPlaylistUrl(url: String): Boolean {
        if (!isYouTubeUrl(url)) return false
        val lower = url.trim().lowercase()
        if ("/playlist" in lower) return true
        return "list=" in lower && extractVideoId(url) == null
    }

    /**
     * Shorts, live, embed, youtu.be, music.youtube.com и nocookie приводятся к
     * `https://www.youtube.com/watch?v=…`. Плейлист без ролика не трогаем.
     */
    fun normalizeUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (!isYouTubeUrl(trimmed)) return trimmed
        if (isPlaylistUrl(trimmed)) return trimmed
        val id = extractVideoId(trimmed) ?: return trimmed
        return "https://www.youtube.com/watch?v=$id"
    }

    fun extractVideoId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val decoded = decodeQuietly(trimmed)
        videoIdFromParsed(decoded)?.let { return it }
        pathIdRegex.find(decoded)?.groupValues?.get(1)?.let { return it }
        watchIdRegex.find(decoded)?.groupValues?.get(1)?.let { return it }
        val nested = nestedWatchUrl(decoded)
        if (nested != null && nested != decoded) {
            return extractVideoId(nested)
        }
        return null
    }

    fun videoFormatSelector(quality: Int): String {
        val q = quality.coerceAtLeast(144)
        return "bv*[height<=$q]+ba/b[height<=$q]/bv*+ba/b/b"
    }

    fun fallbackVideoFormatSelector(): String = "b/bv*+ba/best"

    fun audioFormatSelector(): String = "ba/b/bestaudio/best"

    fun fallbackAudioFormatSelector(): String = "b/bestaudio/best"

    fun isNetworkGlitch(msg: String): Boolean {
        val m = msg.lowercase()
        return "unexpected_eof" in m || "eof occurred" in m || "ssl" in m ||
            "timed out" in m || "connection reset" in m || "remote end closed" in m ||
            "incompleteread" in m || "broken pipe" in m
    }

    /** Ошибка, при которой стоит сменить клиент YouTube или обновить yt-dlp. */
    fun isRetryableError(msg: String): Boolean {
        val m = msg.lowercase()
        if (m.isBlank()) return true
        return "requested format is not available" in m ||
            "sign in to confirm" in m ||
            "not a bot" in m ||
            "unable to extract" in m ||
            "failed to extract any player response" in m ||
            "http error 403" in m ||
            "http error 429" in m ||
            "po token" in m ||
            "only images are available" in m ||
            "no video formats found" in m ||
            "unable to download api page" in m ||
            "page needs to be reloaded" in m ||
            "nsig" in m ||
            "n challenge" in m ||
            "signature" in m && "extract" in m ||
            "sabr" in m ||
            "javascript" in m && ("runtime" in m || "challenge" in m) ||
            "login_required" in m ||
            "confirm your age" in m ||
            "unsupported url" in m ||
            "is not a valid url" in m ||
            ("this video is not available" in m && "playlist" !in m) ||
            "player response" in m ||
            "challenge solving failed" in m
    }

    fun isYtDlpTooOld(version: String?): Boolean {
        val day = version?.trim()?.take(10).orEmpty()
        if (day.length < 10) return true
        return day < MIN_YTDLP_DAY
    }

    fun looksLikeYtDlpBinary(header: ByteArray, size: Long): Boolean {
        if (size < 500_000L || header.isEmpty()) return false
        val textStart = header.decodeToString()
        return textStart.startsWith("#!") ||
            (header.size >= 2 && header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte())
    }

    private fun videoIdFromParsed(url: String): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return null
        if (host == "youtu.be") {
            val id = uri.path.orEmpty().trim('/').substringBefore('/')
            return id.takeIf { videoIdRegex.matches(it) }
        }
        val queryId = queryParam(uri.rawQuery, "v")
        if (queryId != null && videoIdRegex.matches(queryId)) return queryId
        val path = uri.path.orEmpty()
        pathIdRegex.find(path)?.groupValues?.get(1)?.let { return it }
        return null
    }

    private fun nestedWatchUrl(url: String): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val nested = queryParam(uri.rawQuery, "u") ?: queryParam(uri.rawQuery, "q") ?: return null
        val decoded = decodeQuietly(nested)
        return when {
            decoded.startsWith("http://") || decoded.startsWith("https://") -> decoded
            decoded.startsWith("/watch") -> "https://www.youtube.com$decoded"
            decoded.startsWith("watch?") -> "https://www.youtube.com/$decoded"
            else -> decoded.takeIf { isYouTubeUrl(it) || it.startsWith("/watch") }
        }
    }

    private fun queryParam(rawQuery: String?, name: String): String? {
        if (rawQuery.isNullOrBlank()) return null
        for (part in rawQuery.split('&')) {
            val key = part.substringBefore('=')
            if (!key.equals(name, ignoreCase = true)) continue
            val value = part.substringAfter('=', missingDelimiterValue = "")
            return decodeQuietly(value).takeIf { it.isNotBlank() }
        }
        return null
    }

    private fun hostOf(url: String): String? {
        val trimmed = url.trim()
        val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
        return runCatching { URI(withScheme).host?.lowercase()?.removePrefix("www.") }.getOrNull()
    }

    private fun fallbackHostHint(url: String): Boolean {
        val l = url.lowercase()
        return "youtube.com" in l || "youtu.be" in l ||
            "youtube-nocookie.com" in l || "youtubekids.com" in l
    }

    private fun decodeQuietly(value: String): String =
        runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)
}
