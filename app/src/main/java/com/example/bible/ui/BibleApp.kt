package com.example.bible.ui

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.util.Log
import com.example.bible.BuildConfig
import com.example.bible.deeplink.DeepLinkRequest
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import com.example.bible.ui.theme.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.firstOrNull
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Application
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import android.net.Uri
import com.example.bible.data.KidsUserSectionsMerge
import com.example.bible.data.KidsTopicsRepository
import com.example.bible.R
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.example.bible.data.AudioPlaybackState
import com.example.bible.data.BibleCanon
import com.example.bible.data.BookIntros
import com.example.bible.data.BibleCoverage
import com.example.bible.data.BibleSearchHistoryEntry
import com.example.bible.data.BibleBook
import com.example.bible.data.BibleChapter
import com.example.bible.data.BibleDictionary
import com.example.bible.data.DictResult
import com.example.bible.data.DictionaryManager
import com.example.bible.data.DailyVerse
import com.example.bible.data.DailyVerseEntry
import com.example.bible.data.BibleLibrary
import com.example.bible.data.computeSearchHighlightRanges
import com.example.bible.data.BiblePreferences
import com.example.bible.data.BibleRepository
import com.example.bible.data.BibleVerse
import com.example.bible.data.SearchHit
import com.example.bible.data.TextHighlight
import com.example.bible.data.LexiconMediaRefs
import com.example.bible.data.WordSpanMediaAttachment
import com.example.bible.data.findForTap
import com.example.bible.data.newWordSpanMediaId
import com.example.bible.data.CanonBookEntry
import com.example.bible.data.TranslationId
import com.example.bible.data.isInterlinear
import com.example.bible.data.AttachmentKind
import com.example.bible.data.VerseAttachment
import com.example.bible.data.VerseAttachmentStore
import com.example.bible.data.HistoryEntry
import com.example.bible.data.LastLocation
import com.example.bible.data.LastLocationSession
import com.example.bible.data.LastSessionResumeKind
import com.example.bible.data.ReadingAnchor
import com.example.bible.data.SharedPrefsLastLocationStore
import com.example.bible.data.DUAL_READER_ROUTE
import com.example.bible.data.loadNavEntityCatalog
import com.example.bible.data.navArgumentsForLastLocation
import com.example.bible.data.restoredVerseHighlight
import com.example.bible.data.trimNavPath
import com.example.bible.data.ReadingTraceEntry
import com.example.bible.data.isValidForRestore
import com.example.bible.data.ResumePersistAction
import com.example.bible.data.resumePersistActionForNavDestination
import com.example.bible.data.InterlinearTts
import com.example.bible.data.verseNumberForFlatInterlinearWord
import com.example.bible.data.UserMediaPlaylistKind
import com.example.bible.data.UserNote
import com.example.bible.data.VerseRef
import com.example.bible.data.matchesVerseLocation
import com.example.bible.data.verseNumbersWithNotesInChapter
import coil.compose.AsyncImage
import com.example.bible.ui.theme.BibleAppThemePreset
import com.example.bible.ui.theme.BibleTheme
import com.example.bible.ui.theme.ThemedWindowBackdrop
import com.example.bible.ui.travel.MyTravelsScreen
import com.example.bible.ui.languagestudy.LanguageStudyLanguageFlowScreen
import com.example.bible.ui.church.ChurchMemberEditScreen
import com.example.bible.ui.church.ChurchParticipantsScreen
import com.example.bible.ui.church.ChurchPlaceholderScreen
import com.example.bible.ui.church.ChurchViewModel
import com.example.bible.ui.church.MyChurchHubScreen
import com.example.bible.ui.housecare.CleaningStatsScreen
import com.example.bible.ui.housecare.CleaningSystemScreen
import com.example.bible.ui.housecare.CleaningTaskScreen
import com.example.bible.ui.housecare.CleaningZoneScreen
import com.example.bible.ui.housecare.FloorRoomsScreen
import com.example.bible.ui.housecare.CleaningDayScreen
import com.example.bible.ui.housecare.FamilyMenuScreen
import com.example.bible.ui.housecare.HouseCareHubScreen
import com.example.bible.ui.mynotes.MyNoteEditorScreen
import com.example.bible.ui.mynotes.MyNotesScreen
import com.example.bible.ui.housecare.HouseCareSettingsScreen
import com.example.bible.ui.housecare.HouseCareViewModel
import com.example.bible.ui.housecare.PlaceDaysScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.bible.data.BibleAudioNarrators
import com.example.bible.data.BibleAudioPlayer
import com.example.bible.data.TimemarkProject
import com.example.bible.data.timemarkPlaybackStartMs
import com.example.bible.data.verseRangeForTimemarkPosition

