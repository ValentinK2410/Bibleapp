package com.example.bible.ui

import android.content.Intent
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.bible.ui.theme.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import com.example.bible.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bible.data.BibleCanon
import com.example.bible.data.BibleImageLibrary
import com.example.bible.data.BibleLibrary
import com.example.bible.data.BibleUserImage
import com.example.bible.data.TimemarkAttachment
import com.example.bible.data.TimemarkCue
import com.example.bible.data.TimemarkEditorSeed
import com.example.bible.data.TimemarkEffective
import androidx.core.content.FileProvider
import com.example.bible.data.TimemarkShareImportError
import com.example.bible.data.TimemarkShareImportOutcome
import com.example.bible.data.TimemarkSharePackage
import com.example.bible.data.TimemarkShareScope
import com.example.bible.data.TimemarkStore
import com.example.bible.data.TranslationId
import com.example.bible.data.localAudioFile
import com.example.bible.data.narratorForTranslation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "TimemarkEditor"

/** Маршрут редактора таймкодов; при bookId/chapter подставляет текущую главу читалки. */
fun timemarkEditorRoute(
    bookId: String? = null,
    chapter: Int? = null,
    translationCode: String? = null,
    narratorId: String? = null,
): String {
    if (bookId.isNullOrBlank() || chapter == null || chapter <= 0) {
        return "timemark_editor"
    }
    return buildString {
        append("timemark_editor?bookId=")
        append(Uri.encode(bookId))
        append("&chapter=")
        append(chapter)
        if (!translationCode.isNullOrBlank()) {
            append("&translationCode=")
            append(Uri.encode(translationCode))
        }
        if (!narratorId.isNullOrBlank()) {
            append("&narratorId=")
            append(Uri.encode(narratorId))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimemarkEditorScreen(
    library: BibleLibrary,
    translation: TranslationId,
    narratorId: String,
    onBack: () -> Unit,
    mediaLibraryImages: List<BibleUserImage> = emptyList(),
    initialBookId: String? = null,
    initialChapter: Int? = null,
    initialNarratorId: String? = null,
    autoSelectDownloadedAudio: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var projectId by remember { mutableStateOf<String?>(null) }
    var bookId by remember(initialBookId) {
        mutableStateOf(initialBookId ?: BibleCanon.allBooks.first().id)
    }
    var chapterNum by remember(initialChapter) {
        mutableIntStateOf(initialChapter?.coerceAtLeast(1) ?: 1)
    }
    var translationPick by remember { mutableStateOf(translation) }
    var audioPath by remember { mutableStateOf<String?>(null) }
    val effectiveNarratorId = initialNarratorId?.takeIf { it.isNotBlank() } ?: narratorId

    LaunchedEffect(translation) {
        translationPick = translation
    }

    LaunchedEffect(autoSelectDownloadedAudio, initialBookId, initialChapter, bookId, chapterNum, translationPick, effectiveNarratorId) {
        if (!autoSelectDownloadedAudio) return@LaunchedEffect
        if (initialBookId.isNullOrBlank() || initialChapter == null || initialChapter <= 0) return@LaunchedEffect
        val narrator = narratorForTranslation(translationPick, effectiveNarratorId)
        val downloaded = withContext(Dispatchers.IO) {
            localAudioFile(context, narrator.id, bookId, chapterNum)
        }
        if (downloaded.exists() && downloaded.length() > 1024) {
            audioPath = downloaded.absolutePath
        }
    }

    LaunchedEffect(bookId, chapterNum, translationPick) {
        val abbr = BibleCanon.byId(bookId)?.abbrRu ?: bookId
        val suffix = timemarkProjectSuffix(translationPick)
        val base = stripTimemarkProjectSuffix(title)
        val auto = "$abbr $chapterNum"
        title = if (base.isBlank() || isAutoTimemarkTitleBase(base)) {
            "$auto $suffix"
        } else {
            "$base $suffix"
        }
    }

    val cues = remember { mutableStateListOf<TimemarkCue>() }
    var cuesVersion by remember { mutableIntStateOf(0) }
    var hasBundled by remember { mutableStateOf(false) }
    var bundledCues by remember { mutableStateOf<List<TimemarkCue>>(emptyList()) }
    var sessionLoadedFull by remember { mutableStateOf(false) }
    var showResetBundledDialog by remember { mutableStateOf(false) }
    fun refreshCues() {
        cuesVersion++
    }

    fun applyEditorSeed(seed: TimemarkEditorSeed, narratorId: String) {
        cues.clear()
        cues.addAll(seed.cues)
        bundledCues = seed.bundledCues
        hasBundled = seed.hasBundled
        projectId = TimemarkStore.chapterOverrideId(
            translationPick.code,
            bookId,
            chapterNum,
            narratorId,
        )
        if (seed.title.isNotBlank()) title = seed.title
        val downloaded = localAudioFile(context, narratorId, bookId, chapterNum)
        if (downloaded.isFile && downloaded.length() > 1024) {
            audioPath = downloaded.absolutePath
        } else if (seed.audioFilePath.isNotBlank() && File(seed.audioFilePath).isFile) {
            audioPath = seed.audioFilePath
        }
        sessionLoadedFull = true
        refreshCues()
    }

    LaunchedEffect(bookId, chapterNum, translationPick, effectiveNarratorId) {
        val book = bookId
        val chapter = chapterNum
        val translation = translationPick
        val narrator = narratorForTranslation(translation, effectiveNarratorId)
        sessionLoadedFull = false
        val seed = withContext(Dispatchers.IO) {
            TimemarkStore.editorSeed(context, translation.code, book, chapter, narrator.id)
        }
        if (book != bookId || chapter != chapterNum || translation != translationPick) return@LaunchedEffect
        applyEditorSeed(seed, narrator.id)
    }

    var selectedVerse by remember { mutableIntStateOf(1) }
    var noteDraft by remember { mutableStateOf("") }
    var pendingImagePath by remember { mutableStateOf<String?>(null) }

    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackSpeed by remember {
        val saved = context.getSharedPreferences("timemark_editor_layout", android.content.Context.MODE_PRIVATE)
            .getFloat("speed", 1f)
        mutableFloatStateOf(saved)
    }
    val speedChoices = listOf(1f, 1.25f, 1.5f, 2f, 2.5f, 3f)

    fun applyPlaybackSpeed(mp: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val playing = try {
            mp.isPlaying
        } catch (_: Exception) {
            false
        }
        try {
            mp.playbackParams = PlaybackParams().setSpeed(speed)
            if (!playing && mp.isPlaying) mp.pause()
        } catch (_: Exception) {
        }
    }

    val canon = BibleCanon.byId(bookId)
    val chapterLoad = rememberLoadedChapter(library, translationPick, bookId, chapterNum)
    val verses = when (chapterLoad) {
        is BibleChapterLoadState.Ready -> chapterLoad.chapter.verses
        else -> emptyList()
    }

    LaunchedEffect(bookId, chapterNum, verses) {
        if (verses.isNotEmpty()) {
            selectedVerse = verses.first().number
        }
    }

    val audioPickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "timemark_audio").apply { mkdirs() }
                val dest = File(dir, "tm_${System.currentTimeMillis()}.mp3")
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    dest.outputStream().use { out -> inp.copyTo(out) }
                }
                withContext(Dispatchers.Main) {
                    audioPath = dest.absolutePath
                    Toast.makeText(context, context.getString(R.string.timemark_toast_audio_selected), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "audio copy", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.timemark_toast_audio_copy_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val imagePickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "timemark_attachments").apply { mkdirs() }
                val ext = context.contentResolver.getType(uri)
                    ?.substringAfterLast('/')?.take(4) ?: "jpg"
                val dest = File(dir, "img_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    dest.outputStream().use { out -> inp.copyTo(out) }
                }
                withContext(Dispatchers.Main) {
                    pendingImagePath = dest.absolutePath
                    Toast.makeText(context, context.getString(R.string.timemark_toast_image_for_mark), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "image copy", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.timemark_toast_image_save_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var showImageSourceSheet by remember { mutableStateOf(false) }
    var showMediaLibPicker by remember { mutableStateOf(false) }
    val bibleImageLib = remember { BibleImageLibrary(context) }

    if (showImageSourceSheet) {
        AttachFileSourceSheet(
            onDismiss = { showImageSourceSheet = false },
            onPickDeviceFile = { imagePickLauncher.launch("image/*") },
            onPickFromMediaLibrary = { showMediaLibPicker = true },
        )
    }
    if (showMediaLibPicker) {
        MediaLibraryImagePickerSheet(
            images = mediaLibraryImages,
            onDismiss = { showMediaLibPicker = false },
            onSelect = { img ->
                scope.launch(Dispatchers.IO) {
                    val r = bibleImageLib.copyToTimemarkPath(img)
                    withContext(Dispatchers.Main) {
                        r.onSuccess { path ->
                            pendingImagePath = path
                            Toast.makeText(
                                context,
                                context.getString(R.string.timemark_toast_image_for_mark),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }.onFailure { e ->
                            Toast.makeText(
                                context,
                                e.message ?: context.getString(R.string.timemark_toast_image_save_failed),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
            },
        )
    }

    DisposableEffect(audioPath) {
        val path = audioPath
        if (path.isNullOrBlank()) {
            player?.release()
            player = null
            positionMs = 0L
            durationMs = 0L
            isPlaying = false
            onDispose { }
        } else {
            val mp = MediaPlayer()
            var prepared = false
            try {
                mp.setDataSource(path)
                mp.prepare()
                mp.setOnCompletionListener {
                    isPlaying = false
                    positionMs = mp.duration.toLong()
                }
                player = mp
                durationMs = mp.duration.toLong()
                positionMs = 0L
                applyPlaybackSpeed(mp, playbackSpeed)
                prepared = true
            } catch (e: Exception) {
                Log.e(TAG, "prepare", e)
                mp.release()
                Toast.makeText(context, context.getString(R.string.timemark_toast_audio_open_failed), Toast.LENGTH_SHORT).show()
            }
            onDispose {
                if (prepared) {
                    try {
                        mp.release()
                    } catch (_: Exception) {
                    }
                    player = null
                }
            }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(250)
            player?.let { p ->
                if (p.isPlaying) {
                    positionMs = p.currentPosition.toLong()
                }
            }
        }
    }

    var showLoadDialog by remember { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }
    var showGithubDialog by remember { mutableStateOf(false) }
    var loadDialogRefresh by remember { mutableIntStateOf(0) }
    var showDeleteChapterDialog by remember { mutableStateOf(false) }
    var showDeleteBookDialog by remember { mutableStateOf(false) }

    fun addMarkCue(verseNum: Int) {
        val path = audioPath
        if (path.isNullOrBlank()) {
            Toast.makeText(context, context.getString(R.string.timemark_toast_pick_audio), Toast.LENGTH_SHORT).show()
            return
        }
        if (verses.isEmpty()) {
            Toast.makeText(context, context.getString(R.string.timemark_toast_no_chapter_text), Toast.LENGTH_SHORT).show()
            return
        }
        val atts = buildList {
            pendingImagePath?.let { p ->
                add(TimemarkAttachment(kind = "image", path = p))
            }
        }
        val note = noteDraft.trim().takeIf { it.isNotEmpty() }
        cues.add(
            TimemarkCue(
                timeMs = positionMs,
                verseStart = verseNum,
                verseEnd = null,
                note = note,
                attachments = atts,
            ),
        )
        pendingImagePath = null
        noteDraft = ""
        selectedVerse = verseNum
        refreshCues()
        Toast.makeText(context, context.getString(R.string.timemark_toast_mark_added), Toast.LENGTH_SHORT).show()
    }

    val loadDialogRows = remember(showLoadDialog, context, loadDialogRefresh) {
        if (!showLoadDialog) emptyList()
        else TimemarkStore.listProjectFiles(context).map { f ->
            val id = f.nameWithoutExtension
            Triple(id, f, TimemarkStore.load(context, id))
        }
    }

    fun shareTimemarks(shareScope: TimemarkShareScope) {
        scope.launch {
            try {
                val zip = withContext(Dispatchers.IO) {
                    TimemarkSharePackage.exportToZip(
                        context = context,
                        scope = shareScope,
                        translationCode = translationPick.code,
                        bookId = bookId,
                        chapter = chapterNum,
                    )
                }
                val shareUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    zip,
                )
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(send, context.getString(R.string.timemark_share_chooser_title)),
                )
            } catch (_: TimemarkSharePackage.NothingToExportException) {
                Toast.makeText(context, R.string.timemark_share_empty, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e(TAG, "share timemarks", e)
                Toast.makeText(context, R.string.timemark_share_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun shareGithubPack(shareScope: TimemarkShareScope) {
        scope.launch {
            try {
                val zip = withContext(Dispatchers.IO) {
                    TimemarkSharePackage.exportGithubPackZip(
                        context = context,
                        scope = shareScope,
                        translationCode = translationPick.code,
                        bookId = bookId,
                        chapter = chapterNum,
                    )
                }
                val shareUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    zip,
                )
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(send, context.getString(R.string.timemark_github_export_chooser)),
                )
            } catch (_: TimemarkSharePackage.NothingToExportException) {
                Toast.makeText(context, R.string.timemark_share_empty, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e(TAG, "export github timemarks", e)
                Toast.makeText(context, R.string.timemark_share_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importTimemarkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val tmp = File(context.cacheDir, "timemark_import_${System.currentTimeMillis()}.zip")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output) }
                } ?: run {
                    Toast.makeText(context, R.string.timemark_import_failed, Toast.LENGTH_SHORT).show()
                    return@launch
                }
                when (
                    val outcome = withContext(Dispatchers.IO) {
                        TimemarkSharePackage.importFromZip(context, tmp)
                    }
                ) {
                    is TimemarkShareImportOutcome.Ok -> {
                        loadDialogRefresh++
                        Toast.makeText(
                            context,
                            context.getString(R.string.timemark_import_ok, outcome.imported),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    is TimemarkShareImportOutcome.Err -> {
                        val msgRes = when (outcome.error) {
                            TimemarkShareImportError.MISSING_MANIFEST,
                            TimemarkShareImportError.IO_OR_PARSE,
                            -> R.string.timemark_import_failed
                            TimemarkShareImportError.WRONG_FORMAT -> R.string.timemark_import_wrong_format
                            TimemarkShareImportError.FULL_APP_BACKUP -> R.string.timemark_import_full_backup
                            TimemarkShareImportError.NO_PROJECTS -> R.string.timemark_import_empty
                        }
                        Toast.makeText(context, msgRes, Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "import timemarks", e)
                Toast.makeText(context, R.string.timemark_import_failed, Toast.LENGTH_SHORT).show()
            } finally {
                runCatching { tmp.delete() }
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    TextButton(onClick = { showLoadDialog = true }) {
                        Text(stringResource(R.string.timemark_editor_open))
                    }
                    IconButton(onClick = { showShareMenu = true }) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = stringResource(R.string.timemark_share_menu_cd),
                        )
                    }
                    DropdownMenu(
                        expanded = showShareMenu,
                        onDismissRequest = { showShareMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.timemark_share_chapter)) },
                            onClick = {
                                showShareMenu = false
                                shareTimemarks(TimemarkShareScope.CHAPTER)
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.timemark_share_book)) },
                            onClick = {
                                showShareMenu = false
                                shareTimemarks(TimemarkShareScope.BOOK)
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.timemark_share_all)) },
                            onClick = {
                                showShareMenu = false
                                shareTimemarks(TimemarkShareScope.ALL)
                            },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.timemark_github_export_all)) },
                            onClick = {
                                showShareMenu = false
                                shareGithubPack(TimemarkShareScope.ALL)
                            },
                            leadingIcon = { Icon(Icons.Default.CloudDownload, contentDescription = null) },
                        )
                    }
                    IconButton(onClick = { showGithubDialog = true }) {
                        Icon(
                            Icons.Default.CloudDownload,
                            contentDescription = stringResource(R.string.timemark_github_cd),
                        )
                    }
                    IconButton(
                        onClick = {
                            importTimemarkLauncher.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/x-zip-compressed",
                                    "application/octet-stream",
                                ),
                            )
                        },
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = stringResource(R.string.timemark_import_cd),
                        )
                    }
                    IconButton(
                        onClick = {
                            if (!sessionLoadedFull) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.timemark_toast_wait_marks),
                                    Toast.LENGTH_SHORT,
                                ).show()
                                return@IconButton
                            }
                            val path = audioPath
                            if (path.isNullOrBlank()) {
                                Toast.makeText(context, context.getString(R.string.timemark_toast_pick_audio), Toast.LENGTH_SHORT).show()
                                return@IconButton
                            }
                            val narrator = narratorForTranslation(translationPick, effectiveNarratorId)
                            val persisted = TimemarkEffective.cuesToPersist(
                                bundledCues,
                                cues.toList(),
                                sessionLoadedFull = true,
                            )
                            val saved = TimemarkStore.saveChapterOverride(
                                context = context,
                                translationCode = translationPick.code,
                                bookId = bookId,
                                chapter = chapterNum,
                                narratorId = narrator.id,
                                title = title.ifBlank { context.getString(R.string.timemark_untitled_project) },
                                audioFilePath = path,
                                cues = persisted,
                            )
                            projectId = saved.id
                            Toast.makeText(context, context.getString(R.string.timemark_toast_saved), Toast.LENGTH_SHORT).show()
                        },
                    ) {
                        Icon(Icons.Default.Save, contentDescription = stringResource(R.string.timemark_editor_save_cd))
                    }
                },
            )
        },
    ) { padding ->
        val formScrollState = rememberScrollState()
        val density = LocalDensity.current
        val editorLayout = rememberTimemarkEditorLayout()
        var resizeFields by remember { mutableStateOf(false) }
        val fieldText = MaterialTheme.typography.bodyMedium.let { base ->
            base.copy(
                fontSize = base.fontSize * editorLayout.textScale,
                lineHeight = base.lineHeight * editorLayout.textScale,
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = editorLayout.sidePadDp.dp)
                .fillMaxSize(),
        ) {
            val maxH = maxHeight
            val minVersesH = 96.dp
            val reservedBottom = 128.dp
            val maxVersesH = (maxH - reservedBottom).coerceAtLeast(minVersesH)

            var versesPaneHeight by remember { mutableStateOf(0.dp) }
            LaunchedEffect(maxH, editorLayout.versesFraction) {
                versesPaneHeight = (maxH * editorLayout.versesFraction).coerceIn(minVersesH, maxVersesH)
            }

            Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(formScrollState),
            ) {
                val heroMarks = remember(cuesVersion) { cues.size }
                TmHeroCard(
                    title = title.ifBlank { "${canon?.abbrRu ?: bookId} $chapterNum" },
                    subtitle = "${canon?.nameRu ?: bookId} · глава $chapterNum · ${translationPick.labelRu}",
                    stats = listOf(
                        "$heroMarks" to "меток",
                        "${verses.size}" to "стихов",
                        (if (audioPath.isNullOrBlank()) "нет" else "есть") to "аудио",
                    ),
                    hint = stringResource(R.string.timemark_editor_hint),
                )
                Spacer(Modifier.height(10.dp))
                TimemarkLayoutCard(
                    layout = editorLayout,
                    resizeOn = resizeFields,
                    onResizeOn = { resizeFields = it },
                    onChange = { editorLayout.update(it) },
                )
                Spacer(Modifier.height(10.dp))

                TmSectionCard(
                    icon = Icons.Default.Tune,
                    title = "Проект",
                    gradient = TmProjectGradient,
                ) {
                ResizableTextSlot(
                    enabled = resizeFields,
                    size = editorLayout.sizeOf("title", editorLayout.widthFraction, editorLayout.fieldHeightDp),
                    onResize = { w, h -> editorLayout.resizeField("title", w, h) },
                ) { slot ->
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        modifier = slot,
                        label = { Text(stringResource(R.string.timemark_project_name)) },
                        singleLine = true,
                        textStyle = fieldText,
                    )
                }
            Spacer(Modifier.height(8.dp))

            var bookMenuOpen by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = bookMenuOpen,
                onExpandedChange = { bookMenuOpen = it },
            ) {
                ResizableTextSlot(
                    enabled = resizeFields,
                    size = editorLayout.sizeOf("book", editorLayout.widthFraction, editorLayout.fieldHeightDp),
                    onResize = { w, h -> editorLayout.resizeField("book", w, h) },
                ) { slot ->
                    OutlinedTextField(
                        value = BibleCanon.byId(bookId)?.nameRu ?: bookId,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.timemark_book)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = bookMenuOpen) },
                        modifier = slot.menuAnchor(),
                        textStyle = fieldText,
                    )
                }
                DropdownMenu(
                    expanded = bookMenuOpen,
                    onDismissRequest = { bookMenuOpen = false },
                    modifier = Modifier.heightIn(max = 320.dp),
                ) {
                    BibleCanon.allBooks.forEach { b ->
                        DropdownMenuItem(
                            text = { Text(b.nameRu) },
                            onClick = {
                                bookId = b.id
                                chapterNum = 1
                                bookMenuOpen = false
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.timemark_chapter_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                val maxCh = canon?.chapters ?: 1
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    (1..maxCh).forEach { ch ->
                        TmGradientPill(
                            text = "$ch",
                            selected = chapterNum == ch,
                            gradient = TmProjectGradient,
                            onClick = { chapterNum = ch },
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            var transMenuOpen by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = transMenuOpen,
                onExpandedChange = { transMenuOpen = it },
            ) {
                ResizableTextSlot(
                    enabled = resizeFields,
                    size = editorLayout.sizeOf("translation", editorLayout.widthFraction, editorLayout.fieldHeightDp),
                    onResize = { w, h -> editorLayout.resizeField("translation", w, h) },
                ) { slot ->
                    OutlinedTextField(
                        value = translationPick.labelRu,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.timemark_translation)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = transMenuOpen) },
                        modifier = slot.menuAnchor(),
                        textStyle = fieldText,
                    )
                }
                DropdownMenu(
                    expanded = transMenuOpen,
                    onDismissRequest = { transMenuOpen = false },
                ) {
                    TranslationId.entries.forEach { tid ->
                        DropdownMenuItem(
                            text = { Text(tid.labelRu) },
                            onClick = {
                                translationPick = tid
                                transMenuOpen = false
                            },
                        )
                    }
                }
            }
                }

            Spacer(Modifier.height(12.dp))
            TmSectionCard(
                icon = Icons.Default.GraphicEq,
                title = stringResource(R.string.timemark_audio_section),
                gradient = TmAudioGradient,
            ) {
            val narrator = narratorForTranslation(translationPick, effectiveNarratorId)
            val downloaded = remember(bookId, chapterNum, narrator.id, effectiveNarratorId) {
                localAudioFile(context, narrator.id, bookId, chapterNum)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TmGradientPill(
                    text = stringResource(R.string.timemark_pick_file),
                    selected = true,
                    gradient = TmAudioGradient,
                    onClick = { audioPickLauncher.launch("audio/*") },
                )
                if (downloaded.exists() && downloaded.length() > 1024) {
                    TmGradientPill(
                        text = stringResource(R.string.timemark_downloaded_narration),
                        selected = audioPath == downloaded.absolutePath,
                        gradient = TmAudioGradient,
                        onClick = { audioPath = downloaded.absolutePath },
                    )
                }
            }
            Text(
                audioPath?.let { File(it).name } ?: stringResource(R.string.timemark_audio_not_chosen),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (audioPath.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else TmAudioGradient.first(),
                maxLines = 1,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(TmAudioGradient.first().copy(alpha = 0.07f))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TmPlayButton(
                    playing = isPlaying,
                    enabled = player != null,
                    onClick = {
                        val p = player ?: return@TmPlayButton
                        if (p.isPlaying) {
                            p.pause()
                            isPlaying = false
                        } else {
                            p.start()
                            isPlaying = true
                        }
                    },
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            formatMs(positionMs),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            " / ${formatMs(durationMs)}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }
                    if (durationMs > 0) {
                        Slider(
                            value = positionMs.toFloat(),
                            onValueChange = { v ->
                                player?.seekTo(v.toInt())
                                positionMs = v.toLong()
                            },
                            valueRange = 0f..durationMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = TmAudioGradient.last(),
                                activeTrackColor = TmAudioGradient.first(),
                                inactiveTrackColor = TmAudioGradient.first().copy(alpha = 0.18f),
                            ),
                        )
                    }
                }
            }
            Text("Скорость озвучки", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                speedChoices.forEach { speed ->
                    TmGradientPill(
                        text = if (speed % 1f == 0f) "${speed.toInt()}×" else "${speed}×",
                        selected = playbackSpeed == speed,
                        gradient = TmAudioGradient,
                        onClick = {
                            playbackSpeed = speed
                            context.getSharedPreferences(
                                "timemark_editor_layout",
                                android.content.Context.MODE_PRIVATE,
                            ).edit().putFloat("speed", speed).apply()
                            player?.let { applyPlaybackSpeed(it, speed) }
                        },
                    )
                }
            }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            ) {
                TextButton(onClick = { showDeleteChapterDialog = true }) {
                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.timemark_delete_chapter),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                TextButton(onClick = { showDeleteBookDialog = true }) {
                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.timemark_delete_book),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (hasBundled) {
                    TextButton(onClick = { showResetBundledDialog = true }) {
                        Text(
                            stringResource(R.string.timemark_reset_bundled),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
            }

            Spacer(Modifier.height(10.dp))
            val markedVerses = remember(cuesVersion) { cues.map { it.verseStart }.toSet() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TmIconBadge(Icons.AutoMirrored.Filled.MenuBook, TmVersesGradient, size = 30)
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.timemark_verses_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${markedVerses.size}/${verses.size}",
                    color = TmVersesGradient.first(),
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            if (verses.isEmpty()) {
                Text(
                    stringResource(R.string.timemark_no_text_for_book),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .height(versesPaneHeight)
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(verses, key = { it.number }) { verse ->
                        TmVerseRow(
                            number = verse.number,
                            text = verse.text,
                            selected = selectedVerse == verse.number,
                            marked = verse.number in markedVerses,
                            textStyle = fieldText,
                            onClick = { addMarkCue(verse.number) },
                        )
                    }
                }
                TimemarkVersesHeightSplitter(
                    onDragDeltaPx = { dragPx ->
                        versesPaneHeight = with(density) {
                            (versesPaneHeight + dragPx.toDp()).coerceIn(minVersesH, maxVersesH)
                        }
                        val fraction = if (maxH.value <= 0f) editorLayout.versesFraction
                        else (versesPaneHeight.value / maxH.value).coerceIn(0.18f, 0.72f)
                        editorLayout.update(editorLayout.current.copy(versesFraction = fraction))
                    },
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
            Spacer(Modifier.height(12.dp))
            ResizableTextSlot(
                enabled = resizeFields,
                size = editorLayout.sizeOf("note", editorLayout.widthFraction, editorLayout.noteHeightDp),
                onResize = { w, h -> editorLayout.resizeField("note", w, h) },
            ) { slot ->
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    modifier = slot,
                    label = { Text(stringResource(R.string.timemark_note_hint)) },
                    textStyle = fieldText,
                    minLines = 3,
                    maxLines = 8,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { showImageSourceSheet = true }) {
                    Icon(Icons.Default.Image, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.timemark_image_for_mark))
                }
                pendingImagePath?.let {
                    Text(File(it).name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 8.dp))
                }
            }

            Spacer(Modifier.height(8.dp))
            val sortedCues = remember(cuesVersion) { cues.sortedBy { it.timeMs } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TmIconBadge(Icons.Default.Timer, TmMarksGradient, size = 30)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Метки", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(
                        stringResource(R.string.timemark_marks_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text("${sortedCues.size}", color = TmMarksGradient.first(), fontWeight = FontWeight.Black, fontSize = 20.sp)
            }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                items(sortedCues.size, key = { i -> "${sortedCues[i].timeMs}-${sortedCues[i].verseStart}-$i" }) { idx ->
                    val cue = sortedCues[idx]
                    TmCueRow(
                        time = formatMs(cue.timeMs),
                        verse = cue.verseStart,
                        note = cue.note,
                        attachments = cue.attachments
                            .filter { it.kind != "image" }
                            .takeIf { it.isNotEmpty() }
                            ?.joinToString { context.getString(R.string.timemark_attachment_text) },
                        hasImage = cue.attachments.any { it.kind == "image" },
                        onDelete = {
                            cues.remove(cue)
                            refreshCues()
                        },
                    )
                }
            }
            }
        }
        }
    }

    if (showLoadDialog) {
        AlertDialog(
            onDismissRequest = { showLoadDialog = false },
            title = { Text(stringResource(R.string.timemark_saved_projects_title)) },
            text = {
                Column {
                    if (loadDialogRows.isEmpty()) {
                        Text(stringResource(R.string.timemark_no_saved_projects))
                    } else {
                        loadDialogRows.forEach { (id, _, preview) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = {
                                        val loaded = preview ?: TimemarkStore.load(context, id) ?: return@TextButton
                                        val sameChapter = loaded.translationCode == translationPick.code &&
                                            loaded.bookId == bookId &&
                                            loaded.chapter == chapterNum
                                        val base = if (sameChapter) bundledCues else emptyList()
                                        projectId = loaded.id
                                        title = loaded.title
                                        bookId = loaded.bookId
                                        chapterNum = loaded.chapter
                                        translationPick = TranslationId.fromCode(loaded.translationCode)
                                        audioPath = loaded.audioFilePath
                                        val merged = TimemarkEffective.mergeCues(
                                            base,
                                            loaded.cues,
                                            overlayComplete = loaded.cueOverlay == "complete" ||
                                                TimemarkEffective.coversBundledVerses(loaded.cues, base),
                                        )
                                        cues.clear()
                                        cues.addAll(merged)
                                        sessionLoadedFull = true
                                        refreshCues()
                                        showLoadDialog = false
                                        Toast.makeText(context, context.getString(R.string.timemark_toast_loaded), Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    val line = preview?.let { p ->
                                        context.getString(
                                            R.string.timemark_saved_project_line,
                                            p.title,
                                            BibleCanon.byId(p.bookId)?.nameRu ?: p.bookId,
                                            p.chapter,
                                        )
                                    } ?: id
                                    Text(line, maxLines = 2)
                                }
                                IconButton(
                                    onClick = {
                                        TimemarkStore.delete(context, id)
                                        if (projectId == id) {
                                            projectId = null
                                            cues.clear()
                                            refreshCues()
                                        }
                                        loadDialogRefresh++
                                        Toast.makeText(context, context.getString(R.string.timemark_toast_project_deleted), Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.timemark_delete_saved_project_cd),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLoadDialog = false }) { Text(stringResource(R.string.timemark_close)) }
            },
        )
    }

    if (showGithubDialog) {
        TimemarkGithubDialog(
            translationCode = translationPick.code,
            bookId = bookId,
            chapter = chapterNum,
            onDismiss = { showGithubDialog = false },
            onImported = { loadDialogRefresh++ },
        )
    }

    if (showDeleteChapterDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteChapterDialog = false },
            title = { Text(stringResource(R.string.timemark_delete_chapter_title)) },
            text = { Text(stringResource(R.string.timemark_delete_chapter_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val n = TimemarkStore.deleteAllProjectsForChapter(
                            context,
                            translationPick.code,
                            bookId,
                            chapterNum,
                        )
                        val narrator = narratorForTranslation(translationPick, effectiveNarratorId)
                        applyEditorSeed(
                            TimemarkStore.editorSeed(
                                context,
                                translationPick.code,
                                bookId,
                                chapterNum,
                                narrator.id,
                            ),
                            narrator.id,
                        )
                        showDeleteChapterDialog = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.timemark_toast_projects_deleted, n),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(stringResource(R.string.timemark_delete_chapter), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteChapterDialog = false }) {
                    Text(stringResource(R.string.timemark_close))
                }
            },
        )
    }

    if (showDeleteBookDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteBookDialog = false },
            title = { Text(stringResource(R.string.timemark_delete_book_title)) },
            text = { Text(stringResource(R.string.timemark_delete_book_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val n = TimemarkStore.deleteAllProjectsForBook(context, bookId)
                        val narrator = narratorForTranslation(translationPick, effectiveNarratorId)
                        applyEditorSeed(
                            TimemarkStore.editorSeed(
                                context,
                                translationPick.code,
                                bookId,
                                chapterNum,
                                narrator.id,
                            ),
                            narrator.id,
                        )
                        showDeleteBookDialog = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.timemark_toast_projects_deleted, n),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(stringResource(R.string.timemark_delete_book), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteBookDialog = false }) {
                    Text(stringResource(R.string.timemark_close))
                }
            },
        )
    }

    if (showResetBundledDialog) {
        AlertDialog(
            onDismissRequest = { showResetBundledDialog = false },
            title = { Text(stringResource(R.string.timemark_reset_bundled_title)) },
            text = { Text(stringResource(R.string.timemark_reset_bundled_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val bundled = TimemarkStore.resetChapterToBundled(
                            context,
                            translationPick.code,
                            bookId,
                            chapterNum,
                        )
                        cues.clear()
                        cues.addAll(bundled?.cues.orEmpty())
                        bundledCues = bundled?.cues.orEmpty()
                        hasBundled = bundledCues.isNotEmpty()
                        sessionLoadedFull = true
                        refreshCues()
                        showResetBundledDialog = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.timemark_toast_reset_bundled),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(stringResource(R.string.timemark_reset_bundled))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetBundledDialog = false }) {
                    Text(stringResource(R.string.timemark_close))
                }
            },
        )
    }
}

