package com.example.bible.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Разбор JSON пользовательских данных.
 * Пустой документ — нормальный результат. Непрочитанный документ — null: его нельзя заменять пустым.
 */
object StoredJson {
    fun hasPayload(raw: String?): Boolean {
        val text = raw?.trim().orEmpty()
        if (text.length <= 2) return false
        if (text == "[]" || text == "{}") return false
        val start = text.first()
        val end = text.last()
        return (start == '[' && end == ']') || (start == '{' && end == '}')
    }

    /**
     * Массив объектов или объект с массивом по одному из [wrappedKeys].
     * null — текст непустой, но это не тот JSON: запись поверх него сотрёт данные.
     * Битая запись внутри массива пропускается, остальные остаются.
     */
    fun <T> parseObjectArray(
        json: String,
        vararg wrappedKeys: String,
        item: (JSONObject) -> T?,
    ): List<T>? {
        val text = json.trim()
        if (text.isEmpty() || text == "[]") return emptyList()
        val array = try {
            when {
                text.startsWith("[") -> JSONArray(text)
                text.startsWith("{") -> {
                    val obj = JSONObject(text)
                    var found: JSONArray? = null
                    for (key in wrappedKeys) {
                        found = obj.optJSONArray(key)
                        if (found != null) break
                    }
                    found ?: return null
                }
                else -> return null
            }
        } catch (_: Exception) {
            return null
        }
        return buildList {
            for (index in 0 until array.length()) {
                val obj = array.optJSONObject(index) ?: continue
                val parsed = try {
                    item(obj)
                } catch (_: Exception) {
                    null
                } ?: continue
                add(parsed)
            }
        }
    }
}

internal fun JSONObject.flexString(vararg keys: String): String {
    for (key in keys) {
        if (!has(key) || isNull(key)) continue
        val text = when (val value = opt(key)) {
            is String -> value
            is Number, is Boolean -> value.toString()
            else -> continue
        }
        if (text.isNotEmpty()) return text
    }
    return ""
}

internal fun JSONObject.flexInt(vararg keys: String): Int {
    for (key in keys) {
        if (!has(key) || isNull(key)) continue
        when (val value = opt(key)) {
            is Number -> return value.toInt()
            is String -> value.toIntOrNull()?.let { return it }
        }
    }
    return 0
}

internal fun JSONObject.flexLong(vararg keys: String): Long {
    for (key in keys) {
        if (!has(key) || isNull(key)) continue
        when (val value = opt(key)) {
            is Number -> return value.toLong()
            is String -> value.toLongOrNull()?.let { return it }
        }
    }
    return 0L
}
