package com.example.bible.data

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Состояние короткого прослушивания стиха в листе копирования переводов. */
data class VerseSheetAudioState(
    val translation: TranslationId? = null,
    val verse: Int = 0,
    val narratorId: String = "",
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val usedTimemarks: Boolean = true,
    val error: String? = null,
)

/**
 * Прослушивание одного стиха выбранного перевода внутри листа копирования.
 * Берёт скачанный файл, иначе поток с запасными адресами и заголовками [BibleAudio].
 */
object BibleAudioVerseSheetPlayer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var generation = 0
    private var stopAtMs: Int? = null
    private var pendingCues: List<TimemarkCue> = emptyList()
    private var pendingVerse: Int = 0

    private val _state = MutableStateFlow(VerseSheetAudioState())
    val state: StateFlow<VerseSheetAudioState> = _state.asStateFlow()

    private val stopPollRunnable = object : Runnable {
        override fun run() {
            val stop = stopAtMs ?: return
            val mp = player ?: return
            try {
                if (mp.isPlaying && mp.currentPosition >= stop - 80) {
                    stop()
                    return
                }
            } catch (_: Exception) {
            }
            if (player != null && stopAtMs != null) {
                mainHandler.postDelayed(this, 120)
            }
        }
    }

    fun isActive(translation: TranslationId, verse: Int, narratorId: String): Boolean {
        val st = _state.value
        return (st.isPlaying || st.isLoading) &&
            st.translation == translation &&
            st.verse == verse &&
            st.narratorId == narratorId
    }

    fun play(
        context: Context,
        translation: TranslationId,
        narrator: AudioNarrator,
        bookId: String,
        chapter: Int,
        verse: Int,
        cues: List<TimemarkCue>,
        onError: (String) -> Unit,
    ) {
        stop()
        BibleAudioPreviewPlayer.stop()
        BibleAudioPlayer.stopForNavigation()

        val app = context.applicationContext
        val token = generation
        pendingCues = cues
        pendingVerse = verse
        val previewWindow = verseCopyAudioWindow(cues, verse)
        _state.value = VerseSheetAudioState(
            translation = translation,
            verse = verse,
            narratorId = narrator.id,
            isLoading = true,
            usedTimemarks = previewWindow.usedTimemarks,
        )

        val local = localAudioFile(app, narrator.id, bookId, chapter)
        val bundled = if (local.exists() && local.length() > 1024) {
            null
        } else {
            openBundledBibleChapterAudio(app, narrator.id, bookId, chapter)
        }
        val remoteUrls = when {
            local.exists() && local.length() > 1024 -> emptyList()
            bundled != null -> emptyList()
            else -> chapterAudioUrlCandidates(narrator, bookId, chapter)
        }

        if ((!local.exists() || local.length() <= 1024) && bundled == null && remoteUrls.isEmpty()) {
            fail(token, "Озвучка недоступна", onError)
            return
        }

        fun startRemote(urlIndex: Int) {
            if (token != generation) return
            val remoteUrl = remoteUrls.getOrNull(urlIndex)
            if (remoteUrl == null) {
                fail(token, "Не удалось воспроизвести озвучку", onError)
                return
            }
            try {
                val mp = MediaPlayer()
                player = mp
                mp.setBibleAudioRemoteDataSource(app, remoteUrl)
                bindPlayer(mp, token, onError) {
                    if (urlIndex + 1 < remoteUrls.size) {
                        startRemote(urlIndex + 1)
                    } else {
                        fail(token, "Не удалось воспроизвести озвучку", onError)
                    }
                }
                mp.prepareAsync()
            } catch (e: Exception) {
                releasePlayer()
                if (urlIndex + 1 < remoteUrls.size) {
                    startRemote(urlIndex + 1)
                } else {
                    fail(token, e.message ?: "Ошибка воспроизведения", onError)
                }
            }
        }

        if (remoteUrls.isNotEmpty()) {
            startRemote(0)
            return
        }

        try {
            val mp = MediaPlayer()
            player = mp
            when {
                local.exists() && local.length() > 1024 -> mp.setDataSource(local.absolutePath)
                bundled != null -> bundled.use {
                    mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
            }
            bindPlayer(mp, token, onError) {
                fail(token, "Не удалось воспроизвести озвучку", onError)
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            fail(token, e.message ?: "Ошибка воспроизведения", onError)
        }
    }

    fun stop() {
        generation++
        mainHandler.removeCallbacks(stopPollRunnable)
        stopAtMs = null
        pendingCues = emptyList()
        pendingVerse = 0
        releasePlayer()
        _state.value = VerseSheetAudioState()
    }

    private fun bindPlayer(
        mp: MediaPlayer,
        token: Int,
        onError: (String) -> Unit,
        onFail: () -> Unit,
    ) {
        mp.setOnPreparedListener { prepared ->
            if (token != generation || player !== prepared) return@setOnPreparedListener
            try {
                val duration = prepared.duration.coerceAtLeast(0)
                val window = verseCopyAudioWindow(pendingCues, pendingVerse, duration)
                val start = (window.startMs ?: 0).coerceIn(0, duration.coerceAtLeast(0))
                if (start > 0) prepared.seekTo(start)
                stopAtMs = window.stopMs?.takeIf { window.usedTimemarks && it > start }
                prepared.start()
                _state.value = _state.value.copy(
                    isLoading = false,
                    isPlaying = true,
                    usedTimemarks = window.usedTimemarks,
                    error = null,
                )
                if (stopAtMs != null) {
                    mainHandler.removeCallbacks(stopPollRunnable)
                    mainHandler.post(stopPollRunnable)
                }
            } catch (e: Exception) {
                fail(token, e.message ?: "Ошибка воспроизведения", onError)
            }
        }
        mp.setOnCompletionListener {
            if (token != generation) return@setOnCompletionListener
            stop()
        }
        mp.setOnErrorListener { _, _, _ ->
            if (token != generation) return@setOnErrorListener true
            releasePlayer()
            onFail()
            true
        }
    }

    private fun fail(token: Int, message: String, onError: (String) -> Unit) {
        if (token != generation) return
        stop()
        _state.value = VerseSheetAudioState(error = message)
        onError(message)
    }

    private fun releasePlayer() {
        try {
            player?.stop()
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }
}