private data class TimemarkEditorLayout(
    val textScale: Float = 1.12f,
    val fieldHeightDp: Float = 76f,
    val noteHeightDp: Float = 132f,
    val versesFraction: Float = 0.42f,
    val widthFraction: Float = 1f,
    val sidePadDp: Float = 12f,
)

private data class FieldBox(val width: Float, val height: Float)

private class TimemarkEditorLayoutState(
    initial: TimemarkEditorLayout,
    initialSizes: Map<String, FieldBox>,
    private val persist: (TimemarkEditorLayout, Map<String, FieldBox>) -> Unit,
) {
    var textScale by androidx.compose.runtime.mutableFloatStateOf(initial.textScale)
    var fieldHeightDp by androidx.compose.runtime.mutableFloatStateOf(initial.fieldHeightDp)
    var noteHeightDp by androidx.compose.runtime.mutableFloatStateOf(initial.noteHeightDp)
    var versesFraction by androidx.compose.runtime.mutableFloatStateOf(initial.versesFraction)
    var widthFraction by androidx.compose.runtime.mutableFloatStateOf(initial.widthFraction)
    var sidePadDp by androidx.compose.runtime.mutableFloatStateOf(initial.sidePadDp)
    var fieldSizes by androidx.compose.runtime.mutableStateOf(initialSizes)

    val current: TimemarkEditorLayout
        get() = TimemarkEditorLayout(
            textScale,
            fieldHeightDp,
            noteHeightDp,
            versesFraction,
            widthFraction,
            sidePadDp,
        )

    fun sizeOf(id: String, width: Float, height: Float): FieldBox =
        fieldSizes[id] ?: FieldBox(width, height)

    fun resizeField(id: String, width: Float, height: Float) {
        fieldSizes = fieldSizes + (id to FieldBox(
            width.coerceIn(0.35f, 1f),
            height.coerceIn(56f, 360f),
        ))
        persist(current, fieldSizes)
    }

    fun update(next: TimemarkEditorLayout) {
        val heightChanged = next.fieldHeightDp != fieldHeightDp
        val noteChanged = next.noteHeightDp != noteHeightDp
        val widthChanged = next.widthFraction != widthFraction
        textScale = next.textScale
        fieldHeightDp = next.fieldHeightDp
        noteHeightDp = next.noteHeightDp
        versesFraction = next.versesFraction
        widthFraction = next.widthFraction
        sidePadDp = next.sidePadDp
        if (heightChanged || widthChanged || noteChanged) {
            val nextSizes = fieldSizes.toMutableMap()
            listOf("title", "book", "translation").forEach { id ->
                val box = nextSizes[id] ?: FieldBox(next.widthFraction, next.fieldHeightDp)
                nextSizes[id] = box.copy(
                    width = if (widthChanged) next.widthFraction else box.width,
                    height = if (heightChanged) next.fieldHeightDp else box.height,
                )
            }
            val note = nextSizes["note"] ?: FieldBox(next.widthFraction, next.noteHeightDp)
            nextSizes["note"] = note.copy(
                width = if (widthChanged) next.widthFraction else note.width,
                height = if (noteChanged) next.noteHeightDp else note.height,
            )
            fieldSizes = nextSizes
        }
        persist(current, fieldSizes)
    }
}

