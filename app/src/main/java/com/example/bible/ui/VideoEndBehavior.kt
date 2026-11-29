package com.example.bible.ui

import android.content.Context

/** Что делать, когда ролик доиграл до конца. Выбор хранится отдельно от общих настроек. */
internal enum class VideoEndAction(val id: String) {
    /** Остановиться на последнем кадре и показать кнопку повтора. */
    StopAndReplay("stop"),

    /** Сразу запустить этот же ролик с начала. */
    Repeat("repeat"),

    /** Перейти к следующему в плейлисте. Если следующего нет — показать повтор. */
    PlayNext("next"),
    ;

    companion object {
        fun fromId(id: String?): VideoEndAction =
            entries.find { it.id == id } ?: StopAndReplay
    }
}

internal enum class VideoEndStep {
    ShowReplay,
    Restart,
    PlayNext,
}

/** Решение на конце ролика. У плейлиста без следующего пункта повтор всё равно показывается. */
internal fun resolveVideoEnd(action: VideoEndAction, hasNext: Boolean): VideoEndStep =
    when (action) {
        VideoEndAction.StopAndReplay -> VideoEndStep.ShowReplay
        VideoEndAction.Repeat -> VideoEndStep.Restart
        VideoEndAction.PlayNext -> if (hasNext) VideoEndStep.PlayNext else VideoEndStep.ShowReplay
    }

internal fun clampVideoPlaybackSpeed(speed: Float): Float = speed.coerceIn(0.5f, 2f)

/**
 * Свои настройки плеера, не общий DataStore приложения:
 * соседние правки хранения данных этот файл не затрагивают.
 */
internal object VideoPlayerSettingsStore {
    private const val FILE = "bible_video_player"
    private const val KEY_END = "end_action"
    private const val KEY_SPEED = "speed"

    fun read(context: Context): Pair<VideoEndAction, Float> {
        val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val action = VideoEndAction.fromId(prefs.getString(KEY_END, null))
        val speed = clampVideoPlaybackSpeed(prefs.getFloat(KEY_SPEED, 1f))
        return action to speed
    }

    fun saveEndAction(context: Context, action: VideoEndAction) {
        context.applicationContext
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_END, action.id)
            .apply()
    }

    fun saveSpeed(context: Context, speed: Float) {
        context.applicationContext
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_SPEED, clampVideoPlaybackSpeed(speed))
            .apply()
    }
}
