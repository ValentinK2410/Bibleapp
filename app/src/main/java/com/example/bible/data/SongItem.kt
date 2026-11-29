package com.example.bible.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Метка времени для строки текста песни (индекс строки после [String.split] по `\n`).
 */
data class SongLyricCue(
    val timeMs: Long,
    val lineIndex: Int,
    /** Путь фонограммы. Пустая строка — старые метки, они относятся к первой дорожке. */
    val audioPath: String = "",
)

data class SongItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val artist: String = "",
    val lyrics: String = "",
    /** Локальные аудиофайлы (несколько дорожек — выбор при воспроизведении). */
    val audioPaths: List<String> = emptyList(),
    /** Подписи дорожек (параллельно [audioPaths]; при импорте/экспорте сохраняют названия). */
    val audioLabels: List<String> = emptyList(),
    /** Прямые URL дорожек с сайта (fonki / holychords), параллельно [audioPaths]. */
    val audioSourceUrls: List<String> = emptyList(),
    val videoPath: String? = null,
    val sourceUrl: String? = null,
    val tags: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    /** Таймкоды строк. У каждой фонограммы свой набор; старые метки без пути — у первой дорожки. */
    val lyricCues: List<SongLyricCue> = emptyList(),
) {
    /** Первая дорожка (совместимость со старым полем `audio`). */
    val audioPath: String? get() = audioPaths.firstOrNull()

    fun hasLyricSync(): Boolean = lyricCues.isNotEmpty() && audioPaths.isNotEmpty()

    /** Название дорожки для UI: [audioLabels] или имя файла без расширения. */
    fun displayAudioLabel(index: Int): String {
        audioLabels.getOrNull(index)?.takeIf { it.isNotBlank() }?.let { return it }
        val path = audioPaths.getOrNull(index) ?: return ""
        val file = File(path)
        return file.nameWithoutExtension.ifBlank { file.name }
    }
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("artist", artist)
        put("lyrics", lyrics)
        when {
            audioPaths.isEmpty() -> {}
            audioPaths.size == 1 -> put("audio", audioPaths[0])
            else -> {
                put("audios", JSONArray().apply { audioPaths.forEach { put(it) } })
                put("audio", audioPaths[0])
            }
        }
        if (audioLabels.isNotEmpty()) {
            put("audioLabels", JSONArray().apply { audioLabels.forEach { put(it) } })
        }
        if (audioSourceUrls.isNotEmpty()) {
            put("audioSourceUrls", JSONArray().apply { audioSourceUrls.forEach { put(it) } })
        }
        if (videoPath != null) put("video", videoPath)
        if (sourceUrl != null) put("url", sourceUrl)
        if (tags.isNotEmpty()) {
            put("tags", JSONArray().apply { tags.forEach { put(it) } })
        }
        if (lyricCues.isNotEmpty()) {
            put(
                "lyricCues",
                JSONArray().apply {
                    lyricCues.forEach { c ->
                        put(
                            JSONObject().apply {
                                put("t", c.timeMs)
                                put("i", c.lineIndex)
                                if (c.audioPath.isNotBlank()) put("a", c.audioPath)
                            },
                        )
                    }
                },
            )
        }
        put("ca", createdAt)
    }

    companion object {
        fun fromJson(j: JSONObject): SongItem = SongItem(
            id = j.optString("id").ifBlank { UUID.randomUUID().toString() },
            title = j.optString("title", ""),
            artist = j.optString("artist", ""),
            lyrics = j.optString("lyrics", ""),
            audioPaths = run {
                val paths = linkedSetOf<String>()
                val audios = j.optJSONArray("audios")
                if (audios != null) {
                    for (i in 0 until audios.length()) {
                        audios.optString(i)?.takeIf { it.isNotBlank() }?.let { paths.add(it) }
                    }
                }
                if (j.has("audio")) {
                    j.optString("audio").takeIf { it.isNotBlank() }?.let { paths.add(it) }
                }
                paths.toList()
            },
            audioLabels = j.optJSONArray("audioLabels")?.let { arr ->
                (0 until arr.length()).map { arr.optString(it, "") }
            } ?: emptyList(),
            audioSourceUrls = j.optJSONArray("audioSourceUrls")?.let { arr ->
                (0 until arr.length()).map { arr.optString(it, "") }
            } ?: emptyList(),
            videoPath = j.optString("video").takeIf { it.isNotBlank() },
            sourceUrl = j.optString("url").takeIf { it.isNotBlank() },
            tags = j.optJSONArray("tags")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { tag -> tag.isNotBlank() } }
            } ?: emptyList(),
            createdAt = j.optLong("ca", 0L),
            lyricCues = j.optJSONArray("lyricCues")?.let { arr ->
                (0 until arr.length()).mapNotNull { idx ->
                    val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                    runCatching {
                        SongLyricCue(
                            timeMs = o.flexLong("t", "timeMs"),
                            lineIndex = o.flexInt("i", "lineIndex"),
                            audioPath = o.optString("a", ""),
                        )
                    }.getOrNull()
                }
            } ?: emptyList(),
        )

        fun parseListResult(json: String): List<SongItem>? =
            StoredJson.parseObjectArray(json, "songs", "items") { obj ->
                runCatching { fromJson(obj) }.getOrNull()?.takeIf { it.id.isNotBlank() }
            }

        fun parseList(json: String): List<SongItem> = parseListResult(json).orEmpty()

        fun toJsonArray(list: List<SongItem>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }
    }
}