@Composable
private fun rememberTimemarkEditorLayout(): TimemarkEditorLayoutState {
    val context = LocalContext.current
    return remember {
        val prefs = context.getSharedPreferences("timemark_editor_layout", android.content.Context.MODE_PRIVATE)
        val initial = TimemarkEditorLayout(
            textScale = prefs.getFloat("text", 1.12f),
            fieldHeightDp = prefs.getFloat("field", 76f),
            noteHeightDp = prefs.getFloat("note", 132f),
            versesFraction = prefs.getFloat("verses", 0.42f),
            widthFraction = prefs.getFloat("width", 1f),
            sidePadDp = prefs.getFloat("pad", 12f),
        )
        TimemarkEditorLayoutState(initial, decodeFieldBoxes(prefs.getString("sizes", null))) { layout, sizes ->
            prefs.edit()
                .putFloat("text", layout.textScale)
                .putFloat("field", layout.fieldHeightDp)
                .putFloat("note", layout.noteHeightDp)
                .putFloat("verses", layout.versesFraction)
                .putFloat("width", layout.widthFraction)
                .putFloat("pad", layout.sidePadDp)
                .putString("sizes", encodeFieldBoxes(sizes))
                .apply()
        }
    }
}

private fun encodeFieldBoxes(sizes: Map<String, FieldBox>): String =
    sizes.entries.joinToString(";") { (id, box) -> "$id:${box.width}:${box.height}" }

