package com.example.bible.data.db

import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream

/**
 * Имена файлов книг в assets и канонические id.
 * AAPT2 при сборке распаковывает `.json.gz` и снимает суффикс `.gz`.
 */
object BibleAssetBooks {
    private val BOOK_ID_ALIASES = mapOf(
        "1samasuel" to "1_samuel",
        "2samasuel" to "2_samuel",
        "songofsolomon" to "song_of_solomon",
        "songofsongs" to "song_of_solomon",
    )

    fun isBookAssetFileName(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".json") || lower.endsWith(".json.gz")
    }

    fun bookIdFromAssetFileName(name: String): String? {
        if (!isBookAssetFileName(name)) return null
        val withoutGz = if (name.endsWith(".gz", ignoreCase = true)) {
            name.dropLast(3)
        } else {
            name
        }
        val stem = withoutGz.removeSuffix(".json").removeSuffix(".JSON")
        if (stem.isBlank() || stem == withoutGz) return null
        return canonicalBibleBookId(stem)
    }

    fun canonicalBibleBookId(raw: String): String {
        val id = raw.trim()
        BOOK_ID_ALIASES[id]?.let { return it }
        BOOK_ID_ALIASES[id.lowercase()]?.let { return it }
        if (id.length >= 2 && id[0] in '1'..'3' && id[1] != '_' && id[1].isLetter()) {
            return "${id[0]}_${id.substring(1)}"
        }
        return id
    }

    fun decodeAssetText(bytes: ByteArray): String {
        if (bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()) {
            return GZIPInputStream(ByteArrayInputStream(bytes)).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        return String(bytes, Charsets.UTF_8)
    }

    fun candidateAssetNames(bookId: String): List<String> {
        val canon = canonicalBibleBookId(bookId)
        val names = LinkedHashSet<String>()
        names += "$canon.json"
        names += "$canon.json.gz"
        if (canon != bookId) {
            names += "$bookId.json"
            names += "$bookId.json.gz"
        }
        return names.toList()
    }
}
