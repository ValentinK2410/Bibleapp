package com.example.bible.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.SurfaceTexture
import android.media.AudioManager
import android.os.SystemClock
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.bible.data.BibleUserVideo
import com.example.bible.data.VideoThought
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.res.stringResource
import com.example.bible.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.roundToInt

private val VIDEO_SPEED_PRESETS =
    floatArrayOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

/** Цвет просмотренной части шкалы: яркий на любом кадре, как в привычных плеерах. */
private val PLAYER_ACCENT = Color(0xFFFF4B3E)

/** Минимальная высота области управления: верхняя панель, кнопки и шкала друг на друга не налезают. */
private val CONTROLS_MIN_HEIGHT = 300.dp

@Suppress("DEPRECATION")
private fun MediaPlayer.applyPlaybackSpeedVideoLegacy(speed: Float) {
    val s = speed.coerceIn(0.5f, 2.5f)
    try {
        playbackParams = playbackParams.setSpeed(s)
    } catch (_: Exception) {
        try {
            playbackParams = PlaybackParams().setSpeed(s).setPitch(1f)
        } catch (_: Exception) {}
    }
}

private fun MediaPlayer.applyForwardSpeedVideo(speed: Float) {
    if (!applyPlaybackSpeedSigned(speed, false)) applyPlaybackSpeedVideoLegacy(speed)
}

private fun formatVideoTimelineMs(ms: Int): String {
    if (ms <= 0) return "0:00"
    val s = ms / 1000
    val m = s / 60
    val r = s % 60
    return "$m:${r.toString().padStart(2, '0')}"
}

/** На части кодеков seek до start() сбрасывается; SEEK_CLOSEST точнее ключевого кадра. */
private fun MediaPlayer.seekToNearestMs(ms: Int) {
    val t = ms.coerceAtLeast(0)
    try {
        if (Build.VERSION.SDK_INT >= 26) {
            seekTo(t.toLong(), MediaPlayer.SEEK_CLOSEST)
        } else {
            seekTo(t)
        }
    } catch (_: Exception) {
        try {
            seekTo(t)
        } catch (_: Exception) {
        }
    }
}

private fun trimSpeedLabel(v: Float): String {
    val s = String.format(Locale.US, "%.2f", v)
    return s.trimEnd('0').trimEnd('.')
}

/** Не показывать пользователю технические сообщения вроде «coroutine scope left composition». */
private fun toastPlaybackErrorRu(context: Context, cause: Throwable? = null) {
    if (cause is CancellationException) return
    val raw = cause?.message.orEmpty()
    val safe =
        when {
            raw.contains("coroutine scope", ignoreCase = true) ||
                raw.contains("left the composition", ignoreCase = true) ->
                "Действие прервано (окно уже закрыто). Откройте видео снова."
            raw.contains("surface", ignoreCase = true) ->
                "Не удалось подключить экран воспроизведения."
            raw.isBlank() -> "Не удалось воспроизвести видео."
            else -> "Не удалось воспроизвести видео."
        }
    Toast.makeText(context, safe, Toast.LENGTH_SHORT).show()
}

