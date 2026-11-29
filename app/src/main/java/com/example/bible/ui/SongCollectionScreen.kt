package com.example.bible.ui

import android.content.res.Configuration
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import com.example.bible.ui.theme.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.example.bible.R
import com.example.bible.ui.theme.PesnopenieMaterialTheme
import com.example.bible.data.AudioPlayerHolder
import com.example.bible.data.FonkiExtractor
import com.example.bible.data.FonkiSong
import com.example.bible.data.SongCatalogHit
import com.example.bible.data.AppUsageEvents
import com.example.bible.data.SongItem
import com.example.bible.data.SongLyricCue
import com.example.bible.data.SongLinkBundle
import com.example.bible.data.SongShareImportError
import com.example.bible.data.SongShareImportOutcome
import com.example.bible.data.SongSharePackage
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import com.example.bible.data.SongChordMarkup
import com.example.bible.data.decodeHtmlEntities
import com.example.bible.data.currentLineIndexForSong
import com.example.bible.data.dropLyricCuesForAudio
import com.example.bible.data.lyricCuesForAudio
import com.example.bible.data.retargetLyricCues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "SongCollection"

@Composable
private fun pesnopenieListHorizontalPadding(): Dp {
    return if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        8.dp
    } else {
        16.dp
    }
}

@Composable
private fun pesnopenieSongTextHorizontalPadding(): Dp {
    return if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        4.dp
    } else {
        16.dp
    }
}

private fun playFile(context: android.content.Context, path: String, mimeType: String) {
    try {
        val uri = if (path.startsWith("http://") || path.startsWith("https://")) {
            Uri.parse(path)
        } else {
            val file = File(path)
            if (!file.exists()) {
                Toast.makeText(context, "Файл не найден", Toast.LENGTH_SHORT).show()
                return
            }
            FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Log.e(TAG, "playFile failed: $path", e)
        Toast.makeText(context, "Не удалось воспроизвести", Toast.LENGTH_SHORT).show()
    }
}

private fun playSongAudio(context: android.content.Context, song: SongItem, path: String) {
    if (!File(path).exists()) {
        Toast.makeText(context, "Аудиофайл не найден", Toast.LENGTH_SHORT).show()
        return
    }
    AudioPlayerHolder.play(path, song.title)
}

private suspend fun copyAudioUriToSongsDir(
    context: android.content.Context,
    uri: Uri,
): Pair<String, String>? {
    return try {
        val dir = File(context.filesDir, "songs_audio").apply { mkdirs() }
        val ext = context.contentResolver.getType(uri)
            ?.substringAfterLast('/')?.take(4) ?: "mp3"
        val dest = File(dir, "aud_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { inp ->
            dest.outputStream().use { out -> inp.copyTo(out) }
        } ?: return null
        val label = queryUriDisplayName(context, uri)
            ?: run {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(dest.absolutePath)
                    mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                } finally {
                    mmr.release()
                }
            }?.takeIf { it.isNotBlank() }
            ?: dest.nameWithoutExtension
        dest.absolutePath to label
    } catch (e: Exception) {
        Log.e(TAG, "copyAudioUriToSongsDir", e)
        null
    }
}

private fun queryUriDisplayName(context: android.content.Context, uri: Uri): String? {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (nameIdx >= 0 && cursor.moveToFirst()) {
            return cursor.getString(nameIdx)?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
        }
    }
    return null
}

private enum class SharePickKind { ZIP, LINKS }

private fun shareSongLinksPackage(
    context: android.content.Context,
    scope: kotlinx.coroutines.CoroutineScope,
    songs: List<SongItem>,
) {
    scope.launch {
        val linkable = SongLinkBundle.linkableSongs(songs)
        if (linkable.isEmpty()) {
            Toast.makeText(context, R.string.song_links_share_cannot, Toast.LENGTH_SHORT).show()
            return@launch
        }
        try {
            val jsonFile = withContext(Dispatchers.IO) {
                SongLinkBundle.exportToJsonFile(context, linkable)
            }
            val jsonText = withContext(Dispatchers.IO) { jsonFile.readText() }
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                jsonFile,
            )
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_TEXT, jsonText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(send, context.getString(R.string.song_links_share_chooser_title)),
            )
        } catch (e: Exception) {
            Log.e(TAG, "share song links", e)
            Toast.makeText(context, R.string.song_links_share_failed, Toast.LENGTH_SHORT).show()
        }
    }
}