private fun decodeFieldBoxes(raw: String?): Map<String, FieldBox> {
    if (raw.isNullOrBlank()) return emptyMap()
    return raw.split(';').mapNotNull { part ->
        val bits = part.split(':')
        if (bits.size != 3) return@mapNotNull null
        val width = bits[1].toFloatOrNull() ?: return@mapNotNull null
        val height = bits[2].toFloatOrNull() ?: return@mapNotNull null
        bits[0] to FieldBox(width, height)
    }.toMap()
}

@Composable
private fun TimemarkLayoutCard(
    layout: TimemarkEditorLayoutState,
    resizeOn: Boolean,
    onResizeOn: (Boolean) -> Unit,
    onChange: (TimemarkEditorLayout) -> Unit,
) {
    val current = layout.current
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    "Окна и текст",
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = { onResizeOn(!resizeOn) }) {
                    Text(if (resizeOn) "Готово" else "Настроить")
                }
            }
            if (resizeOn) {
                Text(
                    "У каждого поля три ручки: справа — ширина, снизу — высота, угол — сразу оба размера.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LayoutSlider("Размер текста", current.textScale, 0.9f, 1.7f) {
                    onChange(current.copy(textScale = it))
                }
                LayoutSlider("Высота полей", current.fieldHeightDp, 64f, 140f) {
                    onChange(current.copy(fieldHeightDp = it))
                }
                LayoutSlider("Высота заметки", current.noteHeightDp, 88f, 240f) {
                    onChange(current.copy(noteHeightDp = it))
                }
                LayoutSlider("Окно стихов", current.versesFraction, 0.2f, 0.7f) {
                    onChange(current.copy(versesFraction = it))
                }
                LayoutSlider("Ширина полей", current.widthFraction, 0.55f, 1f) {
                    onChange(current.copy(widthFraction = it))
                }
                LayoutSlider("Поля по краям", current.sidePadDp, 0f, 36f) {
                    onChange(current.copy(sidePadDp = it))
                }
                TextButton(
                    onClick = {
                        layout.fieldSizes = emptyMap()
                        onChange(TimemarkEditorLayout())
                    },
                ) { Text("Как по умолчанию") }
            }
        }
    }
}