private suspend fun MediaPlayer.prepareAsyncSuspendVideo(): Boolean =
    suspendCancellableCoroutine { cont ->
        setOnPreparedListener { mp ->
            mp.setOnPreparedListener(null)
            if (cont.isActive) cont.resume(true)
        }
        setOnErrorListener { _, _, _ ->
            setOnErrorListener(null)
            if (cont.isActive) cont.resume(false)
            true
        }
        try {
            prepareAsync()
        } catch (_: Exception) {
            if (cont.isActive) cont.resume(false)
        }
    }

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LibraryVideoPlayerDialog(
    tracks: List<Pair<BibleUserVideo, File>>,
    startIndex: Int,
    onDismiss: () -> Unit,
    onOpenInOtherApp: (File) -> Unit,
    initialSeekByMediaId: Map<String, Long> = emptyMap(),
    onPlaybackProgress: (mediaId: String, positionMs: Long, durationMs: Long) -> Unit = { _, _, _ -> },
    onMarkFullyWatched: (mediaId: String, durationMs: Long) -> Unit = { _, _ -> },
    thoughtsByVideoId: Map<String, List<VideoThought>> = emptyMap(),
    onSaveThought: (videoId: String, thought: VideoThought) -> Unit = { _, _ -> },
    onDeleteThought: (videoId: String, thoughtId: String) -> Unit = { _, _ -> },
    thoughtsSplitLandscape: Float = 0.62f,
    thoughtsSplitPortrait: Float = 0.55f,
    onThoughtsSplitChange: (landscape: Boolean, fraction: Float) -> Unit = { _, _ -> },
    onTrackStarted: (BibleUserVideo) -> Unit = {},
) {
    val context = LocalContext.current
    val videoShareState = rememberLibraryVideoShareState()
    LibraryVideoShareBusyOverlay(videoShareState)
    var videoShareMenuOpen by remember { mutableStateOf(false) }
    /** Колбэки MediaPlayer живут дольше compose-scope — отдельная область, не rememberCoroutineScope. */
    val playbackScope = remember {
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    if (tracks.isEmpty()) {
        LaunchedEffect(Unit) {
            Toast.makeText(context, "Нет видеофайлов", Toast.LENGTH_SHORT).show()
            onDismiss()
        }
        return
    }

    val safeStart = startIndex.coerceIn(0, tracks.lastIndex)

    val player = remember { MediaPlayer() }

    var currentIx by remember { mutableIntStateOf(safeStart) }
    val loggedMediaId = remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    /** Ролик доигран, а следующего в очереди нет: обычный start() с конца его не перезапускает. */
    var playbackEnded by remember { mutableStateOf(false) }
    var replayInFlight by remember { mutableStateOf(false) }
    val savedPlayerSettings = remember { VideoPlayerSettingsStore.read(context) }
    var speed by remember { mutableFloatStateOf(savedPlayerSettings.second) }
    /** Реверс: сначала нативный (−speed + звук), при отказе кодека — перемотка без звука. */
    var reversePlayback by remember { mutableStateOf(false) }
    var reverseSeekFallback by remember { mutableStateOf(false) }
    /** По умолчанию стоп и крупная кнопка повтора: автопереход прятал повтор в плейлисте. */
    var endAction by remember { mutableStateOf(savedPlayerSettings.first) }

    var durationMs by remember { mutableIntStateOf(1) }
    var positionMs by remember { mutableIntStateOf(0) }
    var sliderDragging by remember { mutableStateOf(false) }

    /** Размер кадра видео (пиксели), для сохранения пропорций без растягивания. */
    var videoWidthPx by remember { mutableIntStateOf(0) }
    var videoHeightPx by remember { mutableIntStateOf(0) }
    /** Панель управления: показывается по тапу и прячется сама во время воспроизведения. */
    var controlsVisible by remember { mutableStateOf(true) }
    /** Нажатия не открывают кнопки и не перематывают: видео просто играет. */
    var kidsMode by remember { mutableStateOf(false) }
    var kidsGate by remember { mutableStateOf(false) }
    /** Пример с кнопки «назад» закрывает плеер, удержание экрана только снимает режим. */
    var kidsGateClosesPlayer by remember { mutableStateOf(false) }
    /** Счётчик касаний — перезапускает таймер автоскрытия. */
    var controlsPoke by remember { mutableIntStateOf(0) }
    /** Панель настроек (скорость, реверс, очередь) поверх видео. */
    var settingsOpen by remember { mutableStateOf(false) }
    var thoughtsPanelOpen by remember { mutableStateOf(false) }
    var thoughtDraft by remember { mutableStateOf("") }
    var attachThoughtTime by remember { mutableStateOf(false) }
    /** Полноэкранный режим с поворотом в альбомную ориентацию. */
    var fullscreen by remember { mutableStateOf(false) }
    /** Подсказка «−10 с» / «+10 с» после двойного тапа. */
    var seekFeedbackSec by remember { mutableIntStateOf(0) }
    /** Подсказка при свайпе: яркость или громкость. */
    var gestureHint by remember { mutableStateOf<GestureHint?>(null) }
    /** Яркость окна плеера (свайп по левой половине). */
    var brightness by remember { mutableFloatStateOf(0.6f) }

    /** Surface текущего TextureView для MediaPlayer.setSurface(...) */
    var surfaceHolder by remember { mutableStateOf<Surface?>(null) }
    var surfaceReady by remember { mutableStateOf(false) }

    val trackIdsKey = remember(tracks) { tracks.joinToString("|") { it.first.id } }

    val endActionRef = rememberUpdatedState(endAction)
    val tracksRef = rememberUpdatedState(tracks)
    val speedRef = rememberUpdatedState(speed)
    val currentIxAtomic = remember { AtomicInteger(safeStart) }

    DisposableEffect(Unit) {
        onDispose {
            playbackScope.cancel()
            try {
                player.release()
            } catch (_: Exception) {}
        }
    }

    val initialSeekRef = rememberUpdatedState(initialSeekByMediaId)
    val onProgressRef = rememberUpdatedState(onPlaybackProgress)
    val onMarkWatchedRef = rememberUpdatedState(onMarkFullyWatched)
    val onTrackStartedRef = rememberUpdatedState(onTrackStarted)
    val sessionSeekById = remember { initialSeekByMediaId.toMutableMap() }
    var playbackSessionStarted by remember { mutableStateOf(false) }
    var boundPlaybackKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSeekByMediaId) {
        initialSeekByMediaId.forEach { (id, pos) ->
            if (pos > (sessionSeekById[id] ?: 0L)) {
                sessionSeekById[id] = pos
            }
        }
    }

    fun flushProgress() {
        val id = tracksRef.value.getOrNull(currentIxAtomic.get())?.first?.id ?: return
        val pos = try {
            player.currentPosition.toLong().coerceAtLeast(positionMs.toLong())
        } catch (_: Exception) {
            positionMs.toLong()
        }
        val dur = try {
            player.duration.toLong()
        } catch (_: Exception) {
            durationMs.toLong()
        }
        if (dur < 1_500L && pos < 2_000L) return
        // Конец файла не точка продолжения: повторный seek туда сразу снова завершает ролик.
        if (videoPlaybackReachedEnd(pos.toInt(), dur.toInt())) {
            sessionSeekById.remove(id)
        } else if (pos >= 400L) {
            sessionSeekById[id] = pos
        }
        onProgressRef.value(id, pos, dur.coerceAtLeast(1L))
    }

    DisposableEffect(Unit) {
        onDispose { flushProgress() }
    }

    suspend fun playIndex(index: Int, surfaceNonNull: Surface, fromStart: Boolean = false): Boolean {
        val list = tracksRef.value
        val pair = list.getOrNull(index) ?: return false
        val file = pair.second
        if (!file.exists()) {
            mainHandler.post {
                Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show()
            }
            if (fromStart) playbackEnded = true
            return false
        }
        if (!fromStart) playbackEnded = false
        return try {
            withContext(kotlinx.coroutines.Dispatchers.Main) {
                if (currentIxAtomic.get() != index) {
                    flushProgress()
                }
                reversePlayback = false
                reverseSeekFallback = false
                player.reset()
                player.setSurface(surfaceNonNull)
                player.setDataSource(file.absolutePath)
            }
            val prepared = withContext(kotlinx.coroutines.Dispatchers.Main) {
                player.prepareAsyncSuspendVideo()
            }
            if (!prepared) {
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    durationMs = 1
                    positionMs = 0
                    videoWidthPx = 0
                    videoHeightPx = 0
                    isPlaying = false
                    if (fromStart) playbackEnded = true
                }
                return false
            }
            withContext(kotlinx.coroutines.Dispatchers.Main) {
                player.applyForwardSpeedVideo(speedRef.value)
                durationMs = player.duration.coerceAtLeast(1)
                if (fromStart) sessionSeekById[pair.first.id] = 0L
                val seek = maxOf(
                    sessionSeekById[pair.first.id] ?: 0L,
                    initialSeekRef.value[pair.first.id] ?: 0L,
                )
                val clamped = videoResumePositionMs(seek, durationMs, fromStart)
                if (clamped > 0) {
                    player.seekToNearestMs(clamped)
                    positionMs = clamped
                } else {
                    positionMs = 0
                }
                videoWidthPx = player.videoWidth
                videoHeightPx = player.videoHeight
                player.setOnVideoSizeChangedListener { _, w, h ->
                    mainHandler.post {
                        if (w > 0 && h > 0) {
                            videoWidthPx = w
                            videoHeightPx = h
                        }
                    }
                }
                currentIxAtomic.set(index)
                currentIx = index
                val started = pair.first
                if (loggedMediaId.value != started.id) {
                    loggedMediaId.value = started.id
                    onTrackStartedRef.value(started)
                }
                player.setOnCompletionListener {
                    val action = endActionRef.value
                    val lst = tracksRef.value
                    val ci = currentIxAtomic.get()
                    val mediaId = lst.getOrNull(ci)?.first?.id
                    val step = resolveVideoEnd(action, ci + 1 < lst.size)
                    mainHandler.post {
                        if (mediaId != null) {
                            onProgressRef.value(mediaId, durationMs.toLong(), durationMs.toLong())
                        }
                        when (step) {
                            VideoEndStep.PlayNext -> {
                                playbackEnded = false
                                playbackScope.launch { playIndex(ci + 1, surfaceNonNull) }
                            }
                            VideoEndStep.Restart -> {
                                playbackEnded = false
                                if (mediaId != null) sessionSeekById.remove(mediaId)
                                playbackScope.launch { playIndex(ci, surfaceNonNull, fromStart = true) }
                            }
                            VideoEndStep.ShowReplay -> {
                                isPlaying = false
                                playbackEnded = true
                                positionMs = durationMs
                                controlsVisible = true
                                settingsOpen = false
                                if (mediaId != null) sessionSeekById.remove(mediaId)
                            }
                        }
                    }
                }
                player.start()
                try {
                    player.setVolume(1f, 1f)
                } catch (_: Exception) {}
                if (clamped > 0) {
                    delay(90)
                    val now = try {
                        player.currentPosition
                    } catch (_: Exception) {
                        0
                    }
                    if (abs(now - clamped) > 1_200) {
                        player.seekToNearestMs(clamped)
                        positionMs = clamped
                    }
                }
                isPlaying = true
                playbackEnded = false
                playbackSessionStarted = true
                mainHandler.post {
                    try {
                        player.applyForwardSpeedVideo(speedRef.value)
                    } catch (_: Exception) {}
                }
            }
            true
        } catch (e: Exception) {
            mainHandler.post {
                toastPlaybackErrorRu(context, e)
                isPlaying = false
                durationMs = 1
                positionMs = 0
                if (fromStart) playbackEnded = true
            }
            false
        }
    }

    fun replayCurrent() {
        if (replayInFlight) return
        val surface = surfaceHolder ?: return
        val ix = currentIxAtomic.get()
        tracksRef.value.getOrNull(ix)?.first?.id?.let { sessionSeekById.remove(it) }
        positionMs = 0
        controlsVisible = true
        replayInFlight = true
        playbackScope.launch {
            try {
                val ok = playIndex(ix, surface, fromStart = true)
                if (!ok) playbackEnded = true
            } finally {
                replayInFlight = false
                com.example.bible.data.AppMediaButtonSession.refreshPlaybackState()
            }
        }
    }

    LaunchedEffect(surfaceHolder, safeStart, trackIdsKey) {
        val surface = surfaceHolder ?: return@LaunchedEffect
        surfaceReady = true
        val sessionKey = "$trackIdsKey#$safeStart"
        if (boundPlaybackKey == sessionKey) {
            try {
                player.setSurface(surface)
            } catch (_: Exception) {
                val ix = currentIxAtomic.get().coerceIn(0, tracksRef.value.lastIndex)
                playIndex(ix, surface)
            }
            return@LaunchedEffect
        }
        val ok = playIndex(safeStart, surface)
        if (ok) boundPlaybackKey = sessionKey
        if (!ok) {
            durationMs = 1
            positionMs = 0
            Toast.makeText(context, "Не удалось открыть это видео", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(isPlaying, sliderDragging, reversePlayback, reverseSeekFallback, currentIx) {
        while (isActive && isPlaying && !sliderDragging) {
            if (reversePlayback && reverseSeekFallback) break
            delay(350)
            try {
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    if (player.isPlaying) {
                        positionMs = player.currentPosition
                        val id = tracksRef.value.getOrNull(currentIxAtomic.get())?.first?.id
                        if (id != null && positionMs >= 400 &&
                            !videoPlaybackReachedEnd(positionMs, durationMs)
                        ) {
                            sessionSeekById[id] = positionMs.toLong()
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(isPlaying, currentIx, positionMs, durationMs) {
        if (!isPlaying) return@LaunchedEffect
        delay(5_000)
        flushProgress()
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            playbackSessionStarted = true
        } else if (playbackSessionStarted) {
            flushProgress()
        }
    }

    LaunchedEffect(reversePlayback, reverseSeekFallback) {
        try {
            withContext(kotlinx.coroutines.Dispatchers.Main) {
                val silence = reversePlayback && reverseSeekFallback
                player.setVolume(if (silence) 0f else 1f, if (silence) 0f else 1f)
            }
        } catch (_: Exception) {}
    }

    LaunchedEffect(isPlaying, reversePlayback, reverseSeekFallback, sliderDragging, speed, currentIx) {
        if (!reversePlayback || !isPlaying || sliderDragging || !reverseSeekFallback) return@LaunchedEffect
        try {
            withContext(kotlinx.coroutines.Dispatchers.Main) {
                if (player.isPlaying) player.pause()
            }
        } catch (_: Exception) {}
        while (isActive && reversePlayback && isPlaying && !sliderDragging && reverseSeekFallback) {
            val intervalMs =
                (42f / speed.coerceIn(0.5f, 2.5f)).toLong().coerceIn(24L, 100L)
            delay(intervalMs)
            try {
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    val stepMs = (intervalMs * speed.coerceIn(0.5f, 2.5f)).toInt().coerceAtLeast(4)
                    val cur = player.currentPosition.coerceAtLeast(0)
                    val newPos = (cur - stepMs).coerceAtLeast(0)
                    player.seekTo(newPos)
                    positionMs = newPos
                    if (newPos <= 0) {
                        isPlaying = false
                    }
                }
            } catch (_: Exception) {}
        }
    }

    /** Если −speed принят, но кадр/время не идут назад — переключаемся на пошаговый seek. */
    LaunchedEffect(isPlaying, reversePlayback, reverseSeekFallback, currentIx, speed, durationMs) {
        if (!reversePlayback || reverseSeekFallback || !isPlaying) return@LaunchedEffect
        delay(520)
        if (!reversePlayback || reverseSeekFallback || !isPlaying) return@LaunchedEffect
        val p0 =
            try {
                withContext(kotlinx.coroutines.Dispatchers.Main) { player.currentPosition }
            } catch (_: Exception) {
                return@LaunchedEffect
            }
        delay(320)
        if (!reversePlayback || reverseSeekFallback || !isPlaying) return@LaunchedEffect
        val p1 =
            try {
                withContext(kotlinx.coroutines.Dispatchers.Main) { player.currentPosition }
            } catch (_: Exception) {
                return@LaunchedEffect
            }
        val moved = kotlin.math.abs(p1 - p0)
        val bad = (p1 > p0 + 20) || (moved < 4 && durationMs > 800)
        if (bad) {
            try {
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    player.pause()
                    player.applyForwardSpeedVideo(speed)
                }
            } catch (_: Exception) {}
            reverseSeekFallback = true
        }
    }

    LaunchedEffect(speed, reversePlayback, reverseSeekFallback) {
        try {
            withContext(kotlinx.coroutines.Dispatchers.Main) {
                when {
                    !reversePlayback -> player.applyForwardSpeedVideo(speed)
                    reverseSeekFallback -> { /* пауза + seek, параметры не трогаем */ }
                    else -> {
                        if (!player.applyPlaybackSpeedSigned(speed, true)) {
                            reverseSeekFallback = true
                        }
                    }
                }
            }
        } catch (_: Exception) {}
    }

    fun finishPlayerUi() {
        flushProgress()
        try {
            player.pause()
            player.stop()
            player.setSurface(null)
        } catch (_: Exception) {}
        try {
            surfaceHolder?.release()
        } catch (_: Exception) {}
        surfaceHolder = null
        onDismiss()
    }

    fun applySeekTo(targetMs: Int) {
        val target = targetMs.coerceIn(0, durationMs)
        playbackEnded = false
        reversePlayback = false
        reverseSeekFallback = false
        try {
            player.setVolume(1f, 1f)
            player.seekToNearestMs(target)
            player.applyForwardSpeedVideo(speed)
            if (isPlaying && !player.isPlaying) player.start()
        } catch (_: Exception) {}
        positionMs = target
    }

    fun togglePlayPause() {
        try {
            val atEnd = playbackEnded || try {
                videoPlaybackReachedEnd(player.currentPosition, player.duration)
            } catch (_: Exception) {
                false
            }
            if (!reversePlayback && !isPlaying && atEnd) {
                replayCurrent()
                return
            }
            if (reversePlayback) {
                when {
                    reverseSeekFallback -> {
                        if (isPlaying) {
                            isPlaying = false
                        } else {
                            val sVal = surfaceHolder ?: return
                            if (player.duration <= 0) {
                                playbackScope.launch { playIndex(currentIx, sVal) }
                            } else {
                                isPlaying = true
                            }
                        }
                    }
                    player.isPlaying -> {
                        player.pause()
                        isPlaying = false
                    }
                    else -> {
                        val sVal = surfaceHolder ?: return
                        if (player.duration <= 0) {
                            playbackScope.launch { playIndex(currentIx, sVal) }
                        } else {
                            player.applyPlaybackSpeedSigned(speed, true)
                            player.start()
                            isPlaying = true
                        }
                    }
                }
            } else if (player.isPlaying) {
                player.pause()
                isPlaying = false
            } else {
                val sVal = surfaceHolder ?: return
                if (player.duration <= 0) {
                    playbackScope.launch { playIndex(currentIx, sVal) }
                } else {
                    player.start()
                    player.applyForwardSpeedVideo(speed)
                    isPlaying = true
                }
            }
        } catch (e: Exception) {
            toastPlaybackErrorRu(context, e)
        }
        com.example.bible.data.AppMediaButtonSession.refreshPlaybackState()
    }

    val isPlayingForIntr = rememberUpdatedState(isPlaying)
    val surfaceForIntr = rememberUpdatedState(surfaceHolder)
    val speedForIntr = rememberUpdatedState(speed)
    val titleForMedia = rememberUpdatedState(
        tracks.getOrNull(currentIx)?.first?.title ?: "Видео",
    )

    DisposableEffect(player) {
        val unregisterIntr = com.example.bible.data.MediaPlaybackInterruption.register(
            id = "library_video_player",
            isPlaying = {
                try {
                    player.isPlaying
                } catch (_: Exception) {
                    false
                }
            },
            pause = {
                mainHandler.post {
                    try {
                        if (player.isPlaying) player.pause()
                        isPlaying = false
                        com.example.bible.data.AppMediaButtonSession.refreshPlaybackState()
                    } catch (_: Exception) {
                    }
                }
            },
            resume = {
                mainHandler.post {
                    try {
                        if (surfaceForIntr.value != null && !player.isPlaying) {
                            player.start()
                            runCatching { player.applyForwardSpeedVideo(speedForIntr.value) }
                            isPlaying = true
                            com.example.bible.data.AppMediaButtonSession.refreshPlaybackState()
                        }
                    } catch (_: Exception) {
                    }
                }
            },
        )
        val unregisterMedia = com.example.bible.data.AppMediaButtonSession.register(
            id = "library_video_player",
            controls = com.example.bible.data.AppMediaButtonSession.Controls(
                title = { titleForMedia.value },
                isPlaying = {
                    try {
                        player.isPlaying
                    } catch (_: Exception) {
                        false
                    }
                },
                playPause = { togglePlayPause() },
                pause = {
                    try {
                        if (player.isPlaying) player.pause()
                        isPlaying = false
                    } catch (_: Exception) {
                    }
                    com.example.bible.data.AppMediaButtonSession.refreshPlaybackState()
                },
                resume = {
                    try {
                        togglePlayPause()
                    } catch (_: Exception) {
                    }
                },
                skipToNext = {
                    mainHandler.post {
                        val sVal = surfaceForIntr.value ?: return@post
                        val ci = currentIxAtomic.get()
                        if (ci + 1 < tracksRef.value.size) {
                            playbackScope.launch { playIndex(ci + 1, sVal) }
                        }
                    }
                },
            ),
        )
        onDispose {
            unregisterIntr()
            unregisterMedia()
        }
    }

    Dialog(
        onDismissRequest = {
            if (kidsMode) {
                kidsGateClosesPlayer = true
                kidsGate = true
            } else {
                finishPlayerUi()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val view = LocalView.current
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        val activity = remember(context) { context.findActivityOrNull() }
        val audioManager = remember(context) {
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }
        val maxVolume = remember(audioManager) {
            (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
        }

        DisposableEffect(dialogWindow, view) {
            val window = dialogWindow
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowInsetsControllerCompat(window, view).apply {
                    hide(WindowInsetsCompat.Type.systemBars())
                    systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }
            onDispose {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (window != null) {
                    WindowInsetsControllerCompat(window, view)
                        .show(WindowInsetsCompat.Type.systemBars())
                }
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }

        LaunchedEffect(fullscreen) {
            activity?.requestedOrientation = if (fullscreen) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }

        // Панель прячется сама, как в YouTube: во время игры — через несколько секунд бездействия.
        LaunchedEffect(controlsVisible, isPlaying, controlsPoke, settingsOpen, kidsMode) {
            if (kidsMode) {
                controlsVisible = false
                settingsOpen = false
                return@LaunchedEffect
            }
            if (controlsVisible && isPlaying && !settingsOpen) {
                delay(3_500)
                controlsVisible = false
            }
        }

        fun enableKidsMode() {
            kidsMode = true
            settingsOpen = false
            thoughtsPanelOpen = false
            videoShareMenuOpen = false
            controlsVisible = false
            try {
                if (!isPlaying && !reversePlayback) {
                    val atEnd = playbackEnded || try {
                        videoPlaybackReachedEnd(player.currentPosition, player.duration)
                    } catch (_: Exception) {
                        false
                    }
                    if (atEnd) {
                        replayCurrent()
                    } else {
                        player.start()
                        isPlaying = true
                    }
                }
            } catch (_: Exception) {
            }
            Toast.makeText(
                context,
                "Детский режим: нажатия не мешают видео. Удерживайте экран и решите пример, чтобы выключить.",
                Toast.LENGTH_LONG,
            ).show()
        }

        LaunchedEffect(seekFeedbackSec) {
            if (seekFeedbackSec != 0) {
                delay(700)
                seekFeedbackSec = 0
            }
        }

        LaunchedEffect(gestureHint) {
            if (gestureHint != null) {
                delay(900)
                gestureHint = null
            }
        }

        fun pokeControls() {
            controlsVisible = true
            controlsPoke++
        }

        val currentVideoId = tracks.getOrNull(currentIx)?.first?.id
        val currentThoughts = currentVideoId?.let { thoughtsByVideoId[it].orEmpty() }.orEmpty()
        val timedThoughts = currentThoughts.mapNotNull { t -> t.positionMs?.let { t to it } }
        val isLandscape =
            LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE || fullscreen

        val playerSurface = @Composable {
            BoxWithConstraints(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                // Размер кадра на экране: по нему выравниваем управление, чтобы оно
                // лежало на видео, а не улетало к краям телефона.
                val videoAsp =
                    if (videoWidthPx > 0 && videoHeightPx > 0) {
                        videoWidthPx.toFloat() / videoHeightPx.toFloat()
                    } else {
                        null
                    }
                val containerAsp = if (maxHeight > 0.dp) maxWidth / maxHeight else 1f
                val videoWidth: Dp
                val videoHeight: Dp
                if (videoAsp == null) {
                    videoWidth = maxWidth
                    videoHeight = maxHeight
                } else if (videoAsp > containerAsp) {
                    videoWidth = maxWidth
                    videoHeight = maxWidth / videoAsp
                } else {
                    videoWidth = maxHeight * videoAsp
                    videoHeight = maxHeight
                }
                // Трём рядам кнопок нужна своя высота: у низкого кадра панели
                // выходят чуть за его границы, но остаются рядом с картинкой.
                val controlsHeight = maxOf(videoHeight, minOf(maxHeight, CONTROLS_MIN_HEIGHT))

                Box(
                    modifier = Modifier
                        .width(maxWidth)
                        .height(controlsHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        modifier = Modifier
                            .width(videoWidth)
                            .height(videoHeight),
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                surfaceTextureListener =
                                    object : TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(
                                            surfTex: SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) {
                                            try {
                                                surfaceHolder?.release()
                                            } catch (_: Exception) {}
                                            surfaceHolder = Surface(surfTex)
                                        }

                                        override fun onSurfaceTextureSizeChanged(
                                            surfTex: SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) {}

                                        override fun onSurfaceTextureDestroyed(surfTex: SurfaceTexture): Boolean {
                                            surfaceReady = false
                                            try {
                                                player.setSurface(null)
                                            } catch (_: Exception) {}
                                            surfaceHolder?.release()
                                            surfaceHolder = null
                                            return true
                                        }

                                        override fun onSurfaceTextureUpdated(surfTex: SurfaceTexture) {}
                                    }
                            }
                        },
                    )

                // Жесты поверх всего кадра: тап — панель, двойной тап — ±10 с,
                // вертикальный свайп — яркость (слева) и громкость (справа), горизонтальный — перемотка.
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(durationMs, kidsMode) {
                            detectTapGestures(
                                onTap = {
                                    if (kidsMode) return@detectTapGestures
                                    if (controlsVisible) controlsVisible = false else pokeControls()
                                },
                                onDoubleTap = { offset ->
                                    if (kidsMode) return@detectTapGestures
                                    val back = offset.x < size.width / 2f
                                    applySeekTo(positionMs + if (back) -10_000 else 10_000)
                                    seekFeedbackSec = if (back) -10 else 10
                                    pokeControls()
                                },
                            )
                        }
                        .pointerInput(kidsMode) {
                            if (!kidsMode) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startedAt = SystemClock.uptimeMillis()
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    if (SystemClock.uptimeMillis() - startedAt >= 1_800L) {
                                        kidsGateClosesPlayer = false
                                        kidsGate = true
                                        break
                                    }
                                }
                            }
                        }
                        .pointerInput(durationMs, maxVolume, kidsMode) {
                            var mode = 0 // 1 — перемотка, 2 — яркость, 3 — громкость
                            var startX = 0f
                            var accum = 0f
                            var target = 0
                            detectDragGestures(
                                onDragStart = { offset ->
                                    if (kidsMode) {
                                        mode = -1
                                        return@detectDragGestures
                                    }
                                    mode = 0
                                    startX = offset.x
                                    accum = 0f
                                    target = positionMs
                                },
                                onDragCancel = {
                                    if (mode == 1) sliderDragging = false
                                    mode = 0
                                    gestureHint = null
                                },
                                onDragEnd = {
                                    if (mode == 1) {
                                        sliderDragging = false
                                        applySeekTo(target)
                                    }
                                    mode = 0
                                    gestureHint = null
                                },
                            ) { change, drag ->
                                if (mode == -1) return@detectDragGestures
                                change.consume()
                                if (mode == 0) {
                                    mode = when {
                                        abs(drag.x) > abs(drag.y) -> 1
                                        startX < size.width / 2f -> 2
                                        else -> 3
                                    }
                                    if (mode == 1) {
                                        sliderDragging = true
                                        pokeControls()
                                    }
                                }
                                when (mode) {
                                    1 -> {
                                        val span = minOf(durationMs, 120_000).coerceAtLeast(10_000)
                                        val msPerPx = span.toFloat() / size.width.toFloat()
                                        target = (target + drag.x * msPerPx).toInt()
                                            .coerceIn(0, durationMs)
                                        positionMs = target
                                        pokeControls()
                                    }
                                    2 -> {
                                        accum -= drag.y
                                        val step = size.height / 220f
                                        if (abs(accum) >= step) {
                                            val delta = (accum / step) * 0.01f
                                            accum = 0f
                                            val next = (brightness + delta).coerceIn(0.02f, 1f)
                                            brightness = next
                                            dialogWindow?.let { w ->
                                                w.attributes = w.attributes.apply {
                                                    screenBrightness = next
                                                }
                                            }
                                            gestureHint = GestureHint(
                                                brightnessHint = true,
                                                value = next,
                                                label = "${(next * 100).roundToInt()}%",
                                            )
                                        }
                                    }
                                    else -> {
                                        accum -= drag.y
                                        val step = size.height / (maxVolume * 1.6f)
                                        if (abs(accum) >= step) {
                                            val steps = (accum / step).toInt()
                                            accum = 0f
                                            val cur = audioManager
                                                ?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                                            val next = (cur + steps).coerceIn(0, maxVolume)
                                            audioManager?.setStreamVolume(
                                                AudioManager.STREAM_MUSIC,
                                                next,
                                                0,
                                            )
                                            gestureHint = GestureHint(
                                                brightnessHint = false,
                                                value = next.toFloat() / maxVolume,
                                                label = "$next / $maxVolume",
                                            )
                                        }
                                    }
                                }
                            }
                        },
                ) {
                    if (kidsMode) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = "Детский режим",
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 14.dp, end = 14.dp)
                                .size(20.dp),
                        )
                    }
                }

                // Крупная подсказка при двойном тапе
                androidx.compose.animation.AnimatedVisibility(
                    visible = seekFeedbackSec != 0,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(if (seekFeedbackSec < 0) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 48.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (seekFeedbackSec < 0) Icons.Filled.Replay10 else Icons.Filled.Forward10,
                            contentDescription = null,
                            tint = Color.White,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${if (seekFeedbackSec < 0) "−" else "+"}10 с",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }

                gestureHint?.let { hint ->
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            if (hint.brightnessHint) {
                                Icons.Filled.BrightnessHigh
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = null,
                            tint = Color.White,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(hint.label, color = Color.White, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { hint.value.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .width(120.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.3f),
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible && !kidsMode,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        // Верхняя панель
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.72f),
                                        1f to Color.Transparent,
                                    ),
                                )
                                .then(if (fullscreen) Modifier.statusBarsPadding() else Modifier)
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { finishPlayerUi() }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Закрыть",
                                    tint = Color.White,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    tracks.getOrNull(currentIx)?.first?.title.orEmpty(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                if (tracks.size > 1) {
                                    Text(
                                        "${currentIx + 1} из ${tracks.size}",
                                        color = Color.White.copy(alpha = 0.7f),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = {
                                        videoShareMenuOpen = true
                                        pokeControls()
                                    },
                                ) {
                                    Icon(
                                        Icons.Filled.Share,
                                        contentDescription = stringResource(R.string.video_share_menu_cd),
                                        tint = Color.White,
                                    )
                                }
                                DropdownMenu(
                                    expanded = videoShareMenuOpen,
                                    onDismissRequest = { videoShareMenuOpen = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.video_share_video_file)) },
                                        onClick = {
                                            videoShareMenuOpen = false
                                            val pair = tracksRef.value.getOrNull(currentIxAtomic.get())
                                            if (pair != null) {
                                                videoShareState.share(
                                                    pair.first,
                                                    pair.second,
                                                    currentThoughts,
                                                    LibraryVideoShareAction.VIDEO,
                                                )
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Share, contentDescription = null)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.video_share_thoughts_only)) },
                                        onClick = {
                                            videoShareMenuOpen = false
                                            val pair = tracksRef.value.getOrNull(currentIxAtomic.get())
                                            if (pair != null) {
                                                videoShareState.share(
                                                    pair.first,
                                                    pair.second,
                                                    currentThoughts,
                                                    LibraryVideoShareAction.THOUGHTS,
                                                )
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(Icons.AutoMirrored.Filled.StickyNote2, contentDescription = null)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.video_share_video_and_thoughts_app)) },
                                        onClick = {
                                            videoShareMenuOpen = false
                                            val pair = tracksRef.value.getOrNull(currentIxAtomic.get())
                                            if (pair != null) {
                                                videoShareState.share(
                                                    pair.first,
                                                    pair.second,
                                                    currentThoughts,
                                                    LibraryVideoShareAction.VIDEO_WITH_THOUGHTS,
                                                )
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                        },
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val f = tracksRef.value
                                        .getOrNull(currentIxAtomic.get())?.second ?: return@IconButton
                                    onOpenInOtherApp(f)
                                },
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Открыть в другом приложении",
                                    tint = Color.White,
                                )
                            }
                            IconButton(
                                onClick = {
                                    settingsOpen = true
                                    pokeControls()
                                },
                            ) {
                                Icon(
                                    Icons.Filled.MoreVert,
                                    contentDescription = "Настройки воспроизведения",
                                    tint = Color.White,
                                )
                            }
                        }

                        // Центральный транспорт
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            IconButton(
                                enabled = surfaceReady && currentIx > 0,
                                onClick = {
                                    val sVal = surfaceHolder ?: return@IconButton
                                    playbackScope.launch { playIndex(currentIx - 1, sVal) }
                                    pokeControls()
                                },
                            ) {
                                Icon(
                                    Icons.Filled.SkipPrevious,
                                    contentDescription = "Предыдущее",
                                    tint = if (currentIx > 0) Color.White else Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    applySeekTo(positionMs - 10_000)
                                    seekFeedbackSec = -10
                                    pokeControls()
                                },
                            ) {
                                Icon(
                                    Icons.Filled.Replay10,
                                    contentDescription = "Назад на 10 секунд",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                IconButton(
                                    onClick = {
                                        togglePlayPause()
                                        pokeControls()
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    Icon(
                                        when {
                                            isPlaying -> Icons.Filled.Pause
                                            playbackEnded -> Icons.Filled.Replay
                                            else -> Icons.Filled.PlayArrow
                                        },
                                        contentDescription = when {
                                            isPlaying -> "Пауза"
                                            playbackEnded -> "Смотреть ещё раз"
                                            else -> "Играть"
                                        },
                                        tint = Color.White,
                                        modifier = Modifier.size(44.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    applySeekTo(positionMs + 10_000)
                                    seekFeedbackSec = 10
                                    pokeControls()
                                },
                            ) {
                                Icon(
                                    Icons.Filled.Forward10,
                                    contentDescription = "Вперёд на 10 секунд",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                            IconButton(
                                enabled = surfaceReady && currentIx < tracks.lastIndex,
                                onClick = {
                                    val sVal = surfaceHolder ?: return@IconButton
                                    playbackScope.launch { playIndex(currentIx + 1, sVal) }
                                    pokeControls()
                                },
                            ) {
                                Icon(
                                    Icons.Filled.SkipNext,
                                    contentDescription = "Следующее",
                                    tint = if (currentIx < tracks.lastIndex) {
                                        Color.White
                                    } else {
                                        Color.White.copy(alpha = 0.35f)
                                    },
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }

                        // Нижняя панель: время, шкала, скорость и полноэкранный режим
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = 0.82f),
                                    ),
                                )
                                .then(if (fullscreen) Modifier.navigationBarsPadding() else Modifier)
                                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                        ) {
                            val playedFraction =
                                (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            Slider(
                                value = playedFraction,
                                onValueChange = { f ->
                                    sliderDragging = true
                                    positionMs = (f * durationMs).toInt()
                                        .coerceIn(0, durationMs)
                                    pokeControls()
                                },
                                onValueChangeFinished = {
                                    sliderDragging = false
                                    applySeekTo(positionMs)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(20.dp),
                                thumb = {
                                    Box(
                                        Modifier
                                            .size(if (sliderDragging) 16.dp else 11.dp)
                                            .clip(CircleShape)
                                            .background(PLAYER_ACCENT),
                                    )
                                },
                                track = {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color.White.copy(alpha = 0.28f)),
                                    ) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth(playedFraction)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(PLAYER_ACCENT),
                                        )
                                        timedThoughts.forEach { (_, markMs) ->
                                            val markFrac = if (durationMs > 0) {
                                                (markMs.toFloat() / durationMs).coerceIn(0f, 1f)
                                            } else {
                                                0f
                                            }
                                            Box(
                                                Modifier
                                                    .fillMaxWidth(markFrac)
                                                    .align(Alignment.CenterStart),
                                            ) {
                                                Box(
                                                    Modifier
                                                        .align(Alignment.CenterEnd)
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White)
                                                        .clickable {
                                                            applySeekTo(markMs)
                                                            pokeControls()
                                                        },
                                                )
                                            }
                                        }
                                    }
                                },
                            )

                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${formatVideoTimelineMs(positionMs)} / ${formatVideoTimelineMs(durationMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                                IconButton(
                                    onClick = {
                                        thoughtsPanelOpen = !thoughtsPanelOpen
                                        pokeControls()
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.StickyNote2,
                                        contentDescription = if (thoughtsPanelOpen) {
                                            "Скрыть мысли"
                                        } else {
                                            "Показать мысли"
                                        },
                                        tint = if (thoughtsPanelOpen || currentThoughts.isNotEmpty()) {
                                            PLAYER_ACCENT
                                        } else {
                                            Color.White
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        replayCurrent()
                                        pokeControls()
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.Replay,
                                        contentDescription = "Смотреть с начала",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        settingsOpen = true
                                        pokeControls()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                ) {
                                    Text(
                                        "${trimSpeedLabel(speed)}×",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        settingsOpen = true
                                        pokeControls()
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.Settings,
                                        contentDescription = "Настройки воспроизведения",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IconButton(
                                        onClick = {
                                            fullscreen = !fullscreen
                                            pokeControls()
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    ) {
                                        Icon(
                                            if (fullscreen) {
                                                Icons.Filled.FullscreenExit
                                            } else {
                                                Icons.Filled.Fullscreen
                                            },
                                            contentDescription = if (fullscreen) {
                                                "Выйти из полноэкранного режима"
                                            } else {
                                                "Развернуть на весь экран"
                                            },
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (playbackEnded) {
                    VideoEndedReplayOverlay(
                        onReplay = {
                            replayCurrent()
                            pokeControls()
                        },
                    )
                }
            }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            if (thoughtsPanelOpen) {
                VideoThoughtsSplitLayout(
                    landscape = isLandscape,
                    splitFraction = if (isLandscape) thoughtsSplitLandscape else thoughtsSplitPortrait,
                    onSplitFractionChange = { onThoughtsSplitChange(isLandscape, it) },
                    video = { playerSurface() },
                    notes = {
                        VideoThoughtsSidePane(
                            thoughts = currentThoughts,
                            draft = thoughtDraft,
                            onDraftChange = { thoughtDraft = it },
                            attachCurrentTime = attachThoughtTime,
                            onAttachCurrentTimeChange = { attachThoughtTime = it },
                            currentTimeLabel = formatVideoTimelineMs(positionMs),
                            canSave = thoughtDraft.isNotBlank() && currentVideoId != null,
                            onSave = {
                                val vid = currentVideoId ?: return@VideoThoughtsSidePane
                                val text = thoughtDraft.trim()
                                if (text.isBlank()) return@VideoThoughtsSidePane
                                onSaveThought(
                                    vid,
                                    VideoThought(
                                        positionMs = if (attachThoughtTime) positionMs else null,
                                        text = text,
                                    ),
                                )
                                thoughtDraft = ""
                                attachThoughtTime = false
                                Toast.makeText(context, "Мысль сохранена", Toast.LENGTH_SHORT).show()
                            },
                            onClose = { thoughtsPanelOpen = false },
                            onSeek = { ms ->
                                applySeekTo(ms)
                                pokeControls()
                            },
                            onDelete = { thoughtId ->
                                val vid = currentVideoId ?: return@VideoThoughtsSidePane
                                onDeleteThought(vid, thoughtId)
                            },
                            formatTime = { formatVideoTimelineMs(it) },
                        )
                    },
                )
            } else {
                playerSurface()
            }

            if (settingsOpen) {
                VideoPlayerSettingsPanel(
                    speed = speed,
                    onSpeed = {
                        val next = clampVideoPlaybackSpeed(it)
                        speed = next
                        VideoPlayerSettingsStore.saveSpeed(context, next)
                    },
                    endAction = endAction,
                    onEndAction = {
                        endAction = it
                        VideoPlayerSettingsStore.saveEndAction(context, it)
                    },
                    reversePlayback = reversePlayback,
                    reverseSeekFallback = reverseSeekFallback,
                    onToggleReverse = {
                        try {
                            if (!reversePlayback) {
                                val wasPlaying = player.isPlaying || isPlaying
                                val ok = player.applyPlaybackSpeedSigned(speed, true)
                                reverseSeekFallback = !ok
                                reversePlayback = true
                                if (reverseSeekFallback) {
                                    player.pause()
                                    isPlaying = wasPlaying
                                } else {
                                    player.setVolume(1f, 1f)
                                    if (wasPlaying) {
                                        player.start()
                                        isPlaying = true
                                    }
                                }
                            } else {
                                reversePlayback = false
                                reverseSeekFallback = false
                                player.setVolume(1f, 1f)
                                player.pause()
                                player.seekTo(positionMs)
                                player.applyForwardSpeedVideo(speed)
                                if (isPlaying) player.start()
                            }
                        } catch (_: Exception) {}
                    },
                    onEnableKidsMode = { enableKidsMode() },
                    onMarkWatched = {
                        tracks.getOrNull(currentIx)?.first?.id?.let { id ->
                            onMarkWatchedRef.value(id, durationMs.toLong())
                            Toast.makeText(
                                context,
                                "Отмечено как просмотренное",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    onClose = {
                        settingsOpen = false
                        pokeControls()
                    },
                )
            }
        }
        if (kidsGate) {
            ParentGateDialog(
                onDismiss = { kidsGate = false },
                onPassed = {
                    kidsGate = false
                    if (kidsGateClosesPlayer) {
                        finishPlayerUi()
                    } else {
                        kidsMode = false
                        controlsVisible = true
                        controlsPoke++
                        Toast.makeText(context, "Детский режим выключен", Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
    }
}

/** Подсказка при свайпе: яркость или громкость. */
private data class GestureHint(
    val brightnessHint: Boolean,
    val value: Float,
    val label: String,
)

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

/** Крупная кнопка на последнем кадре: и в обычном окне, и на весь экран, и в плейлисте. */
@Composable
private fun BoxScope.VideoEndedReplayOverlay(onReplay: () -> Unit) {
    Column(
        modifier = Modifier.align(Alignment.Center),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.72f))
                .border(3.dp, Color.White, CircleShape)
                .clickable(onClick = onReplay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Replay,
                contentDescription = "Смотреть ещё раз",
                tint = Color.White,
                modifier = Modifier.size(56.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Смотреть ещё раз",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(onClick = onReplay)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** Нижняя панель настроек: скорость и поведение в конце ролика. Цвета из темы. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VideoPlayerSettingsPanel(
    speed: Float,
    onSpeed: (Float) -> Unit,
    endAction: VideoEndAction,
    onEndAction: (VideoEndAction) -> Unit,
    reversePlayback: Boolean,
    reverseSeekFallback: Boolean,
    onToggleReverse: () -> Unit,
    onEnableKidsMode: () -> Unit,
    onMarkWatched: () -> Unit,
    onClose: () -> Unit,
) {
    val sheetColor = MaterialTheme.colorScheme.surface
    val onSheet = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .pointerInput(Unit) { detectTapGestures(onTap = { onClose() }) },
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(sheetColor)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp)
                .pointerInput(Unit) { detectTapGestures(onTap = {}) },
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(muted.copy(alpha = 0.45f)),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Settings, contentDescription = null, tint = onSheet)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Настройки",
                    color = onSheet,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = onSheet)
                }
            }

            Text("Скорость", color = muted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VIDEO_SPEED_PRESETS.forEach { s ->
                    FilterChip(
                        selected = abs(speed - s) < 0.04f,
                        onClick = { onSpeed(s) },
                        label = { Text("${trimSpeedLabel(s)}×") },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Когда ролик заканчивается",
                color = muted,
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = endAction == VideoEndAction.StopAndReplay,
                    onClick = { onEndAction(VideoEndAction.StopAndReplay) },
                    label = { Text("Стоп и повтор") },
                )
                FilterChip(
                    selected = endAction == VideoEndAction.Repeat,
                    onClick = { onEndAction(VideoEndAction.Repeat) },
                    label = { Text("Повторять этот") },
                )
                FilterChip(
                    selected = endAction == VideoEndAction.PlayNext,
                    onClick = { onEndAction(VideoEndAction.PlayNext) },
                    label = { Text("Следующий в плейлисте") },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Filled.PlaylistPlay,
                            contentDescription = null,
                            modifier = Modifier.height(18.dp),
                        )
                    },
                )
            }
            Text(
                "Выбор запоминается. Если следующего ролика нет, снова показывается кнопка повтора.",
                color = muted,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 6.dp),
            )

            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = reversePlayback,
                    onClick = onToggleReverse,
                    label = { Text("Реверс") },
                    leadingIcon = {
                        Icon(Icons.Filled.FastRewind, null, Modifier.height(18.dp))
                    },
                )
                FilterChip(
                    selected = false,
                    onClick = onMarkWatched,
                    label = { Text("Просмотрено") },
                    leadingIcon = {
                        Icon(Icons.Filled.CheckCircle, null, Modifier.height(18.dp))
                    },
                )
                FilterChip(
                    selected = false,
                    onClick = onEnableKidsMode,
                    label = { Text("Детский режим") },
                    leadingIcon = {
                        Icon(Icons.Filled.ChildCare, contentDescription = null, modifier = Modifier.height(18.dp))
                    },
                )
            }
            if (reversePlayback && reverseSeekFallback) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Реверс без звука: устройство не поддерживает обратное воспроизведение этого файла.",
                    color = muted,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}