private fun importSongLinksFromText(
    context: android.content.Context,
    scope: kotlinx.coroutines.CoroutineScope,
    viewModel: BibleViewModel,
    text: String,
) {
    scope.launch {
        when (val outcome = SongLinkBundle.parseJson(text)) {
            is SongLinkBundle.ImportOutcome.WrongFormat -> {
                Toast.makeText(context, R.string.song_links_import_wrong_format, Toast.LENGTH_LONG).show()
            }
            is SongLinkBundle.ImportOutcome.Empty -> {
                Toast.makeText(context, R.string.song_links_import_empty, Toast.LENGTH_SHORT).show()
            }
            is SongLinkBundle.ImportOutcome.Err -> {
                Toast.makeText(context, R.string.song_links_import_failed, Toast.LENGTH_SHORT).show()
            }
            is SongLinkBundle.ImportOutcome.Ok -> {
                Toast.makeText(context, R.string.song_links_import_loading, Toast.LENGTH_SHORT).show()
                var ok = 0
                var failed = 0
                for (entry in outcome.entries) {
                    try {
                        val song = withContext(Dispatchers.IO) {
                            SongLinkBundle.materializeEntry(context, entry)
                        }
                        song.tags.forEach { viewModel.addSongTag(it) }
                        viewModel.saveSong(song)
                        ok++
                    } catch (e: Exception) {
                        Log.e(TAG, "import song links entry: ${entry.title}", e)
                        failed++
                    }
                }
                val msg = when {
                    failed == 0 -> context.getString(R.string.song_links_import_ok, ok)
                    ok == 0 -> context.getString(R.string.song_links_import_failed)
                    else -> context.getString(R.string.song_links_import_partial, ok, outcome.entries.size, failed)
                }
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }
}

private fun shareSongsPackage(
    context: android.content.Context,
    scope: kotlinx.coroutines.CoroutineScope,
    songs: List<SongItem>,
    highlightLineWhilePlaying: Boolean,
) {
    scope.launch {
        val shareable = SongSharePackage.shareableSongs(songs)
        if (shareable.isEmpty()) {
            Toast.makeText(context, R.string.song_share_cannot, Toast.LENGTH_SHORT).show()
            return@launch
        }
        try {
            val zip = withContext(Dispatchers.IO) {
                SongSharePackage.exportSongsToZip(context, shareable, highlightLineWhilePlaying)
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
            val title = if (shareable.size == 1) {
                context.getString(R.string.song_share_chooser_title)
            } else {
                context.getString(R.string.song_share_multi_chooser_title, shareable.size)
            }
            context.startActivity(Intent.createChooser(send, title))
        } catch (e: Exception) {
            Log.e(TAG, "share songs package", e)
            Toast.makeText(context, R.string.song_share_failed, Toast.LENGTH_SHORT).show()
        }
    }
}

/** Текст со ссылкой на страницу приложения в Google Play (без вложений). */
private fun shareAppPlayStoreInvite(context: android.content.Context) {
    try {
        val pkg = context.packageName
        val url = "https://play.google.com/store/apps/details?id=$pkg"
        val text = context.getString(
            R.string.song_share_app_only_body,
            context.getString(R.string.app_name),
            url,
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(
            Intent.createChooser(
                send,
                context.getString(R.string.song_share_app_only_chooser),
            ),
        )
    } catch (e: Exception) {
        Log.e(TAG, "shareAppPlayStoreInvite", e)
        Toast.makeText(context, R.string.song_share_app_only_failed, Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SongCollectionScreen(
    viewModel: BibleViewModel,
    onBack: () -> Unit,
    onOpenLists: () -> Unit = {},
    onOpenPesnVozrozhdeniya: () -> Unit = {},
    onOpenSong: ((SongItem) -> Unit)? = null,
    initialSongId: String? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val songs by viewModel.userSongs.collectAsState()
    val allTags by viewModel.songTags.collectAsState()
    val songHighlightLineWhilePlaying by viewModel.songHighlightLineWhilePlaying.collectAsState()
    val songShowChords by viewModel.songShowChords.collectAsState()
    val songShowAudioTracks by viewModel.songShowAudioTracks.collectAsState()

    var showAddSheet by remember { mutableStateOf(false) }
    var selectedSong by remember { mutableStateOf<SongItem?>(null) }
    var deleteTarget by remember { mutableStateOf<SongItem?>(null) }
    /** Список: выбор файла для воспроизведения из карточки, если дорожек несколько. */
    var audioPickList by remember { mutableStateOf<List<String>?>(null) }
    var audioPickSong by remember { mutableStateOf<SongItem?>(null) }
    var sharePickMode by remember { mutableStateOf(false) }
    var sharePickKind by remember { mutableStateOf(SharePickKind.ZIP) }
    val shareSelectedIds = remember { mutableStateListOf<String>() }
    var showShareMenu by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val playerState by AudioPlayerHolder.state.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var activeTagFilter by remember { mutableStateOf<String?>(null) }
    var quickFilter by rememberSaveable { mutableIntStateOf(0) }
    var sortAlpha by rememberSaveable { mutableStateOf(false) }
    var pesnopenieNight by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(initialSongId, songs) {
        if (!initialSongId.isNullOrBlank() && selectedSong == null) {
            selectedSong = songs.firstOrNull { it.id == initialSongId }
        }
    }
    LaunchedEffect(selectedSong?.id) {
        val song = selectedSong ?: return@LaunchedEffect
        viewModel.recordFileActivity(AppUsageEvents.TYPE_FILE, "songs", "song", song.title)
    }

    val sortedTags = remember(allTags) { allTags.sorted() }

    val importSongZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val tmp = File(context.cacheDir, "song_import_${System.currentTimeMillis()}.zip")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output) }
                } ?: run {
                    Toast.makeText(context, R.string.song_import_failed, Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val outcome = withContext(Dispatchers.IO) {
                    SongSharePackage.importFromZip(context, tmp)
                }
                when (outcome) {
                    is SongShareImportOutcome.Err -> {
                        val msgRes = when (outcome.error) {
                            SongShareImportError.MISSING_MANIFEST -> R.string.song_import_err_manifest
                            SongShareImportError.FULL_APP_BACKUP -> R.string.song_import_err_full_backup
                            SongShareImportError.WRONG_FORMAT -> R.string.song_import_err_wrong_format
                            SongShareImportError.MISSING_OR_BAD_SONG_JSON -> R.string.song_import_err_song_json
                            SongShareImportError.NO_AUDIO_REFS -> R.string.song_import_err_no_audio_refs
                            SongShareImportError.MEDIA_ENTRY_MISSING -> R.string.song_import_err_media_missing
                            SongShareImportError.IO_OR_PARSE -> R.string.song_import_err_io
                        }
                        Toast.makeText(context, msgRes, Toast.LENGTH_LONG).show()
                    }
                    is SongShareImportOutcome.Ok -> {
                        outcome.results.forEach { result ->
                            result.highlightLineWhilePlayingHint?.let { hint ->
                                viewModel.setSongHighlightLineWhilePlaying(hint)
                            }
                            result.song.tags.forEach { viewModel.addSongTag(it) }
                            viewModel.saveSong(result.song)
                        }
                        val msg = if (outcome.results.size == 1) {
                            context.getString(R.string.song_import_ok)
                        } else {
                            context.getString(R.string.song_import_multi_ok, outcome.results.size)
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "import song zip", e)
                Toast.makeText(context, R.string.song_import_failed, Toast.LENGTH_SHORT).show()
            } finally {
                runCatching { tmp.delete() }
            }
        }
    }

    val importSongLinksLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { ins ->
                        ins.readBytes().toString(Charsets.UTF_8)
                    }
                } ?: run {
                    Toast.makeText(context, R.string.song_links_import_failed, Toast.LENGTH_SHORT).show()
                    return@launch
                }
                importSongLinksFromText(context, scope, viewModel, text)
            } catch (e: Exception) {
                Log.e(TAG, "import song links file", e)
                Toast.makeText(context, R.string.song_links_import_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val filteredSongs = remember(songs, searchQuery, activeTagFilter, quickFilter, sortAlpha) {
        var list = songs
        when (quickFilter) {
            1 -> list = list.filter { SongChordMarkup.hasChords(it.lyrics) }
            2 -> list = list.filter { s -> s.audioPaths.any { File(it).exists() } }
        }
        if (sortAlpha) list = list.sortedBy { it.title.decodeHtmlEntities().lowercase() }
        if (activeTagFilter != null) {
            list = list.filter { activeTagFilter in it.tags }
        }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.lowercase()
            list = list.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.lyrics.lowercase().contains(q)
            }
        }
        list
    }

    PesnopenieMaterialTheme(useDark = pesnopenieNight) {
        Scaffold(
            topBar = {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column(
                        Modifier.windowInsetsPadding(
                            WindowInsets.statusBars.only(WindowInsetsSides.Top),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                            }
                            Text(
                                "Песнопение",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(onClick = { pesnopenieNight = !pesnopenieNight }) {
                                Icon(
                                    imageVector = if (pesnopenieNight) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = stringResource(
                                        if (pesnopenieNight) {
                                            R.string.song_section_theme_day_cd
                                        } else {
                                            R.string.song_section_theme_night_cd
                                        },
                                    ),
                                )
                            }
                            if (selectedSong == null && !sharePickMode) {
                                Box {
                                    IconButton(onClick = { showShareMenu = true }) {
                                        Icon(Icons.Filled.MoreVert, contentDescription = "Ещё")
                                    }
                                    DropdownMenu(
                                        expanded = showShareMenu,
                                        onDismissRequest = { showShareMenu = false },
                                    ) {
                                        val shareableCount = remember(songs) {
                                            SongSharePackage.shareableSongs(songs).size
                                        }
                                        val linkableCount = remember(songs) {
                                            SongLinkBundle.linkableSongs(songs).size
                                        }
                                        if (shareableCount > 0) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(stringResource(R.string.song_share_all_action, shareableCount))
                                                },
                                                onClick = {
                                                    showShareMenu = false
                                                    shareSongsPackage(
                                                        context,
                                                        scope,
                                                        songs,
                                                        songHighlightLineWhilePlaying,
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Share, contentDescription = null)
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.song_share_pick_action)) },
                                                onClick = {
                                                    showShareMenu = false
                                                    sharePickKind = SharePickKind.ZIP
                                                    sharePickMode = true
                                                    shareSelectedIds.clear()
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Check, contentDescription = null)
                                                },
                                            )
                                        }
                                        if (linkableCount > 0) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(stringResource(R.string.song_links_share_all_action, linkableCount))
                                                },
                                                onClick = {
                                                    showShareMenu = false
                                                    shareSongLinksPackage(context, scope, songs)
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Link, contentDescription = null)
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.song_links_share_pick_action)) },
                                                onClick = {
                                                    showShareMenu = false
                                                    sharePickKind = SharePickKind.LINKS
                                                    sharePickMode = true
                                                    shareSelectedIds.clear()
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Link, contentDescription = null)
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.song_links_import_zip)) },
                                            onClick = {
                                                showShareMenu = false
                                                importSongZipLauncher.launch(
                                                    arrayOf(
                                                        "application/zip",
                                                        "application/x-zip-compressed",
                                                        "application/octet-stream",
                                                    ),
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Filled.Download, contentDescription = null)
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.song_links_import_file)) },
                                            onClick = {
                                                showShareMenu = false
                                                importSongLinksLauncher.launch(
                                                    arrayOf("application/json", "text/plain", "application/octet-stream"),
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Filled.AudioFile, contentDescription = null)
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.song_links_import_clipboard)) },
                                            onClick = {
                                                showShareMenu = false
                                                val text = clipboard.getText()?.text?.trim().orEmpty()
                                                if (text.isBlank()) {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.song_links_import_clipboard_empty,
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                } else {
                                                    importSongLinksFromText(context, scope, viewModel, text)
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Filled.ContentPaste, contentDescription = null)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        if (selectedSong == null) {
                            if (sharePickMode) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    TextButton(
                                        onClick = {
                                            sharePickMode = false
                                            shareSelectedIds.clear()
                                        },
                                    ) {
                                        Text(stringResource(R.string.song_share_pick_cancel))
                                    }
                                    TextButton(
                                        enabled = shareSelectedIds.isNotEmpty(),
                                        onClick = {
                                            val picked = songs.filter { it.id in shareSelectedIds }
                                            when (sharePickKind) {
                                                SharePickKind.ZIP -> shareSongsPackage(
                                                    context,
                                                    scope,
                                                    picked,
                                                    songHighlightLineWhilePlaying,
                                                )
                                                SharePickKind.LINKS -> shareSongLinksPackage(
                                                    context,
                                                    scope,
                                                    picked,
                                                )
                                            }
                                            sharePickMode = false
                                            shareSelectedIds.clear()
                                        },
                                    ) {
                                        Text(
                                            stringResource(
                                                R.string.song_share_pick_send,
                                                shareSelectedIds.size,
                                            ),
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 12.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SongHeaderTile("📋", "Мои списки", MusicTunerGradient, onOpenLists)
                                    SongHeaderTile("📖", "Песнь возрождения", MusicMetronomeGradient, onOpenPesnVozrozhdeniya)
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            },
            floatingActionButton = {
                if (!sharePickMode && selectedSong == null) {
                    FloatingActionButton(
                        onClick = { showAddSheet = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Добавить песню")
                    }
                }
            },
        ) { padding ->
            val listH = pesnopenieListHorizontalPadding()
            val listPlayerVisible = selectedSong == null && playerState.audioPath.isNotBlank()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = listH, vertical = 8.dp),
                placeholder = { Text("Поиск песни...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, "Очистить")
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = listH),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TmGradientPill("Все · ${songs.size}", quickFilter == 0, MusicHeroGradient.drop(1)) { quickFilter = 0 }
                TmGradientPill("🎸 С аккордами", quickFilter == 1, MusicMetronomeGradient) { quickFilter = if (quickFilter == 1) 0 else 1 }
                TmGradientPill("🎧 С аудио", quickFilter == 2, MusicTunerGradient) { quickFilter = if (quickFilter == 2) 0 else 2 }
                TmGradientPill("🔤 А–Я", sortAlpha, MusicNotesGradient) { sortAlpha = !sortAlpha }
                sortedTags.forEach { tag ->
                    TmGradientPill("🏷 $tag", activeTagFilter == tag, MusicStringsGradient) {
                        activeTagFilter = if (activeTagFilter == tag) null else tag
                    }
                }
            }
            Text(
                "Удерживайте песню, чтобы удалить её",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = listH + 4.dp, vertical = 4.dp),
            )

            if (filteredSongs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outlineVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            if (searchQuery.isNotEmpty() || activeTagFilter != null) "Ничего не найдено"
                            else "Список песен пуст",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (searchQuery.isEmpty() && activeTagFilter == null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Нажмите + чтобы добавить песню",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = listH, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filteredSongs, key = { it.id }) { song ->
                        val canShare = when (sharePickKind) {
                            SharePickKind.ZIP -> SongSharePackage.canShareSong(song)
                            SharePickKind.LINKS -> SongLinkBundle.canExportLinks(song)
                        }
                        SongCard(
                            song = song,
                            onClick = {
                                if (sharePickMode && canShare) {
                                    if (song.id in shareSelectedIds) {
                                        shareSelectedIds.remove(song.id)
                                    } else {
                                        shareSelectedIds.add(song.id)
                                    }
                                } else {
                                    if (onOpenSong != null) onOpenSong(song) else selectedSong = song
                                }
                            },
                            onDelete = { deleteTarget = song },
                            onPlayAudio = { s ->
                                val paths = s.audioPaths.filter { File(it).exists() }
                                when (paths.size) {
                                    0 -> Toast.makeText(context, "Аудиофайл не найден", Toast.LENGTH_SHORT).show()
                                    1 -> playSongAudio(context, s, paths[0])
                                    else -> {
                                        audioPickSong = s
                                        audioPickList = paths
                                    }
                                }
                            },
                            onPlayVideo = { path -> playFile(context, path, "video/*") },
                            sharePickMode = sharePickMode,
                            shareSelected = song.id in shareSelectedIds,
                            shareSelectable = canShare,
                        )
                    }
                    item { Spacer(Modifier.height(if (listPlayerVisible) 140.dp else 80.dp)) }
                }
            }
            }
            if (listPlayerVisible) {
                SongPlayerBar(
                    audioPath = playerState.audioPath,
                    title = playerState.title,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
            }
        }

        if (showAddSheet) {
            AddSongSheet(
                allTags = sortedTags,
                onAddTag = { viewModel.addSongTag(it) },
                onDismiss = { showAddSheet = false },
                onSave = { song ->
                    song.tags.forEach { viewModel.addSongTag(it) }
                    viewModel.saveSong(song)
                    showAddSheet = false
                },
            )
        }

        val persistedSongFontSize by viewModel.songFontSize.collectAsState()
        val songLandscapeSplit by viewModel.songLandscapeSplit.collectAsState()
        if (selectedSong != null) {
            SongViewScreen(
                song = selectedSong!!,
                allTags = sortedTags,
                onAddTag = { viewModel.addSongTag(it) },
                onBack = {
                    if (!initialSongId.isNullOrBlank()) onBack() else selectedSong = null
                },
                onEdit = { updated ->
                    viewModel.saveSong(updated)
                    selectedSong = updated
                },
                songFontSize = persistedSongFontSize,
                onSongFontSizeChange = { viewModel.setSongFontSize(it) },
                highlightLineWhilePlaying = songHighlightLineWhilePlaying,
                onHighlightLineChange = { viewModel.setSongHighlightLineWhilePlaying(it) },
                showChords = songShowChords,
                onShowChordsChange = { viewModel.setSongShowChords(it) },
                showAudioTracks = songShowAudioTracks,
                onShowAudioTracksChange = { viewModel.setSongShowAudioTracks(it) },
                landscapeSplit = songLandscapeSplit,
                onLandscapeSplitChange = { viewModel.setSongLandscapeSplit(it) },
                onSharePortableSong = {
                    val s = selectedSong ?: return@SongViewScreen
                    shareSongsPackage(context, scope, listOf(s), songHighlightLineWhilePlaying)
                },
            )
        }

        if (deleteTarget != null) {
            val target = deleteTarget!!
            val hasFiles = target.audioPaths.isNotEmpty() || target.videoPath != null
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("Удалить песню?") },
                text = {
                    Column {
                        Text("«${target.title}»")
                        if (hasFiles) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "К этой песне прикреплены файлы. Удалить вместе с файлами?",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                confirmButton = {
                    if (hasFiles) {
                        TextButton(onClick = {
                            target.audioPaths.forEach { runCatching { File(it).delete() } }
                            target.videoPath?.let { runCatching { File(it).delete() } }
                            viewModel.deleteSong(target.id)
                            if (selectedSong?.id == target.id) selectedSong = null
                            deleteTarget = null
                            Toast.makeText(context, "Удалено вместе с файлами", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("Удалить всё", color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        TextButton(onClick = {
                            viewModel.deleteSong(target.id)
                            if (selectedSong?.id == target.id) selectedSong = null
                            deleteTarget = null
                        }) {
                            Text("Удалить", color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                dismissButton = {
                    Row {
                        if (hasFiles) {
                            TextButton(onClick = {
                                viewModel.deleteSong(target.id)
                                if (selectedSong?.id == target.id) selectedSong = null
                                deleteTarget = null
                                Toast.makeText(context, "Текст удалён, файлы сохранены", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("Только из списка")
                            }
                        }
                        TextButton(onClick = { deleteTarget = null }) { Text("Отмена") }
                    }
                },
            )
        }

    audioPickList?.let { paths ->
        val pickSong = audioPickSong
        AlertDialog(
            onDismissRequest = {
                audioPickList = null
                audioPickSong = null
            },
            title = { Text("Какой файл воспроизвести?") },
            text = {
                Column {
                    paths.forEachIndexed { idx, path ->
                        TextButton(
                            onClick = {
                                if (pickSong != null) {
                                    playSongAudio(context, pickSong, path)
                                } else {
                                    playFile(context, path, "audio/*")
                                }
                                audioPickList = null
                                audioPickSong = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                pickSong?.let { s ->
                                    val pathIdx = s.audioPaths.indexOf(path)
                                    if (pathIdx >= 0) s.displayAudioLabel(pathIdx) else ""
                                }?.takeIf { it.isNotBlank() }
                                    ?: File(path).name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    audioPickList = null
                    audioPickSong = null
                }) {
                    Text("Отмена")
                }
            },
        )
    }
    }
}

@Composable
private fun RowScope.SongHeaderTile(emoji: String, title: String, gradient: List<Color>, onClick: () -> Unit) {
    Row(
        Modifier
            .weight(1f)
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(gradient))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 18.sp, lineHeight = 22.sp, maxLines = 1)
        Spacer(Modifier.width(8.dp))
        Text(
            title,
            color = Color.White,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongCard(
    song: SongItem,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onPlayAudio: (SongItem) -> Unit,
    onPlayVideo: (String) -> Unit,
    sharePickMode: Boolean = false,
    shareSelected: Boolean = false,
    shareSelectable: Boolean = false,
) {
    val hasAudio = song.audioPaths.any { File(it).exists() }
    val hasVideo = song.videoPath?.let { File(it).exists() } == true
    val hasChords = remember(song.lyrics) { SongChordMarkup.hasChords(song.lyrics) }
    val title = remember(song.title) { song.title.decodeHtmlEntities() }
    val artist = remember(song.artist) { song.artist.decodeHtmlEntities() }
    val gradient = kidsGradient(kotlin.math.abs(title.hashCode()))
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                if (shareSelected) 2.dp else 1.dp,
                if (shareSelected) MaterialTheme.colorScheme.primary else gradient.first().copy(alpha = 0.18f),
                shape,
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = if (sharePickMode) null else onDelete,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (sharePickMode && !shareSelectable) Brush.linearGradient(listOf(Color(0xFF94A3B8), Color(0xFF64748B)))
                    else Brush.linearGradient(gradient),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (sharePickMode) {
                Icon(
                    if (shareSelected) Icons.Default.Check else Icons.Default.Share,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Text(
                    title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "♪",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val badges = buildList {
                if (hasChords) add("🎸")
                if (hasAudio) add("🎧")
                if (hasVideo) add("🎬")
                if (song.hasLyricSync()) add("🤖")
            }.joinToString("")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (badges.isNotEmpty()) Text(badges, fontSize = 11.sp, lineHeight = 14.sp)
                Text(
                    artist.ifBlank { if (song.lyrics.isBlank() && !hasAudio && !hasVideo) "пусто" else "" },
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                song.tags.firstOrNull()?.let { tag ->
                    Text(
                        if (song.tags.size > 1) "$tag +${song.tags.size - 1}" else tag,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = gradient.first(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(999.dp))
                            .background(gradient.first().copy(alpha = 0.1f))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
        }
        if (hasAudio && !sharePickMode) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(gradient))
                    .clickable { onPlayAudio(song) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Аудио", tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
        if (hasVideo && !sharePickMode && song.videoPath != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFF97316))))
                    .clickable { onPlayVideo(song.videoPath!!) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Videocam, contentDescription = "Видео", tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddSongSheet(
    allTags: List<String>,
    onAddTag: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (SongItem) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var tabIndex by remember { mutableIntStateOf(0) }

    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var lyrics by remember { mutableStateOf("") }
    var pickedVideoPath by remember { mutableStateOf<String?>(null) }
    var pickedAudioPath by remember { mutableStateOf<String?>(null) }
    var lyricCues by remember { mutableStateOf(listOf<SongLyricCue>()) }
    val selectedTags = remember { mutableStateListOf<String>() }
    var newTagText by remember { mutableStateOf("") }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "songs_video").apply { mkdirs() }
                val ext = context.contentResolver.getType(uri)
                    ?.substringAfterLast('/')?.take(4) ?: "mp4"
                val dest = File(dir, "vid_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    dest.outputStream().use { out -> inp.copyTo(out) }
                }
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(dest.absolutePath)
                    val extractedTitle = mmr.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_TITLE,
                    )
                    withContext(Dispatchers.Main) {
                        pickedVideoPath = dest.absolutePath
                        if (title.isBlank() && !extractedTitle.isNullOrBlank()) {
                            title = extractedTitle
                        }
                        if (title.isBlank()) {
                            title = dest.nameWithoutExtension
                        }
                    }
                } finally {
                    mmr.release()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Video copy failed", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Не удалось загрузить видео", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "songs_audio").apply { mkdirs() }
                val ext = context.contentResolver.getType(uri)
                    ?.substringAfterLast('/')?.take(4) ?: "mp3"
                val dest = File(dir, "aud_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    dest.outputStream().use { out -> inp.copyTo(out) }
                }
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(dest.absolutePath)
                    val extractedTitle = mmr.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_TITLE,
                    )
                    val extractedArtist = mmr.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_ARTIST,
                    )
                    withContext(Dispatchers.Main) {
                        pickedAudioPath = dest.absolutePath
                        if (title.isBlank() && !extractedTitle.isNullOrBlank()) {
                            title = extractedTitle
                        }
                        if (title.isBlank()) {
                            title = dest.nameWithoutExtension
                        }
                        if (artist.isBlank() && !extractedArtist.isNullOrBlank()) {
                            artist = extractedArtist
                        }
                    }
                } finally {
                    mmr.release()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Audio copy failed", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Не удалось загрузить аудио", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var linkUrl by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf("") }

    var loadedSong by remember { mutableStateOf<FonkiSong?>(null) }
    var downloadingTrack by remember { mutableIntStateOf(-1) }
    var downloadProgress by remember { mutableFloatStateOf(-1f) }
    val downloadedPaths = remember { mutableStateListOf<String>() }
    val downloadedSourceUrls = remember { mutableStateListOf<String>() }
    val downloadedLabels = remember { mutableStateListOf<String>() }

    var searchWebQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<SongCatalogHit>>(emptyList()) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf("") }
    var searchAttempted by remember { mutableStateOf(false) }
    val sheetScroll = rememberScrollState()
    val keyboard = LocalSoftwareKeyboardController.current

    fun openCatalogHit(hit: SongCatalogHit) {
        val url = hit.pageUrl
        isLoading = true
        loadError = ""
        val mainHandler = Handler(Looper.getMainLooper())
        scope.launch(Dispatchers.IO) {
            try {
                val song = FonkiExtractor.extract(url)
                val lyrics = SongChordMarkup.preferChordLyrics(song.lyrics, hit.lyrics)
                mainHandler.post {
                    loadedSong = song.copy(lyrics = lyrics)
                    linkUrl = url
                    tabIndex = 1
                    isLoading = false
                    Toast.makeText(
                        context,
                        context.getString(R.string.song_search_opened_link),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Search pick extract failed", e)
                mainHandler.post {
                    isLoading = false
                    Toast.makeText(
                        context,
                        e.message ?: "Ошибка",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
    }

    fun runWebSearch() {
        val q = searchWebQuery.trim()
        if (q.length < 2) {
            Toast.makeText(context, R.string.song_search_short, Toast.LENGTH_SHORT).show()
            return
        }
        keyboard?.hide()
        searchAttempted = true
        searchLoading = true
        searchError = ""
        searchResults = emptyList()
        scope.launch(Dispatchers.IO) {
            try {
                val hits = FonkiExtractor.searchSongCatalog(q)
                withContext(Dispatchers.Main) {
                    searchResults = hits
                    searchLoading = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    searchError = e.message ?: "Ошибка"
                    searchLoading = false
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                "Добавить песню",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Edit, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.song_add_tab_manual))
                    }
                }
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Link, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.song_add_tab_link))
                    }
                }
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Search, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.song_add_tab_search))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .animateContentSize()
                    .then(if (tabIndex != 2) Modifier.verticalScroll(sheetScroll) else Modifier),
            ) {
                when (tabIndex) {
                0 -> {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Название песни") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Исполнитель") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    ChordLyricEditor(
                        value = lyrics,
                        onValueChange = { lyrics = it },
                        minHeight = 200.dp,
                    )
                    TextButton(
                        onClick = {
                            val pasted = FonkiExtractor.lyricsFromDeviceClipboard(context).trim()
                            if (pasted.isBlank()) {
                                Toast.makeText(context, "Буфер пуст", Toast.LENGTH_SHORT).show()
                                return@TextButton
                            }
                            val firstLine = pasted.lineSequence().firstOrNull().orEmpty().trim()
                            if (FonkiExtractor.isFonkiUrl(firstLine)) {
                                isLoading = true
                                scope.launch(Dispatchers.IO) {
                                    try {
                                        val song = FonkiExtractor.extract(firstLine)
                                        withContext(Dispatchers.Main) {
                                            title = song.title.ifBlank { title }
                                            artist = song.artist.ifBlank { artist }
                                            lyrics = SongChordMarkup.preferChordLyrics(song.lyrics, lyrics)
                                            isLoading = false
                                            Toast.makeText(
                                                context,
                                                if (SongChordMarkup.hasChords(lyrics)) {
                                                    "Текст и аккорды загружены"
                                                } else {
                                                    "Текст загружен"
                                                },
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    } catch (e: Throwable) {
                                        withContext(Dispatchers.Main) {
                                            isLoading = false
                                            Toast.makeText(context, e.message ?: "Ошибка", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            } else {
                                lyrics = pasted
                            }
                        },
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Вставить текст с аккордами")
                    }
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { audioPickerLauncher.launch("audio/*") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.AudioFile, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (pickedAudioPath != null) "Аудио ✓" else "Аудио",
                                maxLines = 1,
                            )
                        }
                        OutlinedButton(
                            onClick = { videoPickerLauncher.launch("video/*") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Videocam, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (pickedVideoPath != null) "Видео ✓" else "Видео",
                                maxLines = 1,
                            )
                        }
                    }

                    if (pickedAudioPath != null) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                Icons.Default.AudioFile,
                                null,
                                Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                File(pickedAudioPath!!).name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { pickedAudioPath = null },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    "Убрать",
                                    Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                    if (pickedVideoPath != null) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                Icons.Default.VideoFile,
                                null,
                                Modifier.size(16.dp),
                                tint = Color(0xFFE53935),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                File(pickedVideoPath!!).name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { pickedVideoPath = null },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    "Убрать",
                                    Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    if (pickedAudioPath != null && lyrics.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        val newTrack = pickedAudioPath!!
                        SongLyricTimingEditor(
                            lyrics = lyrics,
                            tracks = listOf(newTrack to File(newTrack).nameWithoutExtension.ifBlank { File(newTrack).name }),
                            selectedPath = newTrack,
                            onSelectPath = {},
                            cues = lyricCues,
                            onCuesChange = { lyricCues = it },
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Метки",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (allTags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            allTags.forEach { tag ->
                                FilterChip(
                                    selected = tag in selectedTags,
                                    onClick = {
                                        if (tag in selectedTags) selectedTags.remove(tag)
                                        else selectedTags.add(tag)
                                    },
                                    label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = if (tag in selectedTags) {
                                        { Icon(Icons.Default.Check, null, Modifier.size(14.dp)) }
                                    } else null,
                                    modifier = Modifier.height(30.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = newTagText,
                            onValueChange = { newTagText = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Новая метка...") },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val t = newTagText.trim()
                                if (t.isNotBlank()) {
                                    onAddTag(t)
                                    if (t !in selectedTags) selectedTags.add(t)
                                    newTagText = ""
                                }
                            },
                            enabled = newTagText.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onSave(
                                    SongItem(
                                        title = title.trim(),
                                        artist = artist.trim(),
                                        lyrics = lyrics.trim(),
                                        audioPaths = listOfNotNull(pickedAudioPath),
                                        videoPath = pickedVideoPath,
                                        tags = selectedTags.toList(),
                                        lyricCues = lyricCues,
                                    ),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        enabled = title.isNotBlank(),
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Добавить")
                    }
                }
                1 -> {
                    OutlinedTextField(
                        value = linkUrl,
                        onValueChange = {
                            linkUrl = it
                            loadError = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("https://fonki.pro/minus/... или holychords.pro/...") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = {
                                val text = clipboard.getText()?.text ?: ""
                                if (text.isNotBlank()) linkUrl = text
                            }) {
                                Icon(Icons.Default.ContentPaste, "Вставить")
                            }
                        },
                        isError = loadError.isNotEmpty(),
                        supportingText = if (loadError.isNotEmpty()) {
                            { Text(loadError, color = MaterialTheme.colorScheme.error) }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                    )

                    Spacer(Modifier.height(8.dp))

                    if (loadedSong == null) {
                        AnimatedVisibility(visible = isLoading) {
                            Column {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Загрузка страницы...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val trimmed = linkUrl.trim()
                                if (trimmed.isBlank()) return@Button
                                if (!FonkiExtractor.isFonkiUrl(trimmed)) {
                                    loadError = "Поддерживаются: fonki.pro, holychords.pro"
                                    return@Button
                                }
                                isLoading = true
                                loadError = ""
                                val mainHandler = Handler(Looper.getMainLooper())
                                scope.launch(Dispatchers.IO) {
                                    try {
                                        val song = FonkiExtractor.extract(trimmed)
                                        mainHandler.post {
                                            loadedSong = song
                                            isLoading = false
                                        }
                                    } catch (e: Throwable) {
                                        Log.e(TAG, "Extract failed", e)
                                        mainHandler.post {
                                            isLoading = false
                                            loadError = e.message ?: "Ошибка загрузки"
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            enabled = linkUrl.isNotBlank() && !isLoading,
                        ) {
                            Icon(Icons.Default.Search, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Загрузить")
                        }
                    }

                    val song = loadedSong
                    if (song != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0x224CAF50),
                            ),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    song.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4CAF50),
                                )
                                if (song.artist.isNotBlank()) {
                                    Text(
                                        song.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF4CAF50),
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    song.lyrics.take(150) + if (song.lyrics.length > 150) "…" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    maxLines = 4,
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        if (song.tracks.isNotEmpty()) {
                            Text(
                                "Аудио (${song.tracks.size}):",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(6.dp))

                            song.tracks.forEachIndexed { idx, track ->
                                ElevatedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            track.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { playFile(context, track.url, "audio/*") },
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.PlayArrow,
                                                "Прослушать",
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        if (downloadingTrack == idx) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(24.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            IconButton(
                                                onClick = {
                                                    downloadingTrack = idx
                                                    downloadProgress = -1f
                                                    val mainHandler = Handler(Looper.getMainLooper())
                                                    scope.launch(Dispatchers.IO) {
                                                        try {
                                                            val file = FonkiExtractor.downloadAudio(
                                                                context = context,
                                                                url = track.url,
                                                                songTitle = song.title,
                                                                songArtist = song.artist,
                                                                trackLabel = track.label,
                                                            ) { pct ->
                                                                mainHandler.post { downloadProgress = pct.toFloat() }
                                                            }
                                                            mainHandler.post {
                                                                downloadingTrack = -1
                                                                downloadedPaths.add(file.absolutePath)
                                                                downloadedSourceUrls.add(track.url)
                                                                downloadedLabels.add(track.label)
                                                                Toast.makeText(context, "Скачано: ${file.name}", Toast.LENGTH_SHORT).show()
                                                            }
                                                        } catch (e: Throwable) {
                                                            Log.e(TAG, "Track download failed", e)
                                                            mainHandler.post {
                                                                downloadingTrack = -1
                                                                Toast.makeText(context, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    Icons.Default.Download,
                                                    "Скачать",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                    if (downloadingTrack == idx && downloadProgress >= 0f) {
                                        LinearProgressIndicator(
                                            progress = { (downloadProgress / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "Метки",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        if (allTags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                allTags.forEach { tag ->
                                    FilterChip(
                                        selected = tag in selectedTags,
                                        onClick = {
                                            if (tag in selectedTags) selectedTags.remove(tag)
                                            else selectedTags.add(tag)
                                        },
                                        label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                                        leadingIcon = if (tag in selectedTags) {
                                            { Icon(Icons.Default.Check, null, Modifier.size(14.dp)) }
                                        } else null,
                                        modifier = Modifier.height(30.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = newTagText,
                                onValueChange = { newTagText = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Новая метка...") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val t = newTagText.trim()
                                    if (t.isNotBlank()) {
                                        onAddTag(t)
                                        if (t !in selectedTags) selectedTags.add(t)
                                        newTagText = ""
                                    }
                                },
                                enabled = newTagText.isNotBlank(),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                            ) {
                                Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = {
                                FonkiExtractor.run {
                                    scope.launch(Dispatchers.IO) {
                                        saveLyrics(song)
                                    }
                                }
                                onSave(
                                    SongItem(
                                        title = song.title,
                                        artist = song.artist,
                                        lyrics = song.lyrics,
                                        audioPaths = downloadedPaths.toList(),
                                        audioLabels = downloadedLabels.toList(),
                                        audioSourceUrls = downloadedSourceUrls.toList(),
                                        sourceUrl = linkUrl.trim(),
                                        tags = selectedTags.toList(),
                                    ),
                                )
                                Toast.makeText(context, "Песня добавлена!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Добавить в коллекцию")
                        }

                        TextButton(
                            onClick = {
                                loadedSong = null
                                downloadedPaths.clear()
                                downloadedSourceUrls.clear()
                                downloadedLabels.clear()
                                downloadingTrack = -1
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Другая ссылка")
                        }
                    }
                }
                2 -> {
                    Column(Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = searchWebQuery,
                            onValueChange = {
                                searchWebQuery = it
                                searchError = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.song_search_hint)) },
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { runWebSearch() }),
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { runWebSearch() },
                            enabled = !searchLoading,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Search, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.song_search_button))
                        }
                        AnimatedVisibility(visible = searchLoading) {
                            Column {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.song_search_loading),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        if (searchError.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                searchError,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.song_search_footer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (searchAttempted && !searchLoading && searchResults.isEmpty() && searchError.isEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                stringResource(R.string.song_search_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp),
                        ) {
                            items(searchResults, key = { it.pageUrl }) { hit ->
                                SongCatalogHitCard(
                                    hit = hit,
                                    onClick = { openCatalogHit(hit) },
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun SongCatalogHitCard(
    hit: SongCatalogHit,
    onClick: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    hit.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (hit.artist.isNotBlank()) {
                    Text(
                        hit.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (hit.snippet.isNotBlank()) {
                    Text(
                        hit.snippet,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    hit.sourceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Icon(
                Icons.Default.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SongEditAudioSection(
    songTitle: String,
    songArtist: String,
    linkUrl: String,
    onLinkUrlChange: (String) -> Unit,
    audioPaths: MutableList<String>,
    audioLabels: MutableList<String>,
    onAudioReplaced: (oldPath: String, newPath: String, wasFirst: Boolean) -> Unit = { _, _, _ -> },
    onAudioRemoved: (path: String, wasFirst: Boolean) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var replaceIndex by remember { mutableStateOf<Int?>(null) }
    var loadedSong by remember { mutableStateOf<FonkiSong?>(null) }
    var linkLoading by remember { mutableStateOf(false) }
    var linkError by remember { mutableStateOf("") }
    var downloadingTrack by remember { mutableIntStateOf(-1) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri == null) {
            replaceIndex = null
            return@rememberLauncherForActivityResult
        }
        scope.launch(Dispatchers.IO) {
            val copied = copyAudioUriToSongsDir(context, uri)
            withContext(Dispatchers.Main) {
                if (copied == null) {
                    Toast.makeText(context, R.string.song_edit_audio_pick_failed, Toast.LENGTH_SHORT).show()
                } else {
                    val (path, label) = copied
                    val idx = replaceIndex
                    if (idx != null && idx in audioPaths.indices) {
                        val oldPath = audioPaths[idx]
                        val wasFirst = idx == 0
                        audioPaths[idx] = path
                        if (idx in audioLabels.indices) {
                            audioLabels[idx] = label
                        } else {
                            while (audioLabels.size < idx) audioLabels.add("")
                            audioLabels.add(label)
                        }
                        onAudioReplaced(oldPath, path, wasFirst)
                    } else {
                        audioPaths.add(path)
                        audioLabels.add(label)
                    }
                }
                replaceIndex = null
            }
        }
    }

    Text(
        stringResource(R.string.song_edit_audio_title),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(6.dp))

    if (audioPaths.isEmpty()) {
        Text(
            stringResource(R.string.song_edit_audio_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
        Spacer(Modifier.height(8.dp))
    } else {
        audioPaths.forEachIndexed { idx, path ->
            val label = audioLabels.getOrNull(idx)?.takeIf { it.isNotBlank() }
                ?: File(path).nameWithoutExtension.ifBlank { File(path).name }
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(
                        onClick = {
                            replaceIndex = idx
                            audioPickerLauncher.launch("audio/*")
                        },
                    ) {
                        Text(stringResource(R.string.song_edit_audio_replace))
                    }
                    IconButton(
                        onClick = {
                            if (idx in audioPaths.indices) {
                                val oldPath = audioPaths[idx]
                                val wasFirst = idx == 0
                                audioPaths.removeAt(idx)
                                if (idx in audioLabels.indices) audioLabels.removeAt(idx)
                                onAudioRemoved(oldPath, wasFirst)
                            }
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            stringResource(R.string.song_edit_audio_remove),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    OutlinedButton(
        onClick = {
            replaceIndex = null
            audioPickerLauncher.launch("audio/*")
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    ) {
        Icon(Icons.Default.AudioFile, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.song_edit_audio_add_device))
    }

    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = linkUrl,
        onValueChange = {
            onLinkUrlChange(it)
            linkError = ""
            loadedSong = null
        },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.song_edit_audio_link_hint)) },
        singleLine = true,
        trailingIcon = {
            IconButton(onClick = {
                val text = clipboard.getText()?.text ?: ""
                if (text.isNotBlank()) onLinkUrlChange(text)
            }) {
                Icon(Icons.Default.ContentPaste, "Вставить")
            }
        },
        isError = linkError.isNotEmpty(),
        supportingText = if (linkError.isNotEmpty()) {
            { Text(linkError, color = MaterialTheme.colorScheme.error) }
        } else null,
        shape = RoundedCornerShape(12.dp),
    )
    Spacer(Modifier.height(8.dp))

    if (loadedSong == null) {
        Button(
            onClick = {
                val trimmed = linkUrl.trim()
                if (trimmed.isBlank()) return@Button
                if (!FonkiExtractor.isFonkiUrl(trimmed)) {
                    linkError = "Поддерживаются: fonki.pro, holychords.pro"
                    return@Button
                }
                linkLoading = true
                linkError = ""
                scope.launch(Dispatchers.IO) {
                    try {
                        val extracted = FonkiExtractor.extract(trimmed)
                        withContext(Dispatchers.Main) {
                            loadedSong = extracted
                            linkLoading = false
                        }
                    } catch (e: Throwable) {
                        Log.e(TAG, "Song edit extract failed", e)
                        withContext(Dispatchers.Main) {
                            linkLoading = false
                            linkError = e.message ?: "Ошибка загрузки"
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            enabled = linkUrl.isNotBlank() && !linkLoading,
        ) {
            if (linkLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(Icons.Default.Link, null)
            }
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.song_edit_audio_load_link))
        }
    }

    val fonkiTracks = loadedSong?.tracks.orEmpty()
    if (fonkiTracks.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        fonkiTracks.forEachIndexed { idx, track ->
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
            shape = RoundedCornerShape(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    track.label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { playFile(context, track.url, "audio/*") },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.Default.PlayArrow, "Прослушать", tint = MaterialTheme.colorScheme.primary)
                }
                if (downloadingTrack == idx) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(
                        onClick = {
                            downloadingTrack = idx
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val file = FonkiExtractor.downloadAudio(
                                        context = context,
                                        url = track.url,
                                        songTitle = songTitle.ifBlank { loadedSong?.title ?: "song" },
                                        songArtist = songArtist.ifBlank { loadedSong?.artist ?: "" },
                                        trackLabel = track.label,
                                    )
                                    withContext(Dispatchers.Main) {
                                        downloadingTrack = -1
                                        audioPaths.add(file.absolutePath)
                                        audioLabels.add(track.label)
                                        Toast.makeText(
                                            context,
                                            "Добавлено: ${track.label}",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                } catch (e: Throwable) {
                                    Log.e(TAG, "Song edit track download failed", e)
                                    withContext(Dispatchers.Main) {
                                        downloadingTrack = -1
                                        Toast.makeText(
                                            context,
                                            "Ошибка: ${e.message}",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            }
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.Default.Download, stringResource(R.string.song_edit_audio_add_track))
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SongViewScreen(
    song: SongItem,
    allTags: List<String>,
    onAddTag: (String) -> Unit,
    onBack: () -> Unit,
    onEdit: (SongItem) -> Unit,
    songFontSize: Float = 18f,
    onSongFontSizeChange: (Float) -> Unit = {},
    highlightLineWhilePlaying: Boolean = true,
    onHighlightLineChange: (Boolean) -> Unit = {},
    showChords: Boolean = true,
    onShowChordsChange: (Boolean) -> Unit = {},
    showAudioTracks: Boolean = false,
    onShowAudioTracksChange: (Boolean) -> Unit = {},
    landscapeSplit: Float = SongLandscapeSplitDefault,
    onLandscapeSplitChange: (Float) -> Unit = {},
    onSharePortableSong: () -> Unit = {},
) {
    var isEditing by remember { mutableStateOf(false) }
    var editTitle by remember(song) { mutableStateOf(song.title) }
    var editArtist by remember(song) { mutableStateOf(song.artist) }
    var editLyrics by remember(song) { mutableStateOf(song.lyrics) }
    var editLyricCues by remember(song.id) { mutableStateOf(song.lyricCues) }
    val editTags = remember(song) { mutableStateListOf<String>().apply { addAll(song.tags) } }
    var editNewTag by remember { mutableStateOf("") }
    var editLinkUrl by remember(song.id) { mutableStateOf(song.sourceUrl ?: "") }
    val editAudioPaths = remember(song.id) { mutableStateListOf<String>() }
    val editAudioLabels = remember(song.id) { mutableStateListOf<String>() }
    var lyricsFontSize by remember { mutableFloatStateOf(songFontSize) }
    var timingPath by remember(song.id) { mutableStateOf(song.audioPaths.firstOrNull { File(it).exists() }) }
    var transpose by remember(song.id) { mutableIntStateOf(0) }
    val context = LocalContext.current
    val hasLyricChords = remember(song.lyrics) { SongChordMarkup.hasChords(song.lyrics) }

    fun initEditAudioFromSong() {
        editAudioPaths.clear()
        editAudioLabels.clear()
        song.audioPaths.forEachIndexed { idx, path ->
            if (File(path).exists()) {
                editAudioPaths.add(path)
                editAudioLabels.add(song.displayAudioLabel(idx))
            }
        }
        editLinkUrl = song.sourceUrl ?: ""
    }

    LaunchedEffect(song.lyricCues) {
        editLyricCues = song.lyricCues
    }

    val existingAudioPaths = remember(song.audioPaths) {
        song.audioPaths.filter { File(it).exists() }
    }
    var selectedAudioIndex by remember(song.id) { mutableIntStateOf(0) }
    LaunchedEffect(song.id, existingAudioPaths) {
        if (selectedAudioIndex >= existingAudioPaths.size) {
            selectedAudioIndex = 0
        }
    }
    val activeAudioPath = existingAudioPaths.getOrNull(selectedAudioIndex)

    val hasVideo = song.videoPath != null && File(song.videoPath).exists()
    val hasAudio = activeAudioPath != null
    val hasPlayerBar = hasAudio && !hasVideo
    val trackCues = if (activeAudioPath == null) {
        emptyList()
    } else {
        lyricCuesForAudio(song.lyricCues, activeAudioPath, song.audioPaths.firstOrNull())
    }
    val useKaraoke =
        highlightLineWhilePlaying &&
            trackCues.isNotEmpty() &&
            song.lyrics.isNotBlank() &&
            hasAudio &&
            !hasVideo &&
            !isEditing
    val contentScroll = rememberScrollState()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var showPlayer by rememberSaveable(song.id) { mutableStateOf(!isLandscape) }
    var selectedChord by remember(song.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(showChords) {
        if (!showChords) selectedChord = null
    }
    val playerNow by AudioPlayerHolder.state.collectAsState()
    val showTrackPicker = hasPlayerBar && existingAudioPaths.size > 1 && showAudioTracks
    val audioPanelH = if (showTrackPicker) {
        28.dp + 40.dp * existingAudioPaths.size + 12.dp
    } else {
        0.dp
    }
    val playerOverlayVisible = hasPlayerBar && (!isLandscape || showPlayer)
    val useLandscapeChordSplit =
        isLandscape && !isEditing && showChords && hasLyricChords && song.lyrics.isNotBlank()
    val compactPlayer = isLandscape || !showChords
    val chordDockH =
        if (!isEditing && showChords && selectedChord != null && !useLandscapeChordSplit) 176.dp else 0.dp
    val bottomInsetPlayer = when {
        !playerOverlayVisible -> 0.dp
        compactPlayer -> 56.dp + audioPanelH
        else -> 104.dp + audioPanelH
    } + chordDockH
    val contentPadV = if (isLandscape) 0.dp else 8.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                if (isLandscape && !isEditing) {
                    SongLandscapeReadingBar(
                        title = song.title,
                        artist = song.artist,
                        hasChords = hasLyricChords,
                        showChords = showChords,
                        onShowChordsChange = onShowChordsChange,
                        transpose = transpose,
                        onTranspose = { transpose = it },
                        hasAudio = hasAudio,
                        isPlaying = playerNow.isPlaying &&
                            (activeAudioPath == null || playerNow.audioPath == activeAudioPath),
                        onPlayPause = {
                            val path = activeAudioPath ?: return@SongLandscapeReadingBar
                            if (playerNow.audioPath != path) {
                                AudioPlayerHolder.play(path, song.title)
                            } else {
                                AudioPlayerHolder.togglePlay()
                            }
                        },
                        showPlayer = showPlayer,
                        onShowPlayerChange = { showPlayer = it },
                        hasMultipleTracks = existingAudioPaths.size > 1,
                        showAudioTracks = showAudioTracks,
                        onShowAudioTracksChange = onShowAudioTracksChange,
                        onFontDown = {
                            lyricsFontSize = (lyricsFontSize - 2f).coerceAtLeast(3f)
                            onSongFontSizeChange(lyricsFontSize)
                        },
                        onFontUp = {
                            lyricsFontSize = (lyricsFontSize + 2f).coerceAtMost(150f)
                            onSongFontSizeChange(lyricsFontSize)
                        },
                        onShare = if (SongSharePackage.canShareSong(song)) onSharePortableSong else null,
                        onShareApp = { shareAppPlayStoreInvite(context) },
                        onEdit = {
                            initEditAudioFromSong()
                            isEditing = true
                        },
                        onBack = onBack,
                        hasLyricSync = song.hasLyricSync() && hasAudio && !hasVideo,
                        highlightLine = highlightLineWhilePlaying,
                        onHighlightLineChange = onHighlightLineChange,
                    )
                } else {
                Column {
                CenterAlignedTopAppBar(
                    title = {
                        if (isLandscape) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                if (song.hasLyricSync()) {
                                    Icon(
                                        Icons.Default.SmartToy,
                                        contentDescription = stringResource(R.string.song_lyric_sync_cd),
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .size(18.dp),
                                        tint = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                                Text(
                                    text = buildString {
                                        append(song.title)
                                        if (song.artist.isNotBlank()) {
                                            append(" · ")
                                            append(song.artist)
                                        }
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else if (useKaraoke || isEditing || song.lyrics.isBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                if (song.hasLyricSync()) {
                                    Icon(
                                        Icons.Default.SmartToy,
                                        contentDescription = stringResource(R.string.song_lyric_sync_cd),
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(22.dp),
                                        tint = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        song.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (song.artist.isNotBlank()) {
                                        Text(
                                            song.artist.decodeHtmlEntities(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = if (isLandscape) Modifier.size(40.dp) else Modifier,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                "Назад",
                                modifier = if (isLandscape) Modifier.size(22.dp) else Modifier,
                            )
                        }
                    },
                    actions = {
                        if (SongSharePackage.canShareSong(song) && !isEditing) {
                            IconButton(
                                onClick = onSharePortableSong,
                                modifier = if (isLandscape) Modifier.size(40.dp) else Modifier,
                            ) {
                                Icon(
                                    Icons.Filled.Share,
                                    stringResource(R.string.song_share_package_cd),
                                    modifier = if (isLandscape) Modifier.size(22.dp) else Modifier,
                                )
                            }
                        }
                        if (!isEditing) {
                            var showViewMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(
                                    onClick = { showViewMenu = true },
                                    modifier = if (isLandscape) Modifier.size(40.dp) else Modifier,
                                ) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Ещё")
                                }
                                DropdownMenu(expanded = showViewMenu, onDismissRequest = { showViewMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.song_share_app_only_cd)) },
                                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                                        onClick = {
                                            showViewMenu = false
                                            shareAppPlayStoreInvite(context)
                                        },
                                    )
                                }
                            }
                        }
                        if (song.hasLyricSync() && hasAudio && !hasVideo && !isEditing) {
                            Switch(
                                checked = highlightLineWhilePlaying,
                                onCheckedChange = onHighlightLineChange,
                                modifier = if (isLandscape) {
                                    Modifier
                                        .height(40.dp)
                                        .padding(end = 2.dp)
                                } else {
                                    Modifier.padding(end = 4.dp)
                                },
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isEditing) {
                                    editTags.forEach { onAddTag(it) }
                                    onEdit(
                                        song.copy(
                                            title = editTitle.trim().ifBlank { song.title },
                                            artist = editArtist.trim(),
                                            lyrics = editLyrics.trim(),
                                            tags = editTags.toList(),
                                            lyricCues = editLyricCues,
                                            audioPaths = editAudioPaths.toList(),
                                            audioLabels = editAudioLabels.take(editAudioPaths.size),
                                            sourceUrl = editLinkUrl.trim().takeIf { it.isNotBlank() },
                                        ),
                                    )
                                    isEditing = false
                                } else {
                                    initEditAudioFromSong()
                                    isEditing = true
                                }
                            },
                            modifier = if (isLandscape) Modifier.size(40.dp) else Modifier,
                        ) {
                            Icon(
                                if (isEditing) Icons.Default.Check else Icons.Default.Edit,
                                if (isEditing) "Сохранить" else "Редактировать",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = if (isLandscape) Modifier.size(22.dp) else Modifier,
                            )
                        }
                    },
                )
                if (!isEditing && (hasLyricChords || existingAudioPaths.size > 1 || song.lyrics.isNotBlank())) {
                    SongChordToolbar(
                        onFontDown = {
                            lyricsFontSize = (lyricsFontSize - 2f).coerceAtLeast(3f)
                            onSongFontSizeChange(lyricsFontSize)
                        },
                        onFontUp = {
                            lyricsFontSize = (lyricsFontSize + 2f).coerceAtMost(150f)
                            onSongFontSizeChange(lyricsFontSize)
                        },
                        hasChords = hasLyricChords,
                        showChords = showChords,
                        onShowChordsChange = onShowChordsChange,
                        transpose = transpose,
                        onTranspose = { transpose = it },
                        showAudioTracks = if (existingAudioPaths.size > 1) showAudioTracks else null,
                        onShowAudioTracksChange = if (existingAudioPaths.size > 1) {
                            onShowAudioTracksChange
                        } else {
                            null
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                }
                }
            },
        ) { padding ->
            val textH = pesnopenieSongTextHorizontalPadding()
            val lyricsFillScreen = !isEditing && song.lyrics.isNotBlank()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(bottom = bottomInsetPlayer)
                    .then(if (lyricsFillScreen) Modifier else Modifier.verticalScroll(contentScroll))
                    .padding(horizontal = textH, vertical = contentPadV),
            ) {
                if (hasVideo && !isEditing && !isLandscape) {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoPath(song.videoPath)
                                    val mc = MediaController(ctx)
                                    mc.setAnchorView(this)
                                    setMediaController(mc)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                    }
                                    setOnErrorListener { _, what, extra ->
                                        Log.e(TAG, "VideoView error: what=$what extra=$extra")
                                        Toast.makeText(ctx, "Ошибка воспроизведения видео", Toast.LENGTH_SHORT).show()
                                        true
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (isEditing) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Название") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editArtist,
                        onValueChange = { editArtist = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Исполнитель") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    ChordLyricEditor(
                        value = editLyrics,
                        onValueChange = { editLyrics = it },
                        minHeight = 400.dp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Метки",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (editTags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            editTags.toList().forEach { tag ->
                                InputChip(
                                    selected = true,
                                    onClick = { editTags.remove(tag) },
                                    label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                                    trailingIcon = {
                                        Icon(Icons.Default.Close, "Убрать", Modifier.size(14.dp))
                                    },
                                    modifier = Modifier.height(30.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    val availableTags = allTags.filter { it !in editTags }
                    if (availableTags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            availableTags.forEach { tag ->
                                FilterChip(
                                    selected = false,
                                    onClick = { editTags.add(tag) },
                                    label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.height(30.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = editNewTag,
                            onValueChange = { editNewTag = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Новая метка...") },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val t = editNewTag.trim()
                                if (t.isNotBlank()) {
                                    onAddTag(t)
                                    if (t !in editTags) editTags.add(t)
                                    editNewTag = ""
                                }
                            },
                            enabled = editNewTag.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SongEditAudioSection(
                        songTitle = editTitle,
                        songArtist = editArtist,
                        linkUrl = editLinkUrl,
                        onLinkUrlChange = { editLinkUrl = it },
                        audioPaths = editAudioPaths,
                        audioLabels = editAudioLabels,
                        onAudioReplaced = { oldPath, newPath, wasFirst ->
                            editLyricCues = retargetLyricCues(editLyricCues, oldPath, newPath, wasFirst)
                            if (timingPath == oldPath) timingPath = newPath
                        },
                        onAudioRemoved = { path, wasFirst ->
                            editLyricCues = dropLyricCuesForAudio(editLyricCues, path, wasFirst)
                            if (timingPath == path) timingPath = null
                        },
                    )
                    val timingTracks = editAudioPaths.mapIndexed { index, path ->
                        val label = editAudioLabels.getOrNull(index)?.takeIf { it.isNotBlank() }
                            ?: File(path).nameWithoutExtension.ifBlank { File(path).name }
                        path to label
                    }.filter { File(it.first).exists() }
                    val timingAudioPath = timingTracks.firstOrNull { it.first == timingPath }?.first
                        ?: timingTracks.firstOrNull()?.first
                    if (timingAudioPath != null && editLyrics.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        SongLyricTimingEditor(
                            lyrics = editLyrics,
                            tracks = timingTracks,
                            selectedPath = timingAudioPath,
                            onSelectPath = { timingPath = it },
                            cues = editLyricCues,
                            onCuesChange = { editLyricCues = it },
                        )
                    }
                } else if (song.lyrics.isNotBlank()) {
                    val lyricsPane = @Composable { lyricsMod: Modifier ->
                        if (useKaraoke) {
                            val syncPath = activeAudioPath!!
                            val ps by AudioPlayerHolder.state.collectAsState()
                            val lineLines = remember(song.lyrics) { song.lyrics.split("\n") }
                            val activeLine = remember(ps.positionMs, ps.audioPath, trackCues, syncPath) {
                                if (syncPath == ps.audioPath) {
                                    currentLineIndexForSong(ps.positionMs, trackCues)
                                } else {
                                    null
                                }
                            }
                            val listState = rememberLazyListState()
                            LaunchedEffect(activeLine) {
                                val idx = activeLine ?: return@LaunchedEffect
                                if (idx in lineLines.indices) {
                                    listState.scrollToItem(idx)
                                }
                            }
                            LaunchedEffect(ps.isPlaying, ps.audioPath, syncPath) {
                                while (ps.isPlaying && ps.audioPath == syncPath) {
                                    AudioPlayerHolder.updatePosition()
                                    delay(200)
                                }
                            }
                            LazyColumn(
                                state = listState,
                                modifier = lyricsMod,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                itemsIndexed(lineLines, key = { i, _ -> i }) { idx, line ->
                                    val hl = activeLine == idx
                                    Text(
                                        text = line.ifBlank { " " },
                                        fontSize = lyricsFontSize.sp,
                                        lineHeight = (lyricsFontSize * if (isLandscape) 1.38f else 1.5f).sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (hl) {
                                                    Modifier
                                                        .background(
                                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                                            RoundedCornerShape(8.dp),
                                                        )
                                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                                } else {
                                                    Modifier.padding(vertical = 2.dp)
                                                },
                                            ),
                                    )
                                }
                            }
                        } else {
                            ChordLyricsView(
                                lyrics = song.lyrics,
                                fontSizeSp = lyricsFontSize,
                                showChords = showChords,
                                transpose = transpose,
                                onSelectedChordChange = { selectedChord = it },
                                modifier = lyricsMod,
                                header = if (isLandscape) null else ({ SongViewHeader(song) }),
                            )
                        }
                    }
                    val lyricsMod = Modifier.then(
                        if (useKaraoke) Modifier else Modifier.verticalScroll(contentScroll),
                    )
                    if (useLandscapeChordSplit) {
                        SongLandscapeSplitLayout(
                            splitFraction = landscapeSplit,
                            onSplitFractionChange = onLandscapeSplitChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            left = { lyricsPane(Modifier.fillMaxSize().then(lyricsMod)) },
                            right = { SongLandscapeChordPane(selectedChord = selectedChord) },
                        )
                    } else {
                        lyricsPane(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .then(lyricsMod),
                        )
                    }
                } else if (!hasVideo) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Нет текста. Нажмите ✎ чтобы добавить.",
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }

                if (song.sourceUrl != null && !isEditing && !isLandscape && selectedChord == null) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Источник: ${song.sourceUrl}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }

                if (!isLandscape) {
                    Spacer(Modifier.height(if (showChords) 32.dp else 8.dp))
                }
            }
        }

        if ((!useLandscapeChordSplit && showChords && selectedChord != null) || playerOverlayVisible) {
            Column(
                Modifier.align(Alignment.BottomCenter),
            ) {
                if (!useLandscapeChordSplit && showChords && selectedChord != null) {
                    Surface(
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        InstrumentFingeringGuide(
                            chordName = selectedChord!!,
                            docked = true,
                        )
                    }
                }
                if (playerOverlayVisible) {
                if (showTrackPicker) {
                    Surface(
                        tonalElevation = 3.dp,
                        shadowElevation = 0.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Text(
                                "Озвучка",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                existingAudioPaths.forEachIndexed { idx, path ->
                                    val pathIdx = song.audioPaths.indexOf(path)
                                    val name = if (pathIdx >= 0) {
                                        song.displayAudioLabel(pathIdx).ifBlank { File(path).name }
                                    } else {
                                        File(path).name
                                    }
                                    FilterChip(
                                        selected = idx == selectedAudioIndex,
                                        onClick = { selectedAudioIndex = idx },
                                        label = {
                                            Text(
                                                name,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 36.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                SongPlayerBar(
                    audioPath = activeAudioPath!!,
                    title = song.title,
                    modifier = Modifier.fillMaxWidth(),
                    compact = compactPlayer,
                    slim = compactPlayer,
                    onRequestHide = if (isLandscape) {
                        { showPlayer = false }
                    } else {
                        null
                    },
                )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SongViewHeader(song: SongItem) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Text(
            song.title.decodeHtmlEntities(),
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        if (song.artist.isNotBlank()) {
            Text(
                song.artist.decodeHtmlEntities(),
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        val badges = buildList {
            if (SongChordMarkup.hasChords(song.lyrics)) add("🎸 аккорды")
            if (song.audioPaths.any { File(it).exists() }) add("🎧 аудио")
            if (song.hasLyricSync()) add("🤖 синхронизация")
            song.tags.forEach { add("🏷 $it") }
        }
        if (badges.isNotEmpty()) {
            FlowRow(
                Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                badges.forEach { b ->
                    Text(
                        b,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SongLandscapeReadingBar(
    title: String,
    artist: String,
    hasChords: Boolean,
    showChords: Boolean,
    onShowChordsChange: (Boolean) -> Unit,
    transpose: Int,
    onTranspose: (Int) -> Unit,
    hasAudio: Boolean,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    showPlayer: Boolean,
    onShowPlayerChange: (Boolean) -> Unit,
    hasMultipleTracks: Boolean,
    showAudioTracks: Boolean,
    onShowAudioTracksChange: (Boolean) -> Unit,
    onFontDown: () -> Unit,
    onFontUp: () -> Unit,
    onShare: (() -> Unit)?,
    onShareApp: () -> Unit,
    onEdit: () -> Unit,
    onBack: () -> Unit,
    hasLyricSync: Boolean,
    highlightLine: Boolean,
    onHighlightLineChange: (Boolean) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(tonalElevation = 1.dp, shadowElevation = 1.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", Modifier.size(28.dp))
            }
            Text(
                text = buildString {
                    append(title)
                    if (artist.isNotBlank()) {
                        append(" · ")
                        append(artist)
                    }
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
            )
            if (hasChords) {
                FilterChip(
                    selected = showChords,
                    onClick = { onShowChordsChange(!showChords) },
                    label = { Text("Акк.", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.height(44.dp),
                )
                if (showChords) {
                    IconButton(onClick = { onTranspose(transpose - 1) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Remove, "Тоном ниже", Modifier.size(28.dp))
                    }
                    Text(
                        if (transpose == 0) "0" else {
                            val sign = if (transpose > 0) "+" else ""
                            "$sign$transpose"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    IconButton(onClick = { onTranspose(transpose + 1) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Add, "Тоном выше", Modifier.size(28.dp))
                    }
                }
            }
            if (hasAudio) {
                IconButton(onClick = onPlayPause, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        if (isPlaying) "Пауза" else "Играть",
                        Modifier.size(30.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = { onShowPlayerChange(!showPlayer) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Icons.Default.MusicNote,
                        if (showPlayer) "Скрыть озвучку" else "Показать озвучку",
                        Modifier.size(28.dp),
                        tint = if (showPlayer) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            IconButton(onClick = onFontDown, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.TextDecrease, "Уменьшить текст", Modifier.size(26.dp))
            }
            IconButton(onClick = onFontUp, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.TextIncrease, "Увеличить текст", Modifier.size(26.dp))
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.MoreVert, "Ещё", Modifier.size(28.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (hasAudio) {
                        DropdownMenuItem(
                            text = { Text(if (showPlayer) "Скрыть плеер" else "Показать плеер") },
                            onClick = {
                                onShowPlayerChange(!showPlayer)
                                menuOpen = false
                            },
                        )
                    }
                    if (hasMultipleTracks) {
                        DropdownMenuItem(
                            text = { Text(if (showAudioTracks) "Скрыть озвучку" else "Озвучка") },
                            onClick = {
                                onShowAudioTracksChange(!showAudioTracks)
                                if (!showAudioTracks) onShowPlayerChange(true)
                                menuOpen = false
                            },
                        )
                    }
                    if (hasLyricSync) {
                        DropdownMenuItem(
                            text = { Text(if (highlightLine) "Выключить подсветку строк" else "Подсветка строк") },
                            onClick = {
                                onHighlightLineChange(!highlightLine)
                                menuOpen = false
                            },
                        )
                    }
                    if (onShare != null) {
                        DropdownMenuItem(
                            text = { Text("Поделиться песней") },
                            onClick = {
                                onShare()
                                menuOpen = false
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Ссылка на приложение") },
                        onClick = {
                            onShareApp()
                            menuOpen = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Изменить") },
                        onClick = {
                            onEdit()
                            menuOpen = false
                        },
                    )
                }
            }
        }
    }
}