private enum class ResizeEdge { Horizontal, Vertical, Corner }

@Composable
private fun ResizableTextSlot(
    enabled: Boolean,
    size: FieldBox,
    onResize: (width: Float, height: Float) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val latestSize = rememberUpdatedState(size)
    val latestResize = rememberUpdatedState(onResize)
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val parent = maxWidth
        val parentPx = with(density) { parent.toPx() }.coerceAtLeast(1f)
        val fieldW = parent * size.width.coerceIn(0.35f, 1f)
        val fieldH = size.height.dp
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (enabled) fieldH + 16.dp else fieldH)
                .pointerInput(enabled, parentPx) {
                    if (!enabled) return@pointerInput
                    val grip = 28.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            pass = PointerEventPass.Initial,
                            requireUnconsumed = false,
                        )
                        val current = latestSize.value
                        val boxW = parentPx * current.width.coerceIn(0.35f, 1f)
                        val boxH = with(density) { current.height.dp.toPx() }
                        val x = down.position.x
                        val y = down.position.y
                        val onRight = x >= boxW - grip && x <= boxW + grip && y >= 0f && y <= boxH + grip
                        val onBottom = y >= boxH - grip && y <= boxH + grip && x >= 0f && x <= boxW + grip
                        val edge = when {
                            onRight && onBottom -> ResizeEdge.Corner
                            onRight -> ResizeEdge.Horizontal
                            onBottom -> ResizeEdge.Vertical
                            else -> null
                        }
                        if (edge == null) return@awaitEachGesture
                        down.consume()
                        var width = current.width
                        var height = current.height
                        var last = down.position
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            val delta = change.position - last
                            last = change.position
                            if (edge != ResizeEdge.Vertical) {
                                width = (width + delta.x / parentPx).coerceIn(0.35f, 1f)
                            }
                            if (edge != ResizeEdge.Horizontal) {
                                height = (height + with(density) { delta.y.toDp().value }).coerceIn(56f, 360f)
                            }
                            latestResize.value(width, height)
                        }
                    }
                },
        ) {
            Box(
                Modifier
                    .width(fieldW)
                    .height(fieldH)
                    .then(
                        if (enabled) {
                            Modifier.border(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(12.dp),
                            )
                        } else {
                            Modifier
                        },
                    ),
            ) {
                content(Modifier.fillMaxSize())
            }
            if (enabled) {
                val scheme = MaterialTheme.colorScheme
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(start = fieldW - 11.dp, top = fieldH / 2 - 18.dp)
                        .width(22.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(scheme.primary),
                )
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(start = fieldW / 2 - 18.dp, top = fieldH - 11.dp)
                        .width(36.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(scheme.primary),
                )
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(start = fieldW - 14.dp, top = fieldH - 14.dp)
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(scheme.tertiary),
                )
            }
        }
    }
}