/** Контуры мимики: отдельная область композиции, чтобы обновление кадра не инвалидировало весь NavHost. */
@Composable
private fun HoistedMimicFaceOverlay(
    state: MutableState<ExperimentHandMotionFrame?>,
) {
    MimicFacePreviewOverlay(
        frame = state.value,
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun houseCareViewModel(): HouseCareViewModel {
    val ctx = LocalContext.current
    return viewModel(factory = HouseCareViewModel.factory(ctx.applicationContext as Application))
}

@Composable
fun BibleApp(
    repository: BibleRepository,
    preferences: BiblePreferences,
    deepLink: DeepLinkRequest? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val viewModel: BibleViewModel = viewModel(
        factory = BibleViewModelFactory(context, repository, preferences),
    )
    val darkModePref by viewModel.darkMode.collectAsStateWithLifecycle()
    val appThemePreset by viewModel.appThemePreset.collectAsStateWithLifecycle()
    val themeStudio by viewModel.themeStudio.collectAsStateWithLifecycle()
    val mimicControlOn by viewModel.mimicControlEnabled.collectAsStateWithLifecycle(false)
    val mimicControlV2On by viewModel.mimicControlV2Enabled.collectAsStateWithLifecycle(false)
    val mimicCameraPreviewOn by viewModel.mimicCameraPreviewEnabled.collectAsStateWithLifecycle(false)
    val mimicFaceOverlayOn by viewModel.mimicFaceOverlayEnabled.collectAsStateWithLifecycle(false)
    val mimicVelocityVectorOn by viewModel.mimicVelocityVectorVisible.collectAsStateWithLifecycle(false)
    val systemDark = isSystemInDarkTheme()
    val isDark = darkModePref ?: systemDark

    BibleTheme(
        darkTheme = isDark,
        appThemePreset = appThemePreset,
        studio = themeStudio,
        onSaveFieldLook = viewModel::saveThemeFieldLook,
    ) {
        val navController = rememberNavController()
        val state by viewModel.state.collectAsStateWithLifecycle()
        SharedMediaImportEffect(viewModel)
        PortableExchangeHost(viewModel)
        var mimicCursor by remember { mutableStateOf<Offset?>(null) }
        var mimicPointerPressed by remember { mutableStateOf(false) }
        var mimicFallbackVelocityVector by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
        val mimicFaceOverlayFrame = remember { mutableStateOf<ExperimentHandMotionFrame?>(null) }
        var mimicCamGranted by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED,
            )
        }
        val mimicCamLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted -> mimicCamGranted = granted }

        LaunchedEffect(mimicControlOn) {
            mimicCamGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
            if (mimicControlOn && !mimicCamGranted) {
                mimicCamLauncher.launch(Manifest.permission.CAMERA)
            }
            if (!mimicControlOn) {
                mimicCursor = null
                mimicPointerPressed = false
                mimicFallbackVelocityVector = null
                mimicFaceOverlayFrame.value = null
                MimicCursorOverlay.updateVelocityVector(null, null)
                MimicCursorOverlay.updatePointerPressed(false)
            }
        }

        LaunchedEffect(mimicVelocityVectorOn) {
            if (!mimicVelocityVectorOn) {
                mimicFallbackVelocityVector = null
                MimicCursorOverlay.updateVelocityVector(null, null)
            }
        }

        val mimicOnSnap by rememberUpdatedState(mimicControlOn)
        val mimicCamSnap by rememberUpdatedState(mimicCamGranted)
        val mimicDarkSnap by rememberUpdatedState(isDark)
        val mimicPresetSnap by rememberUpdatedState(appThemePreset)
        val mimicBibleReadySnap by rememberUpdatedState(state is BibleLoadState.Ready)
        val lifecycleOwner = LocalLifecycleOwner.current

        val bibleReady = state is BibleLoadState.Ready

        fun tryAttachMimicOverlay() {
            val act = context as? ComponentActivity ?: return
            val canOverlay = MimicCursorOverlay.canDrawOverlays(context)
            if (mimicOnSnap && mimicCamSnap && mimicBibleReadySnap && canOverlay) {
                MimicCursorOverlay.attach(act, mimicDarkSnap, mimicPresetSnap)
            } else {
                // Тема обновляется отдельно (LaunchedEffect); не отцеплять окно при смене isDark/preset.
                MimicCursorOverlay.detach()
            }
        }

        // Только флаги «нужен ли оверлей»; isDark/appThemePreset убраны — иначе detach во время Compose.
        DisposableEffect(mimicControlOn, mimicCamGranted, bibleReady) {
            tryAttachMimicOverlay()
            onDispose {
                MimicCursorOverlay.detach()
            }
        }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    tryAttachMimicOverlay()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        LaunchedEffect(mimicCursor, mimicControlOn, mimicCamGranted) {
            if (mimicControlOn && mimicCamGranted && MimicCursorOverlay.canDrawOverlays(context)) {
                MimicCursorOverlay.updateCursor(mimicCursor)
            }
        }

        LaunchedEffect(mimicPointerPressed, mimicControlOn, mimicCamGranted) {
            if (mimicControlOn && mimicCamGranted && MimicCursorOverlay.canDrawOverlays(context)) {
                MimicCursorOverlay.updatePointerPressed(mimicPointerPressed)
            }
        }

        LaunchedEffect(isDark, appThemePreset, mimicControlOn, mimicCamGranted) {
            if (mimicControlOn && mimicCamGranted && MimicCursorOverlay.canDrawOverlays(context)) {
                MimicCursorOverlay.updateTheme(isDark, appThemePreset)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isDark) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitPointerEvent()
                            if (down.changes.size >= 3 && down.changes.all { it.pressed }) {
                                val startTime = down.changes.first().uptimeMillis
                                var held = true
                                while (held) {
                                    val event = awaitPointerEvent()
                                    val allPressed = event.changes.count { it.pressed }
                                    if (allPressed < 3) {
                                        val elapsed = event.changes.first().uptimeMillis - startTime
                                        if (elapsed >= 500L) {
                                            viewModel.toggleDarkMode(isDark)
                                        }
                                        held = false
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            ThemedWindowBackdrop(
                preset = appThemePreset,
                dark = isDark,
                modifier = Modifier.fillMaxSize(),
            )
            if (mimicControlOn && mimicCamGranted && state is BibleLoadState.Ready) {
                MimicControlBackdrop(
                    mimicControlV2 = mimicControlV2On,
                    showCameraPreview = mimicCameraPreviewOn,
                    showFaceOverlay = mimicFaceOverlayOn,
                    faceOverlayFrameState = mimicFaceOverlayFrame,
                    showVelocityVector = mimicVelocityVectorOn,
                    onNoseScreenPosition = { mimicCursor = it },
                    onVelocityVector = { c, t ->
                        if (!mimicVelocityVectorOn) {
                            MimicCursorOverlay.updateVelocityVector(null, null)
                            mimicFallbackVelocityVector = null
                        } else {
                            val p = if (c != null && t != null) Pair(c, t) else null
                            if (MimicCursorOverlay.canDrawOverlays(context)) {
                                MimicCursorOverlay.updateVelocityVector(p?.first, p?.second)
                                mimicFallbackVelocityVector = null
                            } else {
                                MimicCursorOverlay.updateVelocityVector(null, null)
                                mimicFallbackVelocityVector = p
                            }
                        }
                    },
                    onVerticalScrollDy = { viewModel.postMimicScrollDy(it) },
                    onMimicCancel = {
                        (context as? ComponentActivity)
                            ?.onBackPressedDispatcher
                            ?.onBackPressed()
                    },
                    onSyntheticPointerPressedChange = { mimicPointerPressed = it },
                )
            }
            when (val s = state) {
                BibleLoadState.Loading -> LoadingScreen()
                is BibleLoadState.Error -> ErrorScreen(
                    message = s.message,
                    onRetry = { viewModel.reload() },
                )
                is BibleLoadState.Ready -> BibleNavHost(
                    navController = navController,
                    viewModel = viewModel,
                    library = s.library,
                    isDark = isDark,
                    mimicControlEnabled = mimicControlOn,
                    mimicVelocityVectorEnabled = mimicVelocityVectorOn,
                    onToggleMimicControl = { viewModel.toggleMimicControl() },
                    onToggleMimicVelocityVector = { viewModel.toggleMimicVelocityVectorVisible() },
                    preferences = preferences,
                    deepLink = deepLink,
                    onDeepLinkConsumed = onDeepLinkConsumed,
                )
            }
            if (mimicControlOn && mimicCamGranted && state is BibleLoadState.Ready && mimicFaceOverlayOn) {
                HoistedMimicFaceOverlay(mimicFaceOverlayFrame)
            }
            val fallbackCursor = mimicCursor
            if (mimicControlOn && mimicCamGranted && fallbackCursor != null &&
                !MimicCursorOverlay.canDrawOverlays(context)
            ) {
                val mimicClickPulse = MimicCursorOverlay.clickPulseState.intValue
                val lv = LocalView.current
                val loc = IntArray(2)
                lv.getLocationOnScreen(loc)
                val local = Offset(
                    fallbackCursor.x - loc[0],
                    fallbackCursor.y - loc[1],
                )
                MimicControlCursor(
                    noseCenter = local,
                    showPointerHalo = mimicPointerPressed,
                    clickPulseKey = mimicClickPulse,
                    modifier = Modifier.align(Alignment.TopStart),
                )
            }
            val fallbackVec = mimicFallbackVelocityVector
            if (mimicControlOn && mimicCamGranted && mimicVelocityVectorOn &&
                fallbackVec != null && !MimicCursorOverlay.canDrawOverlays(context)
            ) {
                val lv = LocalView.current
                val loc = IntArray(2)
                lv.getLocationOnScreen(loc)
                val (va, vb) = fallbackVec
                MimicVelocityVectorArrowLayer(
                    start = Offset(va.x - loc[0], va.y - loc[1]),
                    end = Offset(vb.x - loc[0], vb.y - loc[1]),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(R.drawable.bible_logo),
            contentDescription = "Библия",
            modifier = Modifier
                .size(200.dp)
                .padding(bottom = 24.dp),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        )
        Text(
            text = "Библия",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        CircularProgressIndicator(
            modifier = Modifier.size(32.dp),
            strokeWidth = 3.dp,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}


/** Второй перевод в режиме сравнения при открытии из читалки. */
private fun defaultDualCompanionTranslation(primary: TranslationId): TranslationId =
    when (primary) {
        TranslationId.SYNODAL -> TranslationId.WEB
        TranslationId.WEB -> TranslationId.SYNODAL
        else -> TranslationId.SYNODAL
    }

@Composable
private fun ErrorScreen(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.error_load),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
        FilledTonalButton(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

/** Восстанавливает стек по порядку. Возвращает стих для подсветки, если он был выбран. */
private suspend fun replaySavedPath(
    navController: NavHostController,
    viewModel: BibleViewModel,
    entries: List<LastLocation>,
    exists: (LastLocation) -> Boolean,
): ReadingAnchor? {
    val trimmed = trimNavPath(entries, exists)
    for (entry in trimmed) {
        val route = entry.navigableRoute() ?: break
        if (entry.restoresGlobalTranslation() && entry.translationCode.isNotBlank()) {
            viewModel.setTranslation(TranslationId.fromCode(entry.translationCode))
        }
        val opened = runCatching {
            navController.navigate(route) { launchSingleTop = true }
        }.isSuccess
        if (!opened) break
    }
    return restoredVerseHighlight(trimmed)
}

/** Старый DataStore: один экран. Если стих уже записан в LastLocation, открываем его, а не начало главы. */
private suspend fun restoreLegacySession(
    navController: NavHostController,
    viewModel: BibleViewModel,
    preferences: BiblePreferences,
    lastLocation: LastLocation?,
    exists: (LastLocation) -> Boolean,
): ReadingAnchor? {
    val saved = preferences.loadLastSessionResume() ?: return null
    if (!saved.isValidForRestore()) {
        preferences.applyResumePersistAction(ResumePersistAction.ClearStored)
        return null
    }
    val entries = when (saved.kind) {
        LastSessionResumeKind.READ -> {
            val reading = lastLocation?.reading
            val verse = if (
                saved.scrollVerse <= 0 &&
                reading != null &&
                reading.bookId == saved.bookId &&
                reading.chapter == saved.chapter &&
                reading.isPrecise()
            ) {
                reading.verse
            } else {
                saved.scrollVerse
            }
            listOfNotNull(
                LastLocation.capture(
                    "read/{bookId}/{chapter}/{scrollVerse}",
                    mapOf(
                        "bookId" to saved.bookId,
                        "chapter" to saved.chapter.toString(),
                        "scrollVerse" to verse.coerceAtLeast(0).toString(),
                    ),
                    saved.translationCode,
                ),
            )
        }
        LastSessionResumeKind.DUAL -> {
            val base = LastLocation.capture(DUAL_READER_ROUTE, emptyMap(), saved.translationCode)
            val reading = lastLocation?.reading
            listOfNotNull(
                if (base != null && reading != null && base.acceptsAnchor(reading)) {
                    base.withReading(reading)
                } else {
                    base
                },
            )
        }
        LastSessionResumeKind.NOTE -> listOfNotNull(
            LastLocation.capture("note_edit/{noteId}", mapOf("noteId" to saved.noteId), ""),
        )
    }
    val highlight = replaySavedPath(navController, viewModel, entries, exists)
    preferences.applyResumePersistAction(ResumePersistAction.ClearStored)
    return highlight
}

/** Неизвестный маршрут не роняет приложение: остаёмся на экране книг. */
private fun openDeepLinkRoute(navController: NavHostController, route: String) {
    val opened = runCatching {
        navController.navigate(route) {
            launchSingleTop = true
            if (route == "books") {
                popUpTo("books") { inclusive = true }
            }
        }
    }.isSuccess
    if (opened) return
    val fallback = runCatching {
        navController.navigate(route) { launchSingleTop = true }
    }.isSuccess
    if (fallback || route == "books") return
    runCatching {
        navController.navigate("books") { launchSingleTop = true }
    }
}

private object HomeBooksAudioCache {
    private val values = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()

    fun get(key: String): Set<String>? = values[key]

    fun put(key: String, value: Set<String>) {
        values[key] = value
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun BibleNavHost(
    navController: NavHostController,
    viewModel: BibleViewModel,
    library: BibleLibrary,
    isDark: Boolean,
    mimicControlEnabled: Boolean,
    mimicVelocityVectorEnabled: Boolean,
    onToggleMimicControl: () -> Unit,
    onToggleMimicVelocityVector: () -> Unit,
    preferences: BiblePreferences,
    deepLink: DeepLinkRequest? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    LaunchedEffect(deepLink?.nonce) {
        val request = deepLink ?: return@LaunchedEffect
        val preset = request.styleKey?.let { key ->
            BibleAppThemePreset.entries.firstOrNull { it.storageKey == key }
        }
        if (preset != null) {
            preferences.setAppThemePresetKey(preset.storageKey)
        }
        val code = request.translationCode
        if (!code.isNullOrBlank()) {
            val tid = TranslationId.entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
            if (tid != null) viewModel.setTranslation(tid)
        }
        val route = request.route.trim()
        if (route.isNotEmpty()) {
            openDeepLinkRoute(navController, route)
            if (BuildConfig.DEBUG) {
                Log.i("BibleScreenshot", "route_navigated:$route")
            }
        }
        onDeepLinkConsumed()
    }
    LaunchedEffect(Unit) {
        if (BuildConfig.DEBUG) {
            Log.i("BibleScreenshot", "bible_ready")
        }
    }
    val downloadResumeContext = LocalContext.current
    // Проверяем на старте, что всё заказанное скачалось: недокачанное продолжаем с места обрыва.
    LaunchedEffect(Unit) {
        val resumed = runCatching {
            com.example.bible.service.MediaDownloadService.resumePending(downloadResumeContext)
        }.getOrDefault(0)
        if (resumed > 0) {
            Toast.makeText(
                downloadResumeContext,
                downloadResumeContext.getString(R.string.media_download_resumed, resumed),
                Toast.LENGTH_LONG,
            ).show()
        }
        viewModel.resumePendingUserMediaDownloads()
    }
    val translation by viewModel.selectedTranslation.collectAsStateWithLifecycle()
    val translationTabColors by viewModel.translationTabColors.collectAsStateWithLifecycle()
    val bookmarkKeys by viewModel.bookmarkKeys.collectAsStateWithLifecycle()
    val bookmarkTagsMap by viewModel.bookmarkTagsMap.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchListState by viewModel.searchListState.collectAsStateWithLifecycle(
        initialValue = BibleSearchListState(),
    )
    val bibleSearchHistory by viewModel.bibleSearchHistory.collectAsStateWithLifecycle()
    val textHighlights by viewModel.textHighlights.collectAsStateWithLifecycle()
    val wordSpanMediaAttachments by viewModel.wordSpanMediaAttachments.collectAsStateWithLifecycle()
    val readerFontScale by viewModel.readerFontScale.collectAsStateWithLifecycle()
    val audioPlaybackState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()
    val audioPlaybackSpeed by viewModel.audioPlaybackSpeed.collectAsStateWithLifecycle()
    val readingHistory by viewModel.readingHistory.collectAsStateWithLifecycle()
    val verseCopyStats by viewModel.verseCopyStats.collectAsStateWithLifecycle()
    val sectionUsage by viewModel.sectionUsage.collectAsStateWithLifecycle()
    val usageEvents by viewModel.usageEvents.collectAsStateWithLifecycle()
    val coverageRead by viewModel.coverageReadChapters.collectAsStateWithLifecycle()
    val coverageListen by viewModel.coverageListenChapters.collectAsStateWithLifecycle()
    val coverageListenVerses by viewModel.coverageListenVerses.collectAsStateWithLifecycle()
    val coverageReadVerses by viewModel.coverageReadVerses.collectAsStateWithLifecycle()
    val passageActivity by viewModel.passageActivity.collectAsStateWithLifecycle()
    val readingTrace by viewModel.readingTrace.collectAsStateWithLifecycle()
    val narratorId by viewModel.audioNarratorId.collectAsStateWithLifecycle()
    val downloadTick by com.example.bible.data.BibleAudioPlayer.downloadTick.collectAsState()
    val booksMainMenuOrder by viewModel.booksMainMenuOrder.collectAsStateWithLifecycle()
    val appThemePreset by viewModel.appThemePreset.collectAsStateWithLifecycle()
    val themeStudio by viewModel.themeStudio.collectAsStateWithLifecycle()
    val mimicCameraPreviewEnabled by viewModel.mimicCameraPreviewEnabled.collectAsStateWithLifecycle(false)
    val mimicFaceOverlayEnabled by viewModel.mimicFaceOverlayEnabled.collectAsStateWithLifecycle(false)
    val mimicMediaPipeFaceGeometryEnabled by viewModel.mimicMediaPipeFaceGeometryEnabled.collectAsStateWithLifecycle(false)
    val mimicControlV2Enabled by viewModel.mimicControlV2Enabled.collectAsStateWithLifecycle(false)
    val kidsUserSections by viewModel.kidsUserSections.collectAsStateWithLifecycle()
    val ttsUserSettings by viewModel.ttsUserSettings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val navLifecycleOwner = LocalLifecycleOwner.current

    val lastLocationContext = LocalContext.current.applicationContext
    val lastLocationStore = remember { SharedPrefsLastLocationStore(lastLocationContext) }
    val lastLocationSession = remember {
        LastLocationSession(lastLocationStore.load(), lastLocationStore.loadPath())
    }
    var lastLocation by remember { mutableStateOf(lastLocationSession.current) }
    var lastLocationReadingTick by remember { mutableIntStateOf(0) }
    var returnHighlight by remember { mutableStateOf<ReadingAnchor?>(null) }
    val holdPathWrites = remember { mutableStateOf(true) }
    val publishLastLocation: (LastLocation?) -> Unit = { updated ->
        if (updated != null) {
            lastLocationStore.save(updated)
            lastLocation = lastLocationSession.current
        }
        if (!holdPathWrites.value) {
            lastLocationStore.savePath(lastLocationSession.path)
        }
    }
    val onLastReadingPlace: (ReadingAnchor) -> Unit = { anchor ->
        if (lastLocationSession.noteReading(anchor, System.currentTimeMillis())) {
            lastLocationReadingTick++
        }
    }
    DisposableEffect(navLifecycleOwner, navController, translation) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                publishLastLocation(lastLocationSession.flushNow())
                scope.launch {
                    val action = resumePersistActionForNavDestination(navController, translation)
                    preferences.applyResumePersistAction(action)
                }
            }
        }
        navLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { navLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(lastLocationReadingTick) {
        if (lastLocationReadingTick == 0) return@LaunchedEffect
        delay(LastLocationSession.DEBOUNCE_MS)
        publishLastLocation(lastLocationSession.flushDue(System.currentTimeMillis()))
    }
    LaunchedEffect(navBackStackEntry?.id) {
        val entry = navBackStackEntry
        val pattern = entry?.destination?.route
        val captured = if (pattern.isNullOrBlank()) {
            null
        } else {
            LastLocation.capture(
                routePattern = pattern,
                args = navArgumentsForLastLocation(pattern, entry.arguments),
                translationCode = translation.code,
            )
        }
        publishLastLocation(lastLocationSession.onDestination(entry?.id.orEmpty(), captured))
    }
    val navBackStack by navController.currentBackStack.collectAsStateWithLifecycle()
    LaunchedEffect(navBackStack, holdPathWrites.value, translation) {
        if (holdPathWrites.value) return@LaunchedEffect
        val captured = navBackStack.mapNotNull { entry ->
            val pattern = entry.destination.route ?: return@mapNotNull null
            LastLocation.capture(
                routePattern = pattern,
                args = navArgumentsForLastLocation(pattern, entry.arguments),
                translationCode = translation.code,
            )
        }
        if (lastLocationSession.replaceBackStack(captured)) {
            lastLocationStore.savePath(lastLocationSession.path)
        }
    }
    var wasOnReadRoute by remember { mutableStateOf(false) }
    LaunchedEffect(navBackStackEntry?.destination?.route) {
        val route = navBackStackEntry?.destination?.route.orEmpty()
        val onRead = route.startsWith("read/")
        if (wasOnReadRoute && !onRead) {
            com.example.bible.data.BibleAudioPlayer.stopForNavigation()
        }
        wasOnReadRoute = onRead
        val sectionId = com.example.bible.data.AppSectionUsage.sectionIdForRoute(route)
        if (sectionId != null) viewModel.recordSectionOpen(sectionId)
    }
    val kidsTimeContext = LocalContext.current
    LaunchedEffect(navBackStackEntry?.destination?.route) {
        val route = navBackStackEntry?.destination?.route.orEmpty()
        val head = route.substringBefore("?").substringBefore("/")
        val tracked = head == "kids" || head.startsWith("kids_") || head == "azbuka" || head == "cifry"
        if (!tracked) return@LaunchedEffect
        while (true) {
            delay(60_000)
            com.example.bible.data.KidsFamilyStore.addMinutes(kidsTimeContext, 1)
        }
    }

    val kidsLockContext = LocalContext.current
    LaunchedEffect(Unit) {
        val locked = com.example.bible.data.AzbukaProgressRepository(kidsLockContext.applicationContext)
            .kidsLock.firstOrNull() == true
        if (locked) navController.navigate("kids") { launchSingleTop = true }
    }

    val kidsMotion = kidsMotionEnabled()
    NavHost(
        navController = navController,
        startDestination = "books",
        enterTransition = { kidsRouteEnter(targetState.destination.route, kidsMotion) },
        exitTransition = { kidsRouteExit(initialState.destination.route, targetState.destination.route, kidsMotion, pop = false) },
        popEnterTransition = { kidsRouteEnter(targetState.destination.route, kidsMotion) },
        popExitTransition = { kidsRouteExit(initialState.destination.route, targetState.destination.route, kidsMotion, pop = true) },
    ) {
        composable("books") {
            var menuOpen by remember { mutableStateOf(false) }
            var showTextSizeDialog by remember { mutableStateOf(false) }
            var bookLayoutMode by remember { mutableStateOf(BookLayoutMode.GRID) }
            var showBookNarratorPicker by remember { mutableStateOf(false) }
            var showBibleAudioDownloadSheet by remember { mutableStateOf(false) }
            var previewBook by remember { mutableStateOf<CanonBookEntry?>(null) }
            val bookPickerLongPressTts by viewModel.bookPickerLongPressTts.collectAsStateWithLifecycle()
            val bookNameTts = rememberVerseTextToSpeech(TranslationId.SYNODAL)
            val booksScreenContext = LocalContext.current
            val pickerBookId by viewModel.passagePickerBookId.collectAsStateWithLifecycle()
            val pickerChapter by viewModel.passagePickerChapter.collectAsStateWithLifecycle()
            val highlightBookId by viewModel.passagePickerHighlightBookId.collectAsStateWithLifecycle()
            val canPop = navController.previousBackStackEntry != null
            BackHandler(enabled = pickerBookId != null) {
                viewModel.passagePickerBack()
            }
            LaunchedEffect(highlightBookId) {
                if (highlightBookId != null) {
                    delay(4000)
                    viewModel.clearPassagePickerHighlight()
                }
            }
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                // Книга и глава показаны в строке навигации под панелью.
                                if (pickerBookId == null) {
                                    Text(
                                        stringResource(R.string.book_picker_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                            navigationIcon = {
                                if (pickerBookId != null || canPop) {
                                    IconButton(
                                        onClick = {
                                            if (!viewModel.passagePickerBack()) {
                                                navController.navigateUp()
                                            }
                                        },
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(R.string.back),
                                        )
                                    }
                                }
                            },
                            actions = {
                                val returnPlace = lastLocation
                                val returnRoute = returnPlace?.navigableRoute()
                                if (returnPlace != null && returnRoute != null) {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val remembered = lastLocationSession.path.remembered
                                                val catalog = loadNavEntityCatalog(
                                                    lastLocationContext,
                                                    preferences,
                                                )
                                                val trimmed = trimNavPath(remembered) { catalog.exists(it) }
                                                returnHighlight = if (trimmed.isNotEmpty()) {
                                                    replaySavedPath(
                                                        navController,
                                                        viewModel,
                                                        trimmed,
                                                    ) { true }
                                                } else if (catalog.exists(returnPlace)) {
                                                    if (
                                                        returnPlace.restoresGlobalTranslation() &&
                                                        returnPlace.translationCode.isNotBlank()
                                                    ) {
                                                        viewModel.setTranslation(
                                                            TranslationId.fromCode(returnPlace.translationCode),
                                                        )
                                                    }
                                                    openDeepLinkRoute(navController, returnRoute)
                                                    returnPlace.reading?.takeIf { it.isPrecise() }
                                                } else {
                                                    null
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Undo,
                                            contentDescription = stringResource(R.string.return_to_last_place),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.setBookPickerLongPressTts(!bookPickerLongPressTts)
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (bookPickerLongPressTts) {
                                            Icons.AutoMirrored.Filled.VolumeUp
                                        } else {
                                            Icons.Default.VolumeOff
                                        },
                                        contentDescription = if (bookPickerLongPressTts) {
                                            stringResource(R.string.book_picker_long_press_tts_on)
                                        } else {
                                            stringResource(R.string.book_picker_long_press_tts_off)
                                        },
                                        tint = if (bookPickerLongPressTts) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        bookLayoutMode = if (bookLayoutMode == BookLayoutMode.GRID) {
                                            BookLayoutMode.LIST
                                        } else {
                                            BookLayoutMode.GRID
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (bookLayoutMode == BookLayoutMode.GRID) {
                                            Icons.AutoMirrored.Filled.List
                                        } else {
                                            Icons.Filled.ViewModule
                                        },
                                        contentDescription = stringResource(R.string.toggle_grid_list),
                                    )
                                }
                                IconButton(onClick = { navController.navigate("my_travels") }) {
                                    Icon(
                                        Icons.Filled.Navigation,
                                        contentDescription = stringResource(R.string.travel_menu),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(onClick = { showBibleAudioDownloadSheet = true }) {
                                    Icon(
                                        Icons.Filled.CloudDownload,
                                        contentDescription = stringResource(R.string.download_full_bible_audio),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (canPop) {
                                    IconButton(onClick = { navController.navigateUp() }) {
                                        Icon(Icons.Default.Close, contentDescription = null)
                                    }
                                }
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.translation_menu))
                                }
                                val booksMenuMaxH = (LocalConfiguration.current.screenHeightDp * 0.58f).dp
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                    modifier = Modifier.heightIn(max = booksMenuMaxH),
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 1f),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.main_settings_title)) },
                                        onClick = { menuOpen = false; navController.navigate("main_settings") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Settings,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.about_app_title)) },
                                        onClick = { menuOpen = false; navController.navigate("about_app") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        },
                                    )
                                    HorizontalDivider()
                                    BooksMainMenuOrderedItems(
                                        menuOrder = booksMainMenuOrder,
                                        translation = translation,
                                        narratorId = narratorId,
                                        closeMenu = { menuOpen = false },
                                        navController = navController,
                                        onSectionOpened = viewModel::recordSectionOpen,
                                        onShowTextSizeDialog = { showTextSizeDialog = true },
                                        onShowBookNarratorPicker = { showBookNarratorPicker = true },
                                    )
                                    HorizontalDivider()
                                    TranslationId.entries.forEach { tid ->
                                        DropdownMenuItem(
                                            text = { Text(tid.labelRu) },
                                            onClick = {
                                                menuOpen = false
                                                scope.launch { viewModel.setTranslation(tid) }
                                            },
                                            trailingIcon = {
                                                if (tid == translation) Icon(Icons.Default.Check, contentDescription = null)
                                            },
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                                actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                        pickerBookId?.let { id ->
                            PassagePickerBreadcrumbs(
                                bookId = id,
                                translation = translation,
                                chapter = pickerChapter,
                                onBookClick = { viewModel.passagePickerSelectChapter(0) },
                            )
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        )
                    }
                },
            ) { padding ->
                val topPad = padding.calculateTopPadding()
                val bottomPad = padding.calculateBottomPadding()
                val booksAudioKey = "${translation.code}|$narratorId|$downloadTick"
                val booksWithAudio by produceState(
                    initialValue = HomeBooksAudioCache.get(booksAudioKey).orEmpty(),
                    booksAudioKey,
                ) {
                    HomeBooksAudioCache.get(booksAudioKey)?.let { cached ->
                        value = cached
                        return@produceState
                    }
                    val loaded = withContext(Dispatchers.IO) {
                        val fromAssets = viewModel.booksWithAudio(translation)
                        val eff = com.example.bible.data.narratorForTranslation(translation, narratorId).id
                        fromAssets + viewModel.booksWithDownloadedAudio(eff)
                    }
                    HomeBooksAudioCache.put(booksAudioKey, loaded)
                    value = loaded
                }
                val dailyVerse = remember { DailyVerse.forToday() }
                Column(
                    modifier = if (bookLayoutMode == BookLayoutMode.GRID && pickerBookId == null) {
                        Modifier
                            .fillMaxSize()
                            .padding(top = topPad, bottom = bottomPad)
                            .background(MaterialTheme.colorScheme.background)
                    } else {
                        Modifier
                            .padding(padding)
                            .background(MaterialTheme.colorScheme.background)
                    },
                ) {
                    if (pickerBookId == null) {
                        val tileCoverage = remember(coverageRead, coverageListen, coverageListenVerses, translation) {
                            com.example.bible.data.BibleCoverage.homeTiles(
                                translation,
                                coverageRead,
                                coverageListen,
                                coverageListenVerses,
                            )
                        }
                        val onBookClick = remember(viewModel) {
                            { bookId: String ->
                                com.example.bible.data.BibleAudioPlayer.stopForNavigation()
                                viewModel.passagePickerSelectBook(bookId)
                            }
                        }
                        val onBookLongPress = remember(bookNameTts, bookPickerLongPressTts) {
                            { entry: CanonBookEntry ->
                                previewBook = entry
                                if (bookPickerLongPressTts) {
                                    bookNameTts.speak(entry.nameRu)
                                } else {
                                    bookNameTts.stop()
                                }
                            }
                        }
                        val openDailyVerse = {
                            navController.navigate("read/${dailyVerse.bookId}/${dailyVerse.chapter}/${dailyVerse.verse}")
                        }
                        val configuration = LocalConfiguration.current
                        val landscapeHome = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                        if (landscapeHome) {
                            val portraitSide = minOf(
                                configuration.screenWidthDp,
                                configuration.screenHeightDp,
                            ).dp
                            BoxWithConstraints(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            ) {
                                val tilesWidth = minOf(portraitSide, maxWidth * 0.62f)
                                Row(Modifier.fillMaxSize()) {
                                    Column(
                                        Modifier
                                            .width(tilesWidth)
                                            .fillMaxHeight(),
                                    ) {
                                        previewBook?.let { entry ->
                                            BookPickerPreviewBanner(entry = entry)
                                        }
                                        BookSelectionContent(
                                            layoutMode = bookLayoutMode,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .weight(1f),
                                            booksWithAudio = booksWithAudio,
                                            coverageByBook = tileCoverage,
                                            readProgressColor = coverageMarkColor(translation.code, translationTabColors),
                                            translation = translation,
                                            passageActivity = passageActivity,
                                            readVerseKeys = coverageReadVerses,
                                            listenVerseKeys = coverageListenVerses,
                                            onBookClick = onBookClick,
                                            onBookLongPress = onBookLongPress,
                                            highlightedBookId = highlightBookId,
                                        )
                                    }
                                    DailyVerseCard(
                                        entry = dailyVerse,
                                        expanded = true,
                                        onClick = openDailyVerse,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .padding(top = 8.dp, end = 10.dp, bottom = 10.dp, start = 4.dp),
                                    )
                                }
                            }
                        } else {
                        previewBook?.let { entry ->
                            BookPickerPreviewBanner(entry = entry)
                        }
                        DailyVerseCard(
                            entry = dailyVerse,
                            onClick = openDailyVerse,
                        )
                        BookSelectionContent(
                            layoutMode = bookLayoutMode,
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f),
                            booksWithAudio = booksWithAudio,
                            coverageByBook = tileCoverage,
                            readProgressColor = coverageMarkColor(translation.code, translationTabColors),
                            translation = translation,
                            passageActivity = passageActivity,
                            readVerseKeys = coverageReadVerses,
                            listenVerseKeys = coverageListenVerses,
                            onBookClick = onBookClick,
                            onBookLongPress = onBookLongPress,
                            highlightedBookId = highlightBookId,
                        )
                        }
                    } else when (val shellState = rememberBookShell(library, translation, pickerBookId!!)) {
                        BibleBookShellState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is BibleBookShellState.Ready -> {
                            if (pickerChapter <= 0) {
                                BiblePassagePickerChapterStep(
                                    book = shellState.book,
                                    bookId = pickerBookId!!,
                                    translation = translation,
                                    viewModel = viewModel,
                                    narratorId = narratorId,
                                    downloadTick = downloadTick,
                                    onChapterSelected = { ch ->
                                        viewModel.passagePickerSelectChapter(ch)
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                BiblePassagePickerVerseStep(
                                    bookId = pickerBookId!!,
                                    chapterNum = pickerChapter,
                                    translation = translation,
                                    viewModel = viewModel,
                                    onVerseSelected = { verseNum ->
                                        com.example.bible.data.BibleAudioPlayer.stopForNavigation()
                                        navController.navigate("read/$pickerBookId/$pickerChapter/$verseNum")
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        is BibleBookShellState.Fallback -> {
                            if (pickerChapter <= 0) {
                                BiblePassagePickerChapterStep(
                                    book = shellState.book,
                                    bookId = pickerBookId!!,
                                    translation = translation,
                                    viewModel = viewModel,
                                    narratorId = narratorId,
                                    downloadTick = downloadTick,
                                    onChapterSelected = { ch ->
                                        viewModel.passagePickerSelectChapter(ch)
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                BiblePassagePickerVerseStep(
                                    bookId = pickerBookId!!,
                                    chapterNum = pickerChapter,
                                    translation = translation,
                                    viewModel = viewModel,
                                    onVerseSelected = { verseNum ->
                                        com.example.bible.data.BibleAudioPlayer.stopForNavigation()
                                        navController.navigate("read/$pickerBookId/$pickerChapter/$verseNum")
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
            if (showBookNarratorPicker) {
                NarratorPickerDialog(
                    currentId = com.example.bible.data.narratorForTranslation(translation, narratorId).id,
                    onSelect = { id ->
                        viewModel.setAudioNarrator(id)
                        showBookNarratorPicker = false
                    },
                    onDismiss = { showBookNarratorPicker = false },
                )
            }
            if (showBibleAudioDownloadSheet) {
                BibleAudioDownloadPickerSheet(
                    initialSelectedId = com.example.bible.data.narratorForTranslation(translation, narratorId).id,
                    onDismiss = { showBibleAudioDownloadSheet = false },
                )
            }
            if (showTextSizeDialog) {
                TextSizeSettingsDialog(
                    viewModel = viewModel,
                    onDismiss = { showTextSizeDialog = false },
                )
            }
        }
        composable(
            route = "dual?bookId={bookId}&chapter={chapter}&verse={verse}&primary={primary}" +
                "&companion={companion}&cBook={cBook}&cChapter={cChapter}&cVerse={cVerse}",
            arguments = listOf(
                navArgument("bookId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("chapter") {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument("verse") {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument("primary") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("companion") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("cBook") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("cChapter") {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument("cVerse") {
                    type = NavType.IntType
                    defaultValue = 0
                },
            ),
        ) { entry ->
            val dualBookId = entry.arguments?.getString("bookId")
            val dualChapter = entry.arguments?.getInt("chapter")?.takeIf { it > 0 }
            val dualVerse = entry.arguments?.getInt("verse") ?: 0
            val dualPrimary = entry.arguments?.getString("primary")
                ?.takeIf { it.isNotBlank() }
                ?.let { TranslationId.fromCode(it) }
                ?: translation
            val dualCompanion = entry.arguments?.getString("companion")
                ?.takeIf { it.isNotBlank() }
                ?.let { TranslationId.fromCode(it) }
                ?: defaultDualCompanionTranslation(dualPrimary)
            val dualCompanionBook = entry.arguments?.getString("cBook")?.takeIf { it.isNotBlank() } ?: dualBookId
            val dualCompanionChapter = entry.arguments?.getInt("cChapter")?.takeIf { it > 0 } ?: dualChapter
            val dualCompanionVerse = entry.arguments?.getInt("cVerse")?.takeIf { it > 0 } ?: dualVerse
            val dualInitialPanes = remember(
                dualBookId,
                dualChapter,
                dualPrimary,
                dualCompanion,
                dualCompanionBook,
                dualCompanionChapter,
            ) {
                if (dualBookId != null && dualChapter != null) {
                    listOf(
                        PaneState(dualPrimary, dualBookId, dualChapter),
                        PaneState(
                            dualCompanion,
                            dualCompanionBook,
                            dualCompanionChapter,
                        ),
                    )
                } else {
                    null
                }
            }
            val bibleUserImages by viewModel.bibleUserImages.collectAsStateWithLifecycle()
            val userNotes by viewModel.userNotes.collectAsStateWithLifecycle()
            val semanticHighlightSession by viewModel.semanticHighlightSession.collectAsStateWithLifecycle()
            val readerUserLexiconRules by viewModel.readerUserLexiconRules.collectAsStateWithLifecycle()
            val readerPresetLexiconRules by viewModel.readerPresetLexiconRules.collectAsStateWithLifecycle()
            val lexiconPresetEnabled by viewModel.lexiconPresetEnabled.collectAsStateWithLifecycle()
            val bibleUserVideos by viewModel.bibleUserVideos.collectAsStateWithLifecycle()
            val bibleUserAudios by viewModel.bibleUserAudios.collectAsStateWithLifecycle()
            val wordSpanMediaAttachments by viewModel.wordSpanMediaAttachments.collectAsStateWithLifecycle()
            DualBibleScreen(
                initialPanes = dualInitialPanes,
                library = library,
                bookmarkKeys = bookmarkKeys,
                textHighlights = textHighlights,
                onAddTextHighlight = { viewModel.addTextHighlight(it) },
                onRemoveTextHighlights = { ref, a, b -> viewModel.removeTextHighlightsIntersecting(ref, a, b) },
                onToggleBookmark = { viewModel.toggleBookmark(it) },
                readerFontScale = readerFontScale,
                onAdjustReaderFontScale = { viewModel.adjustReaderFontScale(it) },
                onVerseCommentary = { ref ->
                    navController.navigate("commentary/${ref.bookId}/${ref.chapter}/${ref.verse}")
                },
                onPlayAudio = { ref, ttsFallback ->
                    viewModel.playVerseAudio(ref.translation, ref.bookId, ref.chapter, ttsFallback)
                },
                onPauseMainAudioForAttachment = { viewModel.pauseAudioIfPlaying() },
                onExit = { navController.navigateUp() },
                translationTabColors = translationTabColors,
                onClosePane = { keepPane, verse ->
                    scope.launch {
                        viewModel.setTranslation(keepPane.translation)
                    }
                    val bookId = keepPane.bookId
                    val chapter = keepPane.chapter
                    when {
                        bookId != null && chapter != null ->
                            navController.navigate(readerReturnRoute(bookId, chapter, verse)) {
                                popUpTo("dual") { inclusive = true }
                                launchSingleTop = true
                            }
                        bookId != null ->
                            navController.navigate("chapters/$bookId") {
                                popUpTo("dual") { inclusive = true }
                                launchSingleTop = true
                            }
                        else ->
                            navController.navigate("books") {
                                popUpTo("dual") { inclusive = true }
                                launchSingleTop = true
                            }
                    }
                },
                mediaLibraryImages = bibleUserImages,
                mediaLibraryAudios = bibleUserAudios,
                onVerseNote = { ref, bookName, verseText ->
                    viewModel.createNoteForVerse(ref, bookName, verseText) { noteId ->
                        navController.navigate("note_edit/$noteId") {
                            launchSingleTop = true
                        }
                    }
                },
                onOpenVerseNote = { noteId ->
                    navController.navigate("note_edit/$noteId") {
                        launchSingleTop = true
                    }
                },
                userNotes = userNotes,
                semanticHighlightSession = semanticHighlightSession,
                userLexiconRules = readerUserLexiconRules,
                presetLexiconRules = readerPresetLexiconRules,
                presetLexiconEnabled = lexiconPresetEnabled,
                mediaLibraryVideos = bibleUserVideos,
                wordSpanMediaAttachments = wordSpanMediaAttachments,
                onUpsertWordSpanMedia = { viewModel.upsertWordSpanMediaAttachment(it) },
                onDeleteWordSpanMedia = { viewModel.deleteWordSpanMediaAttachment(it) },
                onRemoveWordSpanMediaIntersecting = { ref, a, b ->
                    viewModel.removeWordSpanMediaIntersecting(ref, a, b)
                },
                viewModel = viewModel,
                onOpenDeepSeekSettings = { navController.navigate("ai_settings") },
                navController = navController,
                booksMainMenuOrder = booksMainMenuOrder,
                narratorId = narratorId,
                isDarkTheme = isDark,
                initialScrollVerse = dualVerse,
                initialCompanionScrollVerse = dualCompanionVerse,
                onReadingPlace = onLastReadingPlace,
                returnHighlight = returnHighlight,
                onReturnHighlightCleared = { returnHighlight = null },
            )
        }
        composable("azbuka") {
            AzbukaScreen(
                onBack = { navController.navigateUp() },
                library = library,
            )
        }
        composable("cifry") {
            CifryScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("kids") {
            KidsHubScreen(
                navController = navController,
                onBack = { navController.navigateUp() },
                hubState = kidsUserSections,
                onEditSections = {
                    navController.navigate("kids_edit_sections") {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable("kids_stories") {
            KidsStoriesScreen(
                onBack = { navController.navigateUp() },
                onOpenStory = { id -> navController.navigate("kids_story/$id") },
                onAddStory = { navController.navigate("kids_user_story/new") },
            )
        }
        composable("kids_bible") {
            KidsBibleShelfScreen(
                onBack = { navController.navigateUp() },
                onOpenBook = { bookId ->
                    navController.navigate("kids_bible_book/$bookId")
                },
            )
        }
        composable(
            route = "kids_bible_book/{bookId}",
            arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
        ) { entry ->
            KidsBibleBookScreen(
                bookId = entry.arguments?.getString("bookId").orEmpty(),
                onBack = { navController.navigateUp() },
                onOpenStory = { id -> navController.navigate("kids_bible_story/$id") },
            )
        }
        composable(
            route = "kids_bible_story/{storyId}",
            arguments = listOf(navArgument("storyId") { type = NavType.StringType }),
        ) { entry ->
            KidsBibleStoryScreen(
                storyId = entry.arguments?.getString("storyId").orEmpty(),
                onBack = { navController.navigateUp() },
            )
        }
        composable("kids_story/{id}") { entry ->
            val storyId = entry.arguments?.getString("id").orEmpty()
            KidsStoryScreen(
                storyId = storyId,
                onBack = { navController.navigateUp() },
                onOpenStory = { id ->
                    navController.navigate("kids_story/$id") {
                        popUpTo("kids_story/{id}") { inclusive = true }
                    }
                },
                onOpenBible = { book, chapter, verse ->
                    navController.navigate("read/$book/$chapter/$verse")
                },
                onPlayGame = { id -> navController.navigate("kids_story_game/$id") },
                onOpenSong = { id -> navController.navigate("kids_songs/$id") },
                onOpenColoring = { id -> navController.navigate("kids_coloring/$id") },
                onEditUserStory = { id -> navController.navigate("kids_user_story/$id") },
            )
        }
        composable("kids_user_story/{id}") { entry ->
            val rawId = entry.arguments?.getString("id").orEmpty()
            KidsUserStoryEditorScreen(
                storyId = rawId.takeUnless { it == "new" },
                onBack = { navController.navigateUp() },
                onSaved = { savedId ->
                    navController.navigate("kids_story/$savedId") {
                        popUpTo("kids_stories")
                    }
                },
            )
        }
        composable("kids_story_game/{id}") { entry ->
            KidsStoryGameScreen(
                storyId = entry.arguments?.getString("id").orEmpty(),
                onBack = { navController.navigateUp() },
            )
        }
        composable("kids_prayers") {
            KidsPrayersScreen(
                onBack = { navController.navigateUp() },
                onOpenBible = { book, chapter, verse ->
                    navController.navigate("read/$book/$chapter/$verse")
                },
            )
        }
        composable("kids_verse") {
            KidsVerseScreen(
                onBack = { navController.navigateUp() },
                onOpenBible = { book, chapter, verse ->
                    navController.navigate("read/$book/$chapter/$verse")
                },
            )
        }
        composable("kids_songs") {
            KidsSongsScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_songs/{id}") { entry ->
            KidsSongsScreen(
                onBack = { navController.navigateUp() },
                initialId = entry.arguments?.getString("id"),
            )
        }
        composable("kids_coloring") {
            KidsColoringScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_coloring/{id}") { entry ->
            KidsColoringScreen(
                onBack = { navController.navigateUp() },
                pageId = entry.arguments?.getString("id"),
            )
        }
        composable("kids_heroes") {
            KidsHeroesScreen(
                onBack = { navController.navigateUp() },
                onOpenStory = { id -> navController.navigate("kids_story/$id") },
                onOpenGenealogy = { navController.navigate("genealogy") },
            )
        }
        composable("kids_map") {
            KidsMapScreen(
                onBack = { navController.navigateUp() },
                onOpenStory = { id -> navController.navigate("kids_story/$id") },
            )
        }
        composable("kids_values") {
            KidsValuesScreen(
                onBack = { navController.navigateUp() },
                onOpenStory = { id -> navController.navigate("kids_story/$id") },
            )
        }
        composable("kids_parents") {
            KidsParentsScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_games") {
            KidsGamesHubScreen(
                onBack = { navController.navigateUp() },
                onOpenTicTacToe = {
                    navController.navigate("kids_tictactoe") {
                        launchSingleTop = true
                    }
                },
                onOpenCheckers = {
                    navController.navigate("kids_checkers") {
                        launchSingleTop = true
                    }
                },
                onOpenGo = {
                    navController.navigate("kids_go") {
                        launchSingleTop = true
                    }
                },
                onOpenPipePuzzle = {
                    navController.navigate("kids_pipes") {
                        launchSingleTop = true
                    }
                },
                onOpenBrainRing = {
                    navController.navigate("kids_brainring") {
                        launchSingleTop = true
                    }
                },
                onOpenDino = {
                    navController.navigate("kids_dino") {
                        launchSingleTop = true
                    }
                },
                onOpenMoses = {
                    navController.navigate("kids_moses") {
                        launchSingleTop = true
                    }
                },
                onOpenAdamEve = {
                    navController.navigate("kids_adameve") {
                        launchSingleTop = true
                    }
                },
                onOpenRedBall = {
                    navController.navigate("kids_redball") {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable("kids_adameve") {
            KidsAdamEveGameScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_moses") {
            KidsMosesGameScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_dino") {
            KidsDinoGameScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_redball") {
            KidsRedBallGameScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_brainring") {
            KidsBrainRingScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_tictactoe") {
            TicTacToeScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_checkers") {
            CheckersScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_go") {
            GoScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_pipes") {
            PipePuzzleScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_edit_sections") {
            KidsEditHubSectionsScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenPicturedEditor = { route ->
                    navController.navigate("kids_edit_pictured?r=${Uri.encode(route)}") {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(
            route = "kids_edit_pictured?r={r}",
            arguments = listOf(
                navArgument("r") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            val r = entry.arguments?.getString("r").orEmpty()
            if (r.isEmpty()) return@composable
            KidsEditPicturedSectionScreen(
                route = r,
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
            )
        }
        composable(
            route = "kids_album?r={r}",
            arguments = listOf(
                navArgument("r") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            val r = entry.arguments?.getString("r").orEmpty()
            if (r.isEmpty()) return@composable
            val context = LocalContext.current
            val items = remember(r, kidsUserSections, context) {
                KidsUserSectionsMerge.mergePicturedItems(r, context, kidsUserSections)
            }
            KidsPicturedGridScreen(
                title = KidsPicturedRouteUi.title(r, kidsUserSections),
                items = items,
                onBack = { navController.navigateUp() },
                showDetailDialog = true,
                playRawSoundsOnTap = KidsPicturedRouteUi.playRawOnTap(r),
                tileStyle = KidsPicturedRouteUi.tileStyle(r, kidsUserSections),
            )
        }
        composable("experiment") {
            ExperimentHubScreen(
                onBack = { navController.navigateUp() },
                onOpenCamera = { navController.navigate("experiment_camera") },
                onOpenCameraControl = { navController.navigate("experiment_camera_control") },
                onOpenCamera4 = { navController.navigate("experiment_camera_4") },
                onOpenCamera5MediaPipe = { navController.navigate("experiment_camera_5_mediapipe") },
                onOpenCallsSms = { navController.navigate("experiment_calls_sms") },
                onOpenInboundSms = { navController.navigate("experiment_sms_inbox") },
                onOpenSensorLab = { navController.navigate("experiment_sensor_lab") },
                onOpenSoundLab = { navController.navigate("experiment_sound_lab") },
                onOpenWifi = { navController.navigate("experiment_wifi") },
                onOpenAuto = { navController.navigate("experiment_auto") },
            )
        }
        composable("experiment_camera") {
            ExperimentCameraScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("experiment_camera_control") {
            ExperimentCameraControlScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("experiment_camera_4") {
            ExperimentCamera4Screen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("experiment_camera_5_mediapipe") {
            ExperimentCamera5MediaPipeScreen(
                preferences = preferences,
                onBack = { navController.navigateUp() },
            )
        }
        composable("experiment_calls_sms") {
            ExperimentCallsSmsScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("experiment_sms_inbox") {
            ExperimentInboundSmsScreen(
                onBack = { navController.navigateUp() },
                onOpenSmsReactions = { navController.navigate("experiment_sms_reactions") },
                onOpenSmsSpeechOverrides = { navController.navigate("experiment_sms_speech_overrides") },
            )
        }
        composable("experiment_sms_reactions") {
            SmsReactionScenariosScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("experiment_sms_speech_overrides") {
            SmsSpeechOverridesScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("experiment_sensor_lab") {
            ExperimentSensorLabScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("experiment_sound_lab") {
            ExperimentSoundLabScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("experiment_wifi") {
            ExperimentWifiScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("experiment_auto") {
            ExperimentAutoScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("kids_colors") {
            KidsColorsScreen(onBack = { navController.navigateUp() })
        }
        composable("kids_seasons") {
            KidsSeasonsScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("kids_countries") {
            KidsCountriesScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("kids_animals") {
            val context = LocalContext.current
            val items = remember(kidsUserSections, context) {
                KidsUserSectionsMerge.mergePicturedItems("kids_animals", context, kidsUserSections)
            }
            KidsPicturedGridScreen(
                title = KidsPicturedRouteUi.title("kids_animals", kidsUserSections),
                items = items,
                onBack = { navController.navigateUp() },
                showDetailDialog = true,
                playRawSoundsOnTap = KidsPicturedRouteUi.playRawOnTap("kids_animals"),
                tileStyle = KidsPicturedRouteUi.tileStyle("kids_animals", kidsUserSections),
            )
        }
        composable("kids_fish") {
            val context = LocalContext.current
            val items = remember(kidsUserSections, context) {
                KidsUserSectionsMerge.mergePicturedItems("kids_fish", context, kidsUserSections)
            }
            KidsPicturedGridScreen(
                title = KidsPicturedRouteUi.title("kids_fish", kidsUserSections),
                items = items,
                onBack = { navController.navigateUp() },
                showDetailDialog = true,
                playRawSoundsOnTap = KidsPicturedRouteUi.playRawOnTap("kids_fish"),
                tileStyle = KidsPicturedRouteUi.tileStyle("kids_fish", kidsUserSections),
            )
        }
        composable("kids_snakes") {
            val context = LocalContext.current
            val items = remember(kidsUserSections, context) {
                KidsUserSectionsMerge.mergePicturedItems("kids_snakes", context, kidsUserSections)
            }
            KidsPicturedGridScreen(
                title = KidsPicturedRouteUi.title("kids_snakes", kidsUserSections),
                items = items,
                onBack = { navController.navigateUp() },
                showDetailDialog = true,
                playRawSoundsOnTap = KidsPicturedRouteUi.playRawOnTap("kids_snakes"),
                tileStyle = KidsPicturedRouteUi.tileStyle("kids_snakes", kidsUserSections),
            )
        }
        composable("kids_insects") {
            val context = LocalContext.current
            val items = remember(kidsUserSections, context) {
                KidsUserSectionsMerge.mergePicturedItems("kids_insects", context, kidsUserSections)
            }
            KidsPicturedGridScreen(
                title = KidsPicturedRouteUi.title("kids_insects", kidsUserSections),
                items = items,
                onBack = { navController.navigateUp() },
                showDetailDialog = true,
                playRawSoundsOnTap = KidsPicturedRouteUi.playRawOnTap("kids_insects"),
                tileStyle = KidsPicturedRouteUi.tileStyle("kids_insects", kidsUserSections),
            )
        }
        composable("kids_trees") {
            val context = LocalContext.current
            val items = remember(kidsUserSections, context) {
                KidsUserSectionsMerge.mergePicturedItems("kids_trees", context, kidsUserSections)
            }
            KidsPicturedGridScreen(
                title = KidsPicturedRouteUi.title("kids_trees", kidsUserSections),
                items = items,
                onBack = { navController.navigateUp() },
                showDetailDialog = true,
                playRawSoundsOnTap = KidsPicturedRouteUi.playRawOnTap("kids_trees"),
                tileStyle = KidsPicturedRouteUi.tileStyle("kids_trees", kidsUserSections),
            )
        }
        composable("kids_plants") {
            val context = LocalContext.current
            val items = remember(kidsUserSections, context) {
                KidsUserSectionsMerge.mergePicturedItems("kids_plants", context, kidsUserSections)
            }
            KidsPicturedGridScreen(
                title = KidsPicturedRouteUi.title("kids_plants", kidsUserSections),
                items = items,
                onBack = { navController.navigateUp() },
                showDetailDialog = true,
                playRawSoundsOnTap = KidsPicturedRouteUi.playRawOnTap("kids_plants"),
                tileStyle = KidsPicturedRouteUi.tileStyle("kids_plants", kidsUserSections),
            )
        }
        composable("songs") {
            SongCollectionScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenLists = { navController.navigate("song_lists") },
                onOpenPesnVozrozhdeniya = { navController.navigate("songs_pv") },
                onOpenSong = { song ->
                    navController.navigate("songs_open/${android.net.Uri.encode(song.id)}")
                },
            )
        }
        composable("song_lists") {
            UserSongPlaylistsListScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenPlaylist = { id -> navController.navigate("song_list/$id") },
            )
        }
        composable(
            "song_list/{playlistId}",
            arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
        ) { entry ->
            val plId = entry.arguments?.getString("playlistId") ?: return@composable
            UserSongPlaylistDetailScreen(
                playlistId = plId,
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenSong = { song -> navController.navigate("songs_open/${song.id}") },
                onOpenPvHymn = { id -> navController.navigate("songs_pv_hymn/${android.net.Uri.encode(id)}") },
            )
        }
        composable(
            "songs_open/{songId}",
            arguments = listOf(navArgument("songId") { type = NavType.StringType }),
        ) { entry ->
            val songId = entry.arguments?.getString("songId")
            SongCollectionScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenLists = { navController.navigate("song_lists") },
                onOpenPesnVozrozhdeniya = { navController.navigate("songs_pv") },
                onOpenSong = { song ->
                    navController.navigate("songs_open/${android.net.Uri.encode(song.id)}")
                },
                initialSongId = songId,
            )
        }
        composable("songs_pv") {
            PesnVozrozhdeniyaListScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenHymn = { id -> navController.navigate("songs_pv_hymn/${android.net.Uri.encode(id)}") },
            )
        }
        composable(
            "songs_pv_hymn/{hymnId}",
            arguments = listOf(navArgument("hymnId") { type = NavType.StringType }),
        ) { entry ->
            val hymnId = android.net.Uri.decode(entry.arguments?.getString("hymnId").orEmpty())
            if (hymnId.isBlank()) return@composable
            PesnVozrozhdeniyaHymnScreen(
                hymnId = hymnId,
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
            )
        }
        composable("video_download") {
            VideoDownloadScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
            )
        }
        composable("reading_plan") {
            val planCompleted by viewModel.readingPlanCompletedDates.collectAsStateWithLifecycle()
            val planReminder by viewModel.readingPlanReminderTime.collectAsStateWithLifecycle()
            ReadingPlanScreen(
                onBack = { navController.navigateUp() },
                onOpenPassage = { bookId, chapter ->
                    navController.navigate("read/$bookId/$chapter/0")
                },
                completedDates = planCompleted,
                onMarkDayCompleted = { date, done -> viewModel.setReadingPlanDayCompleted(date, done) },
                reminderTime = planReminder,
                onReminderChange = { h, m -> viewModel.setReadingPlanReminder(h, m) },
            )
        }
        composable("network_region") {
            NetworkRegionScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("theme_studio") {
            com.example.bible.ui.theme.ThemeStudioScreen(
                preset = appThemePreset,
                studio = themeStudio,
                isDark = isDark,
                onBack = { navController.navigateUp() },
                onPreset = { viewModel.setAppThemePreset(it) },
                onTextScale = { scale ->
                    viewModel.updateThemeStudio { it.copy(textScale = scale) }
                },
                onColor = { key, argb ->
                    viewModel.updateThemeStudio { state ->
                        val next = state.colorOverrides.toMutableMap()
                        if (argb == null) next.remove(key) else next[key] = argb
                        state.copy(colorOverrides = next)
                    }
                },
                onToggleDark = { viewModel.toggleDarkMode(isDark) },
                onReset = { viewModel.resetThemeStudio() },
            )
        }
        composable("main_settings") {
            val mainSetCtx = LocalContext.current
            MainSettingsScreen(
                isDark = isDark,
                mimicControlEnabled = mimicControlEnabled,
                mimicControlV2Enabled = mimicControlV2Enabled,
                mimicCameraPreviewEnabled = mimicCameraPreviewEnabled,
                mimicFaceOverlayEnabled = mimicFaceOverlayEnabled,
                mimicMediaPipeFaceGeometryEnabled = mimicMediaPipeFaceGeometryEnabled,
                mimicVelocityVectorEnabled = mimicVelocityVectorEnabled,
                appThemePreset = appThemePreset,
                onAppThemePresetChange = { viewModel.setAppThemePreset(it) },
                onBack = { navController.navigateUp() },
                onToggleDarkMode = { viewModel.toggleDarkMode(isDark) },
                onToggleMimicControl = onToggleMimicControl,
                onToggleMimicControlV2 = { viewModel.toggleMimicControlV2() },
                onToggleMimicCameraPreview = { viewModel.toggleMimicCameraPreview() },
                onToggleMimicFaceOverlay = { viewModel.toggleMimicFaceOverlay() },
                onToggleMimicMediaPipeFaceGeometry = { viewModel.toggleMimicMediaPipeFaceGeometry() },
                onToggleMimicVelocityVector = onToggleMimicVelocityVector,
                onOpenBackup = { navController.navigate("backup") },
                onOpenShareApp = { navController.navigate("share_app") },
                onOpenOfflineDownload = { navController.navigate("offline_download") },
                onOpenNetworkRegion = { navController.navigate("network_region") },
                onOpenMenuOrder = { navController.navigate("books_menu_order") },
                onOpenAboutApp = { navController.navigate("about_app") },
                ttsUserSettings = ttsUserSettings,
                onTtsSpeechRateChange = { viewModel.setTtsSpeechRate(it) },
                onTtsPitchChange = { viewModel.setTtsPitch(it) },
                onTtsEnginePackageChange = { viewModel.setTtsEnginePackage(it) },
                onTtsPreferHighQualityChange = { viewModel.setTtsPreferHighQuality(it) },
                onOpenTtsSystemSettings = {
                    runCatching {
                        // Строковая константа: на части срезов android.jar нет Settings.ACTION_TTS_SETTINGS.
                        mainSetCtx.startActivity(
                            Intent("com.android.settings.TTS_SETTINGS")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
            )
        }
        composable("about_app") {
            AboutAppScreen(onBack = { navController.navigateUp() })
        }
        composable("ai") {
            AiHubScreen(
                onBack = { navController.navigateUp() },
                onOpenAsk = { navController.navigate("ai_ask") },
                onOpenIdentifyPhoto = { navController.navigate("ai_photo_identify") },
                onOpenTranscribePhoto = { navController.navigate("ai_photo_transcribe") },
                onOpenSettings = { navController.navigate("ai_settings") },
            )
        }
        composable("ai_settings") {
            DeepSeekSettingsScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
            )
        }
        composable("ai_ask") {
            DeepSeekAskScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenSettings = { navController.navigate("ai_settings") },
                onOpenMicroblogPost = { id -> navController.navigate("media_microblog_edit/$id") },
            )
        }
        composable("ai_photo_identify") {
            DeepSeekCameraScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenSettings = { navController.navigate("ai_settings") },
                mode = DeepSeekVisionMode.IDENTIFY,
            )
        }
        composable("ai_photo_transcribe") {
            DeepSeekCameraScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenSettings = { navController.navigate("ai_settings") },
                mode = DeepSeekVisionMode.TRANSCRIBE,
            )
        }
        composable("gigachat") {
            GigaChatHubScreen(
                onBack = { navController.navigateUp() },
                onOpenAsk = { navController.navigate("gigachat_ask") },
                onOpenIdentifyPhoto = { navController.navigate("gigachat_photo_identify") },
                onOpenTranscribePhoto = { navController.navigate("gigachat_photo_transcribe") },
                onOpenSettings = { navController.navigate("gigachat_settings") },
            )
        }
        composable("gigachat_settings") {
            GigaChatSettingsScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
            )
        }
        composable("gigachat_ask") {
            GigaChatAskScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenSettings = { navController.navigate("gigachat_settings") },
                onOpenMicroblogPost = { id -> navController.navigate("media_microblog_edit/$id") },
            )
        }
        composable("gigachat_photo_identify") {
            DeepSeekCameraScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenSettings = { navController.navigate("gigachat_settings") },
                mode = DeepSeekVisionMode.IDENTIFY,
                engine = VisionAiEngine.GIGACHAT,
            )
        }
        composable("gigachat_photo_transcribe") {
            DeepSeekCameraScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenSettings = { navController.navigate("gigachat_settings") },
                mode = DeepSeekVisionMode.TRANSCRIBE,
                engine = VisionAiEngine.GIGACHAT,
            )
        }
        composable("deepseek_camera") {
            DeepSeekCameraScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenSettings = { navController.navigate("ai_settings") },
                mode = DeepSeekVisionMode.TRANSCRIBE,
            )
        }
        composable("books_menu_order") {
            BooksMenuOrderScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
            )
        }
        composable("backup") {
            BackupScreen(
                onBack = { navController.navigateUp() },
                exportBundle = { opts -> viewModel.exportDataBundle(opts) },
                exportFullLegacy = { viewModel.exportBackupZip() },
                importZip = { f -> viewModel.importBackupZip(f) },
            )
        }
        composable("share_app") {
            ShareMyAppScreen(
                onBack = { navController.navigateUp() },
                exportShare = { opts, onProgress ->
                    viewModel.exportShareBundle(opts, onProgress)
                },
                onCheckPortableServer = { cb -> viewModel.checkPortableServerUpdates(cb) },
            )
        }
        composable("offline_download") {
            OfflineStudyDownloadScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
            )
        }
        composable("maps") {
            MapsScreen(onBack = { navController.navigateUp() })
        }
        composable("my_travels") {
            MyTravelsScreen(onBack = { navController.navigateUp() })
        }
        composable("my_church") {
            MyChurchHubScreen(
                onBack = { navController.navigateUp() },
                onOpenParticipants = { navController.navigate("church_participants") },
                onOpenAccounting = { navController.navigate("church_accounting") },
                onOpenOrders = { navController.navigate("church_orders") },
                onOpenProtocols = { navController.navigate("church_protocols") },
                onOpenCertificates = { navController.navigate("church_certificates") },
            )
        }
        composable("church_participants") {
            val ctx = LocalContext.current
            val churchVm = viewModel<ChurchViewModel>(
                factory = ChurchViewModel.factory(ctx.applicationContext as Application),
            )
            ChurchParticipantsScreen(
                viewModel = churchVm,
                onBack = { navController.navigateUp() },
                onOpenParticipant = { id ->
                    navController.navigate("church_member_edit?participantId=$id")
                },
            )
        }
        composable(
            route = "church_member_edit?participantId={participantId}",
            arguments = listOf(
                navArgument("participantId") {
                    type = NavType.StringType
                    defaultValue = "new"
                },
            ),
        ) { entry ->
            val pid = entry.arguments?.getString("participantId") ?: "new"
            val ctx = LocalContext.current
            val churchVm = viewModel<ChurchViewModel>(
                factory = ChurchViewModel.factory(ctx.applicationContext as Application),
            )
            ChurchMemberEditScreen(
                participantId = pid,
                viewModel = churchVm,
                onBack = { navController.navigateUp() },
            )
        }
        composable("church_accounting") {
            ChurchPlaceholderScreen(
                title = stringResource(R.string.church_section_accounting),
                onBack = { navController.navigateUp() },
            )
        }
        composable("church_orders") {
            ChurchPlaceholderScreen(
                title = stringResource(R.string.church_section_orders),
                onBack = { navController.navigateUp() },
            )
        }
        composable("church_protocols") {
            ChurchPlaceholderScreen(
                title = stringResource(R.string.church_section_protocols),
                onBack = { navController.navigateUp() },
            )
        }
        composable("church_certificates") {
            ChurchPlaceholderScreen(
                title = stringResource(R.string.church_section_certificates),
                onBack = { navController.navigateUp() },
            )
        }
        composable("house_care") {
            HouseCareHubScreen(
                onBack = { navController.navigateUp() },
                onOpenCleaning = { navController.navigate("house_cleaning") },
                onOpenStats = { navController.navigate("house_clean_stats") },
                onOpenFamilyMenu = { navController.navigate("house_family_menu") },
            )
        }
        composable("my_notes") {
            MyNotesScreen(
                onBack = { navController.navigateUp() },
                onOpenNote = { id -> navController.navigate("my_note/$id") },
                onCreate = { id -> navController.navigate("my_note/$id?fresh=true") },
            )
        }
        composable(
            route = "my_note/{noteId}?fresh={fresh}",
            arguments = listOf(
                navArgument("noteId") { type = NavType.StringType },
                navArgument("fresh") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) { entry ->
            MyNoteEditorScreen(
                noteId = entry.arguments?.getString("noteId").orEmpty(),
                fresh = entry.arguments?.getBoolean("fresh") == true,
                onBack = { navController.navigateUp() },
            )
        }
        composable("house_family_menu") {
            FamilyMenuScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("house_cleaning") {
            CleaningSystemScreen(
                viewModel = houseCareViewModel(),
                onBack = { navController.navigateUp() },
                onOpenPlace = { navController.navigate("house_place_days/$it") },
                onOpenSettings = { navController.navigate("house_clean_settings") },
            )
        }
        composable("house_clean_settings") {
            HouseCareSettingsScreen(
                viewModel = houseCareViewModel(),
                onBack = { navController.navigateUp() },
            )
        }
        composable("house_clean_stats") {
            CleaningStatsScreen(
                viewModel = houseCareViewModel(),
                onBack = { navController.navigateUp() },
            )
        }
        composable(
            route = "house_place_days/{placeId}",
            arguments = listOf(navArgument("placeId") { type = NavType.StringType }),
        ) { entry ->
            val placeId = entry.arguments?.getString("placeId").orEmpty()
            PlaceDaysScreen(
                viewModel = houseCareViewModel(),
                placeId = placeId,
                onBack = { navController.navigateUp() },
                onOpenDate = { date -> navController.navigate("house_place_day/$placeId/$date") },
                onOpenFloor = { floorId, date -> navController.navigate("house_clean_floor/$floorId/$date") },
            )
        }
        composable(
            route = "house_place_day/{placeId}/{date}",
            arguments = listOf(
                navArgument("placeId") { type = NavType.StringType },
                navArgument("date") { type = NavType.StringType },
            ),
        ) { entry ->
            val dateText = entry.arguments?.getString("date").orEmpty()
            CleaningDayScreen(
                viewModel = houseCareViewModel(),
                placeId = entry.arguments?.getString("placeId").orEmpty(),
                date = runCatching { java.time.LocalDate.parse(dateText) }
                    .getOrElse { java.time.LocalDate.now() },
                onBack = { navController.navigateUp() },
                onOpenFloor = { floorId, date -> navController.navigate("house_clean_floor/$floorId/$date") },
                onOpenZone = { navController.navigate("house_clean_zone/$it") },
            )
        }
        composable(
            route = "house_clean_floor/{floorId}/{date}",
            arguments = listOf(
                navArgument("floorId") { type = NavType.StringType },
                navArgument("date") { type = NavType.StringType },
            ),
        ) { entry ->
            FloorRoomsScreen(
                viewModel = houseCareViewModel(),
                floorId = entry.arguments?.getString("floorId").orEmpty(),
                date = runCatching { java.time.LocalDate.parse(entry.arguments?.getString("date").orEmpty()) }
                    .getOrElse { java.time.LocalDate.now() },
                onBack = { navController.navigateUp() },
                onOpenZone = { navController.navigate("house_clean_zone/$it") },
            )
        }
        composable(
            route = "house_clean_zone/{zoneId}",
            arguments = listOf(navArgument("zoneId") { type = NavType.StringType }),
        ) { entry ->
            CleaningZoneScreen(
                viewModel = houseCareViewModel(),
                zoneId = entry.arguments?.getString("zoneId").orEmpty(),
                onBack = { navController.navigateUp() },
                onOpenTask = { navController.navigate("house_clean_task/$it") },
            )
        }
        composable(
            route = "house_clean_task/{taskId}",
            arguments = listOf(navArgument("taskId") { type = NavType.StringType }),
        ) { entry ->
            CleaningTaskScreen(
                viewModel = houseCareViewModel(),
                taskId = entry.arguments?.getString("taskId").orEmpty(),
                onBack = { navController.navigateUp() },
            )
        }
        composable("media") {
            MediaHomeScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenMicroblog = { navController.navigate("media_microblog") },
                onOpenPictures = { navController.navigate("media_pictures") },
                onOpenVideos = { navController.navigate("media_videos") },
                onOpenAudios = { navController.navigate("media_audios") },
                onOpenMusician = { navController.navigate("media_musician") },
                onOpenPesnopenie = { navController.navigate("songs") },
            )
        }
        composable("media_microblog") {
            MicroblogFeedScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onNewPost = { navController.navigate("media_microblog_edit/new") },
                onOpenPost = { id -> navController.navigate("media_microblog_edit/$id") },
                onEditPost = { id -> navController.navigate("media_microblog_edit/$id?edit=true") },
            )
        }
        composable(
            "media_microblog_edit/{postId}?edit={edit}",
            arguments = listOf(
                navArgument("postId") { type = NavType.StringType },
                navArgument("edit") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) { entry ->
            val postId = entry.arguments?.getString("postId") ?: return@composable
            val startInEdit = entry.arguments?.getBoolean("edit") == true
            MicroblogEditorScreen(
                viewModel = viewModel,
                postId = postId.takeUnless { it == "new" },
                startInEdit = startInEdit || postId == "new",
                onBack = { navController.navigateUp() },
            )
        }
        composable("media_musician") {
            MusicianSectionScreen(
                onBack = { navController.navigateUp() },
                onOpenGuitarTuner = { navController.navigate("media_musician_guitar") },
                onOpenViolinTuner = { navController.navigate("media_musician_violin") },
                onOpenMetronome = { navController.navigate("media_musician_metronome") },
                onOpenMusicNotes = { navController.navigate("media_musician_notes") },
                onOpenStudio = {
                    navController.navigate("media_musician_studio") {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable("media_musician_studio") {
            MusicianStudioScreen(onBack = { navController.navigateUp() })
        }
        composable("media_musician_notes") {
            MusicTheoryNotesScreen(onBack = { navController.navigateUp() })
        }
        composable("media_musician_metronome") {
            MetronomeScreen(onBack = { navController.navigateUp() })
        }
        composable("media_musician_guitar") {
            GuitarTunerScreen(onBack = { navController.navigateUp() })
        }
        composable("media_musician_violin") {
            ViolinTunerScreen(onBack = { navController.navigateUp() })
        }
        composable("media_pictures") {
            PictureLibraryScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
            )
        }
        composable("media_videos") {
            VideoLibraryScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenVideoDownload = { navController.navigate("video_download") },
                onOpenPlaylists = { navController.navigate("media_video_playlists") },
            )
        }
        composable("media_video_playlists") {
            UserMediaPlaylistsListScreen(
                viewModel = viewModel,
                kind = UserMediaPlaylistKind.VIDEO,
                onBack = { navController.navigateUp() },
                onOpenPlaylist = { plId -> navController.navigate("media_video_playlist/$plId") },
            )
        }
        composable(
            "media_video_playlist/{playlistId}",
            arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
        ) { entry ->
            val plId = entry.arguments?.getString("playlistId") ?: return@composable
            UserMediaPlaylistDetailScreen(
                viewModel = viewModel,
                playlistId = plId,
                kind = UserMediaPlaylistKind.VIDEO,
                onBack = { navController.navigateUp() },
            )
        }
        composable("media_audios") {
            AudioLibraryScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
                onOpenAudioDownload = { navController.navigate("audio_download") },
                onOpenPlaylists = { navController.navigate("media_audio_playlists") },
            )
        }
        composable("media_audio_playlists") {
            UserMediaPlaylistsListScreen(
                viewModel = viewModel,
                kind = UserMediaPlaylistKind.AUDIO,
                onBack = { navController.navigateUp() },
                onOpenPlaylist = { plId -> navController.navigate("media_audio_playlist/$plId") },
            )
        }
        composable(
            "media_audio_playlist/{playlistId}",
            arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
        ) { entry ->
            val plId = entry.arguments?.getString("playlistId") ?: return@composable
            UserMediaPlaylistDetailScreen(
                viewModel = viewModel,
                playlistId = plId,
                kind = UserMediaPlaylistKind.AUDIO,
                onBack = { navController.navigateUp() },
            )
        }
        composable("audio_download") {
            AudioDownloadScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() },
            )
        }
        composable("genealogy") {
            GenealogyScreen(
                onBack = { navController.navigateUp() },
                library = library,
                translation = translation,
                onOpenInReader = { bookId, chapter, verse ->
                    navController.navigate("read/$bookId/$chapter/$verse")
                },
            )
        }
        composable("other_books") {
            val quranHistory by viewModel.quranReadingHistory.collectAsStateWithLifecycle()
            val quranTrace by viewModel.quranReadingTrace.collectAsStateWithLifecycle()
            OtherBooksScreen(
                preferences = preferences,
                quranReadingHistory = quranHistory,
                quranReadingTrace = quranTrace,
                onClearQuranReadingHistory = { viewModel.clearQuranReadingHistory() },
                onOpenQuranAyah = { surah, ayah ->
                    navController.navigate("quran/$surah/v/$ayah")
                },
                onBack = { navController.navigateUp() },
                onOpenQuran = { navController.navigate("quran") },
                onOpenGita = { navController.navigate("gita") },
            )
        }
        composable("gita") {
            GitaChapterListScreen(
                onBack = { navController.navigateUp() },
                onOpenChapter = { chapter -> navController.navigate("gita/$chapter") },
                onOpenSearch = { navController.navigate("gita_search") },
            )
        }
        composable(
            "gita/{chapter}",
            arguments = listOf(navArgument("chapter") { type = NavType.IntType }),
        ) { entry ->
            GitaChapterScreen(
                chapterId = entry.arguments?.getInt("chapter") ?: 1,
                onBack = { navController.navigateUp() },
                onOpenVerse = { verse ->
                    val chapter = entry.arguments?.getInt("chapter") ?: 1
                    navController.navigate("gita/$chapter/v/$verse")
                },
            )
        }
        composable(
            "gita/{chapter}/v/{verse}",
            arguments = listOf(
                navArgument("chapter") { type = NavType.IntType },
                navArgument("verse") { type = NavType.IntType },
            ),
        ) { entry ->
            GitaVerseScreen(
                chapterId = entry.arguments?.getInt("chapter") ?: 1,
                verseId = entry.arguments?.getInt("verse") ?: 1,
                onBack = { navController.navigateUp() },
                onOpenPassage = { chapter, verse ->
                    navController.navigate("gita/$chapter/v/$verse") {
                        popUpTo("gita/{chapter}/v/{verse}") { inclusive = true }
                    }
                },
                onOpenSearch = { navController.navigate("gita_search") },
            )
        }
        composable("gita_search") {
            GitaSearchScreen(
                onBack = { navController.navigateUp() },
                onOpenHit = { chapter, verse -> navController.navigate("gita/$chapter/v/$verse") },
            )
        }
        composable("quran") { navEntry ->
            val quranRepo = rememberQuranRepository()
            val quranHistory by viewModel.quranReadingHistory.collectAsStateWithLifecycle()
            val lastQuranReading = remember(quranHistory) {
                quranHistory.maxByOrNull { it.timestamp }
            }
            QuranSurahListScreen(
                repository = quranRepo,
                navBackStackEntry = navEntry,
                onBack = { navController.navigateUp() },
                onOpenSurah = { n -> navController.navigate("quran/$n") },
                onOpenSearch = { navController.navigate("quran_search") },
                lastReading = lastQuranReading,
                onContinueReading = { surah, ayah ->
                    navController.navigate("quran/$surah/v/$ayah")
                },
            )
        }
        composable("quran_search") {
            val quranRepo = rememberQuranRepository()
            QuranSearchScreen(
                repository = quranRepo,
                preferences = preferences,
                onBack = { navController.navigateUp() },
                onOpenHit = { surah, verse -> navController.navigate("quran/$surah/v/$verse") },
            )
        }
        composable("quran/{surah}") { entry ->
            val n = entry.arguments?.getString("surah")?.toIntOrNull() ?: return@composable
            val quranRepo = rememberQuranRepository()
            QuranAyahPickerScreen(
                repository = quranRepo,
                surahNumber = n,
                onBack = { navController.navigateUp() },
                onOpenAyah = { ayah -> navController.navigate("quran/$n/v/$ayah") },
            )
        }
        composable("quran/{surah}/v/{verse}") { entry ->
            val n = entry.arguments?.getString("surah")?.toIntOrNull() ?: return@composable
            val v = entry.arguments?.getString("verse")?.toIntOrNull() ?: return@composable
            val quranRepo = rememberQuranRepository()
            QuranSurahReaderScreen(
                repository = quranRepo,
                preferences = preferences,
                surahNumber = n,
                scrollToVerseNumber = v,
                onBack = { navController.navigateUp() },
                onOpenArabicSandbox = { verse ->
                    navController.navigate("quran_arabic_sandbox/$n/v/$verse")
                },
                onBeginReadingSession = { surah, name, ayah ->
                    viewModel.beginQuranReadingSession(surah, name, ayah)
                },
                onVisibleAyah = { surah, name, ayah ->
                    viewModel.onQuranVisibleAyah(surah, name, ayah)
                },
                onFlushReadingDwell = { viewModel.flushQuranReadingDwell() },
            )
        }
        composable("quran_arabic_sandbox/{surah}") { entry ->
            val n = entry.arguments?.getString("surah")?.toIntOrNull() ?: return@composable
            val quranRepo = rememberQuranRepository()
            QuranArabicSandboxScreen(
                repository = quranRepo,
                preferences = preferences,
                surahNumber = n,
                initialVerseNumber = null,
                onBack = { navController.navigateUp() },
            )
        }
        composable("quran_arabic_sandbox/{surah}/v/{verse}") { entry ->
            val n = entry.arguments?.getString("surah")?.toIntOrNull() ?: return@composable
            val v = entry.arguments?.getString("verse")?.toIntOrNull() ?: return@composable
            val quranRepo = rememberQuranRepository()
            QuranArabicSandboxScreen(
                repository = quranRepo,
                preferences = preferences,
                surahNumber = n,
                initialVerseNumber = v,
                onBack = { navController.navigateUp() },
            )
        }
        composable(
            route = "interlinear_hebrew_sandbox/{bookId}/{chapter}/{verse}/{wholeVerse}",
            arguments = listOf(
                navArgument("chapter") { type = NavType.IntType },
                navArgument("verse") { type = NavType.IntType },
                navArgument("wholeVerse") {
                    type = NavType.IntType
                    defaultValue = 0
                },
            ),
        ) { entry ->
            val bookId = entry.arguments?.getString("bookId") ?: return@composable
            val chapter = entry.arguments?.getInt("chapter") ?: return@composable
            val verse = entry.arguments?.getInt("verse") ?: return@composable
            val wholeArg = entry.arguments?.getInt("wholeVerse") ?: 0
            InterlinearHebrewSandboxScreen(
                library = library,
                preferences = preferences,
                bookId = bookId,
                chapter = chapter,
                initialVerse = verse,
                openAsWholeVerse = wholeArg != 0,
                onBack = { navController.navigateUp() },
            )
        }
        composable("strongs") {
            StrongsScreen(onBack = { navController.navigateUp() })
        }
        composable(
            route = "timemark_editor?bookId={bookId}&chapter={chapter}&translationCode={translationCode}&narratorId={narratorId}",
            arguments = listOf(
                navArgument("bookId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("chapter") {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument("translationCode") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("narratorId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            val timemarkBookId = entry.arguments?.getString("bookId")
            val timemarkChapter = entry.arguments?.getInt("chapter")?.takeIf { it > 0 }
            val timemarkTranslationCode = entry.arguments?.getString("translationCode")
            val timemarkNarratorId = entry.arguments?.getString("narratorId")
            val prefillFromReading = timemarkBookId != null && timemarkChapter != null
            LaunchedEffect(timemarkTranslationCode) {
                val code = timemarkTranslationCode ?: return@LaunchedEffect
                val tid = TranslationId.fromCode(code)
                if (tid != translation) {
                    viewModel.setTranslation(tid)
                }
            }
            val bibleUserImages by viewModel.bibleUserImages.collectAsStateWithLifecycle()
            TimemarkEditorScreen(
                library = library,
                translation = translation,
                narratorId = narratorId,
                onBack = { navController.navigateUp() },
                mediaLibraryImages = bibleUserImages,
                initialBookId = timemarkBookId,
                initialChapter = timemarkChapter,
                initialNarratorId = timemarkNarratorId,
                autoSelectDownloadedAudio = prefillFromReading,
            )
        }
        composable("chapters/{bookId}") { entry ->
            val bookId = entry.arguments?.getString("bookId") ?: return@composable
            if (BibleCanon.byId(bookId) == null) return@composable
            LaunchedEffect(bookId) {
                viewModel.passagePickerGoTo(bookId, 0)
                navController.navigate("books") {
                    popUpTo("books") { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
        composable("verses/{bookId}/{chapter}") { entry ->
            val bookId = entry.arguments?.getString("bookId") ?: return@composable
            val chapterNum = entry.arguments?.getString("chapter")?.toIntOrNull() ?: return@composable
            LaunchedEffect(bookId, chapterNum) {
                viewModel.passagePickerGoTo(bookId, chapterNum)
                navController.navigate("books") {
                    popUpTo("books") { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
        composable(
            route = "read/{bookId}/{chapter}/{scrollVerse}",
            arguments = listOf(
                navArgument("scrollVerse") {
                    type = NavType.IntType
                    defaultValue = 0
                },
            ),
        ) { entry ->
            val bookId = entry.arguments?.getString("bookId") ?: return@composable
            val chapterNum = entry.arguments?.getString("chapter")?.toIntOrNull() ?: return@composable
            val scrollVerse = entry.arguments?.getInt("scrollVerse") ?: 0
            val canon = BibleCanon.byId(bookId)
            val bookShell = rememberBookShell(library, translation, bookId)
            val chapterLoad = rememberLoadedChapter(library, translation, bookId, chapterNum)
            val isOnline = when (bookShell) {
                is BibleBookShellState.Fallback -> bookShell.isOnlineOnly
                else -> false
            }
            val onlineLoading by viewModel.onlineChapterLoading.collectAsStateWithLifecycle()
            val onlineVerses by viewModel.onlineChapterVerses.collectAsStateWithLifecycle()
            val onlineError by viewModel.onlineChapterError.collectAsStateWithLifecycle()
            val bibleUserImages by viewModel.bibleUserImages.collectAsStateWithLifecycle()
            val bibleUserVideos by viewModel.bibleUserVideos.collectAsStateWithLifecycle()
            val bibleUserAudios by viewModel.bibleUserAudios.collectAsStateWithLifecycle()
            val userNotes by viewModel.userNotes.collectAsStateWithLifecycle()

            LaunchedEffect(translation, bookId, chapterNum, isOnline) {
                if (isOnline) {
                    viewModel.loadOnlineChapter(translation, bookId, chapterNum)
                }
            }

            val bookName = when (bookShell) {
                is BibleBookShellState.Ready -> bookShell.book.name
                is BibleBookShellState.Fallback -> bookShell.book.name
                BibleBookShellState.Loading ->
                    BibleCanon.displayName(canon ?: BibleCanon.allBooks.first(), translation)
            }
            val totalChapters = when (bookShell) {
                is BibleBookShellState.Ready -> bookShell.book.chapters.size
                is BibleBookShellState.Fallback -> bookShell.book.chapters.size
                BibleBookShellState.Loading -> canon?.chapters ?: 1
            }
            val chapter: BibleChapter? = if (isOnline) {
                if (onlineVerses.isNotEmpty()) BibleChapter(chapterNum, onlineVerses) else null
            } else when (chapterLoad) {
                is BibleChapterLoadState.Ready -> chapterLoad.chapter
                else -> null
            }
            val chapterIndex = if (isOnline) chapterNum - 1 else chapterNum - 1
            val hasPrev = chapterIndex > 0
            val hasNext = chapterIndex < totalChapters - 1

            // Смена перевода на мгновение обнуляет главу (идёт загрузка). Если из-за этого
            // убрать читалку с экрана, свайп между переводами обрывается и стих сбрасывается.
            var readerChapter by remember(bookId, chapterNum) { mutableStateOf<BibleChapter?>(null) }
            if (chapter != null && readerChapter != chapter) {
                readerChapter = chapter
            }
            val chapterShown = readerChapter

            var readerVisibleVerse by remember(bookId, chapterNum) {
                mutableIntStateOf(scrollVerse.coerceAtLeast(1))
            }
            LaunchedEffect(scrollVerse) {
                if (scrollVerse > 0) readerVisibleVerse = scrollVerse
            }
            LaunchedEffect(bookId, chapterNum, readerVisibleVerse, translation) {
                onLastReadingPlace(
                    ReadingAnchor(
                        translationCode = translation.code,
                        bookId = bookId,
                        chapter = chapterNum,
                        verse = readerVisibleVerse.coerceAtLeast(1),
                    ),
                )
            }
            val chapterShortTitle = readerChapterTitle(bookId, chapterNum, readerVisibleVerse)
            PrefetchReaderNeighborhood(library, translation, bookId, chapterNum)

            if (chapterShown == null && !isOnline && chapterLoad is BibleChapterLoadState.Loading) {
                Scaffold(
                    topBar = {
                        ReaderChapterTopBar(
                            navigationIcon = {
                                ReaderTopIconButton(onClick = { navController.navigateUp() }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Назад",
                                        modifier = Modifier.size(ReaderTopBarIconSize),
                                    )
                                }
                            },
                            centerContent = {
                                Text(
                                    chapterShortTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    color = ReaderTopBarColors.Content,
                                )
                            },
                            actions = {},
                            restoreLightStatusBarIcons = !isDark,
                        )
                    },
                ) { padding ->
                    Box(
                        modifier = Modifier.padding(padding).fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                return@composable
            }
            if (chapterShown == null && isOnline && onlineLoading) {
                Scaffold(
                    topBar = {
                        ReaderChapterTopBar(
                            navigationIcon = {
                                ReaderTopIconButton(onClick = { navController.navigateUp() }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Назад",
                                        modifier = Modifier.size(ReaderTopBarIconSize),
                                    )
                                }
                            },
                            centerContent = {
                                Text(
                                    chapterShortTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    color = ReaderTopBarColors.Content,
                                )
                            },
                            actions = {},
                            restoreLightStatusBarIcons = !isDark,
                        )
                    },
                ) { padding ->
                    Box(
                        modifier = Modifier.padding(padding).fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text("Загрузка ${translation.labelRu}…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                return@composable
            }
            if (chapterShown == null && isOnline && onlineError != null) {
                Scaffold(
                    topBar = {
                        ReaderChapterTopBar(
                            navigationIcon = {
                                ReaderTopIconButton(onClick = { navController.navigateUp() }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Назад",
                                        modifier = Modifier.size(ReaderTopBarIconSize),
                                    )
                                }
                            },
                            centerContent = {
                                Text(
                                    chapterShortTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    color = ReaderTopBarColors.Content,
                                )
                            },
                            actions = {},
                            restoreLightStatusBarIcons = !isDark,
                        )
                    },
                ) { padding ->
                    Box(
                        modifier = Modifier.padding(padding).fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(onlineError ?: "Ошибка", color = MaterialTheme.colorScheme.error)
                    }
                }
                return@composable
            }
            if (chapterShown == null) return@composable

            val book = when (bookShell) {
                is BibleBookShellState.Ready -> bookShell.book.copy(chapters = listOf(chapterShown))
                is BibleBookShellState.Fallback -> bookShell.book.copy(chapters = listOf(chapterShown))
                BibleBookShellState.Loading -> com.example.bible.data.BibleBook(
                    id = bookId,
                    name = bookName,
                    chapters = listOf(chapterShown),
                )
            }

            DisposableEffect(Unit) {
                onDispose { viewModel.flushReadingDwell() }
            }

            LaunchedEffect(translation, bookId, chapterNum, scrollVerse) {
                viewModel.beginReadingDwellSession(
                    translation,
                    bookId,
                    bookName,
                    chapterNum,
                    if (scrollVerse > 0) scrollVerse else 1,
                )
            }

            LaunchedEffect(translation, bookId, chapterNum, scrollVerse) {
                viewModel.addHistoryEntry(
                    translation = translation,
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapterNum,
                    verse = if (scrollVerse > 0) scrollVerse else 1,
                )
            }
            var showQuickNav by remember { mutableStateOf(false) }
            var showTextSizeDialog by remember { mutableStateOf(false) }
            var showMoreMenu by remember { mutableStateOf(false) }
            var showAlphabet by remember { mutableStateOf(false) }
            var showNarratorPicker by remember { mutableStateOf(false) }
            var showTabColorsDialog by remember { mutableStateOf(false) }
            var showStudyTools by remember { mutableStateOf(false) }
            var studyVerse by remember { mutableIntStateOf(1) }
            var interlinearHebrewSandboxAvailable by remember(bookId) { mutableStateOf(false) }
            LaunchedEffect(bookId, library) {
                interlinearHebrewSandboxAvailable = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    BibleCanon.isOldTestament(bookId) &&
                        library.hasLocalBook(TranslationId.INTERLINEAR, bookId)
                }
            }

            LaunchedEffect(showStudyTools) {
                if (showStudyTools) viewModel.recordReadingToolUse("Изучение")
            }
            LaunchedEffect(showQuickNav) {
                if (showQuickNav) viewModel.recordReadingToolUse("Быстрый переход")
            }
            LaunchedEffect(showNarratorPicker) {
                if (showNarratorPicker) viewModel.recordReadingToolUse("Выбор озвучки")
            }
            val bibleAudioState by com.example.bible.data.BibleAudioPlayer.state.collectAsState()
            val readerContext = LocalContext.current
            val semanticHighlightSession by viewModel.semanticHighlightSession.collectAsStateWithLifecycle()
            val readerUserLexiconRules by viewModel.readerUserLexiconRules.collectAsStateWithLifecycle()
            val readerPresetLexiconRules by viewModel.readerPresetLexiconRules.collectAsStateWithLifecycle()
            val lexiconPresetEnabled by viewModel.lexiconPresetEnabled.collectAsStateWithLifecycle()
            val readingAudioNarrator = remember(translation, narratorId, bookId) {
                com.example.bible.data.narratorForReading(translation, bookId, narratorId)
            }
            var timemarkProjectsRefresh by remember { mutableIntStateOf(0) }
            val readerLifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(readerLifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        timemarkProjectsRefresh++
                    }
                }
                readerLifecycleOwner.lifecycle.addObserver(observer)
                onDispose { readerLifecycleOwner.lifecycle.removeObserver(observer) }
            }
            val hasChapterTimemarks = rememberChapterHasTimemarks(
                context = readerContext,
                translationCode = translation.code,
                bookId = bookId,
                chapter = chapterNum,
                refreshTick = timemarkProjectsRefresh,
            )
            LaunchedEffect(bookId) {
                val st = com.example.bible.data.BibleAudioPlayer.state.value
                if (
                    st.bookId.isNotBlank() &&
                    st.bookId != bookId &&
                    (st.isPlaying || st.isLoading)
                ) {
                    com.example.bible.data.BibleAudioPlayer.stopForNavigation()
                }
            }
            var showReaderRepeatDialog by remember { mutableStateOf(false) }
            val activeSnapForDialog by ReaderChapterAudioContext.snapshot.collectAsState()
            if (showReaderRepeatDialog) {
                BibleAudioRepeatDialog(
                    bookId = bookId,
                    chapter = chapterNum,
                    translation = translation,
                    narratorId = readingAudioNarrator.id,
                    chapterVerses = if (activeSnapForDialog.bookId == bookId && activeSnapForDialog.chapter == chapterNum) {
                        activeSnapForDialog.verses
                    } else {
                        emptyList()
                    },
                    initialStartVerse = readerVisibleVerse.coerceAtLeast(1),
                    initialEndVerse = (readerVisibleVerse.coerceAtLeast(1) + 2)
                        .coerceAtMost(activeSnapForDialog.verses.size.coerceAtLeast(1)),
                    onDismiss = { showReaderRepeatDialog = false },
                )
            }
            LaunchedEffect(bookId, chapterNum, scrollVerse) {
                com.example.bible.data.BibleAudioPlayer.chapterContinueNavigation.collect { (bid, nextCh) ->
                    if (bid == bookId && nextCh != chapterNum) {
                        runCatching {
                            navController.navigate("read/$bid/$nextCh/0") {
                                popUpTo("read/$bookId/$chapterNum/$scrollVerse") { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                }
            }
            Scaffold(
                topBar = {
                    ReaderChapterTopBar(
                        navigationIcon = {
                            ReaderTopIconButton(onClick = { navController.navigateUp() }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                    modifier = Modifier.size(ReaderTopBarIconSize),
                                )
                            }
                        },
                        centerContent = {
                            ReaderChapterNavTitle(
                                title = chapterShortTitle,
                                onTitleClick = {
                                    com.example.bible.data.BibleAudioPlayer.stopForNavigation()
                                    if (readerTitleChaptersRoute(bookId) != null) {
                                        viewModel.passagePickerGoTo(bookId, 0)
                                        navController.navigate("books") {
                                            popUpTo("books") { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onPrevChapter = if (hasPrev) {
                                    {
                                        val prev = chapterNum - 1
                                        navController.navigate("read/$bookId/$prev/0") {
                                            popUpTo("read/$bookId/$chapterNum/$scrollVerse") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                } else {
                                    null
                                },
                                onNextChapter = if (hasNext) {
                                    {
                                        val next = chapterNum + 1
                                        navController.navigate("read/$bookId/$next/0") {
                                            popUpTo("read/$bookId/$chapterNum/$scrollVerse") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                } else {
                                    null
                                },
                                prevContentDescription = stringResource(R.string.prev_chapter),
                                nextContentDescription = stringResource(R.string.next_chapter),
                            )
                        },
                        actions = {
                            ReaderTopIconButton(onClick = { navController.navigate("search") }) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = stringResource(R.string.search_title),
                                    modifier = Modifier.size(ReaderTopBarIconSize),
                                )
                            }
                            ReaderTopIconButton(onClick = {
                                com.example.bible.data.BibleAudioPlayer.stopForNavigation()
                                navController.navigate(
                                    dualReaderRoute(
                                        bookId = bookId,
                                        chapter = chapterNum,
                                        verse = readerVisibleVerse.coerceAtLeast(1),
                                        primary = translation.code,
                                    ),
                                )
                            }) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = stringResource(R.string.menu_dual_bible),
                                    modifier = Modifier.size(ReaderTopBarIconSize),
                                    tint = ReaderTopBarColors.Accent,
                                )
                            }
                            ReaderTopIconButton(
                                onClick = {
                                    playReaderChapterAudio(
                                        readerContext,
                                        readingAudioNarrator,
                                        bookId,
                                        chapterNum,
                                        readerVisibleVerse.coerceAtLeast(1),
                                        translation,
                                    )
                                },
                                showTimemarkBadge = hasChapterTimemarks,
                            ) {
                                val isThisChapterAudio = bibleAudioState.isPlaying &&
                                    bibleAudioState.bookId == bookId &&
                                    bibleAudioState.chapter == chapterNum &&
                                    bibleAudioState.narratorId == readingAudioNarrator.id
                                Icon(
                                    imageVector = if (isThisChapterAudio) Icons.Default.Pause else Icons.Default.Headphones,
                                    contentDescription = if (hasChapterTimemarks) {
                                        stringResource(R.string.timemark_listen_with_cues_cd)
                                    } else {
                                        "Слушать"
                                    },
                                    tint = when {
                                        isThisChapterAudio -> ReaderTopBarColors.Accent
                                        hasChapterTimemarks -> ReaderTopBarColors.Accent
                                        else -> ReaderTopBarColors.ContentMuted
                                    },
                                    modifier = Modifier.size(ReaderTopBarIconSize),
                                )
                            }
                            ReaderTopIconButton(onClick = {
                                studyVerse = readerVisibleVerse.coerceAtLeast(1)
                                showStudyTools = true
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = "Изучение",
                                    tint = ReaderTopBarColors.Accent,
                                    modifier = Modifier.size(ReaderTopBarIconSize),
                                )
                            }
                            Box {
                                ReaderTopIconButton(onClick = { showMoreMenu = true }) {
                                    Icon(
                                        Icons.Filled.MoreVert,
                                        contentDescription = "Ещё",
                                        modifier = Modifier.size(ReaderTopBarIconSize),
                                    )
                                }
                                val readerMenuMaxH = (LocalConfiguration.current.screenHeightDp * 0.58f).dp
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false },
                                    modifier = Modifier.heightIn(max = readerMenuMaxH),
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 1f),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.main_settings_title)) },
                                        onClick = { showMoreMenu = false; navController.navigate("main_settings") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Settings,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.about_app_title)) },
                                        onClick = { showMoreMenu = false; navController.navigate("about_app") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        },
                                    )
                                    HorizontalDivider()
                                    BooksMainMenuOrderedItems(
                                        menuOrder = booksMainMenuOrder,
                                        translation = translation,
                                        narratorId = narratorId,
                                        closeMenu = { showMoreMenu = false },
                                        navController = navController,
                                        onSectionOpened = viewModel::recordSectionOpen,
                                        onShowTextSizeDialog = { showTextSizeDialog = true },
                                        onShowBookNarratorPicker = { showNarratorPicker = true },
                                        timemarkBookId = bookId,
                                        timemarkChapter = chapterNum,
                                        timemarkNarratorId = readingAudioNarrator.id,
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Озвучка с повтором (стихи, глава, книга)…") },
                                        onClick = {
                                            showMoreMenu = false
                                            showReaderRepeatDialog = true
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Repeat,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        },
                                    )
                                    if (BibleCanon.isOldTestament(bookId)) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_audio_hebrew_chapter)) },
                                            onClick = {
                                                showMoreMenu = false
                                                playReaderChapterAudio(
                                                    readerContext,
                                                    BibleAudioNarrators.hebrewOt,
                                                    bookId,
                                                    chapterNum,
                                                    readerVisibleVerse.coerceAtLeast(1),
                                                    translation,
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            },
                                        )
                                    }
                                    if (BibleCanon.isNewTestament(bookId)) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_audio_greek_chapter)) },
                                            onClick = {
                                                showMoreMenu = false
                                                playReaderChapterAudio(
                                                    readerContext,
                                                    BibleAudioNarrators.greekNt,
                                                    bookId,
                                                    chapterNum,
                                                    readerVisibleVerse.coerceAtLeast(1),
                                                    translation,
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            },
                                        )
                                    }
                                    if (translation.isInterlinear) {
                                        DropdownMenuItem(
                                            text = { Text("Алфавит Αβ") },
                                            onClick = { showMoreMenu = false; showAlphabet = true },
                                            leadingIcon = { Text("Αβ", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) },
                                        )
                                    }
                                    if (interlinearHebrewSandboxAvailable) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.interlinear_menu_hebrew_sandbox)) },
                                            onClick = {
                                                showMoreMenu = false
                                                val v = if (scrollVerse > 0) scrollVerse else 1
                                                navController.navigate(
                                                    "interlinear_hebrew_sandbox/$bookId/$chapterNum/$v/0",
                                                )
                                            },
                                            leadingIcon = {
                                                Text(
                                                    "עבר",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            },
                                        )
                                    }
                                    if (interlinearHebrewSandboxAvailable &&
                                        translation.isInterlinear
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.interlinear_menu_hebrew_sandbox_whole)) },
                                            onClick = {
                                                showMoreMenu = false
                                                val v = if (scrollVerse > 0) scrollVerse else 1
                                                navController.navigate(
                                                    "interlinear_hebrew_sandbox/$bookId/$chapterNum/$v/1",
                                                )
                                            },
                                            leadingIcon = {
                                                Text(
                                                    "עִב",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            },
                                        )
                                    }
                                    if (BibleCanon.isOldTestament(bookId) || BibleCanon.isNewTestament(bookId) || translation.isInterlinear) {
                                        HorizontalDivider()
                                    }
                                    DropdownMenuItem(
                                        text = { Text("К книгам") },
                                        onClick = {
                                            showMoreMenu = false
                                            com.example.bible.data.BibleAudioPlayer.stopForNavigation()
                                            navController.navigate("books") {
                                                popUpTo("books") { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("К главам") },
                                        onClick = { showMoreMenu = false; navController.navigate("chapters/$bookId") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("К стихам") },
                                        onClick = { showMoreMenu = false; navController.navigate("verses/$bookId/$chapterNum") },
                                        leadingIcon = { Icon(Icons.Default.FormatListNumbered, contentDescription = null) },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Подсветка вкладок") },
                                        onClick = {
                                            showMoreMenu = false
                                            showTabColorsDialog = true
                                        },
                                        leadingIcon = { Icon(Icons.Default.FormatColorFill, contentDescription = null) },
                                    )
                                    TranslationId.entries.forEach { tid ->
                                        DropdownMenuItem(
                                            text = { Text(tid.labelRu) },
                                            onClick = {
                                                showMoreMenu = false
                                                scope.launch { viewModel.setTranslation(tid) }
                                            },
                                            trailingIcon = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    translationTabColors[tid.code]?.let { argb ->
                                                        Box(
                                                            Modifier
                                                                .padding(end = 8.dp)
                                                                .size(12.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(argb)),
                                                        )
                                                    }
                                                    if (tid == translation) {
                                                        Icon(Icons.Default.Check, contentDescription = null)
                                                    }
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        },
                        restoreLightStatusBarIcons = !isDark,
                    )
                },
            ) { padding ->
                val translations = TranslationId.entries
                val initialPage = translations.indexOf(translation).coerceAtLeast(0)
                val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { translations.size })

                LaunchedEffect(pagerState.settledPage) {
                    val tid = translations[pagerState.settledPage]
                    if (tid != translation) {
                        viewModel.setTranslation(tid)
                    }
                }
                LaunchedEffect(translation) {
                    if (pagerState.isScrollInProgress) return@LaunchedEffect
                    val idx = translations.indexOf(translation)
                    if (idx >= 0 && pagerState.currentPage != idx) {
                        pagerState.scrollToPage(idx)
                    }
                }

                // Стих, к которому нужно открыть соседний перевод. Пока страница уже на экране,
                // её не перескролливаем вслед за пальцем — иначе список прыгает при чтении.
                // Во время свайпа якорь не обновляем: смена раскладки иначе подменяет стих предыдущим.
                var translationLandingVerse by remember(bookId, chapterNum) {
                    mutableIntStateOf(scrollVerse)
                }
                var translationLandingToken by remember(bookId, chapterNum) { mutableIntStateOf(0) }
                var translationLandingSettled by remember(bookId, chapterNum) { mutableIntStateOf(-1) }
                var translationSwipeAnchor by remember(bookId, chapterNum) {
                    mutableIntStateOf(scrollVerse.coerceAtLeast(1))
                }
                var readerFingerDown by remember(bookId, chapterNum) { mutableStateOf(false) }
                val readerFingerDownNow = rememberUpdatedState(readerFingerDown)
                // Пока палец листает список, якорь не обновляется. В начале свайпа вкладок
                // фиксируем стих, который реально на экране, иначе откроется старый номер.
                var swipeAnchorLocked by remember(bookId, chapterNum) { mutableStateOf(false) }
                val pagerScrolling = pagerState.isScrollInProgress
                if (pagerScrolling && !swipeAnchorLocked) {
                    translationSwipeAnchor = readerVisibleVerse.coerceAtLeast(1)
                    swipeAnchorLocked = true
                }
                if (!pagerScrolling) swipeAnchorLocked = false
                val settledTranslationPage = pagerState.settledPage
                val translationPageJustSettled = translationLandingSettled != settledTranslationPage
                if (translationPageJustSettled) {
                    translationLandingVerse = if (translationLandingSettled < 0) {
                        scrollVerse
                    } else {
                        translationSwipeAnchor.coerceAtLeast(1)
                    }
                    translationLandingSettled = settledTranslationPage
                    translationLandingToken++
                }
                if (!pagerState.isScrollInProgress && !translationPageJustSettled && !readerFingerDown) {
                    val anchored = readerVisibleVerse.coerceAtLeast(1)
                    if (translationSwipeAnchor != anchored) translationSwipeAnchor = anchored
                }

                // Озвучка: свайп сразу глушит плеер главы (медиасессия) или TTS и после
                // остановки листа продолжает тот же стих в новом переводе. Быстрые свайпы
                // не накладывают звук — стартует только последняя вкладка.
                var ttsSwipeHandoff by remember(bookId, chapterNum) {
                    mutableStateOf<TtsTranslationHandoff?>(null)
                }
                var chapterAudioFollowSwipe by remember(bookId, chapterNum) { mutableStateOf(false) }
                var chapterAudioFollowToken by remember(bookId, chapterNum) { mutableIntStateOf(0) }
                DisposableEffect(bookId, chapterNum) {
                    onDispose {
                        ReaderVerseTtsLooper.abandonTranslationSwipe()
                        ReaderInlineVerseSpeech.suppress(false)
                    }
                }
                LaunchedEffect(pagerState.isScrollInProgress) {
                    if (!pagerState.isScrollInProgress) return@LaunchedEffect
                    val verse = translationSwipeAnchor.coerceAtLeast(1)
                    val fromLooper = ReaderVerseTtsLooper.beginTranslationSwipe(bookId, chapterNum)
                    if (fromLooper != null) {
                        chapterAudioFollowSwipe = false
                        ttsSwipeHandoff = fromLooper.copy(anchorVerse = verse)
                        val playback = viewModel.audioPlaybackState.value
                        if (playback == AudioPlaybackState.PLAYING || playback == AudioPlaybackState.LOADING) {
                            viewModel.stopAudio()
                        }
                        return@LaunchedEffect
                    }
                    if (ttsSwipeHandoff == null && !chapterAudioFollowSwipe) {
                        val inline = ReaderInlineVerseSpeech.consume(bookId, chapterNum)
                        if (inline != null) {
                            ttsSwipeHandoff = ReaderVerseTtsLooper.beginInlineTranslationSwipe(inline)
                                .copy(anchorVerse = verse)
                            val playback = viewModel.audioPlaybackState.value
                            if (playback == AudioPlaybackState.PLAYING || playback == AudioPlaybackState.LOADING) {
                                viewModel.stopAudio()
                            }
                            return@LaunchedEffect
                        }
                    }
                    val audio = BibleAudioPlayer.state.value
                    val thisChapter = audio.bookId == bookId && audio.chapter == chapterNum
                    if (thisChapter && (audio.isPlaying || audio.isLoading)) {
                        if (ttsSwipeHandoff != null) ReaderVerseTtsLooper.abandonTranslationSwipe()
                        ttsSwipeHandoff = null
                        BibleAudioPlayer.stopForNavigation()
                        chapterAudioFollowToken = BibleAudioPlayer.playbackGeneration()
                        chapterAudioFollowSwipe = true
                        val playback = viewModel.audioPlaybackState.value
                        if (playback == AudioPlaybackState.PLAYING || playback == AudioPlaybackState.LOADING) {
                            viewModel.stopAudio()
                        }
                    }
                }
                LaunchedEffect(
                    pagerState.settledPage,
                    pagerState.isScrollInProgress,
                    ttsSwipeHandoff,
                    chapterAudioFollowSwipe,
                ) {
                    val handoff = ttsSwipeHandoff
                    if (handoff == null && !chapterAudioFollowSwipe) return@LaunchedEffect
                    if (pagerState.isScrollInProgress) return@LaunchedEffect
                    delay(TTS_TRANSLATION_SWIPE_SETTLE_MS)
                    if (pagerState.isScrollInProgress) return@LaunchedEffect
                    val tid = translations.getOrNull(pagerState.settledPage) ?: run {
                        ttsSwipeHandoff = null
                        chapterAudioFollowSwipe = false
                        ReaderVerseTtsLooper.abandonTranslationSwipe()
                        return@LaunchedEffect
                    }
                    val verse = translationSwipeAnchor.coerceAtLeast(1)
                    val localVerses = runCatching {
                        kotlinx.coroutines.withContext(Dispatchers.IO) {
                            library.loadChapter(tid, bookId, chapterNum)?.verses.orEmpty()
                        }
                    }.getOrDefault(emptyList())
                    val verses = localVerses.ifEmpty {
                        runCatching { viewModel.fetchOnlineVerses(tid, bookId, chapterNum) }.getOrDefault(emptyList())
                    }
                    if (pagerState.isScrollInProgress) return@LaunchedEffect
                    if (translations.getOrNull(pagerState.settledPage) != tid) return@LaunchedEffect
                    val pendingTts = ttsSwipeHandoff
                    if (pendingTts != null && pendingTts.token == handoff?.token) {
                        ReaderVerseTtsLooper.resumeAfterTranslationSwipe(
                            readerContext,
                            pendingTts.copy(anchorVerse = verse),
                            tid,
                            verses,
                        )
                        if (ttsSwipeHandoff?.token == pendingTts.token) ttsSwipeHandoff = null
                        chapterAudioFollowSwipe = false
                        return@LaunchedEffect
                    }
                    if (!chapterAudioFollowSwipe) return@LaunchedEffect
                    if (chapterAudioFollowToken != BibleAudioPlayer.playbackGeneration()) {
                        chapterAudioFollowSwipe = false
                        return@LaunchedEffect
                    }
                    val narrator = com.example.bible.data.narratorForReading(tid, bookId, narratorId)
                    playReaderChapterAudio(
                        readerContext,
                        narrator,
                        bookId,
                        chapterNum,
                        verse,
                        tid,
                        forceVerseStart = true,
                        chapterVerseCount = verses.size,
                    )
                    chapterAudioFollowSwipe = false
                }

                var fontButtonsShown by remember { mutableStateOf(true) }
                var readerTouchTick by remember { mutableIntStateOf(0) }
                LaunchedEffect(readerTouchTick) {
                    fontButtonsShown = true
                    delay(1600)
                    fontButtonsShown = false
                }
                // Текст занимает оставшуюся высоту, панель озвучки стоит под ним —
                // в ландшафте оба видны сразу, стихи не уезжают под плеер.
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val down = event.changes.any { it.pressed }
                                    if (down != readerFingerDownNow.value) readerFingerDown = down
                                    if (down) readerTouchTick++
                                }
                            }
                        },
                ) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    val selectedTabArgb = translationTabColors[translations[pagerState.currentPage].code]
                    val tabIndicatorColor = selectedTabArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
                    ScrollableTabRow(
                        modifier = Modifier.height(36.dp),
                        selectedTabIndex = pagerState.currentPage,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = tabIndicatorColor,
                        edgePadding = 8.dp,
                        indicator = { tabPositions ->
                            if (pagerState.currentPage in tabPositions.indices) {
                                TabRowDefaults.SecondaryIndicator(
                                    Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                                    color = tabIndicatorColor,
                                )
                            }
                        },
                    ) {
                        translations.forEachIndexed { index, tid ->
                            val selected = pagerState.currentPage == index
                            Tab(
                                modifier = Modifier.height(36.dp),
                                selected = selected,
                                onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                                text = {
                                    Box(
                                        Modifier.combinedClickable(
                                            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                                            onLongClick = { showTabColorsDialog = true },
                                        ),
                                    ) {
                                        TranslationTabLabel(
                                            translation = tid,
                                            selected = selected,
                                            highlightArgb = translationTabColors[tid.code],
                                        )
                                    }
                                },
                            )
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                    ProvideReaderFontScale(multiplier = readerFontScale) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            val pageTrans = translations[page]
                            val pageChapterLoad = rememberLoadedChapter(library, pageTrans, bookId, chapterNum)
                            val pageShell = rememberBookShell(library, pageTrans, bookId)
                            val isPageOnline = when (pageShell) {
                                is BibleBookShellState.Fallback -> pageShell.isOnlineOnly
                                else -> false
                            }
                            var onlineVersesPage by remember(pageTrans, bookId, chapterNum) {
                                mutableStateOf<List<BibleVerse>?>(null)
                            }
                            var onlineLoadingPage by remember(pageTrans, bookId, chapterNum) { mutableStateOf(false) }
                            var onlineErrorPage by remember(pageTrans, bookId, chapterNum) { mutableStateOf<String?>(null) }
                            LaunchedEffect(pageTrans, bookId, chapterNum, isPageOnline) {
                                if (!isPageOnline) return@LaunchedEffect
                                onlineLoadingPage = true
                                onlineErrorPage = null
                                onlineVersesPage = null
                                try {
                                    val vv = viewModel.fetchOnlineVerses(pageTrans, bookId, chapterNum)
                                    onlineVersesPage = vv.ifEmpty { null }
                                    if (vv.isEmpty()) onlineErrorPage = "Не удалось загрузить текст"
                                } catch (e: Exception) {
                                    onlineErrorPage = e.message ?: "Ошибка загрузки"
                                } finally {
                                    onlineLoadingPage = false
                                }
                            }

                            val pageChapter = when (pageChapterLoad) {
                                is BibleChapterLoadState.Ready -> pageChapterLoad.chapter
                                else -> null
                            }
                            val pageChapterLoading = pageChapterLoad is BibleChapterLoadState.Loading
                            val effectiveVerses = pageChapter?.verses ?: onlineVersesPage
                            val effectiveBookName = when (pageChapterLoad) {
                                is BibleChapterLoadState.Ready -> pageChapterLoad.bookName
                                else -> when (pageShell) {
                                    is BibleBookShellState.Ready -> pageShell.book.name
                                    is BibleBookShellState.Fallback -> pageShell.book.name
                                    else -> BibleCanon.displayName(
                                        BibleCanon.byId(bookId) ?: BibleCanon.allBooks.first(),
                                        pageTrans,
                                    )
                                }
                            }
                            val pageNarrator = remember(pageTrans, narratorId, bookId) {
                                com.example.bible.data.narratorForReading(pageTrans, bookId, narratorId)
                            }
                            val timemarkForPage = rememberMatchingTimemarkProject(
                                context = readerContext,
                                translationCode = pageTrans.code,
                                bookId = bookId,
                                chapter = chapterNum,
                                narratorId = pageNarrator.id,
                                refreshTick = timemarkProjectsRefresh,
                            )
                            val verseNumbersWithNotes = remember(userNotes, bookId, chapterNum) {
                                userNotes.verseNumbersWithNotesInChapter(bookId, chapterNum)
                            }
                            val isSettledTranslationPage = page == settledTranslationPage
                            val carriedVerse = translationSwipeAnchor.coerceAtLeast(1)
                            val pageScrollVerse = if (isSettledTranslationPage) {
                                translationLandingVerse
                            } else {
                                carriedVerse
                            }
                            val pageScrollRequestId = if (isSettledTranslationPage) {
                                100_000 + translationLandingToken
                            } else {
                                carriedVerse
                            }
                            val isReaderPagerPageActive =
                                isSettledTranslationPage && !pagerState.isScrollInProgress
                            val onHebrewSandboxWholeVerse = remember(bookId, pageTrans) {
                                if (!pageTrans.isInterlinear ||
                                    !BibleCanon.isOldTestament(bookId)
                                ) {
                                    null
                                } else {
                                    { ref: VerseRef ->
                                        navController.navigate(
                                            "interlinear_hebrew_sandbox/${ref.bookId}/${ref.chapter}/${ref.verse}/1",
                                        )
                                    }
                                }
                            }

                            when {
                                effectiveVerses != null && effectiveVerses.isNotEmpty() -> {
                                    Column(Modifier.fillMaxSize()) {
                                        ReaderContent(
                                        modifier = Modifier.weight(1f),
                                        verses = effectiveVerses,
                                        scrollToVerse = pageScrollVerse,
                                        scrollRequestId = pageScrollRequestId,
                                        translation = pageTrans,
                                        bookId = bookId,
                                        bookName = effectiveBookName,
                                        chapter = chapterNum,
                                        bookmarkKeys = bookmarkKeys,
                                        textHighlights = textHighlights,
                                        onAddTextHighlight = { viewModel.addTextHighlight(it) },
                                        onRemoveTextHighlights = { ref, a, b -> viewModel.removeTextHighlightsIntersecting(ref, a, b) },
                                        onToggleBookmark = { viewModel.toggleBookmark(it) },
                                        onVerseCommentary = { ref ->
                                            viewModel.recordReadingToolUse("Комментарии")
                                            navController.navigate("commentary/${ref.bookId}/${ref.chapter}/${ref.verse}")
                                        },
                                        onPlayAudio = { ref, ttsFallback ->
                                            viewModel.playVerseAudio(pageTrans, ref.bookId, ref.chapter, ttsFallback)
                                        },
                                        onNavigateToVerse = { targetBookId, targetChapter, targetVerse ->
                                            if (targetBookId != bookId) {
                                                com.example.bible.data.BibleAudioPlayer.stopForNavigation()
                                            }
                                            navController.navigate("read/$targetBookId/$targetChapter/$targetVerse")
                                        },
                                        audioPlaybackState = audioPlaybackState,
                                        audioPlaybackSpeed = audioPlaybackSpeed,
                                        onTogglePause = { viewModel.togglePauseResume() },
                                        onCycleSpeed = { viewModel.cycleAudioSpeed() },
                                        onStopAudio = { viewModel.stopAudio() },
                                        getAudioProgress = { viewModel.getAudioProgress() },
                                        onSeekAudio = { viewModel.seekAudio(it) },
                                        onPauseMainAudioForAttachment = { viewModel.pauseAudioIfPlaying() },
                                        timemarkProject = timemarkForPage,
                                        mediaLibraryImages = bibleUserImages,
                                        mediaLibraryVideos = bibleUserVideos,
                                        mediaLibraryAudios = bibleUserAudios,
                                        verseNumbersWithNotes = verseNumbersWithNotes,
                                        userNotes = userNotes,
                                        onVerseNote = { ref, bookName, verseText ->
                                            viewModel.createNoteForVerse(ref, bookName, verseText) { noteId ->
                                                navController.navigate("note_edit/$noteId") {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        onOpenExistingVerseNote = { noteId ->
                                            navController.navigate("note_edit/$noteId") {
                                                launchSingleTop = true
                                            }
                                        },
                                        semanticHighlightSession = semanticHighlightSession,
                                        userLexiconRules = readerUserLexiconRules,
                                        presetLexiconRules = readerPresetLexiconRules,
                                        presetLexiconEnabled = lexiconPresetEnabled,
                                        wordSpanMediaAttachments = wordSpanMediaAttachments,
                                        onUpsertWordSpanMedia = { viewModel.upsertWordSpanMediaAttachment(it) },
                                        onDeleteWordSpanMedia = { viewModel.deleteWordSpanMediaAttachment(it) },
                                        onRemoveWordSpanMediaIntersecting = { ref, a, b ->
                                            viewModel.removeWordSpanMediaIntersecting(ref, a, b)
                                        },
                                        trackReadingDwell = isReaderPagerPageActive,
                                        onPauseDwellTracking = { viewModel.flushReadingDwell() },
                                        onReadingDwellVerse = { v, t ->
                                            viewModel.onReadingVisibleVerse(t, bookId, bookName, chapterNum, v)
                                        },
                                        onVisibleVerseChanged = if (isReaderPagerPageActive) {
                                            { readerVisibleVerse = it }
                                        } else {
                                            null
                                        },
                                        onLexiconLookupOpened = { viewModel.recordReadingToolUse("Словари") },
                                        mimicScrollDy = viewModel.mimicScrollDy,
                                        readerFingerScrollEnabled = !mimicControlEnabled,
                                        onOpenInterlinearHebrewSandboxWholeVerse = onHebrewSandboxWholeVerse,
                                        onPlayChapterAudio = { narrator, visibleVerse ->
                                            playReaderChapterAudio(
                                                readerContext,
                                                narrator,
                                                bookId,
                                                chapterNum,
                                                visibleVerse,
                                                pageTrans,
                                            )
                                        },
                                        onPlayTimemarkVerseAudio = if (timemarkForPage != null) {
                                            { ref ->
                                                playReaderChapterAudio(
                                                    readerContext,
                                                    readingAudioNarrator,
                                                    bookId,
                                                    chapterNum,
                                                    ref.verse,
                                                    pageTrans,
                                                    forceVerseStart = true,
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        viewModel = viewModel,
                                        library = library,
                                        onOpenDeepSeekSettings = { navController.navigate("ai_settings") },
                                        onOpenGigaChatSettings = { navController.navigate("gigachat_settings") },
                                        returnHighlightVerse = if (
                                            isReaderPagerPageActive &&
                                            returnHighlight?.bookId == bookId &&
                                            returnHighlight?.chapter == chapterNum &&
                                            returnHighlight?.translationCode == pageTrans.code
                                        ) {
                                            returnHighlight?.verse ?: 0
                                        } else {
                                            0
                                        },
                                        onReturnHighlightCleared = { returnHighlight = null },
                                    )
                                    }
                                }
                                pageChapterLoading || (isPageOnline && onlineLoadingPage) -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator()
                                            Spacer(Modifier.height(12.dp))
                                            Text("Загрузка ${pageTrans.labelRu}…", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                                isPageOnline && onlineErrorPage != null -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            onlineErrorPage ?: "Ошибка",
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                                else -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            "Нет данных для ${pageTrans.labelRu}",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
                ReaderFontScaleFabControls(
                    readerFontScale = readerFontScale,
                    onAdjustFontScale = { delta -> viewModel.adjustReaderFontScale(delta) },
                    modifier = Modifier.align(Alignment.BottomEnd),
                    bottomInset = 8.dp,
                    shown = fontButtonsShown,
                )
                }
                BibleAudioBar(modifier = Modifier.fillMaxWidth())
                }
            }
            if (showTabColorsDialog) {
                TranslationTabColorsDialog(
                    colors = translationTabColors,
                    onPick = { tid, argb -> viewModel.setTranslationTabColor(tid, argb) },
                    onDismiss = { showTabColorsDialog = false },
                )
            }
            if (showNarratorPicker) {
                NarratorPickerDialog(
                    currentId = com.example.bible.data.narratorForTranslation(translation, narratorId).id,
                    onSelect = { id ->
                        viewModel.setAudioNarrator(id)
                        showNarratorPicker = false
                    },
                    onDismiss = { showNarratorPicker = false },
                )
            }
            if (showQuickNav) {
                QuickNavigatorSheet(
                    library = library,
                    translation = translation,
                    currentBookId = bookId,
                    onNavigate = { targetBookId, targetChapter, targetVerse ->
                        showQuickNav = false
                        com.example.bible.data.BibleAudioPlayer.stopForNavigation()
                        runCatching {
                            navController.navigate("read/$targetBookId/$targetChapter/$targetVerse") {
                                popUpTo("read/$bookId/$chapterNum/$scrollVerse") { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onDismiss = { showQuickNav = false },
                )
            }
            if (showAlphabet) {
                AlphabetReferenceSheet(onDismiss = { showAlphabet = false })
            }
            if (showStudyTools) {
                StudyToolsSheet(
                    translation = translation,
                    bookId = bookId,
                    bookName = book.name,
                    chapter = chapterNum,
                    verse = studyVerse,
                    initialTab = 1,
                    viewModel = viewModel,
                    onDismiss = { showStudyTools = false },
                    onNavigateToVerse = { targetBookId, targetChapter, targetVerse ->
                        showStudyTools = false
                        if (targetBookId != bookId) {
                            com.example.bible.data.BibleAudioPlayer.stopForNavigation()
                        }
                        navController.navigate("read/$targetBookId/$targetChapter/$targetVerse")
                    },
                    totalVerses = chapterShown.verses.size,
                )
            }
            if (showTextSizeDialog) {
                TextSizeSettingsDialog(
                    viewModel = viewModel,
                    onDismiss = { showTextSizeDialog = false },
                )
            }
        }
        composable(
            route = "commentary/{bookId}/{chapter}/{verse}",
            arguments = listOf(
                navArgument("bookId") { type = NavType.StringType },
                navArgument("chapter") { type = NavType.IntType },
                navArgument("verse") { type = NavType.IntType },
            ),
        ) { entry ->
            val bookId = entry.arguments?.getString("bookId") ?: return@composable
            val ch = entry.arguments?.getInt("chapter") ?: return@composable
            val v = entry.arguments?.getInt("verse") ?: return@composable
            val canon = BibleCanon.byId(bookId)
            val chapterLoad = rememberLoadedChapter(library, translation, bookId, ch)
            val title = when (chapterLoad) {
                is BibleChapterLoadState.Ready -> chapterLoad.bookName
                else -> canon?.let { BibleCanon.displayName(it, translation) } ?: bookId
            }
            val verseText = when (chapterLoad) {
                is BibleChapterLoadState.Ready ->
                    chapterLoad.chapter.verses.find { it.number == v }?.text.orEmpty()
                else -> ""
            }

            val commentaryState by viewModel.commentaryState.collectAsStateWithLifecycle()
            val speakCommentaryTts = rememberStudyTextToSpeech(translation)
            LaunchedEffect(translation, bookId, ch, v) {
                viewModel.loadCommentary(translation, bookId, ch, v)
            }
            DisposableEffect(Unit) {
                onDispose { viewModel.resetCommentaryState() }
            }

            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text(stringResource(R.string.commentary_title)) },
                        navigationIcon = {
                            IconButton(onClick = { navController.navigateUp() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        },
                    )
                },
            ) { padding ->
                ProvideReaderFontScale(multiplier = readerFontScale) {
                    Column(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                    ) {
                        Text(
                            text = "$title $ch:$v",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                        if (verseText.isNotEmpty()) {
                            Text(
                                text = verseText,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(bottom = 16.dp),
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))
                        when (commentaryState) {
                            is CommentaryLoadState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator()
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = stringResource(R.string.commentary_loading),
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                            }
                            is CommentaryLoadState.Ready -> {
                                val commentary = (commentaryState as CommentaryLoadState.Ready).commentary
                                val commentaryScrollState = rememberScrollState()
                                val ttsText = buildString {
                                    append(title)
                                    append(' ')
                                    append(ch)
                                    append(':')
                                    append(v)
                                    append(". ")
                                    if (verseText.isNotEmpty()) {
                                        append("Текст стиха: ")
                                        append(verseText.trim())
                                        append(". ")
                                    }
                                    append(commentary.text.trim())
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .verticalScroll(commentaryScrollState),
                                ) {
                                    Text(
                                        text = commentary.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                FilledTonalButton(
                                    onClick = { speakCommentaryTts.speak(ttsText) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Text(stringResource(R.string.verse_action_speak))
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { speakCommentaryTts.stop() },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        Icons.Filled.Stop,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Text(stringResource(R.string.audio_stop))
                                }
                                commentary.audioUrl?.let { audioUrl ->
                                    Spacer(Modifier.height(8.dp))
                                    FilledTonalButton(
                                        onClick = { viewModel.playAudio(audioUrl) },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(
                                            Icons.Filled.Headphones,
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 8.dp),
                                        )
                                        Text(stringResource(R.string.commentary_play_audio))
                                    }
                                }
                            }
                            is CommentaryLoadState.NotFound -> {
                                Text(
                                    text = stringResource(R.string.commentary_not_found),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            is CommentaryLoadState.Error -> {
                                Text(
                                    text = stringResource(R.string.commentary_error),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            is CommentaryLoadState.Idle -> {
                                Text(
                                    text = stringResource(R.string.commentary_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        composable("search") {
            val searchSettings by viewModel.searchSettings.collectAsStateWithLifecycle()
            var showSettings by remember { mutableStateOf(false) }
            var bibleSearchHistoryMenu by remember { mutableStateOf(false) }
            val scopeLabel = when (searchSettings.scope) {
                SearchScope.ALL -> "Быт-Откр"
                SearchScope.OLD_TESTAMENT -> "Быт-Мал"
                SearchScope.NEW_TESTAMENT -> "Мат-Откр"
                SearchScope.SINGLE_BOOK -> {
                    val canon = searchSettings.singleBookId?.let { BibleCanon.byId(it) }
                    canon?.abbrRu ?: "?"
                }
            }

            if (showSettings) {
                SearchSettingsScreen(
                    settings = searchSettings,
                    onSettingsChange = { viewModel.updateSearchSettings(it) },
                    onBack = { showSettings = false },
                )
            } else {
                Scaffold(
                    topBar = {
                        Column {
                            TopAppBar(
                                title = {
                                    Text(
                                        stringResource(R.string.bible_search_title),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                },
                                navigationIcon = {
                                    IconButton(onClick = { navController.navigateUp() }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                                    }
                                },
                                actions = {
                                    if (bibleSearchHistory.isNotEmpty()) {
                                        Box {
                                            IconButton(onClick = { bibleSearchHistoryMenu = true }) {
                                                Icon(
                                                    Icons.Default.MoreVert,
                                                    contentDescription = stringResource(R.string.bible_search_history_menu_cd),
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = bibleSearchHistoryMenu,
                                                onDismissRequest = { bibleSearchHistoryMenu = false },
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.bible_search_history_clear)) },
                                                    onClick = {
                                                        bibleSearchHistoryMenu = false
                                                        viewModel.clearBibleSearchHistory()
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = {}) {
                                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ),
                            )
                        }
                    },
                ) { padding ->
                    SearchScreen(
                        modifier = Modifier.padding(padding),
                        query = searchQuery,
                        onQueryChange = viewModel::setSearchQuery,
                        results = searchListState.results,
                        searchInProgress = searchListState.inProgress,
                        settings = searchSettings,
                        readerTranslation = translation,
                        scopeLabel = scopeLabel,
                        searchHistory = bibleSearchHistory,
                        onApplyHistoryQuery = { viewModel.setSearchQuery(it.query) },
                        onRemoveHistoryEntry = { viewModel.removeBibleSearchHistoryEntry(it) },
                        onRecordSearchHistory = { viewModel.recordBibleSearchHistory(it) },
                        onSettingsClick = { showSettings = true },
                        onSettingsChange = { viewModel.updateSearchSettings(it) },
                        onResultClick = { hit ->
                            scope.launch {
                                viewModel.setTranslation(hit.translation)
                                navController.navigate("read/${hit.bookId}/${hit.chapter}/${hit.verse}") {
                                    popUpTo("search") { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        },
                    )
                }
            }
        }
        composable("bookmarks") {
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text(stringResource(R.string.bookmarks_title)) },
                        navigationIcon = {
                            IconButton(onClick = { navController.navigateUp() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        },
                    )
                },
            ) { padding ->
                BookmarksScreen(
                    modifier = Modifier.padding(padding),
                    bookmarkKeys = bookmarkKeys,
                    bookmarkTagsMap = bookmarkTagsMap,
                    library = library,
                    onOpen = { ref ->
                        scope.launch {
                            viewModel.setTranslation(ref.translation)
                            navController.navigate("read/${ref.bookId}/${ref.chapter}/${ref.verse}") {
                                popUpTo("bookmarks") { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onSetBookmarkTags = { ref, tags -> viewModel.setBookmarkTags(ref, tags) },
                )
            }
        }
        composable("bible_coverage") {
            LaunchedEffect(Unit) {
                navController.navigate("stats") {
                    popUpTo("bible_coverage") { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
        composable("stats") {
            val initialTrack = translation.code
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text("Статистика") },
                        navigationIcon = {
                            IconButton(onClick = { navController.navigateUp() }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                )
                            }
                        },
                    )
                },
            ) { padding ->
                StatsHubScreen(
                    modifier = Modifier.padding(padding),
                    readKeys = coverageRead,
                    listenKeys = coverageListen,
                    history = readingHistory,
                    trace = readingTrace,
                    copies = verseCopyStats,
                    sectionUsage = sectionUsage,
                    usageEvents = usageEvents,
                    initialTrackId = initialTrack,
                    onOpenArea = { area ->
                        navController.navigate(
                            "stats_detail/${android.net.Uri.encode(area)}",
                        ) {
                            launchSingleTop = true
                        }
                    },
                )
            }
        }
        composable(
            route = "stats_detail/{area}",
            arguments = listOf(
                navArgument("area") { type = NavType.StringType },
            ),
        ) { entry ->
            val area = android.net.Uri.decode(entry.arguments?.getString("area").orEmpty())
            val initialTrack = translation.code
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                if (area == com.example.bible.data.AppSectionUsage.BIBLE_AREA) {
                                    "Статистика · Библия"
                                } else {
                                    "Статистика · $area"
                                },
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { navController.navigateUp() }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                )
                            }
                        },
                    )
                },
            ) { padding ->
                if (area == com.example.bible.data.AppSectionUsage.BIBLE_AREA) {
                    BibleCoverageScreen(
                        modifier = Modifier.padding(padding),
                        readKeys = coverageRead,
                        listenKeys = coverageListen,
                        history = readingHistory,
                        trace = readingTrace,
                        copies = verseCopyStats,
                        sectionUsage = sectionUsage,
                        usageEvents = usageEvents,
                        initialTrackId = initialTrack,
                        onOpenSection = { sectionId ->
                            val route = com.example.bible.data.AppSectionUsage.routeFor(sectionId)
                            if (route != null) {
                                navController.navigate(route) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onOpenChapter = { trackId, bookId, chapter, verse ->
                            val track = com.example.bible.data.BibleCoverage.trackById(trackId)
                            scope.launch {
                                viewModel.setTranslation(track?.textTranslation ?: TranslationId.INTERLINEAR)
                                navController.navigate("read/$bookId/$chapter/${verse.coerceAtLeast(0)}") {
                                    popUpTo("stats") { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        },
                        onSetBookRead = { trackId, bookId, chapterCount, marked ->
                            viewModel.setBookCoverage(listen = false, trackId, bookId, chapterCount, marked)
                        },
                        onSetBookListened = { trackId, bookId, chapterCount, marked ->
                            viewModel.setBookCoverage(listen = true, trackId, bookId, chapterCount, marked)
                        },
                    )
                } else {
                    StatsAreaDetailScreen(
                        area = area,
                        sectionUsage = sectionUsage,
                        usageEvents = usageEvents,
                        onOpenSection = { sectionId ->
                            val route = com.example.bible.data.AppSectionUsage.routeFor(sectionId)
                            if (route != null) {
                                navController.navigate(route) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        modifier = Modifier.padding(padding),
                    )
                }
            }
        }
        composable("history") {
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text("История чтения") },
                        navigationIcon = {
                            IconButton(onClick = { navController.navigateUp() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        },
                        actions = {
                            if (readingHistory.isNotEmpty()) {
                                IconButton(onClick = { viewModel.clearHistory() }) {
                                    Icon(Icons.Default.Close, contentDescription = "Очистить историю")
                                }
                            }
                        },
                    )
                },
            ) { padding ->
                HistoryScreen(
                    modifier = Modifier.padding(padding),
                    history = readingHistory,
                    readingTrace = readingTrace,
                    onOpen = { entry ->
                        scope.launch {
                            viewModel.setTranslation(TranslationId.fromCode(entry.translation))
                            navController.navigate("read/${entry.bookId}/${entry.chapter}/${entry.verse}") {
                                popUpTo("history") { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onOpenTrace = { entry ->
                        scope.launch {
                            viewModel.setTranslation(TranslationId.fromCode(entry.translation))
                            navController.navigate("read/${entry.bookId}/${entry.chapter}/${entry.verse}") {
                                popUpTo("history") { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                )
            }
        }
        composable("semantic_lexicon") {
            val userRules by viewModel.userSemanticLexiconRules.collectAsStateWithLifecycle()
            val presetOn by viewModel.lexiconPresetEnabled.collectAsStateWithLifecycle()
            val toneIds by viewModel.lexiconPresetToneIds.collectAsStateWithLifecycle()
            val lexiconUserEnabled by viewModel.lexiconUserEnabled.collectAsStateWithLifecycle()
            val lexiconUserToneIds by viewModel.lexiconUserToneIds.collectAsStateWithLifecycle()
            SemanticLexiconScreen(
                userRules = userRules,
                presetRules = com.example.bible.data.PresetSemanticLexicon.rules(),
                lexiconPresetEnabled = presetOn,
                lexiconPresetToneIds = toneIds,
                lexiconUserEnabled = lexiconUserEnabled,
                lexiconUserToneIds = lexiconUserToneIds,
                onSetLexiconUserEnabled = { viewModel.setLexiconUserEnabled(it) },
                onSetLexiconUserToneIds = { viewModel.setLexiconUserToneIds(it) },
                onSaveUserRule = { viewModel.saveUserSemanticLexiconRule(it) },
                onDeleteUserRule = { viewModel.deleteUserSemanticLexiconRule(it) },
                onSetPresetEnabled = { viewModel.setLexiconPresetEnabled(it) },
                onSetPresetToneIds = { viewModel.setLexiconPresetToneIds(it) },
                onBack = { navController.navigateUp() },
            )
        }
        composable("language_study") {
            LanguageStudyHubScreen(
                onBack = { navController.navigateUp() },
                onOpenLanguage = { lang -> navController.navigate("language_study/${lang.routeArg}") },
            )
        }
        composable(
            route = "language_study/{lang}",
            arguments = listOf(navArgument("lang") { type = NavType.StringType }),
        ) { entry ->
            val arg = entry.arguments?.getString("lang").orEmpty()
            val lang = LanguageStudyCode.parse(arg)
            if (lang == null) {
                LaunchedEffect(arg) {
                    navController.navigateUp()
                }
            } else {
                LanguageStudyLanguageFlowScreen(
                    code = lang,
                    onBack = { navController.navigateUp() },
                )
            }
        }
        composable("notes") {
            val notes by viewModel.userNotes.collectAsStateWithLifecycle()
            NotesListScreen(
                notes = notes,
                onCreateNote = {
                    val newNote = UserNote()
                    viewModel.saveNote(newNote)
                    navController.navigate("note_edit/${newNote.id}")
                },
                onOpenNote = { noteId ->
                    navController.navigate("note_edit/$noteId")
                },
                onDeleteNote = { noteId ->
                    viewModel.deleteNote(noteId)
                },
                onBack = { navController.navigateUp() },
            )
        }
        composable("daily_journal") {
            val journal by viewModel.dailyJournalEntries.collectAsStateWithLifecycle()
            DailyJournalScreen(
                entries = journal,
                onBack = { navController.navigateUp() },
                onSave = { viewModel.saveDailyJournalEntry(it) },
                onDelete = { viewModel.deleteDailyJournalEntry(it) },
                onOpenVerse = { bookId, chapter, verse ->
                    navController.navigate("read/$bookId/$chapter/$verse")
                },
            )
        }
        composable("app_contacts") {
            ContactsScreen(
                onBack = { navController.navigateUp() },
            )
        }
        composable("note_edit/{noteId}") { entry ->
            val noteId = entry.arguments?.getString("noteId") ?: return@composable
            val notes by viewModel.userNotes.collectAsStateWithLifecycle()
            val noteCustomKinds by viewModel.noteCustomKinds.collectAsStateWithLifecycle()
            val audioNarratorId by viewModel.audioNarratorId.collectAsStateWithLifecycle()
            val note = notes.find { it.id == noteId } ?: UserNote(id = noteId)
            val lastRead = readingHistory.firstOrNull()
            val bibleInitialTranslation =
                note.verseTranslationCode?.let { TranslationId.fromCode(it) } ?: translation
            val bibleInitialBookId = note.verseBookId ?: lastRead?.bookId ?: "gen"
            val bibleInitialChapter = note.verseChapter ?: lastRead?.chapter ?: 1
            NoteEditorScreen(
                initialNote = note,
                allNotes = notes,
                customKinds = noteCustomKinds,
                onAddCustomKind = { viewModel.addNoteCustomKind(it) },
                onSave = { viewModel.saveNote(it) },
                onBack = { navController.navigateUp() },
                viewModel = viewModel,
                onOpenAiSettings = { navController.navigate("ai_settings") },
                embeddedBible = { bibleModifier, navigationRequest, onNavigationConsumed ->
                    NoteEditorBiblePane(
                        modifier = bibleModifier,
                        library = library,
                        initialTranslation = bibleInitialTranslation,
                        initialBookId = bibleInitialBookId,
                        initialChapter = bibleInitialChapter,
                        narratorId = audioNarratorId,
                        bookmarkKeys = bookmarkKeys,
                        onToggleBookmark = { viewModel.toggleBookmark(it) },
                        readerFontScale = readerFontScale,
                        onAdjustReaderFontScale = { viewModel.adjustReaderFontScale(it) },
                        onPlayAudio = { ref, ttsFallback ->
                            viewModel.playVerseAudio(ref.translation, ref.bookId, ref.chapter, ttsFallback)
                        },
                        navigationRequest = navigationRequest,
                        onNavigationConsumed = onNavigationConsumed,
                        navController = navController,
                        booksMainMenuOrder = booksMainMenuOrder,
                        translationTabColors = translationTabColors,
                        isDarkTheme = isDark,
                        viewModel = viewModel,
                    )
                },
            )
        }
    }

    LaunchedEffect(Unit) {
        val catalog = loadNavEntityCatalog(lastLocationContext, preferences)
        val exists = { entry: LastLocation -> catalog.exists(entry) }
        val stored = lastLocationSession.path.entries
        returnHighlight = if (stored.isNotEmpty()) {
            replaySavedPath(navController, viewModel, stored, exists)
        } else {
            restoreLegacySession(
                navController = navController,
                viewModel = viewModel,
                preferences = preferences,
                lastLocation = lastLocationSession.current,
                exists = exists,
            )
        }
        holdPathWrites.value = false
    }
}

private enum class BibleSearchContentTab {
    Results,
    History,
}

@Composable
private fun SearchScreen(
    modifier: Modifier = Modifier,
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<SearchHit>,
    searchInProgress: Boolean,
    settings: SearchSettings,
    readerTranslation: TranslationId,
    scopeLabel: String,
    searchHistory: List<BibleSearchHistoryEntry>,
    onApplyHistoryQuery: (BibleSearchHistoryEntry) -> Unit,
    onRemoveHistoryEntry: (BibleSearchHistoryEntry) -> Unit,
    onRecordSearchHistory: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onSettingsChange: (SearchSettings) -> Unit,
    onResultClick: (SearchHit) -> Unit,
) {
    LaunchedEffect(query, searchInProgress) {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || searchInProgress) return@LaunchedEffect
        delay(1100)
        if (query.trim() != trimmed) return@LaunchedEffect
        if (searchInProgress) return@LaunchedEffect
        onRecordSearchHistory(trimmed)
    }
    val accentColor = MaterialTheme.colorScheme.primary
    var showScopePicker by remember { mutableStateOf(false) }
    var showTranslationPicker by remember { mutableStateOf(false) }
    val translationChipScroll = rememberScrollState()
    val historyShown = remember(searchHistory) { searchHistory.reversed().take(12) }
    var contentTab by remember(searchHistory.isNotEmpty()) {
        mutableStateOf(
            if (searchHistory.isNotEmpty()) BibleSearchContentTab.History else BibleSearchContentTab.Results,
        )
    }
    LaunchedEffect(query) {
        if (query.isNotBlank()) {
            contentTab = BibleSearchContentTab.Results
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.search_hint), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                },
            )
            IconButton(onClick = {}) {
                Icon(Icons.Default.Search, contentDescription = null, tint = accentColor)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(translationChipScroll)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val scopeName = when (settings.scope) {
                SearchScope.ALL -> "Вся Библия"
                SearchScope.OLD_TESTAMENT -> "Ветхий Завет"
                SearchScope.NEW_TESTAMENT -> "Новый Завет"
                SearchScope.SINGLE_BOOK -> {
                    settings.singleBookId?.let { BibleCanon.byId(it)?.nameRu } ?: "Книга"
                }
            }
            FilterChip(
                selected = true,
                onClick = { showScopePicker = true },
                label = { Text(scopeName, fontSize = 12.sp) },
            )
            val translationChipText = when (settings.translationMode) {
                BibleSearchTranslationMode.FOLLOW_READER ->
                    "${stringResource(R.string.bible_search_translation_follow_reader)} (${readerTranslation.shortLabel})"
                BibleSearchTranslationMode.SINGLE -> settings.singleTranslationId.shortLabel
                BibleSearchTranslationMode.ALL -> stringResource(R.string.bible_search_translation_all)
            }
            FilterChip(
                selected = true,
                onClick = { showTranslationPicker = true },
                label = {
                    Text(
                        "${stringResource(R.string.bible_search_translation_scope)}: $translationChipText",
                        fontSize = 11.sp,
                        maxLines = 2,
                    )
                },
            )
            Text(
                text = scopeLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            IconButton(onClick = onSettingsClick, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
            }
        }

        if (showScopePicker) {
            SearchScopePicker(
                currentScope = settings.scope,
                currentBookId = settings.singleBookId,
                onScopeSelected = { scope, bookId ->
                    onSettingsChange(settings.copy(scope = scope, singleBookId = bookId))
                    showScopePicker = false
                },
                onDismiss = { showScopePicker = false },
            )
        }
        if (showTranslationPicker) {
            SearchTranslationPicker(
                currentMode = settings.translationMode,
                currentSingleId = settings.singleTranslationId,
                readerTranslation = readerTranslation,
                onSelected = { mode, singleId ->
                    onSettingsChange(
                        settings.copy(
                            translationMode = mode,
                            singleTranslationId = singleId ?: settings.singleTranslationId,
                        ),
                    )
                    showTranslationPicker = false
                },
                onDismiss = { showTranslationPicker = false },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = false,
                    onCheckedChange = {},
                    colors = CheckboxDefaults.colors(
                        checkedColor = accentColor,
                        uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("копировать", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = true,
                    onCheckedChange = {},
                    colors = CheckboxDefaults.colors(
                        checkedColor = accentColor,
                        uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("перейти", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = if (searchInProgress) "…" else "${results.size}",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (query.isNotBlank() && searchInProgress) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }

        if (historyShown.isNotEmpty()) {
            val resultsTabIndex = 0
            val historyTabIndex = 1
            val selectedTabIndex = when (contentTab) {
                BibleSearchContentTab.Results -> resultsTabIndex
                BibleSearchContentTab.History -> historyTabIndex
            }
            val resultsCountLabel = if (searchInProgress) "…" else "${results.size}"
            ScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                edgePadding = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Tab(
                    selected = contentTab == BibleSearchContentTab.Results,
                    onClick = { contentTab = BibleSearchContentTab.Results },
                    text = {
                        Text(
                            if (query.isNotBlank()) {
                                stringResource(R.string.bible_search_tab_results_count, resultsCountLabel)
                            } else {
                                stringResource(R.string.bible_search_tab_results)
                            },
                        )
                    },
                )
                Tab(
                    selected = contentTab == BibleSearchContentTab.History,
                    onClick = { contentTab = BibleSearchContentTab.History },
                    text = {
                        Text(stringResource(R.string.bible_search_tab_history_count, historyShown.size))
                    },
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            if (historyShown.isNotEmpty() && contentTab == BibleSearchContentTab.History) {
                item {
                    Text(
                        text = stringResource(R.string.bible_search_history_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp, bottom = 4.dp),
                    )
                }
                items(
                    items = historyShown,
                    key = { "${it.timestamp}|${it.dedupKey}" },
                ) { entry ->
                    BibleSearchHistoryRow(
                        entry = entry,
                        onApply = {
                            onApplyHistoryQuery(entry)
                            contentTab = BibleSearchContentTab.Results
                        },
                        onRemove = { onRemoveHistoryEntry(entry) },
                        compact = true,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(start = 16.dp),
                    )
                }
            } else {
                if (query.isBlank()) {
                    item {
                        Text(
                            text = stringResource(R.string.search_empty_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        )
                    }
                }
                if (query.isNotBlank() && searchInProgress && results.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.bible_search_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        )
                    }
                }
                itemsIndexed(
                    results,
                    key = { index, hit ->
                        "${hit.translation.code}|${hit.bookId}|${hit.chapter}|${hit.verse}|$index"
                    },
                ) { _, hit ->
                    SearchResultItem(
                        hit = hit,
                        query = query,
                        settings = settings,
                        showTranslationBadge = settings.translationMode == BibleSearchTranslationMode.ALL,
                        onClick = { onResultClick(hit) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun BibleSearchHistoryRow(
    entry: BibleSearchHistoryEntry,
    onApply: () -> Unit,
    onRemove: () -> Unit,
    compact: Boolean = false,
) {
    if (compact) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onApply)
                .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    entry.query,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    formatBibleSearchHistoryTime(entry.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.bible_search_history_remove_cd),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    } else {
        Card(
            onClick = onApply,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                ) {
                    Text(
                        entry.query,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        formatBibleSearchHistoryTime(entry.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.bible_search_history_remove_cd),
                    )
                }
            }
        }
    }
}

private fun formatBibleSearchHistoryTime(epochMs: Long): String {
    val fmt = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
        .withZone(ZoneId.systemDefault())
        .withLocale(Locale.getDefault())
    return fmt.format(Instant.ofEpochMilli(epochMs))
}

@Composable
private fun SearchResultItem(
    hit: SearchHit,
    query: String,
    settings: SearchSettings,
    showTranslationBadge: Boolean,
    onClick: () -> Unit,
) {
    val canon = BibleCanon.byId(hit.bookId)
    val abbr = canon?.abbrRu ?: hit.bookId
    val highlightBg = MaterialTheme.colorScheme.tertiaryContainer
    val highlightFg = MaterialTheme.colorScheme.onTertiaryContainer
    val annotated = remember(hit.text, query, settings, highlightBg, highlightFg) {
        buildHighlightedText(hit.text, query, settings, highlightFg, highlightBg)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Column {
            if (showTranslationBadge) {
                Text(
                    text = hit.translation.shortLabel,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = "$abbr\n${hit.chapter}:${hit.verse}",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = annotated,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun buildHighlightedText(
    text: String,
    query: String,
    settings: SearchSettings,
    highlightForeground: Color,
    highlightBackground: Color,
): AnnotatedString = runCatching {
    buildAnnotatedString {
        if (query.isBlank() || !settings.highlightMatches) {
            append(text)
            return@buildAnnotatedString
        }
        var ranges = computeSearchHighlightRanges(text, query, settings)
        if (ranges.isEmpty()) {
            val q = query.trim()
            if (q.isNotEmpty()) {
                val idx = if (settings.caseSensitive) text.indexOf(q) else text.indexOf(q, ignoreCase = true)
                if (idx >= 0) {
                    ranges = listOf(idx until (idx + q.length).coerceAtMost(text.length))
                }
            }
        }
        if (ranges.isEmpty()) {
            append(text)
            return@buildAnnotatedString
        }
        val spanStyle = SpanStyle(
            color = highlightForeground,
            background = highlightBackground,
            fontWeight = FontWeight.SemiBold,
        )
        var idx = 0
        for (r in ranges) {
            if (r.first < 0 || r.last >= text.length || r.first > r.last) continue
            if (r.first > idx) append(text.substring(idx, r.first))
            withStyle(spanStyle) {
                append(text.substring(r.first, r.last + 1))
            }
            idx = r.last + 1
        }
        if (idx < text.length) append(text.substring(idx))
    }
}.getOrElse { AnnotatedString(text) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchSettingsScreen(
    settings: SearchSettings,
    onSettingsChange: (SearchSettings) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки поиска") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            SearchSettingRow(
                "Искать по словам без учёта кавычек, пунктуации и спецсимволов",
                "+p",
                settings.ignoreSeparators,
            ) {
                onSettingsChange(settings.copy(ignoreSeparators = it))
            }
            SearchSettingRow("Поиск целых слов", "-w", settings.wholeWords) {
                onSettingsChange(settings.copy(wholeWords = it))
            }
            SearchSettingRow("Поиск слов в указанном порядке", "-r", settings.orderedWords) {
                onSettingsChange(settings.copy(orderedWords = it))
            }
            SearchSettingRow("Поиск с учетом акцентов и подобных символов", "-a", settings.accentSensitive) {
                onSettingsChange(settings.copy(accentSensitive = it))
            }
            SearchSettingRow("Поиск с учетом регистра", "-c", settings.caseSensitive) {
                onSettingsChange(settings.copy(caseSensitive = it))
            }
            SearchSettingRow("Поиск с различением типов кавычек и дефисов/тире", "-q", settings.punctuationSensitive) {
                onSettingsChange(settings.copy(punctuationSensitive = it))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))

            Text(
                text = "Представление результатов",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            SearchSettingRow("Выделять в результатах поиска найденные слова", "+m", settings.highlightMatches) {
                onSettingsChange(settings.copy(highlightMatches = it))
            }

            Spacer(Modifier.height(24.dp))
            FilledTonalButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("ОК")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SearchSettingRow(
    label: String,
    flag: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                checkmarkColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = flag,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SearchTranslationPicker(
    currentMode: BibleSearchTranslationMode,
    currentSingleId: TranslationId,
    readerTranslation: TranslationId,
    onSelected: (BibleSearchTranslationMode, TranslationId?) -> Unit,
    onDismiss: () -> Unit,
) {
    var showTranslationList by remember { mutableStateOf(false) }

    if (showTranslationList) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(8.dp)
                .heightIn(max = 320.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.bible_search_pick_translation),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(onClick = { showTranslationList = false }) {
                    Text("Назад", color = MaterialTheme.colorScheme.primary)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(TranslationId.entries, key = { it.name }) { tid ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelected(BibleSearchTranslationMode.SINGLE, tid)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(tid.labelRu, fontSize = 14.sp)
                        if (currentMode == BibleSearchTranslationMode.SINGLE && tid == currentSingleId) {
                            Spacer(Modifier.weight(1f))
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            ScopeOption(
                stringResource(R.string.bible_search_translation_follow_reader),
                readerTranslation.shortLabel,
                currentMode == BibleSearchTranslationMode.FOLLOW_READER,
            ) {
                onSelected(BibleSearchTranslationMode.FOLLOW_READER, null)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showTranslationList = true }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val isSingle = currentMode == BibleSearchTranslationMode.SINGLE
                Icon(
                    if (isSingle) Icons.Default.Check else Icons.Default.Search,
                    contentDescription = null,
                    tint = if (isSingle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    if (isSingle) {
                        currentSingleId.labelRu
                    } else {
                        stringResource(R.string.bible_search_translation_single)
                    },
                    color = if (isSingle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                )
            }
            ScopeOption(
                stringResource(R.string.bible_search_translation_all),
                "локальные",
                currentMode == BibleSearchTranslationMode.ALL,
            ) {
                onSelected(BibleSearchTranslationMode.ALL, null)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Закрыть", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun SearchScopePicker(
    currentScope: SearchScope,
    currentBookId: String?,
    onScopeSelected: (SearchScope, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var showBookList by remember { mutableStateOf(false) }

    if (showBookList) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(8.dp)
                .heightIn(max = 300.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Выберите книгу", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = { showBookList = false }) {
                    Text("Назад", color = MaterialTheme.colorScheme.primary)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(BibleCanon.allBooks, key = { it.id }) { entry ->
                    val color = groupTextColor(entry.group)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onScopeSelected(SearchScope.SINGLE_BOOK, entry.id) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(entry.abbrRu, color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(entry.nameRu, color = color, fontSize = 14.sp)
                        if (entry.id == currentBookId && currentScope == SearchScope.SINGLE_BOOK) {
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            ScopeOption("Вся Библия", "Быт-Откр", currentScope == SearchScope.ALL) {
                onScopeSelected(SearchScope.ALL, null)
            }
            ScopeOption("Ветхий Завет", "Быт-Мал", currentScope == SearchScope.OLD_TESTAMENT) {
                onScopeSelected(SearchScope.OLD_TESTAMENT, null)
            }
            ScopeOption("Новый Завет", "Мат-Откр", currentScope == SearchScope.NEW_TESTAMENT) {
                onScopeSelected(SearchScope.NEW_TESTAMENT, null)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showBookList = true }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val isBookScope = currentScope == SearchScope.SINGLE_BOOK
                val bookName = if (isBookScope) {
                    currentBookId?.let { BibleCanon.byId(it)?.nameRu } ?: "Выбрать..."
                } else "Конкретная книга..."
                Icon(
                    if (isBookScope) Icons.Default.Check else Icons.Default.Search,
                    contentDescription = null,
                    tint = if (isBookScope) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(bookName, color = if (isBookScope) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Закрыть", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ScopeOption(
    label: String,
    range: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (selected) Icons.Default.Check else Icons.Default.Search,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(label, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
        Spacer(Modifier.weight(1f))
        Text(range, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

@Composable
private fun BookmarksScreen(
    modifier: Modifier = Modifier,
    bookmarkKeys: Set<String>,
    bookmarkTagsMap: Map<String, Set<String>>,
    library: BibleLibrary,
    onOpen: (VerseRef) -> Unit,
    onSetBookmarkTags: (VerseRef, Set<String>) -> Unit,
) {
    val refs = remember(bookmarkKeys) {
        bookmarkKeys.mapNotNull { VerseRef.fromKey(it) }
            .sortedWith(compareBy({ it.translation }, { it.bookId }, { it.chapter }, { it.verse }))
    }
    val allTags = remember(bookmarkTagsMap) {
        bookmarkTagsMap.values.flatten().map { it.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    var filterTag by remember { mutableStateOf<String?>(null) }
    var tagEditRef by remember { mutableStateOf<VerseRef?>(null) }
    val filteredRefs = remember(refs, filterTag, bookmarkTagsMap) {
        if (filterTag == null) refs
        else refs.filter { ref ->
            bookmarkTagsMap[ref.toKey()]?.contains(filterTag) == true
        }
    }
    tagEditRef?.let { editRef ->
        val key = editRef.toKey()
        var tagText by remember(key) {
            mutableStateOf(bookmarkTagsMap[key]?.joinToString(", ").orEmpty())
        }
        AlertDialog(
            onDismissRequest = { tagEditRef = null },
            title = { Text(stringResource(R.string.bookmarks_tags)) },
            text = {
                OutlinedTextField(
                    value = tagText,
                    onValueChange = { tagText = it },
                    label = { Text("Через запятую") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val tags = tagText.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
                        onSetBookmarkTags(editRef, tags)
                        tagEditRef = null
                    },
                ) { Text(stringResource(R.string.highlight_done)) }
            },
            dismissButton = {
                TextButton(onClick = { tagEditRef = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
    if (refs.isEmpty()) {
        Text(
            text = stringResource(R.string.bookmarks_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(24.dp),
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        if (allTags.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    item {
                        FilterChip(
                            selected = filterTag == null,
                            onClick = { filterTag = null },
                            label = { Text(stringResource(R.string.bookmarks_filter_all)) },
                        )
                    }
                    items(allTags, key = { it }) { tag ->
                        FilterChip(
                            selected = filterTag == tag,
                            onClick = { filterTag = if (filterTag == tag) null else tag },
                            label = { Text(tag) },
                        )
                    }
                }
            }
        }
        items(filteredRefs, key = { it.toKey() }) { ref ->
            BookmarkListRow(
                ref = ref,
                library = library,
                tags = bookmarkTagsMap[ref.toKey()].orEmpty(),
                onOpen = { onOpen(ref) },
                onEditTags = { tagEditRef = ref },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun BookmarkListRow(
    ref: VerseRef,
    library: BibleLibrary,
    tags: Set<String>,
    onOpen: () -> Unit,
    onEditTags: () -> Unit,
) {
    val loadedName = rememberBookName(library, ref.translation, ref.bookId)
    val bookName = loadedName
        ?: BibleCanon.byId(ref.bookId)?.let { BibleCanon.displayName(it, ref.translation) }
        ?: ref.bookId
    val chapterState = rememberLoadedChapter(library, ref.translation, ref.bookId, ref.chapter)
    val verseText = (chapterState as? BibleChapterLoadState.Ready)
        ?.chapter?.verses?.find { it.number == ref.verse }?.text
        .orEmpty()
    ListItem(
        headlineContent = {
            Text(
                "${ref.translation.labelRu} · $bookName ${ref.chapter}:${ref.verse}",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        supportingContent = {
            Column {
                Text(
                    verseText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (tags.isNotEmpty()) {
                    Text(
                        tags.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        },
        trailingContent = {
            TextButton(onClick = onEditTags) {
                Text(stringResource(R.string.bookmarks_tags))
            }
        },
        modifier = Modifier.clickable(onClick = onOpen),
    )
}

private fun formatHistoryDwell(totalSeconds: Int): String {
    if (totalSeconds <= 0) return "—"
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return when {
        h > 0 -> "${h} ч ${m} мин"
        m > 0 -> "${m} мин ${s} с"
        else -> "${s} с"
    }
}

@Composable
private fun HistoryScreen(
    modifier: Modifier = Modifier,
    history: List<HistoryEntry>,
    readingTrace: List<ReadingTraceEntry>,
    onOpen: (HistoryEntry) -> Unit,
    onOpenTrace: (ReadingTraceEntry) -> Unit,
) {
    val activityByDay = remember(history) { readingHistoryToDayCounts(history) }
    val sorted = remember(history) { history.sortedByDescending { it.timestamp } }
    val sortedTrace = remember(readingTrace) { readingTrace.sortedByDescending { it.timestamp } }
    val dateFormat = remember {
        java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault())
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 8.dp),
    ) {
        item {
            BibleReadingHeatmapCard(activityByDay = activityByDay)
        }
        if (sortedTrace.isNotEmpty()) {
            item {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                    Text(
                        text = "Стих за стихом",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Хронология просмотра на этом устройстве (самые свежие сверху).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            items(
                sortedTrace,
                key = { trace ->
                    "${trace.timestamp}-${trace.translation}-${trace.bookId}-${trace.chapter}-${trace.verse}"
                },
            ) { trace ->
                val translationLabel = TranslationId.fromCode(trace.translation).labelRu
                val canon = BibleCanon.byId(trace.bookId)
                val bookName = trace.bookName.ifEmpty { canon?.nameRu ?: trace.bookId }
                val verseLabel = if (trace.verse > 0) ":${trace.verse}" else ""
                ListItem(
                    headlineContent = {
                        Text(
                            "$bookName ${trace.chapter}$verseLabel",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    },
                    supportingContent = {
                        Column {
                            Text(
                                "$translationLabel · ${dateFormat.format(java.util.Date(trace.timestamp))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (trace.dwellSeconds > 0) {
                                Text(
                                    "На стихе: ${formatHistoryDwell(trace.dwellSeconds)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            if (trace.tools.isNotBlank()) {
                                Text(
                                    "Открыто: ${trace.tools.replace("|", " · ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    },
                    modifier = Modifier.clickable { onOpenTrace(trace) },
                )
                HorizontalDivider()
            }
        }
        if (history.isEmpty() && sortedTrace.isEmpty()) {
            item {
                Text(
                    text = "Список посещений пуст. Откройте любую главу в Библии — записи появятся ниже.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
        } else if (history.isNotEmpty()) {
            items(sorted, key = { "${it.translation}-${it.bookId}-${it.chapter}-${it.verse}-${it.timestamp}" }) { entry ->
                val translationLabel = TranslationId.fromCode(entry.translation).labelRu
                val canon = BibleCanon.byId(entry.bookId)
                val bookName = entry.bookName.ifEmpty { canon?.nameRu ?: entry.bookId }
                val verseLabel = if (entry.verse > 0) ":${entry.verse}" else ""
                ListItem(
                    headlineContent = {
                        Text(
                            "$bookName ${entry.chapter}$verseLabel",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    },
                    supportingContent = {
                        Column {
                            Text(
                                "$translationLabel · ${dateFormat.format(java.util.Date(entry.timestamp))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (entry.dwellSeconds > 0) {
                                Text(
                                    "Время на стихе: ${formatHistoryDwell(entry.dwellSeconds)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            if (entry.toolsUsed.isNotBlank()) {
                                Text(
                                    "Открыто: ${entry.toolsUsed.replace("|", " · ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    },
                    modifier = Modifier.clickable { onOpen(entry) },
                )
                HorizontalDivider()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChapterGrid(
    modifier: Modifier = Modifier,
    book: BibleBook,
    bookId: String = book.id,
    translation: TranslationId? = null,
    chaptersWithAudio: Set<Int> = emptySet(),
    verseCounts: Map<Int, Int> = emptyMap(),
    readChapters: Set<Int> = emptySet(),
    listenedChapters: Set<Int> = emptySet(),
    listenedVerseCounts: Map<Int, Int> = emptyMap(),
    onChapterClick: (Int) -> Unit,
) {
    val presence = rememberTimemarkPresenceIndex()
    val tabColors = rememberTranslationTabColorsMap()
    var infoChapter by remember { mutableStateOf<Int?>(null) }
    val accent = chapterGridAccentColor(bookId)
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val introContext = LocalContext.current
    LaunchedEffect(bookId) {
        BookIntros.load(introContext)
    }
    Box(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item(key = "chapter_progress", span = { GridItemSpan(maxLineSpan) }) {
                val listenedVerseTotal = listenedVerseCounts.values.sum()
                val listenFraction = if (book.chapters.isEmpty()) {
                    0f
                } else {
                    book.chapters.sumOf { chapter ->
                        val heard = listenedVerseCounts[chapter.number] ?: 0
                        val verses = verseCounts[chapter.number] ?: chapter.verses.size
                        when {
                            chapter.number in listenedChapters -> 1.0
                            verses > 0 -> (heard.toDouble() / verses).coerceIn(0.0, 1.0)
                            heard > 0 -> 0.15
                            else -> 0.0
                        }
                    }.toFloat() / book.chapters.size
                }
                ChapterCoverageBanner(
                    read = readChapters.size,
                    listened = listenedChapters.size,
                    total = book.chapters.size,
                    listenedVerseCount = listenedVerseTotal,
                    listenFraction = listenFraction,
                    readColor = translation?.let { coverageMarkColor(it.code, tabColors) }
                        ?: scheme.primary,
                    listenColor = scheme.tertiary,
                )
            }
            gridItems(book.chapters, key = { it.number }) { chapter: BibleChapter ->
                val hasAudio = chapter.number in chaptersWithAudio
                val isRead = chapter.number in readChapters
                val isListened = chapter.number in listenedChapters
                val heardVerses = listenedVerseCounts[chapter.number] ?: 0
                val partialListen = heardVerses > 0 && !isListened
                val chapterCodes = presence.forChapter(bookId, chapter.number)
                val verseCount = verseCounts[chapter.number] ?: chapter.verses.size
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .combinedClickable(
                            onClick = { onChapterClick(chapter.number) },
                            onLongClick = { infoChapter = chapter.number },
                        )
                        .border(
                            width = if (isRead || isListened || partialListen) 1.5.dp else 1.dp,
                            color = when {
                                isRead && (isListened || partialListen) -> accent.copy(alpha = 0.85f)
                                isRead -> scheme.primary.copy(alpha = 0.7f)
                                isListened || partialListen -> scheme.tertiary.copy(alpha = 0.75f)
                                else -> accent.copy(alpha = 0.22f)
                            },
                            shape = shape,
                        ),
                    shape = shape,
                    color = scheme.surfaceContainerLow,
                    shadowElevation = 1.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 66.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        accent.copy(alpha = 0.12f),
                                        accent.copy(alpha = 0.04f),
                                    ),
                                ),
                            )
                            .padding(top = 7.dp, bottom = 5.dp, start = 3.dp, end = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = "${chapter.number}",
                            color = accent,
                            fontSize = 19.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = when {
                                partialListen && verseCount > 0 -> "$heardVerses/$verseCount"
                                verseCount > 0 -> "$verseCount ст."
                                else -> "—"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (partialListen || isListened) scheme.tertiary else scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Spacer(Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                        ) {
                            if (isRead) {
                                Icon(
                                    Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = "Прочитана",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            if (isListened || partialListen) {
                                Icon(
                                    Icons.Filled.GraphicEq,
                                    contentDescription = if (isListened) "Прослушана" else "Слушал $heardVerses ст.",
                                    tint = scheme.tertiary,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            if (hasAudio) {
                                Icon(
                                    Icons.Default.Headphones,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            TimemarkPresenceDots(
                                translationCodes = chapterCodes,
                                tabColors = tabColors,
                                size = 6.dp,
                            )
                        }
                    }
                }
            }
            item(key = "book_intro", span = { GridItemSpan(maxLineSpan) }) {
                BookIntroBlock(bookId = bookId)
            }
        }
        infoChapter?.let { chapterNum ->
            TimemarkTranslationsDialog(
                title = "${book.name}, гл. $chapterNum",
                translationCodes = presence.forChapter(bookId, chapterNum),
                tabColors = tabColors,
                onDismiss = { infoChapter = null },
            )
        }
    }
}

/** Акцент сетки глав — цвет раздела канона, к которому относится книга. */
@Composable
private fun ChapterCoverageBanner(
    read: Int,
    listened: Int,
    total: Int,
    readColor: Color,
    listenColor: Color,
    listenedVerseCount: Int = 0,
    listenFraction: Float = 0f,
) {
    val readPct = BibleCoverage.percent(read, total)
    val listenPct = if (listenedVerseCount > 0) {
        (listenFraction.coerceIn(0f, 1f) * 100).toInt().coerceIn(0, 100)
    } else {
        BibleCoverage.percent(listened, total)
    }
    val listenTrailing = if (listenedVerseCount > 0 && listened < total) {
        "$listened из $total · $listenedVerseCount ст."
    } else {
        null
    }
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val caption = when {
        total > 0 && readPct == 100 && listenPct == 100 -> "Вся книга прочитана и прослушана"
        total > 0 && readPct == 100 -> "Все главы прочитаны"
        total > 0 && listenPct == 100 -> "Все главы прослушаны"
        else -> null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .clip(shape)
            .background(scheme.surfaceContainerHigh)
            .border(1.dp, readColor.copy(alpha = 0.28f), shape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ChapterCoverageMeter(
            icon = Icons.AutoMirrored.Filled.MenuBook,
            label = "Прочитано",
            done = read,
            total = total,
            percent = readPct,
            color = readColor,
        )
        ChapterCoverageMeter(
            icon = Icons.Filled.GraphicEq,
            label = "Прослушано",
            done = listened,
            total = total,
            percent = listenPct,
            color = listenColor,
            fraction = if (listenedVerseCount > 0) listenFraction else null,
            trailing = listenTrailing,
        )
        if (caption != null) {
            Text(
                text = caption,
                color = if (readPct == 100 && listenPct == 100) readColor else scheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ChapterCoverageMeter(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    done: Int,
    total: Int,
    percent: Int,
    color: Color,
    fraction: Float? = null,
    trailing: String? = null,
) {
    val progress = fraction?.coerceIn(0f, 1f)
        ?: if (total <= 0) 0f else done.coerceAtLeast(0).toFloat() / total
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    color = color,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = trailing ?: "$done из $total · $percent%",
                    color = if (percent == 100) color else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = if (percent == 100) FontWeight.Bold else FontWeight.Medium,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = color,
                trackColor = color.copy(alpha = 0.16f),
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun chapterGridAccentColor(bookId: String): Color {
    val group = com.example.bible.data.BibleCanon.byId(bookId)?.group
    return if (group != null) groupTextColor(group) else MaterialTheme.colorScheme.primary
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VerseGrid(
    modifier: Modifier = Modifier,
    verses: List<BibleVerse>,
    bookId: String? = null,
    verseMarks: Map<Int, List<BibleCoverage.VerseMark>> = emptyMap(),
    tabColors: Map<String, Int> = emptyMap(),
    onVerseClick: (Int) -> Unit,
) {
    val accent = bookId?.let { chapterGridAccentColor(it) } ?: MaterialTheme.colorScheme.primary
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    var detailVerse by remember { mutableStateOf<Int?>(null) }
    val tracksInChapter = remember(verseMarks) {
        verseMarks.values.flatten().map { it.trackId }.distinct()
            .sortedBy { id -> BibleCoverage.tracks.indexOfFirst { it.id == id }.let { if (it < 0) 99 else it } }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(key = "verse_legend", span = { GridItemSpan(maxLineSpan) }) {
            VerseCoverageLegend(
                tracks = tracksInChapter,
                tabColors = tabColors,
            )
        }
        gridItems(verses, key = { it.number }) { verse ->
            val marks = verseMarks[verse.number].orEmpty()
            val tileBorder = when {
                marks.any { it.read && it.listened } -> accent.copy(alpha = 0.85f)
                marks.any { it.read } -> scheme.primary.copy(alpha = 0.65f)
                marks.any { it.listened } -> scheme.tertiary.copy(alpha = 0.7f)
                else -> accent.copy(alpha = 0.22f)
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .combinedClickable(
                        onClick = { onVerseClick(verse.number) },
                        onLongClick = { detailVerse = verse.number },
                    )
                    .border(if (marks.isEmpty()) 1.dp else 1.5.dp, tileBorder, shape),
                shape = shape,
                color = scheme.surfaceContainerLow,
                shadowElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(accent.copy(alpha = 0.12f), accent.copy(alpha = 0.04f)),
                            ),
                        )
                        .padding(top = 8.dp, bottom = 5.dp, start = 3.dp, end = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "${verse.number}",
                        color = accent,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (marks.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            marks.take(5).forEach { mark ->
                                VerseTranslationDot(
                                    mark = mark,
                                    color = coverageMarkColor(mark.trackId, tabColors),
                                )
                            }
                            if (marks.size > 5) {
                                Text(
                                    "+${marks.size - 5}",
                                    color = scheme.onSurfaceVariant,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    detailVerse?.let { number ->
        VerseCoverageDialog(
            verse = number,
            marks = verseMarks[number].orEmpty(),
            tabColors = tabColors,
            onDismiss = { detailVerse = null },
        )
    }
}

@Composable
private fun VerseCoverageLegend(
    tracks: List<String>,
    tabColors: Map<String, Int>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VerseLegendSample(filled = true, ring = false, label = "прочитан")
            VerseLegendSample(filled = false, ring = true, label = "прослушан")
            VerseLegendSample(filled = true, ring = true, label = "и то и другое")
        }
        if (tracks.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tracks.forEach { trackId ->
                    val color = coverageMarkColor(trackId, tabColors)
                    val label = BibleCoverage.trackById(trackId)?.shortLabel ?: trackId
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = label,
                            color = color,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerseLegendSample(filled: Boolean, ring: Boolean, label: String) {
    val color = MaterialTheme.colorScheme.onSurface
    Row(verticalAlignment = Alignment.CenterVertically) {
        VerseTranslationDot(
            mark = BibleCoverage.VerseMark("", read = filled, listened = ring),
            color = color,
        )
        Spacer(Modifier.width(4.dp))
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun VerseTranslationDot(
    mark: BibleCoverage.VerseMark,
    color: Color,
) {
    Box(
        modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .border(
                width = if (mark.listened) 1.5.dp else 0.dp,
                color = if (mark.listened) color else Color.Transparent,
                shape = CircleShape,
            )
            .padding(if (mark.read && mark.listened) 1.5.dp else 0.dp)
            .clip(CircleShape)
            .background(if (mark.read) color else Color.Transparent),
    )
}

@Composable
private fun VerseCoverageDialog(
    verse: Int,
    marks: List<BibleCoverage.VerseMark>,
    tabColors: Map<String, Int>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Стих $verse") },
        text = {
            if (marks.isEmpty()) {
                Text(
                    "Этот стих ещё не прочитан и не прослушан.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    marks.forEach { mark ->
                        val color = coverageMarkColor(mark.trackId, tabColors)
                        val name = BibleCoverage.trackById(mark.trackId)?.label ?: mark.trackId
                        val status = when {
                            mark.read && mark.listened -> "прочитан и прослушан"
                            mark.read -> "прочитан"
                            else -> "прослушан"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VerseTranslationDot(mark = mark, color = color)
                            Spacer(Modifier.width(8.dp))
                            Text(name, color = color, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MultiDictionarySheet(
    word: String,
    results: List<DictResult>,
    seeAlso: List<String>,
    onWordClick: (String) -> Unit,
    onDismiss: () -> Unit,
    lexiconRule: com.example.bible.data.SemanticLexiconRule? = null,
    attachedMedia: com.example.bible.data.LexiconMediaRefs? = null,
    mediaLibraryImages: List<com.example.bible.data.BibleUserImage> = emptyList(),
    mediaLibraryVideos: List<com.example.bible.data.BibleUserVideo> = emptyList(),
    mediaLibraryAudios: List<com.example.bible.data.BibleUserAudio> = emptyList(),
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Text(
                word,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))

            if (lexiconRule != null) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    LexiconRuleHeaderAndMedia(rule = lexiconRule)
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
            }

            if (attachedMedia != null && attachedMedia.hasAny()) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    LexiconMediaSection(
                        contentLabel = word,
                        media = attachedMedia,
                        mediaLibraryImages = mediaLibraryImages,
                        mediaLibraryVideos = mediaLibraryVideos,
                        mediaLibraryAudios = mediaLibraryAudios,
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
            }

            Spacer(Modifier.height(4.dp))

            if (results.isEmpty()) {
                Text(
                    "Определение не найдено",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            } else if (results.size == 1) {
                val r = results[0]
                Text(
                    r.source,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    r.definition,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 24.sp,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                        .weight(1f, fill = false),
                )
            } else {
                val pagerState = rememberPagerState(pageCount = { results.size })
                var selectedTab by remember { mutableIntStateOf(0) }

                LaunchedEffect(pagerState.currentPage) {
                    selectedTab = pagerState.currentPage
                }
                LaunchedEffect(selectedTab) {
                    if (pagerState.currentPage != selectedTab) {
                        pagerState.animateScrollToPage(selectedTab)
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 16.dp,
                    containerColor = Color.Transparent,
                    divider = {},
                ) {
                    results.forEachIndexed { i, r ->
                        Tab(
                            selected = selectedTab == i,
                            onClick = { selectedTab = i },
                            text = { Text(r.source, fontSize = 13.sp, maxLines = 1) },
                        )
                    }
                }
                HorizontalDivider()

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                ) { page ->
                    val r = results[page]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        if (r.word != word) {
                            Text(
                                r.word,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            r.definition,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 24.sp,
                        )
                    }
                }
            }

            if (seeAlso.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    "См. также:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(8.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    seeAlso.forEach { w ->
                        FilterChip(
                            selected = false,
                            onClick = { onWordClick(w) },
                            label = { Text(w, fontSize = 13.sp) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TextSizeSettingsDialog(
    viewModel: BibleViewModel,
    onDismiss: () -> Unit,
) {
    val readerScale by viewModel.readerFontScale.collectAsStateWithLifecycle()
    val songSize by viewModel.songFontSize.collectAsStateWithLifecycle()

    val readerSp = (ReaderFontScaleDefaults.BASE_SP * readerScale)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Размер текста") },
        text = {
            Column {
                Text(
                    "Текст Библии и стихов: ${readerSp.toInt()} sp",
                    style = MaterialTheme.typography.titleSmall,
                )
                Slider(
                    value = readerSp,
                    onValueChange = { sp ->
                        viewModel.setReaderFontScale(sp / ReaderFontScaleDefaults.BASE_SP)
                    },
                    valueRange = 3f..150f,
                    steps = 0,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("3", style = MaterialTheme.typography.labelSmall)
                    Text("150", style = MaterialTheme.typography.labelSmall)
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    "Текст песен: ${songSize.toInt()} sp",
                    style = MaterialTheme.typography.titleSmall,
                )
                Slider(
                    value = songSize,
                    onValueChange = { viewModel.setSongFontSize(it) },
                    valueRange = 3f..150f,
                    steps = 0,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("3", style = MaterialTheme.typography.labelSmall)
                    Text("150", style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Готово") }
        },
        dismissButton = {
            TextButton(onClick = {
                viewModel.setReaderFontScale(ReaderFontScaleDefaults.DEFAULT)
                viewModel.setSongFontSize(18f)
            }) { Text("Сброс") }
        },
    )
}

@Composable
private fun DailyVerseCard(
    entry: DailyVerseEntry,
    onClick: () -> Unit,
    expanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val ref = remember(entry) { DailyVerse.referenceLabel(entry) }
    val colors = MaterialTheme.colorScheme
    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            colors.primaryContainer,
            colors.secondaryContainer,
            colors.tertiaryContainer,
        ),
    )
    Card(
        modifier = modifier.then(
            if (expanded) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            },
        ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier
                .then(if (expanded) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .background(gradientBrush),
        ) {
            Icon(
                Icons.Filled.FormatQuote,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 10.dp, top = 6.dp)
                    .size(56.dp),
                tint = colors.primary.copy(alpha = 0.14f),
            )
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .then(if (expanded) Modifier.verticalScroll(rememberScrollState()) else Modifier),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.primary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "СТИХ ДНЯ",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    entry.textRu,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurface,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 22.sp,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        ref,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Читать",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary.copy(alpha = 0.85f),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = colors.primary.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

/** Служебный пункт в [LazyColumn] читалки перед списком стихов (кнопки подстрочника). */
private const val READER_LAZY_HEADER_ITEMS = 1

/** Индекс стиха в lazy-списке читалки. */
private fun readerLazyListIndexForVerse(verseIndex: Int): Int =
    verseIndex + READER_LAZY_HEADER_ITEMS

/** Ставит стих к верхней границе, дождавшись раскладки списка. */
private suspend fun LazyListState.scrollReaderToVerseNumber(
    verses: List<BibleVerse>,
    verseNumber: Int,
) {
    if (verses.isEmpty() || verseNumber <= 0) return
    val exact = verses.indexOfFirst { it.number == verseNumber }
    val idx = when {
        exact >= 0 -> exact
        else -> {
            val next = verses.indexOfFirst { it.number >= verseNumber }
            if (next >= 0) next else verses.lastIndex
        }
    }
    if (idx < 0) return
    val listIndex = readerLazyListIndexForVerse(idx)
    snapshotFlow { layoutInfo.totalItemsCount }.first { it > listIndex }
    scrollToItem(listIndex, scrollOffset = 0)
    val placed = layoutInfo.visibleItemsInfo.firstOrNull { it.index == listIndex }
    if (placed != null && placed.offset != 0) {
        scroll { scrollBy(placed.offset.toFloat()) }
    }
}

/** Плавно прижимает озвучиваемый стих к верхней границе списка. */
private suspend fun LazyListState.animateTimemarkVerseToTop(verseIndex: Int) {
    if (verseIndex < 0) return
    animateScrollToItem(readerLazyListIndexForVerse(verseIndex), scrollOffset = 0)
}

/** Первый видимый стих у верхней границы экрана (для «Изучение» и навигации). */
private fun topVisibleVerseNumber(
    listState: LazyListState,
    verses: List<BibleVerse>,
): Int? {
    if (verses.isEmpty()) return null
    val info = listState.layoutInfo
    if (info.visibleItemsInfo.isEmpty()) return null
    var fallback: Int? = null
    for (item in info.visibleItemsInfo.sortedBy { it.index }) {
        val li = item.index
        if (li <= 0) continue
        val vIdx = li - 1
        if (vIdx !in verses.indices) continue
        val number = verses[vIdx].number
        fallback = number
        // Хвост предыдущего стиха над краем экрана не считаем текущим:
        // иначе каждый свайп перевода открывает стих на один меньше.
        if (item.offset >= 0) return number
    }
    return fallback
}

/** Старт/продолжение озвучки главы с таймкода первого видимого стиха (если есть проект). */
// см. playReaderChapterAudio в ReaderChapterAudio.kt

/** Стих, ближе всего к центру экрана (для учёта времени чтения). */
private fun primaryVisibleVerseNumber(
    listState: LazyListState,
    verses: List<BibleVerse>,
): Int? {
    if (verses.isEmpty()) return null
    val info = listState.layoutInfo
    if (info.visibleItemsInfo.isEmpty()) return null
    val viewportCenter = info.viewportStartOffset + info.viewportSize.height / 2
    var bestVerse: Int? = null
    var bestDist = Int.MAX_VALUE
    for (item in info.visibleItemsInfo) {
        val li = item.index
        if (li <= 0) continue
        val vIdx = li - 1
        if (vIdx !in verses.indices) continue
        val center = item.offset + item.size / 2
        val dist = kotlin.math.abs(center - viewportCenter)
        if (dist < bestDist) {
            bestDist = dist
            bestVerse = verses[vIdx].number
        }
    }
    return bestVerse
}

/** Подсветка стиха при синхронизации с таймкодом озвучки. */
@Composable
private fun Modifier.readerTimemarkVerseHighlight(active: Boolean): Modifier {
    if (!active) return this
    val shape = RoundedCornerShape(8.dp)
    val scheme = MaterialTheme.colorScheme
    return this
        .background(scheme.primary.copy(alpha = 0.12f), shape)
        .border(2.dp, scheme.primary, shape)
        .padding(horizontal = 6.dp, vertical = 4.dp)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReaderContent(
    modifier: Modifier = Modifier,
    verses: List<BibleVerse>,
    scrollToVerse: Int,
    /** Меняется, когда эту страницу перевода нужно заново поставить на [scrollToVerse]. */
    scrollRequestId: Int,
    translation: TranslationId,
    bookId: String,
    bookName: String,
    chapter: Int,
    bookmarkKeys: Set<String>,
    textHighlights: List<TextHighlight>,
    onAddTextHighlight: (TextHighlight) -> Unit,
    onRemoveTextHighlights: (VerseRef, Int, Int) -> Unit,
    onToggleBookmark: (VerseRef) -> Unit,
    onVerseCommentary: (VerseRef) -> Unit,
    onPlayAudio: ((VerseRef, () -> Unit) -> Unit)? = null,
    onNavigateToVerse: ((String, Int, Int) -> Unit)? = null,
    audioPlaybackState: AudioPlaybackState = AudioPlaybackState.IDLE,
    audioPlaybackSpeed: Float = 1.0f,
    onTogglePause: () -> Unit = {},
    onCycleSpeed: () -> Unit = {},
    onStopAudio: () -> Unit = {},
    getAudioProgress: () -> Pair<Int, Int> = { 0 to 0 },
    onSeekAudio: (Int) -> Unit = {},
    onPauseMainAudioForAttachment: () -> Unit = {},
    /** Нижний отступ под панель озвучки главы (измеренная высота [BibleAudioBar]) */
    bibleChapterAudioBarBottomInset: Dp = 0.dp,
    /** Сохранённый проект таймкодов для этой главы (перевод должен совпадать с [translation]). */
    timemarkProject: TimemarkProject? = null,
    /** Картинки из «Медиа → Картинки» для вложений к стиху. */
    mediaLibraryImages: List<com.example.bible.data.BibleUserImage> = emptyList(),
    /** Видео из «Медиа → Видео» (лексикон, вложения). */
    mediaLibraryVideos: List<com.example.bible.data.BibleUserVideo> = emptyList(),
    /** Аудио из «Медиа → Аудио» (лексикон, вложения к словам). */
    mediaLibraryAudios: List<com.example.bible.data.BibleUserAudio> = emptyList(),
    /** Номера стихов текущей главы, к которым уже есть личные заметки. */
    verseNumbersWithNotes: Set<Int> = emptySet(),
    /** Все заметки (для меню и быстрого открытия по иконке). */
    userNotes: List<UserNote> = emptyList(),
    /** Создать заметку к выбранному стиху (перевод, книга, глава, стих, текст). */
    onVerseNote: ((VerseRef, bookName: String, verseText: String) -> Unit)? = null,
    /** Открыть существующую заметку по id (из меню стиха или по иконке). */
    onOpenExistingVerseNote: ((String) -> Unit)? = null,
    /** Временная тематическая подсветка слов по словарям. */
    semanticHighlightSession: com.example.bible.data.SemanticHighlightSession? = null,
    userLexiconRules: List<com.example.bible.data.SemanticLexiconRule> = emptyList(),
    presetLexiconRules: List<com.example.bible.data.SemanticLexiconRule> = emptyList(),
    presetLexiconEnabled: Boolean = true,
    wordSpanMediaAttachments: List<WordSpanMediaAttachment> = emptyList(),
    onUpsertWordSpanMedia: (WordSpanMediaAttachment) -> Unit = {},
    onDeleteWordSpanMedia: (String) -> Unit = {},
    onRemoveWordSpanMediaIntersecting: (VerseRef, Int, Int) -> Unit = { _, _, _ -> },
    trackReadingDwell: Boolean = false,
    onPauseDwellTracking: () -> Unit = {},
    onReadingDwellVerse: ((verse: Int, translation: TranslationId) -> Unit)? = null,
    onVisibleVerseChanged: ((verse: Int) -> Unit)? = null,
    onLexiconLookupOpened: () -> Unit = {},
    mimicScrollDy: Flow<Float> = emptyFlow(),
    /** false — в читалке отключить прокрутку списка пальцем (при мимике стихи листаются только с открытым ртом). */
    readerFingerScrollEnabled: Boolean = true,
    /** Подстрочник Винокурова (ВЗ): открыть весь стих в песочнице иврита. */
    onOpenInterlinearHebrewSandboxWholeVerse: ((VerseRef) -> Unit)? = null,
    onPlayChapterAudio: ((com.example.bible.data.AudioNarrator, Int) -> Unit)? = null,
    /** Озвучка главы с позиции таймкода для выбранного стиха. */
    onPlayTimemarkVerseAudio: ((VerseRef) -> Unit)? = null,
    viewModel: BibleViewModel,
    library: BibleLibrary,
    onOpenDeepSeekSettings: () -> Unit,
    onOpenGigaChatSettings: () -> Unit = onOpenDeepSeekSettings,
    /** Стих, который нужно подсветить после восстановления. 0 — без подсветки. */
    returnHighlightVerse: Int = 0,
    onReturnHighlightCleared: () -> Unit = {},
) {
    val highlightsForReader = remember(textHighlights, translation, bookId, chapter) {
        textHighlights.filter {
            it.translation == translation && it.bookId == bookId && it.chapter == chapter
        }
    }
    var selectionInfo by remember { mutableStateOf<VerseHighlightSelection?>(null) }
    var clearSelectionSignal by remember { mutableIntStateOf(0) }
    var verseActionsTarget by remember { mutableStateOf<VerseActionTarget?>(null) }
    var multiCopyLaunch by remember { mutableStateOf<VerseMultiTranslationCopyLaunch?>(null) }
    var deepSeekTarget by remember { mutableStateOf<VerseActionTarget?>(null) }
    var gigaChatTarget by remember { mutableStateOf<VerseActionTarget?>(null) }
    var gigaChatInitialScope by remember { mutableStateOf<com.example.bible.data.DeepSeekPassageScope?>(null) }
    var gigaChatInitialRange by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val multiSelect = rememberVerseMultiSelectState()
    var attachmentPreview by remember { mutableStateOf<VerseAttachment?>(null) }
    val readerContext = LocalContext.current
    val attachmentStore = remember { VerseAttachmentStore.get(readerContext) }
    val attachmentIndexTick by attachmentStore.attachmentIndexVersion.collectAsState()
    val dictManager = remember { DictionaryManager.getInstance(readerContext) }
    var dictionaryLookup by remember { mutableStateOf<LexiconDictionarySheetState?>(null) }
    var dictionarySeeAlso by remember { mutableStateOf<List<String>>(emptyList()) }
    val speak = rememberVerseTextToSpeech(translation, trackReaderUtterances = true)

    LaunchedEffect(dictionaryLookup?.word) {
        if (dictionaryLookup != null) onLexiconLookupOpened()
    }

    var verseRangeRepeatInitialVerse by remember { mutableStateOf<Int?>(null) }
    var verseRangeRepeatInitialEnd by remember { mutableStateOf<Int?>(null) }
    var verseRangeRepeatInitialSpec by remember { mutableStateOf("") }
    val currentPreferredNarratorId by viewModel.audioNarratorId.collectAsStateWithLifecycle()
    val currentReadingNarrator = remember(translation, bookId, currentPreferredNarratorId) {
        com.example.bible.data.narratorForReading(translation, bookId, currentPreferredNarratorId)
    }

    LaunchedEffect(bookId, chapter, translation, verses, currentReadingNarrator.id, trackReadingDwell) {
        if (trackReadingDwell && verses.isNotEmpty()) {
            ReaderChapterAudioContext.update(
                bookId = bookId,
                chapter = chapter,
                translation = translation,
                narratorId = currentReadingNarrator.id,
                verses = verses,
            )
        }
    }

    if (verseRangeRepeatInitialVerse != null) {
        val initStart = verseRangeRepeatInitialVerse ?: 1
        val initEnd = verseRangeRepeatInitialEnd ?: (initStart + 2).coerceAtMost(verses.size.coerceAtLeast(1))
        BibleAudioRepeatDialog(
            bookId = bookId,
            chapter = chapter,
            translation = translation,
            narratorId = currentReadingNarrator.id,
            chapterVerses = verses,
            initialStartVerse = initStart,
            initialEndVerse = initEnd,
            initialSegmentSpec = verseRangeRepeatInitialSpec,
            initialMode = com.example.bible.data.BibleAudioRepeatMode.VERSES,
            onDismiss = {
                verseRangeRepeatInitialVerse = null
                verseRangeRepeatInitialEnd = null
                verseRangeRepeatInitialSpec = ""
            },
        )
    }

    LaunchedEffect(bookId, chapter, translation) {
        multiSelect.clear()
    }
    val chapterVerseTexts = remember(verses) { verses.associate { it.number to it.text } }

    val lexiconById = remember(userLexiconRules, presetLexiconRules) {
        (userLexiconRules + presetLexiconRules).associateBy { it.id }
    }

    val spanMediaForChapter = remember(wordSpanMediaAttachments, translation, bookId, chapter) {
        wordSpanMediaAttachments.filter {
            it.translation == translation && it.bookId == bookId && it.chapter == chapter
        }
    }
    var wordMediaDialog by remember { mutableStateOf<Pair<VerseHighlightSelection, WordSpanMediaAttachment?>?>(null) }

    val interlinearTts = remember(translation) {
        if (translation.isInterlinear) InterlinearTts(readerContext.applicationContext) else null
    }
    DisposableEffect(interlinearTts) {
        onDispose { interlinearTts?.shutdown() }
    }
    DisposableEffect(speak, interlinearTts) {
        val remove = ReaderInlineVerseSpeech.registerStop {
            speak.stop()
            interlinearTts?.stop()
        }
        onDispose { remove() }
    }
    if (interlinearTts != null) {
        val seqHighlight by interlinearTts.sequenceHighlight.collectAsState()
        LaunchedEffect(seqHighlight?.generation, seqHighlight?.wordIndex, verses) {
            val highlight = seqHighlight
            if (highlight == null) {
                ReaderInlineVerseSpeech.clearSequence(translation)
            } else {
                val verse = verseNumberForFlatInterlinearWord(verses, highlight.wordIndex)
                val numbers = verses.map { it.number }
                val from = numbers.indexOf(verse).let { if (it >= 0) it else 0 }
                ReaderInlineVerseSpeech.noteSequence(
                    bookId = bookId,
                    chapter = chapter,
                    anchorVerse = verse,
                    translation = translation,
                    verseNumbers = numbers.drop(from),
                )
            }
        }
    }

    val initialListIndex = if (scrollToVerse > 0) {
        val exact = verses.indexOfFirst { it.number == scrollToVerse }
        if (exact >= 0) readerLazyListIndexForVerse(exact) else 0
    } else {
        0
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialListIndex)
    val shownReturnHighlight = rememberReturnVerseHighlight(
        requestedVerse = returnHighlightVerse,
        listState = listState,
        onCleared = onReturnHighlightCleared,
    )
    var appliedScrollRequestId by remember { mutableIntStateOf(Int.MIN_VALUE) }
    LaunchedEffect(listState, mimicScrollDy) {
        mimicScrollDy.collect { dy ->
            listState.scroll { scrollBy(dy) }
        }
    }
    var wasDwellTracked by remember { mutableStateOf(false) }
    LaunchedEffect(trackReadingDwell) {
        if (wasDwellTracked && !trackReadingDwell) onPauseDwellTracking()
        wasDwellTracked = trackReadingDwell
    }
    LaunchedEffect(trackReadingDwell, listState, verses, translation) {
        if (!trackReadingDwell || onReadingDwellVerse == null || verses.isEmpty()) return@LaunchedEffect
        snapshotFlow { primaryVisibleVerseNumber(listState, verses) }
            .distinctUntilChanged()
            .debounce(400L)
            .collect { v ->
                if (v != null) onReadingDwellVerse(v, translation)
            }
    }
    val bibleChapterAudioState by BibleAudioPlayer.state.collectAsState()
    val chapterAudioOnThisPage = bibleChapterAudioState.bookId == bookId &&
        bibleChapterAudioState.chapter == chapter
    val timemarkVerseRange = remember(
        timemarkProject,
        bibleChapterAudioState.positionMs,
        chapterAudioOnThisPage,
    ) {
        val project = timemarkProject ?: return@remember null
        if (!chapterAudioOnThisPage) return@remember null
        verseRangeForTimemarkPosition(
            bibleChapterAudioState.positionMs.toLong(),
            project.cues,
        )
    }
    LaunchedEffect(scrollRequestId, verses) {
        if (verses.isEmpty()) return@LaunchedEffect
        if (scrollToVerse > 0) {
            listState.scrollReaderToVerseNumber(verses, scrollToVerse)
        }
        appliedScrollRequestId = scrollRequestId
    }
    LaunchedEffect(
        listState,
        verses,
        onVisibleVerseChanged,
        appliedScrollRequestId,
        scrollRequestId,
        timemarkProject?.id,
        timemarkVerseRange?.first,
        bibleChapterAudioState.isPlaying,
    ) {
        if (onVisibleVerseChanged == null || verses.isEmpty()) return@LaunchedEffect
        if (appliedScrollRequestId != scrollRequestId) return@LaunchedEffect
        val timemarkVerse = timemarkVerseRange?.first
        if (timemarkProject != null && bibleChapterAudioState.isPlaying && timemarkVerse != null) {
            onVisibleVerseChanged(timemarkVerse)
            return@LaunchedEffect
        }
        snapshotFlow { topVisibleVerseNumber(listState, verses) }
            .distinctUntilChanged()
            .collect { v ->
                if (v != null) onVisibleVerseChanged(v)
            }
    }
    LaunchedEffect(
        timemarkVerseRange?.first,
        timemarkVerseRange?.last,
        verses,
        bibleChapterAudioState.isPlaying,
        timemarkProject?.id,
        onVisibleVerseChanged,
    ) {
        if (onVisibleVerseChanged == null) return@LaunchedEffect
        if (timemarkProject == null || !bibleChapterAudioState.isPlaying) return@LaunchedEffect
        val r = timemarkVerseRange ?: return@LaunchedEffect
        val idx = verses.indexOfFirst { it.number == r.first }
        if (idx >= 0) {
            listState.animateTimemarkVerseToTop(idx)
        }
    }

    val multiSelectPad = if (multiSelect.isActive && multiSelect.count > 0) 56.dp else 0.dp
    val bottomPad = (if (selectionInfo != null) 88.dp else 16.dp) + multiSelectPad
    val mediaBarVisible = when (audioPlaybackState) {
        AudioPlaybackState.PLAYING,
        AudioPlaybackState.PAUSED,
        AudioPlaybackState.LOADING,
        -> true
        else -> false
    }
    val biblePad =
        if (bibleChapterAudioBarBottomInset > 0.dp) bibleChapterAudioBarBottomInset + 8.dp
        else 0.dp
    val bottomObstruction = maxOf(
        biblePad,
        if (mediaBarVisible) 88.dp else 0.dp,
    )
    val interlinearChapterWordStarts = remember(verses) {
        var acc = 0
        buildList {
            for (v in verses) {
                add(acc)
                acc += v.interlinearWords?.size ?: 0
            }
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = readerFingerScrollEnabled,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomPad + bottomObstruction,
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            items(
                listOf("interlinear_chapter_tts"),
                key = { it },
            ) {
                if (translation.isInterlinear) {
                    val origNarrator = remember(bookId) {
                        com.example.bible.data.originalLanguageNarratorForBook(bookId)
                    }
                    if (origNarrator != null) {
                        val chapterAudioLabel = if (BibleCanon.isOldTestament(bookId)) {
                            stringResource(R.string.menu_audio_hebrew_chapter)
                        } else {
                            stringResource(R.string.menu_audio_greek_chapter)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    val visibleVerse = topVisibleVerseNumber(listState, verses) ?: 1
                                    val st = bibleChapterAudioState
                                    val isSame = st.isPlaying &&
                                        st.bookId == bookId &&
                                        st.chapter == chapter &&
                                        st.narratorId == origNarrator.id
                                    if (isSame) {
                                        com.example.bible.data.BibleAudioPlayer.togglePlay()
                                    } else {
                                        interlinearTts?.stop()
                                        if (onPlayChapterAudio != null) {
                                            onPlayChapterAudio(origNarrator, visibleVerse)
                                        } else {
                                            com.example.bible.data.BibleAudioPlayer.playChapter(
                                                readerContext,
                                                origNarrator,
                                                bookId,
                                                chapter,
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(chapterAudioLabel, maxLines = 2)
                            }
                            TextButton(onClick = {
                                interlinearTts?.stop()
                                com.example.bible.data.BibleAudioPlayer.release()
                            }) {
                                Text(stringResource(R.string.interlinear_stop_speech))
                            }
                        }
                    } else if (interlinearTts != null) {
                        val allWords = verses.flatMap { v -> v.interlinearWords ?: emptyList() }
                        if (allWords.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilledTonalButton(
                                    onClick = { interlinearTts.speakSequence(allWords, bookId) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        stringResource(R.string.interlinear_speak_chapter_sequence),
                                        maxLines = 2,
                                    )
                                }
                                TextButton(onClick = { interlinearTts.stop() }) {
                                    Text(stringResource(R.string.interlinear_stop_speech))
                                }
                            }
                        }
                    }
                }
            }
            itemsIndexed(
                verses,
                key = { _, v -> v.number },
            ) { verseIdx, verse ->
                val verseRef = VerseRef(translation, bookId, chapter, verse.number)
                val notesHere = remember(userNotes, verseRef) {
                    userNotes.filter { it.matchesVerseLocation(verseRef) }.sortedByDescending { it.updatedAt }
                }
                val firstNoteId = notesHere.firstOrNull()?.id
                val isTimemarkHighlight = timemarkVerseRange?.contains(verse.number) == true
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .readerTimemarkVerseHighlight(isTimemarkHighlight)
                        .readerReturnVerseHighlight(shownReturnHighlight == verse.number),
                ) {
                    verse.imageUrl?.let { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentScale = ContentScale.FillWidth,
                        )
                    }
                    if (verse.interlinearWords != null && interlinearTts != null) {
                        val interlinearAttachments = remember(verseRef, attachmentIndexTick) {
                            attachmentStore.listFor(verseRef)
                        }
                        val interlinearFirstImage = remember(interlinearAttachments) {
                            interlinearAttachments.firstOrNull { it.kind() == AttachmentKind.Image }
                        }
                        InterlinearVerseContent(
                            words = verse.interlinearWords,
                            verseNumber = verse.number,
                            interlinearTts = interlinearTts,
                            bookId = bookId,
                            interlinearChapterWordOffset = interlinearChapterWordStarts.getOrElse(verseIdx) { 0 },
                            verseRef = verseRef,
                            onVerseNumberClick = {
                                verseNumberClick(verse.number, multiSelect) {
                                    verseActionsTarget = VerseActionTarget(
                                        ref = verseRef,
                                        verseText = verse.text,
                                        bookName = bookName,
                                    )
                                }
                            },
                            onVerseNumberLongPress = {
                                verseNumberLongClick(verse.number, multiSelect) {
                                    interlinearFirstImage?.let { attachmentPreview = it }
                                }
                            },
                            onAttachmentImageClick = { attachmentPreview = it },
                            onNavigateToVerse = onNavigateToVerse,
                            hasVerseNote = verse.number in verseNumbersWithNotes,
                            onVerseNoteIconClick = if (firstNoteId != null && onOpenExistingVerseNote != null) {
                                { onOpenExistingVerseNote(firstNoteId) }
                            } else {
                                null
                            },
                        )
                    } else {
                        val verseAttachments = remember(verseRef, attachmentIndexTick) {
                            attachmentStore.listFor(verseRef)
                        }
                        val firstImageAtt = remember(verseAttachments) {
                            verseAttachments.firstOrNull { it.kind() == AttachmentKind.Image }
                        }
                        val spanMediaThisVerse = remember(wordSpanMediaAttachments, verseRef) {
                            wordSpanMediaAttachments.filter { it.matchesVerse(verseRef) }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "${verse.number}",
                                    fontSize = if (isTimemarkHighlight) 11.sp else 10.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = if (isTimemarkHighlight) FontWeight.ExtraBold else FontWeight.Bold,
                                    modifier = Modifier
                                        .padding(top = 1.dp, end = 1.dp)
                                        .verseNumberSelectionHighlight(multiSelect.isSelected(verse.number))
                                        .combinedClickable(
                                            onClick = {
                                                verseNumberClick(verse.number, multiSelect) {
                                                    verseActionsTarget = VerseActionTarget(
                                                        ref = verseRef,
                                                        verseText = verse.text,
                                                        bookName = bookName,
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                verseNumberLongClick(verse.number, multiSelect) {
                                                    firstImageAtt?.let { attachmentPreview = it }
                                                }
                                            },
                                        ),
                                )
                                VerseAttachmentIndicator(
                                    verseRef = verseRef,
                                    onImageClick = { attachmentPreview = it },
                                )
                                if (verse.number in verseNumbersWithNotes) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                                        contentDescription = stringResource(R.string.verse_has_personal_note),
                                        modifier = Modifier
                                            .size(12.dp)
                                            .then(
                                                if (firstNoteId != null && onOpenExistingVerseNote != null) {
                                                    Modifier.clickable {
                                                        onOpenExistingVerseNote(firstNoteId)
                                                    }
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                        tint = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                            }
                            SelectableVerseText(
                                verse = verse,
                                verseRef = verseRef,
                                highlights = highlightsForReader,
                                activeVerseRef = selectionInfo?.ref,
                                clearSelectionSignal = clearSelectionSignal,
                                onSelectionRange = { start, end ->
                                    selectionInfo = VerseHighlightSelection(verseRef, start, end)
                                },
                                onSelectionCollapsed = {
                                    if (selectionInfo?.ref == verseRef) {
                                        selectionInfo = null
                                    }
                                },
                                onWordTap = { word, _, lexiconRuleId, charOffset ->
                                    val rule = lexiconRuleId?.let { lexiconById[it] }
                                    val attached = spanMediaForChapter.findForTap(verseRef, charOffset)
                                        ?.media
                                        ?.takeIf { it.hasAny() }
                                    val results = dictManager.searchAll(word)
                                    val builtIn = BibleDictionary.lookup(word)
                                    dictionarySeeAlso = builtIn?.seeAlso ?: emptyList()
                                    dictionaryLookup = LexiconDictionarySheetState(
                                        word,
                                        results,
                                        dictionarySeeAlso,
                                        rule,
                                        attached,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                semanticHighlightSession = semanticHighlightSession,
                                userLexiconRules = userLexiconRules,
                                presetLexiconRules = presetLexiconRules,
                                presetLexiconEnabled = presetLexiconEnabled,
                                wordSpanMediaForVerse = spanMediaThisVerse,
                            )
                        }
                    }
                }
            }
        }
        selectionInfo?.let { sel ->
            ReaderHighlightToolbar(
                selection = sel,
                onApply = { mode, argb ->
                    onAddTextHighlight(
                        TextHighlight(
                            translation = translation,
                            bookId = bookId,
                            chapter = chapter,
                            verse = sel.ref.verse,
                            startOffset = sel.start,
                            endOffset = sel.end,
                            isBackground = mode == ReaderHighlightMode.BACKGROUND,
                            underline = mode == ReaderHighlightMode.UNDERLINE,
                            colorArgb = argb,
                        ),
                    )
                    clearSelectionSignal++
                    selectionInfo = null
                },
                onRemoveOverlapping = {
                    onRemoveTextHighlights(sel.ref, sel.start, sel.end)
                    onRemoveWordSpanMediaIntersecting(sel.ref, sel.start, sel.end)
                    clearSelectionSignal++
                    selectionInfo = null
                },
                onDismiss = {
                    clearSelectionSignal++
                    selectionInfo = null
                },
                onAttachMedia = {
                    val ex = spanMediaForChapter.find {
                        it.matchesVerse(sel.ref) && it.startOffset == sel.start && it.endOffset == sel.end
                    }
                    wordMediaDialog = sel to ex
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        if (multiSelect.isActive && multiSelect.count > 0) {
            VerseMultiSelectBottomBar(
                selectedCount = multiSelect.count,
                onCopy = {
                    val copied = multiSelect.selectedVerses ?: emptySet()
                    copyVersesToClipboard(
                        context = readerContext,
                        bookName = bookName,
                        chapter = chapter,
                        verseNumbers = copied,
                        verseTextsByNumber = chapterVerseTexts,
                    )
                    viewModel.recordVerseCopies(translation.code, bookId, bookName, chapter, copied)
                    multiSelect.clear()
                },
                onListenSelected = {
                    val selected = multiSelect.selectedVerses ?: return@VerseMultiSelectBottomBar
                    if (selected.isEmpty()) return@VerseMultiSelectBottomBar
                    val spec = verseSetToSegmentSpec(selected)
                    startReaderVerseRangeAudio(
                        context = readerContext,
                        narrator = currentReadingNarrator,
                        bookId = bookId,
                        chapter = chapter,
                        translation = translation,
                        startVerse = selected.min(),
                        endVerse = selected.max(),
                        chapterVerseCount = verses.size,
                        repeat = false,
                        segmentSpec = spec,
                    )
                    multiSelect.clear()
                },
                onRepeatSelected = {
                    val selected = multiSelect.selectedVerses ?: return@VerseMultiSelectBottomBar
                    if (selected.isEmpty()) return@VerseMultiSelectBottomBar
                    val spec = verseSetToSegmentSpec(selected)
                    startReaderVerseRangeAudio(
                        context = readerContext,
                        narrator = currentReadingNarrator,
                        bookId = bookId,
                        chapter = chapter,
                        translation = translation,
                        startVerse = selected.min(),
                        endVerse = selected.max(),
                        chapterVerseCount = verses.size,
                        repeat = true,
                        targetLoops = 0,
                        segmentSpec = spec,
                    )
                    multiSelect.clear()
                },
                onReflectGigaChat = {
                    val selected = multiSelect.selectedVerses ?: return@VerseMultiSelectBottomBar
                    if (selected.isEmpty()) return@VerseMultiSelectBottomBar
                    val first = selected.min()
                    val verse = verses.firstOrNull { it.number == first }
                    gigaChatTarget = VerseActionTarget(
                        ref = VerseRef(translation, bookId, chapter, first),
                        verseText = verse?.text.orEmpty(),
                        bookName = bookName,
                    )
                    gigaChatInitialScope = com.example.bible.data.DeepSeekPassageScope.RANGE
                    gigaChatInitialRange = selected.min() to selected.max()
                    multiSelect.clear()
                },
                onCopyInTranslations = {
                    val selected = multiSelect.selectedVerses ?: return@VerseMultiSelectBottomBar
                    if (selected.isEmpty()) return@VerseMultiSelectBottomBar
                    multiCopyLaunch = VerseMultiTranslationCopyLaunch(
                        bookId = bookId,
                        bookName = bookName,
                        chapter = chapter,
                        currentVerse = selected.min(),
                        chapterVerseCount = verses.size,
                        selectedVerses = selected,
                    )
                    multiSelect.clear()
                },
                onCancel = { multiSelect.clear() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomObstruction),
            )
        }
        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AudioPlayerBar(
                playbackState = audioPlaybackState,
                playbackSpeed = audioPlaybackSpeed,
                onTogglePause = onTogglePause,
                onCycleSpeed = onCycleSpeed,
                onStop = onStopAudio,
                getProgress = getAudioProgress,
                onSeek = onSeekAudio,
                modifier = Modifier,
            )
        }
        attachmentPreview?.let { att ->
            AttachmentPreviewDialog(
                attachment = att,
                onDismiss = { attachmentPreview = null },
                onPauseMainAudio = onPauseMainAudioForAttachment,
            )
        }
        VerseActionsBottomSheet(
            target = verseActionsTarget,
            bookmarkKeys = bookmarkKeys,
            onToggleBookmark = onToggleBookmark,
            onDismiss = { verseActionsTarget = null },
            speak = speak.speak,
            onBeforeVerseTts = { ref -> ReaderInlineVerseSpeech.noteOnce(ref) },
            onStopSpeech = speak.stop,
            onPlayAudio = onPlayAudio,
            onPlayTimemarkVerseAudio = onPlayTimemarkVerseAudio,
            onOpenCommentary = { ref ->
                onVerseCommentary(ref)
            },
            onAskDeepSeek = { deepSeekTarget = it },
            onAskGigaChat = {
                gigaChatInitialScope = null
                gigaChatInitialRange = null
                gigaChatTarget = it
            },
            onNavigateToVerse = onNavigateToVerse,
            onOpenInterlinearHebrewSandboxWholeVerse = onOpenInterlinearHebrewSandboxWholeVerse,
            onDictionaryWord = { word ->
                val results = dictManager.searchAll(word)
                val builtIn = BibleDictionary.lookup(word)
                dictionarySeeAlso = builtIn?.seeAlso ?: emptyList()
                dictionaryLookup = LexiconDictionarySheetState(word, results, dictionarySeeAlso, null, null)
            },
            onPauseMainAudioForAttachment = onPauseMainAudioForAttachment,
            mediaLibraryImages = mediaLibraryImages,
            mediaLibraryVideos = mediaLibraryVideos,
            mediaLibraryAudios = mediaLibraryAudios,
            userNotes = userNotes,
            onCreateNoteForVerse = onVerseNote?.let { fn ->
                { t: VerseActionTarget -> fn(t.ref, t.bookName, t.verseText) }
            },
            onOpenExistingVerseNote = onOpenExistingVerseNote,
            onEnterMultiVerseSelect = { multiSelect.start(it) },
            onVersesCopied = { copied ->
                viewModel.recordVerseCopies(translation.code, bookId, bookName, chapter, copied)
            },
            translation = translation,
            chapterVerseCount = verses.size,
            chapterVerseTexts = chapterVerseTexts,
            onRepeatSingleVerse = { ref ->
                startReaderVerseRangeAudio(
                    context = readerContext,
                    narrator = currentReadingNarrator,
                    bookId = bookId,
                    chapter = chapter,
                    translation = translation,
                    startVerse = ref.verse,
                    endVerse = ref.verse,
                    chapterVerseCount = verses.size,
                    repeat = true,
                    targetLoops = 0,
                )
            },
            onOpenVerseRangeRepeat = { ref ->
                verseRangeRepeatInitialVerse = ref.verse
                verseRangeRepeatInitialEnd = (ref.verse + 2).coerceAtMost(verses.size.coerceAtLeast(ref.verse))
                verseRangeRepeatInitialSpec = ""
            },
            library = library,
            multiCopyLaunch = multiCopyLaunch,
            onMultiCopyLaunchConsumed = { multiCopyLaunch = null },
        )
        deepSeekTarget?.let { t ->
            DeepSeekVerseDialog(
                viewModel = viewModel,
                target = t,
                onDismiss = { deepSeekTarget = null },
                onOpenSettings = {
                    deepSeekTarget = null
                    onOpenDeepSeekSettings()
                },
                chapterVerseCount = verses.size,
                chapterVerseTexts = verses.associate { it.number to it.text },
            )
        }
        gigaChatTarget?.let { t ->
            GigaChatVerseDialog(
                viewModel = viewModel,
                target = t,
                onDismiss = {
                    gigaChatTarget = null
                    gigaChatInitialScope = null
                    gigaChatInitialRange = null
                },
                onOpenSettings = {
                    gigaChatTarget = null
                    gigaChatInitialScope = null
                    gigaChatInitialRange = null
                    onOpenGigaChatSettings()
                },
                chapterVerseCount = verses.size,
                chapterVerseTexts = verses.associate { it.number to it.text },
                initialScope = gigaChatInitialScope ?: com.example.bible.data.DeepSeekPassageScope.VERSE,
                initialRangeStart = gigaChatInitialRange?.first,
                initialRangeEnd = gigaChatInitialRange?.second,
            )
        }
        wordMediaDialog?.let { (sel, existing) ->
            WordMediaAttachmentDialog(
                title = stringResource(R.string.word_media_dialog_title),
                initialMedia = existing?.media ?: LexiconMediaRefs(),
                bibleUserImages = mediaLibraryImages,
                bibleUserVideos = mediaLibraryVideos,
                bibleUserAudios = mediaLibraryAudios,
                showDelete = existing != null,
                onDismiss = { wordMediaDialog = null },
                onSave = { med ->
                    onUpsertWordSpanMedia(
                        WordSpanMediaAttachment(
                            id = existing?.id ?: newWordSpanMediaId(),
                            translation = translation,
                            bookId = bookId,
                            chapter = chapter,
                            verse = sel.ref.verse,
                            startOffset = sel.start,
                            endOffset = sel.end,
                            media = med,
                        ),
                    )
                },
                onDelete = { existing?.let { onDeleteWordSpanMedia(it.id) } },
            )
        }
        dictionaryLookup?.let { st ->
            MultiDictionarySheet(
                word = st.word,
                results = st.results,
                seeAlso = st.seeAlso,
                lexiconRule = st.lexiconRule,
                attachedMedia = st.attachedMedia,
                mediaLibraryImages = mediaLibraryImages,
                mediaLibraryVideos = mediaLibraryVideos,
                mediaLibraryAudios = mediaLibraryAudios,
                onWordClick = { w ->
                    val r = dictManager.searchAll(w)
                    val builtIn = BibleDictionary.lookup(w)
                    dictionarySeeAlso = builtIn?.seeAlso ?: emptyList()
                    dictionaryLookup = LexiconDictionarySheetState(w, r, dictionarySeeAlso, null, null)
                },
                onDismiss = { dictionaryLookup = null },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChaptersRouteContent(
    book: BibleBook,
    bookId: String,
    translation: TranslationId,
    isOnlineTranslation: Boolean,
    viewModel: BibleViewModel,
    narratorId: String,
    downloadTick: Int,
    navController: androidx.navigation.NavHostController,
) {
    val titleText = "${book.name} - ${translation.labelRu}"
    val chapterScope = rememberCoroutineScope()
    val chapterCtx = LocalContext.current
    var dlProgress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var dlError by remember { mutableStateOf<String?>(null) }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    if (dlProgress != null) {
                        val (done, total) = dlProgress!!
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "Скачивание $done / $total",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { if (total > 0) done.toFloat() / total else 0f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }
                    } else {
                        Text(
                            titleText,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (book.chapters.isNotEmpty() && dlProgress == null && !isOnlineTranslation) {
                        val chaptersWithAudioForBtn by produceState(
                            emptySet<Int>(),
                            translation,
                            bookId,
                            narratorId,
                            downloadTick,
                        ) {
                            value = withContext(Dispatchers.IO) {
                                val eff = com.example.bible.data.narratorForTranslation(translation, narratorId).id
                                viewModel.downloadedChaptersFor(eff, bookId)
                            }
                        }
                        val allDownloaded = chaptersWithAudioForBtn.size >= book.chapters.size
                        IconButton(
                            onClick = {
                                if (allDownloaded) return@IconButton
                                val narrator = com.example.bible.data.narratorForTranslation(translation, narratorId)
                                val chaptersToDownload = book.chapters
                                    .map { it.number }
                                    .filter { it !in chaptersWithAudioForBtn }
                                val total = chaptersToDownload.size
                                if (total == 0) return@IconButton
                                dlError = null
                                dlProgress = 0 to total
                                chapterScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    var done = 0
                                    var errors = 0
                                    for (ch in chaptersToDownload) {
                                        try {
                                            com.example.bible.data.BibleAudioPlayer.downloadChapter(
                                                chapterCtx, narrator, bookId, ch,
                                            )
                                        } catch (_: Exception) {
                                            errors++
                                        }
                                        done++
                                        dlProgress = done to total
                                    }
                                    dlProgress = null
                                    if (errors > 0) {
                                        dlError = "Не удалось скачать $errors из $total глав"
                                    }
                                }
                            },
                        ) {
                            Icon(
                                Icons.Default.Download,
                                contentDescription = "Скачать все главы",
                                tint = if (allDownloaded)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (dlProgress != null) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(24.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (book.chapters.isEmpty()) {
            Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.no_chapters_loaded),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp),
                )
            }
        } else {
            Column(modifier = Modifier.padding(padding)) {
                if (dlError != null) {
                    Text(
                        dlError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                val chaptersWithAudio by produceState(
                    emptySet<Int>(),
                    translation,
                    bookId,
                    narratorId,
                    downloadTick,
                    book.chapters.size,
                ) {
                    value = withContext(Dispatchers.IO) {
                        val fromAssets = viewModel.chaptersWithAssetAudio(translation, bookId)
                        val eff = com.example.bible.data.narratorForTranslation(translation, narratorId).id
                        fromAssets + viewModel.downloadedChaptersFor(eff, bookId)
                    }
                }
                var verseCounts by remember(translation, bookId) { mutableStateOf(emptyMap<Int, Int>()) }
                LaunchedEffect(translation, bookId) {
                    verseCounts = viewModel.chapterVerseCounts(bookId, translation)
                }
                val (readChapters, listenedChapters) = rememberPassageCoverageChapters(
                    viewModel = viewModel,
                    translation = translation,
                    bookId = bookId,
                )
                val listenedVerseCounts = rememberListenedVerseCounts(viewModel, translation, bookId)
                ChapterGrid(
                    modifier = Modifier.fillMaxSize(),
                    book = book,
                    bookId = bookId,
                    translation = translation,
                    chaptersWithAudio = chaptersWithAudio,
                    verseCounts = verseCounts,
                    readChapters = readChapters,
                    listenedChapters = listenedChapters,
                    listenedVerseCounts = listenedVerseCounts,
                    onChapterClick = { chapter ->
                        navController.navigate("verses/$bookId/$chapter")
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VersesRouteContent(
    bookId: String,
    chapterNum: Int,
    translation: TranslationId,
    library: BibleLibrary,
    viewModel: BibleViewModel,
    navController: androidx.navigation.NavHostController,
) {
    val bookName = BibleCanon.byId(bookId)?.let { BibleCanon.displayName(it, translation) } ?: bookId
    var verseNumbers by remember(bookId, chapterNum, translation) { mutableStateOf<List<Int>?>(null) }
    var loadError by remember(bookId, chapterNum, translation) { mutableStateOf<String?>(null) }
    var reloadTick by remember(bookId, chapterNum, translation) { mutableIntStateOf(0) }

    LaunchedEffect(bookId, chapterNum, translation, reloadTick) {
        verseNumbers = null
        loadError = null
        val numbers = withContext(Dispatchers.IO) {
            val fromDb = library.loadChapter(translation, bookId, chapterNum)
                ?.verses
                ?.map { it.number }
                ?.filter { it > 0 }
                ?.distinct()
                ?.sorted()
                .orEmpty()
            if (fromDb.isNotEmpty()) {
                fromDb
            } else if (translation.onlineCode != null) {
                emptyList()
            } else {
                val max = runCatching {
                    viewModel.maxVersesInChapter(bookId, chapterNum, translation)
                }.getOrDefault(0)
                if (max > 0) (1..max).toList() else emptyList()
            }
        }
        if (numbers.isNotEmpty()) {
            verseNumbers = numbers
            return@LaunchedEffect
        }
        if (translation.onlineCode != null) {
            try {
                val online = viewModel.fetchOnlineVerses(translation, bookId, chapterNum)
                val onlineNumbers = online.map { it.number }.filter { it > 0 }.distinct().sorted()
                if (onlineNumbers.isEmpty()) {
                    loadError = "Не удалось загрузить стихи"
                } else {
                    verseNumbers = onlineNumbers
                }
            } catch (e: Exception) {
                loadError = e.message ?: "Не удалось загрузить стихи"
            }
        } else {
            loadError = "Нет стихов в этой главе"
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "$bookName $chapterNum — ${stringResource(R.string.verse_picker_title)}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val numbers = verseNumbers
        when {
            numbers == null && loadError == null -> {
                Box(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            numbers != null -> {
                val marks = rememberVerseCoverageMarks(viewModel, bookId, chapterNum)
                val tabColors = rememberTranslationTabColorsMap()
                LaunchedEffect(bookId, chapterNum, translation, numbers) {
                    viewModel.expandListenedVersesIfChapterDone(translation, bookId, chapterNum, numbers)
                }
                VerseGrid(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    verses = numbers.map { BibleVerse(number = it, text = "") },
                    bookId = bookId,
                    verseMarks = marks,
                    tabColors = tabColors,
                    onVerseClick = { verseNum ->
                        navController.navigate("read/$bookId/$chapterNum/$verseNum")
                    },
                )
            }
            else -> {
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        loadError ?: stringResource(R.string.no_chapters_loaded),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { reloadTick++ }) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }
        }
    }
}