@Composable
private fun LayoutSlider(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    onChange: (Float) -> Unit,
) {
    Text(label, style = MaterialTheme.typography.labelMedium)
    Slider(
        value = value.coerceIn(min, max),
        onValueChange = onChange,
        valueRange = min..max,
    )
}

@Composable
private fun TimemarkVersesHeightSplitter(
    onDragDeltaPx: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val desc = stringResource(R.string.timemark_verses_splitter_cd)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .semantics { contentDescription = desc }
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    onDragDeltaPx(dragAmount)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        HorizontalDivider(
            modifier = Modifier.fillMaxWidth(0.88f),
            thickness = 3.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
        )
    }
}

private fun timemarkProjectSuffix(translation: TranslationId): String = when (translation) {
    TranslationId.SYNODAL -> "син"
    TranslationId.BTI -> "кулаков"
    TranslationId.RBO -> "рбо"
    TranslationId.NRT -> "нрп"
    TranslationId.WEB -> "web"
    TranslationId.INTERLINEAR -> "подстр"
    TranslationId.INTERLINEAR_ALEXEEV -> "алекс"
    TranslationId.INTERLINEAR_ZHUROMSKY -> "жур"
}

private val timemarkProjectSuffixes = listOf("син", "кулаков", "клаков", "рбо", "нрп", "web", "подстр", "алекс", "жур")

private fun stripTimemarkProjectSuffix(title: String): String {
    val trimmed = title.trim()
    val suffix = timemarkProjectSuffixes.firstOrNull { trimmed.endsWith(" $it", ignoreCase = true) }
        ?: return trimmed
    return trimmed.dropLast(suffix.length + 1).trimEnd()
}

private fun isAutoTimemarkTitleBase(base: String): Boolean =
    Regex("""^.+ \d+$""").matches(base.trim())

private fun formatMs(ms: Long): String {
    val s = (ms / 1000).toInt()
    val m = s / 60
    val r = s % 60
    return "%d:%02d".format(m, r)
}
