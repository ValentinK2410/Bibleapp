@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.bible.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bible.data.AppDataExport
import com.example.bible.data.BibleAudioPlayer
import com.example.bible.data.BibleCanon
import com.example.bible.data.AppUsageEvents
import com.example.bible.data.BibleCoverage
import com.example.bible.data.TimemarkStore
import com.example.bible.data.versesHeardByEstimate
import com.example.bible.data.versesHeardInRanges
import com.example.bible.data.BibleReadingStats
import com.example.bible.data.BibleLibrary
import com.example.bible.data.BiblePreferences
import com.example.bible.data.BibleSearchHistoryEntry
import com.example.bible.data.bibleSearchHistoryDedupKey
import com.example.bible.data.BibleRepository
import com.example.bible.data.AiChatTtsController
import com.example.bible.data.AiChatTtsEngine
import com.example.bible.data.AiChatTtsIntonation
import com.example.bible.data.AiChatTtsSettings
import com.example.bible.data.isInterlinear
import com.example.bible.data.BibleTtsController
import com.example.bible.data.TtsUserSettings
import com.example.bible.data.ExportBundleOptions
import com.example.bible.data.ExportShareProgressEvent
import com.example.bible.data.ShareExportOptions
import android.content.Context
import android.net.Uri
import android.os.Environment
import java.io.File
import com.example.bible.data.AudioPlaybackState
import com.example.bible.data.AudioPlayerHolder
import com.example.bible.data.CommentaryRepository
import com.example.bible.data.DeepSeekClient
import com.example.bible.data.DeepSeekMessage
import com.example.bible.data.GigaChatAskModeHints
import com.example.bible.data.GigaChatClient
import com.example.bible.data.GigaChatImages
import com.example.bible.data.SaluteSpeechClient
import com.example.bible.data.MicroblogPost
import com.example.bible.data.MicroblogRepository
import com.example.bible.data.AiChatRepository
import com.example.bible.data.AiChatShare
import com.example.bible.data.AiChatSummary
import com.example.bible.data.BiblePassagePrompts
import com.example.bible.data.DailyJournalEntry
import com.example.bible.data.DeepSeekPassageScope
import com.example.bible.data.HistoryEntry
import com.example.bible.data.QuranReadingHistoryEntry
import com.example.bible.data.QuranReadingTraceEntry
import com.example.bible.data.ReadingTraceEntry
import com.example.bible.data.BibleImageLibrary
import com.example.bible.data.BibleUserImage
import com.example.bible.data.BibleUserAudio
import com.example.bible.data.BibleUserVideo
import com.example.bible.data.VideoThought
import com.example.bible.data.BibleAudioLibrary
import com.example.bible.data.BibleVideoLibrary
import com.example.bible.data.WebImageSearch
import com.example.bible.data.CommonsVideoSearch
import com.example.bible.data.CommonsSearchResult
import com.example.bible.data.LegalAudioSearch
import com.example.bible.data.LegalAudioTrack
import com.example.bible.data.LocalDeviceAudioScan
import com.example.bible.data.SafeImagePolicy
import com.example.bible.data.MediaRepository
import com.example.bible.data.SongItem
import com.example.bible.data.UserNote
import com.example.bible.data.UserNoteKind
import com.example.bible.data.SearchHit
import com.example.bible.data.TranslationId
import com.example.bible.data.SemanticDisplayStyle
import com.example.bible.data.SemanticHighlightSession
import com.example.bible.data.SemanticScope
import com.example.bible.data.TextHighlight
import com.example.bible.data.MediaCatalogPaths
import com.example.bible.data.MediaDownloadResumeStore
import com.example.bible.data.PlaylistCoverStore
import com.example.bible.data.PlaylistLook
import com.example.bible.data.PvHymnOverlay
import com.example.bible.data.SongListSort
import com.example.bible.data.UserMediaPlaylist
import com.example.bible.data.UserMediaPlaylistKind
import com.example.bible.data.UserMediaKind
import com.example.bible.data.UserMediaPlaybackProgress
import com.example.bible.data.UserMediaPlaylistShareError
import com.example.bible.data.UserMediaPlaylistShareOutcome
import com.example.bible.data.UserMediaPlaylistSharePackage
import com.example.bible.data.VideoShareImportError
import com.example.bible.data.VideoShareImportOutcome
import com.example.bible.data.VideoSharePackage
import com.example.bible.data.UserSongPlaylist
import com.example.bible.data.WordSpanMediaAttachment
import com.example.bible.data.LexiconTone
import com.example.bible.data.PresetSemanticLexicon
import com.example.bible.data.SemanticLexiconRule
import com.example.bible.data.findUnifiedSemanticSpans
import com.example.bible.data.BooksMainMenuOrder
import com.example.bible.data.MediaHomeSectionOrder
import com.example.bible.data.PortableCatalogItem
import com.example.bible.data.PortableContentCatalog
import com.example.bible.data.PortableExchange
import com.example.bible.data.OfflineDownloadBookOrder
import com.example.bible.data.KidsUserSectionsState
import com.example.bible.data.KidsUserMediaStorage
import com.example.bible.ui.theme.BibleAppThemePreset
import com.example.bible.data.StudyBulkDownloader
import com.example.bible.data.StudyContentCache
import com.example.bible.data.VerseCommentary
import com.example.bible.data.VerseRef
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class SearchScope {
    ALL,
    OLD_TESTAMENT,
    NEW_TESTAMENT,
    SINGLE_BOOK,
}

data class DeepSeekChatUiState(
    val loading: Boolean = false,
    val answer: String = "",
    val error: String? = null,
    val needsKey: Boolean = false,
)

data class DeepSeekKeyTestUiState(
    val loading: Boolean = false,
    val message: String? = null,
    val ok: Boolean = false,
)

data class DeepSeekVisionUiState(
    val loading: Boolean = false,
    val answer: String = "",
    val error: String? = null,
    val needsKey: Boolean = false,
)

enum class DeepSeekVisionMode {
    TRANSCRIBE,
    IDENTIFY,
}

enum class DeepSeekNoteAssistKind {
    CORRECT,
    IMPROVE,
    SIMPLIFY,
}

enum class DeepSeekAskStyle {
    QUICK,
    DEEP,
}

enum class DeepSeekAskPane {
    LIST,
    CHAT,
}

data class DeepSeekAskUiState(
    val loading: Boolean = false,
    val messages: List<DeepSeekMessage> = emptyList(),
    val error: String? = null,
    val needsKey: Boolean = false,
    val style: DeepSeekAskStyle = DeepSeekAskStyle.DEEP,
    val webSearch: Boolean = false,
    val pane: DeepSeekAskPane = DeepSeekAskPane.LIST,
    val chats: List<AiChatSummary> = emptyList(),
    val currentChatId: Long? = null,
    val chatTitle: String = "",
)

data class GigaChatAskUiState(
    val loading: Boolean = false,
    val messages: List<DeepSeekMessage> = emptyList(),
    val error: String? = null,
    val needsKey: Boolean = false,
    val style: DeepSeekAskStyle = DeepSeekAskStyle.DEEP,
    val webSearch: Boolean = false,
    val pane: DeepSeekAskPane = DeepSeekAskPane.LIST,
    val chats: List<AiChatSummary> = emptyList(),
    val currentChatId: Long? = null,
    val chatTitle: String = "",
)

data class DeepSeekNoteAssistUiState(
    val loading: Boolean = false,
    val kind: DeepSeekNoteAssistKind? = null,
    val suggestion: String = "",
    val error: String? = null,
    val needsKey: Boolean = false,
)

/** Где искать по переводам: только в текущем, в одном выбранном или во всех доступных. */
enum class BibleSearchTranslationMode {
    /** Перевод, выбранный сейчас в читалке. */
    FOLLOW_READER,
    /** Один конкретный перевод ([SearchSettings.singleTranslationId]). */
    SINGLE,
    /** Все локально доступные переводы. */
    ALL,
}

data class SearchSettings(
    val wholeWords: Boolean = false,
    val orderedWords: Boolean = false,
    /** Учитывать только буквы и цифры: кавычки, пунктуация и прочие символы не мешают совпадению. */
    val ignoreSeparators: Boolean = true,
    val accentSensitive: Boolean = false,
    val caseSensitive: Boolean = false,
    val punctuationSensitive: Boolean = false,
    val highlightMatches: Boolean = true,
    val scope: SearchScope = SearchScope.ALL,
    val singleBookId: String? = null,
    val translationMode: BibleSearchTranslationMode = BibleSearchTranslationMode.FOLLOW_READER,
    val singleTranslationId: TranslationId = TranslationId.SYNODAL,
)

sealed interface BibleLoadState {
    data object Loading : BibleLoadState
    data class Ready(val library: BibleLibrary) : BibleLoadState
    data class Error(val message: String) : BibleLoadState
}

private data class BibleSearchRunContext(
    val loadState: BibleLoadState,
    val readerTranslation: TranslationId,
    val query: String,
    val settings: SearchSettings,
)

/** Состояние списка результатов поиска по Библии (индикатор загрузки + hits). */
data class BibleSearchListState(
    val inProgress: Boolean = false,
    val results: List<SearchHit> = emptyList(),
)

sealed interface CommentaryLoadState {
    data object Idle : CommentaryLoadState
    data object Loading : CommentaryLoadState
    data class Ready(val commentary: VerseCommentary) : CommentaryLoadState
    data object NotFound : CommentaryLoadState
    data class Error(val message: String) : CommentaryLoadState
}

data class OfflineDownloadUiState(
    val running: Boolean,
    val phase: String,
    val current: Int,
    val total: Int,
    val detail: String,
)

class BibleViewModel(
    private val repository: BibleRepository,
    private val preferences: BiblePreferences,
    private val appContext: Context,
    private val commentaryRepository: CommentaryRepository = CommentaryRepository(),
    val mediaRepository: MediaRepository,
    private val studyContentCache: StudyContentCache,
) : ViewModel() {

    private val _state = MutableStateFlow<BibleLoadState>(BibleLoadState.Loading)
    val state: StateFlow<BibleLoadState> = _state.asStateFlow()

    val selectedTranslation: StateFlow<TranslationId> = preferences.selectedTranslation.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TranslationId.SYNODAL,
    )

    val translationTabColors: StateFlow<Map<String, Int>> = preferences.translationTabColors.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyMap(),
    )

    val bookmarkKeys: StateFlow<Set<String>> = preferences.bookmarkKeys.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    val bookmarkTagsMap: StateFlow<Map<String, Set<String>>> = preferences.bookmarkTagsMap.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyMap(),
    )

    val readingPlanCompletedDates: StateFlow<Set<String>> = preferences.readingPlanCompletedDates.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    val readingPlanReminderTime: StateFlow<Pair<Int, Int>?> = preferences.readingPlanReminderTime.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null,
    )

    val textHighlights: StateFlow<List<TextHighlight>> = preferences.textHighlights.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    /** Медиа к выделенным фрагментам в стихах (не лексикон). */
    val wordSpanMediaAttachments: StateFlow<List<WordSpanMediaAttachment>> =
        preferences.wordSpanMediaAttachments.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList(),
        )

    private val _semanticHighlightSession = MutableStateFlow<SemanticHighlightSession?>(null)
    val semanticHighlightSession: StateFlow<SemanticHighlightSession?> = _semanticHighlightSession.asStateFlow()

    val userSemanticLexiconRules: StateFlow<List<SemanticLexiconRule>> = preferences.userSemanticLexiconRules.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val lexiconPresetEnabled: StateFlow<Boolean> = preferences.lexiconPresetEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        true,
    )

    val lexiconPresetToneIds: StateFlow<Set<String>> = preferences.lexiconPresetToneIds.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    val lexiconUserEnabled: StateFlow<Boolean> = preferences.lexiconUserEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        true,
    )

    val lexiconUserToneIds: StateFlow<Set<String>> = preferences.lexiconUserToneIds.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    /** «Мои слова» в читалке: учёт глобального выключателя и фильтра по осям. */
    val readerUserLexiconRules: StateFlow<List<SemanticLexiconRule>> = combine(
        userSemanticLexiconRules,
        lexiconUserEnabled,
        lexiconUserToneIds,
    ) { rules, enabled, toneIds ->
        if (!enabled) return@combine emptyList()
        val allToneIds = LexiconTone.entries.map { it.id }.toSet()
        val eff = if (toneIds.isEmpty()) allToneIds else toneIds
        rules.filter { it.enabled && it.tone.id in eff }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    /** Пресет-правила для читалки с учётом переключателей. */
    val readerPresetLexiconRules: StateFlow<List<SemanticLexiconRule>> = combine(
        lexiconPresetEnabled,
        lexiconPresetToneIds,
    ) { enabled, toneIds ->
        if (!enabled) return@combine emptyList()
        val all = PresetSemanticLexicon.rules()
        if (toneIds.isEmpty()) all else all.filter { it.tone.id in toneIds }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PresetSemanticLexicon.rules(),
    )

    fun setSemanticHighlightSession(session: SemanticHighlightSession?) {
        _semanticHighlightSession.value = session
    }

    fun saveUserSemanticLexiconRule(rule: SemanticLexiconRule) {
        viewModelScope.launch { preferences.saveUserSemanticLexiconRule(rule) }
    }

    fun deleteUserSemanticLexiconRule(id: String) {
        viewModelScope.launch { preferences.deleteUserSemanticLexiconRule(id) }
    }

    fun setLexiconPresetEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setLexiconPresetEnabled(enabled) }
    }

    fun setLexiconPresetToneIds(ids: Set<String>) {
        viewModelScope.launch { preferences.setLexiconPresetToneIds(ids) }
    }

    fun setLexiconUserEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setLexiconUserEnabled(enabled) }
    }

    fun setLexiconUserToneIds(ids: Set<String>) {
        viewModelScope.launch { preferences.setLexiconUserToneIds(ids) }
    }

    /**
     * Сохраняет тематические подсветки как обычные [TextHighlight] (текущий перевод).
     * Режим «подчёркивание» сохраняется как цвет текста.
     */
    fun persistSemanticHighlightSession(
        session: SemanticHighlightSession,
        library: BibleLibrary,
        translation: TranslationId,
        onProgress: (String) -> Unit = {},
        /** Количество сохранённых фрагментов; второй аргумент — обрезка по лимиту. */
        onDone: (Int, Boolean) -> Unit = { _, _ -> },
        onError: (String) -> Unit = {},
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val styleForPersist = when (session.displayStyle) {
                    SemanticDisplayStyle.UNDERLINE -> SemanticDisplayStyle.FOREGROUND
                    else -> session.displayStyle
                }
                val highlights = mutableListOf<TextHighlight>()
                val canon = BibleCanon.byId(session.bookId)
                val totalChapters = canon?.chapters
                    ?: library.loadBookShell(translation, session.bookId)?.chapters?.size ?: 1
                val chapterRange = when (session.scope) {
                    SemanticScope.VERSE, SemanticScope.CHAPTER -> session.chapter..session.chapter
                    SemanticScope.BOOK -> 1..totalChapters
                }
                for (ch in chapterRange) {
                    onProgress("$ch / ${chapterRange.last}")
                    val verses = fetchVersesForChapterPersist(library, translation, session.bookId, ch)
                    if (verses.isEmpty()) continue
                    val toScan = when (session.scope) {
                        SemanticScope.VERSE -> verses.filter { it.number == session.verseNumber }
                        else -> verses
                    }
                    for (verse in toScan) {
                        val spans = findUnifiedSemanticSpans(
                            verse.text,
                            session.categories,
                            session.biblicalThematicCategories,
                            translation,
                            styleForPersist,
                        )
                        for (span in spans) {
                            highlights.add(
                                TextHighlight(
                                    translation = translation,
                                    bookId = session.bookId,
                                    chapter = ch,
                                    verse = verse.number,
                                    startOffset = span.start,
                                    endOffset = span.end,
                                    isBackground = span.isBackground,
                                    colorArgb = span.colorArgb,
                                ),
                            )
                        }
                    }
                }
                if (highlights.isEmpty()) {
                    withContext(Dispatchers.Main) { onError("Нет совпадений по выбранным темам") }
                    return@launch
                }
                val capped = highlights.take(12_000)
                preferences.addTextHighlightsBatch(capped)
                withContext(Dispatchers.Main) {
                    onDone(capped.size, highlights.size > capped.size)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onError(e.message ?: e.toString()) }
            }
        }
    }

    private suspend fun fetchVersesForChapterPersist(
        library: BibleLibrary,
        translation: TranslationId,
        bookId: String,
        chapter: Int,
    ): List<com.example.bible.data.BibleVerse> {
        val chapterObj = library.loadChapter(translation, bookId, chapter)
        val local = chapterObj?.verses
        if (local != null && local.isNotEmpty()) return local
        return fetchOnlineVerses(translation, bookId, chapter)
    }

    val readerFontScale: StateFlow<Float> = preferences.readerFontScale.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ReaderFontScaleDefaults.DEFAULT,
    )

    val dualPanesLinked: StateFlow<Boolean> = preferences.dualPanesLinked.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        true,
    )

    fun setDualPanesLinked(linked: Boolean) {
        viewModelScope.launch { preferences.setDualPanesLinked(linked) }
    }

    val dualPaneSplit: StateFlow<Float> = preferences.dualPaneSplit.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0.5f,
    )

    fun setDualPaneSplit(fraction: Float) {
        viewModelScope.launch { preferences.setDualPaneSplit(fraction) }
    }

    val songFontSize: StateFlow<Float> = preferences.songFontSize.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        18f,
    )

    fun setSongFontSize(size: Float) {
        viewModelScope.launch { preferences.setSongFontSize(size) }
    }

    val songHighlightLineWhilePlaying: StateFlow<Boolean> = preferences.songHighlightLineWhilePlaying.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        true,
    )

    fun setSongHighlightLineWhilePlaying(enabled: Boolean) {
        viewModelScope.launch { preferences.setSongHighlightLineWhilePlaying(enabled) }
    }

    val songShowChords: StateFlow<Boolean> = preferences.songShowChords.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        true,
    )

    fun setSongShowChords(enabled: Boolean) {
        viewModelScope.launch { preferences.setSongShowChords(enabled) }
    }

    val songShowAudioTracks: StateFlow<Boolean> = preferences.songShowAudioTracks.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false,
    )

    fun setSongShowAudioTracks(enabled: Boolean) {
        viewModelScope.launch { preferences.setSongShowAudioTracks(enabled) }
    }

    val songLandscapeSplit: StateFlow<Float> = preferences.songLandscapeSplit.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0.58f,
    )

    fun setSongLandscapeSplit(fraction: Float) {
        viewModelScope.launch { preferences.setSongLandscapeSplit(fraction) }
    }

    val videoThoughtsSplitLandscape: StateFlow<Float> = preferences.videoThoughtsSplitLandscape.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0.62f,
    )

    val videoThoughtsSplitPortrait: StateFlow<Float> = preferences.videoThoughtsSplitPortrait.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0.55f,
    )

    fun setVideoThoughtsSplit(landscape: Boolean, fraction: Float) {
        viewModelScope.launch {
            if (landscape) preferences.setVideoThoughtsSplitLandscape(fraction)
            else preferences.setVideoThoughtsSplitPortrait(fraction)
        }
    }

    val bookPickerLongPressTts: StateFlow<Boolean> = preferences.bookPickerLongPressTts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        true,
    )

    fun setBookPickerLongPressTts(enabled: Boolean) {
        viewModelScope.launch { preferences.setBookPickerLongPressTts(enabled) }
    }

    val videoLibraryTitleScale: StateFlow<Float> = preferences.videoLibraryTitleScale.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        VideoLibraryFontDefaults.DEFAULT,
    )

    /** null = системная тема, true = тёмная, false = светлая. */
    val darkMode: StateFlow<Boolean?> = preferences.darkMode.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null,
    )

    val mimicControlEnabled: StateFlow<Boolean> = preferences.mimicControlEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false,
    )

    val mimicControlV2Enabled: StateFlow<Boolean> = preferences.mimicControlV2Enabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false,
    )

    val mimicCameraPreviewEnabled: StateFlow<Boolean> = preferences.mimicCameraPreviewEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false,
    )

    val mimicFaceOverlayEnabled: StateFlow<Boolean> = preferences.mimicFaceOverlayEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false,
    )

    val mimicVelocityVectorVisible: StateFlow<Boolean> = preferences.mimicVelocityVectorVisible.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false,
    )

    val mimicMediaPipeFaceGeometryEnabled: StateFlow<Boolean> = preferences.mimicMediaPipeFaceGeometryEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false,
    )

    private val _mimicScrollDy = MutableSharedFlow<Float>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val mimicScrollDy: SharedFlow<Float> = _mimicScrollDy.asSharedFlow()

    fun postMimicScrollDy(dy: Float) {
        if (dy != 0f) _mimicScrollDy.tryEmit(dy)
    }

    fun toggleMimicControl() {
        viewModelScope.launch {
            val cur = preferences.mimicControlEnabled.first()
            val next = !cur
            preferences.setMimicControlEnabled(next)
            if (!next) {
                preferences.setMimicControlV2Enabled(false)
                preferences.clearMimicVisualSettings()
            }
        }
    }

    fun toggleMimicControlV2() {
        viewModelScope.launch {
            if (!preferences.mimicControlEnabled.first()) return@launch
            val cur = preferences.mimicControlV2Enabled.first()
            preferences.setMimicControlV2Enabled(!cur)
        }
    }

    fun toggleMimicCameraPreview() {
        viewModelScope.launch {
            if (!preferences.mimicControlEnabled.first()) return@launch
            val cur = preferences.mimicCameraPreviewEnabled.first()
            preferences.setMimicCameraPreviewEnabled(!cur)
        }
    }

    fun toggleMimicFaceOverlay() {
        viewModelScope.launch {
            if (!preferences.mimicControlEnabled.first()) return@launch
            val cur = preferences.mimicFaceOverlayEnabled.first()
            preferences.setMimicFaceOverlayEnabled(!cur)
        }
    }

    fun toggleMimicVelocityVectorVisible() {
        viewModelScope.launch {
            if (!preferences.mimicControlEnabled.first()) return@launch
            val cur = preferences.mimicVelocityVectorVisible.first()
            preferences.setMimicVelocityVectorVisible(!cur)
        }
    }

    fun toggleMimicMediaPipeFaceGeometry() {
        viewModelScope.launch {
            if (!preferences.mimicControlEnabled.first()) return@launch
            val cur = preferences.mimicMediaPipeFaceGeometryEnabled.first()
            preferences.setMimicMediaPipeFaceGeometryEnabled(!cur)
        }
    }

    val appThemePreset: StateFlow<BibleAppThemePreset> = preferences.appThemePresetKey
        .map(BibleAppThemePreset::fromStorageKey)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            BibleAppThemePreset.STANDARD,
        )

    fun setAppThemePreset(preset: BibleAppThemePreset) {
        viewModelScope.launch {
            preferences.setAppThemePresetKey(preset.storageKey)
        }
    }

    val themeStudio: StateFlow<com.example.bible.ui.theme.ThemeStudioState> = preferences.themeStudioJson
        .map { com.example.bible.ui.theme.ThemeStudioState.parse(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            com.example.bible.ui.theme.ThemeStudioState(),
        )

    fun updateThemeStudio(transform: (com.example.bible.ui.theme.ThemeStudioState) -> com.example.bible.ui.theme.ThemeStudioState) {
        viewModelScope.launch {
            val next = transform(themeStudio.value)
            preferences.setThemeStudioJson(next.toJson())
        }
    }

    fun saveThemeFieldLook(id: String, look: com.example.bible.ui.theme.FieldLook) {
        updateThemeStudio { it.copy(fields = it.fields + (id to look)) }
    }

    fun resetThemeStudio() {
        viewModelScope.launch {
            preferences.setAppThemePresetKey(BibleAppThemePreset.STANDARD.storageKey)
            preferences.setThemeStudioJson("")
            preferences.setReaderFontScale(1f)
        }
    }

    val ttsUserSettings: StateFlow<TtsUserSettings> = combine(
        preferences.ttsSpeechRate,
        preferences.ttsPitch,
        preferences.ttsEnginePackage,
        preferences.ttsPreferHighQuality,
    ) { r, p, e, h ->
        TtsUserSettings(r, p, e, h)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TtsUserSettings.Default,
    )

    fun setTtsSpeechRate(v: Float) {
        viewModelScope.launch { preferences.setTtsSpeechRate(v) }
    }

    fun setTtsPitch(v: Float) {
        viewModelScope.launch { preferences.setTtsPitch(v) }
    }

    fun setTtsEnginePackage(packageName: String) {
        viewModelScope.launch { preferences.setTtsEnginePackage(packageName) }
    }

    fun setTtsPreferHighQuality(prefer: Boolean) {
        viewModelScope.launch { preferences.setTtsPreferHighQuality(prefer) }
    }

    val aiChatTtsSettings: StateFlow<AiChatTtsSettings> = combine(
        preferences.aiChatTtsVoice,
        preferences.aiChatTtsIntonation,
        preferences.aiChatTtsEngine,
    ) { voice, intonationKey, engineKey ->
        val engine = AiChatTtsEngine.fromKey(engineKey)
        AiChatTtsSettings(
            engine = engine,
            voiceName = when {
                voice.isNotBlank() -> voice
                engine == AiChatTtsEngine.NEURAL -> SaluteSpeechClient.DEFAULT_VOICE
                else -> ""
            },
            intonation = AiChatTtsIntonation.fromKey(intonationKey),
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AiChatTtsSettings.Default,
    )

    val saluteSpeechAuthKey: StateFlow<String> = preferences.saluteSpeechAuthKey.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        "",
    )

    val saluteSpeechScope: StateFlow<String> = preferences.saluteSpeechScope.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SaluteSpeechClient.SCOPE_PERS,
    )

    private val _saluteSpeechKeyTest = MutableStateFlow(DeepSeekKeyTestUiState())
    val saluteSpeechKeyTest: StateFlow<DeepSeekKeyTestUiState> = _saluteSpeechKeyTest.asStateFlow()

    fun setAiChatTtsVoice(name: String) {
        viewModelScope.launch { preferences.setAiChatTtsVoice(name) }
    }

    fun setAiChatTtsIntonation(intonation: AiChatTtsIntonation) {
        viewModelScope.launch { preferences.setAiChatTtsIntonation(intonation) }
    }

    fun setAiChatTtsEngine(engine: AiChatTtsEngine) {
        viewModelScope.launch {
            preferences.setAiChatTtsEngine(engine)
            val voice = preferences.aiChatTtsVoice.first()
            when (engine) {
                AiChatTtsEngine.NEURAL -> {
                    if (voice.isBlank() || !voice.contains("_24000")) {
                        preferences.setAiChatTtsVoice(SaluteSpeechClient.DEFAULT_VOICE)
                    }
                }
                AiChatTtsEngine.SYSTEM -> {
                    if (voice.contains("_24000")) {
                        preferences.setAiChatTtsVoice("")
                    }
                }
            }
        }
    }

    fun setSaluteSpeechAuthKey(raw: String) {
        viewModelScope.launch {
            preferences.setSaluteSpeechAuthKey(raw)
            SaluteSpeechClient.clearTokenCache()
            _saluteSpeechKeyTest.value = DeepSeekKeyTestUiState()
        }
    }

    fun setSaluteSpeechScope(scope: String) {
        viewModelScope.launch {
            preferences.setSaluteSpeechScope(scope)
            SaluteSpeechClient.clearTokenCache()
        }
    }

    fun testSaluteSpeechKey(keyOverride: String? = null) {
        viewModelScope.launch {
            val key = keyOverride?.trim().orEmpty().ifBlank {
                SaluteSpeechClient.resolveAuthKey(
                    preferences.saluteSpeechAuthKey.first(),
                    preferences.gigaChatAuthKey.first(),
                )
            }
            if (key.isBlank()) {
                _saluteSpeechKeyTest.value = DeepSeekKeyTestUiState(
                    message = "Введите ключ SaluteSpeech (или ключ GigaChat из того же Studio)",
                )
                return@launch
            }
            _saluteSpeechKeyTest.value = DeepSeekKeyTestUiState(loading = true)
            val scope = preferences.saluteSpeechScope.first()
            SaluteSpeechClient.testKey(key, scope).fold(
                onSuccess = { msg ->
                    _saluteSpeechKeyTest.value = DeepSeekKeyTestUiState(ok = true, message = msg)
                },
                onFailure = { e ->
                    _saluteSpeechKeyTest.value = DeepSeekKeyTestUiState(
                        message = e.message ?: "Ключ SaluteSpeech не работает",
                    )
                },
            )
        }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchSettings = MutableStateFlow(SearchSettings())
    val searchSettings: StateFlow<SearchSettings> = _searchSettings.asStateFlow()

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    /** Сохранить запрос в историю поиска по Библии (после стабилизации строки и завершения поиска). */
    fun recordBibleSearchHistory(trimmedDisplayQuery: String) {
        val q = trimmedDisplayQuery.trim()
        if (q.isEmpty()) return
        val dk = bibleSearchHistoryDedupKey(q)
        if (dk.isEmpty()) return
        viewModelScope.launch {
            preferences.appendBibleSearchHistory(q, dk)
        }
    }

    fun removeBibleSearchHistoryEntry(entry: BibleSearchHistoryEntry) {
        viewModelScope.launch {
            preferences.removeBibleSearchHistoryEntry(entry)
        }
    }

    fun clearBibleSearchHistory() {
        viewModelScope.launch {
            preferences.clearBibleSearchHistory()
        }
    }

    fun updateSearchSettings(s: SearchSettings) {
        _searchSettings.value = s
    }

    val bibleSearchHistory: StateFlow<List<BibleSearchHistoryEntry>> = preferences.bibleSearchHistory.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val searchListState: StateFlow<BibleSearchListState> = combine(
        state,
        selectedTranslation,
        _searchQuery.flatMapLatest { q ->
            flow {
                if (q.isBlank()) {
                    emit(q)
                } else {
                    delay(220)
                    emit(q)
                }
            }
        },
        _searchSettings,
    ) { st, trans, q, settings ->
        BibleSearchRunContext(st, trans, q, settings)
    }.flatMapLatest { ctx ->
        flow {
            try {
                if (ctx.query.isBlank()) {
                    emit(BibleSearchListState(inProgress = false, results = emptyList()))
                    return@flow
                }
                if (ctx.loadState !is BibleLoadState.Ready) {
                    emit(BibleSearchListState(inProgress = true, results = emptyList()))
                    return@flow
                }
                emit(BibleSearchListState(inProgress = true, results = emptyList()))
                val lib = ctx.loadState.library
                val trimmed = ctx.query.trim()
                val translations = runCatching {
                    when (ctx.settings.translationMode) {
                        BibleSearchTranslationMode.FOLLOW_READER -> listOf(ctx.readerTranslation)
                        BibleSearchTranslationMode.SINGLE -> listOf(ctx.settings.singleTranslationId)
                        BibleSearchTranslationMode.ALL -> lib.translationIdsWithLocalText()
                    }
                }.getOrElse { emptyList() }
                if (translations.isEmpty()) {
                    emit(BibleSearchListState(inProgress = false, results = emptyList()))
                } else {
                    val hits = runCatching {
                        lib.searchMultiple(translations, trimmed, settings = ctx.settings)
                    }.getOrElse { emptyList() }
                    emit(BibleSearchListState(inProgress = false, results = hits))
                }
            } catch (e: Exception) {
                emit(BibleSearchListState(inProgress = false, results = emptyList()))
            }
        }
    }.flowOn(Dispatchers.IO)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            BibleSearchListState(),
        )

    val coverageReadChapters: StateFlow<Set<String>> = preferences.coverageReadChapters.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    val coverageListenChapters: StateFlow<Set<String>> = preferences.coverageListenChapters.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    val coverageReadVerses: StateFlow<Set<String>> = preferences.coverageReadVerses.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    val coverageListenVerses: StateFlow<Set<String>> = preferences.coverageListenVerses.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    val passageActivity: StateFlow<String> = preferences.passageActivity.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        "",
    )

    fun setBookCoverage(listen: Boolean, trackId: String, bookId: String, chapterCount: Int, marked: Boolean) {
        viewModelScope.launch {
            preferences.setBookCoverage(listen, trackId, bookId, chapterCount, marked)
        }
    }

    /** Если глава уже засчитана как прослушанная, отметить все её стихи. */
    fun expandListenedVersesIfChapterDone(
        translation: TranslationId,
        bookId: String,
        chapter: Int,
        verseNumbers: List<Int>,
    ) {
        if (chapter <= 0 || verseNumbers.isEmpty()) return
        viewModelScope.launch {
            val track = BibleCoverage.listenTrackFor(translation, bookId)
            val key = BibleCoverage.chapterKey(track, bookId, chapter)
            if (key !in preferences.coverageListenChapters.first()) return@launch
            preferences.markVersesListened(track, bookId, chapter, verseNumbers)
        }
    }

    private val songPlayLogger: (String) -> Unit = { title ->
        recordFileActivity(AppUsageEvents.TYPE_PLAY, "songs", "song", title)
    }

    init {
        AudioPlayerHolder.onTrackStarted = songPlayLogger
        viewModelScope.launch {
            preferences.importCoverageFromHistoryIfNeeded()
            preferences.importVerseCoverageFromHistoryIfNeeded()
        }
        viewModelScope.launch {
            BibleAudioPlayer.listenProgress.collect { snap ->
                val mapped = BibleCoverage.trackForNarrator(snap.narratorId)
                val track = mapped ?: snap.narratorId
                preferences.recordUsageEvent(
                    AppUsageEvents.TYPE_LISTEN,
                    "reading",
                    "played|$track|${snap.bookId}|${snap.chapter}|${snap.listenedMs}",
                )
                if (mapped == null) return@collect
                val textTranslation = BibleCoverage.trackById(mapped)?.textTranslation ?: return@collect
                val verses = withContext(Dispatchers.IO) {
                    val project = TimemarkStore.findProjectMatchingNarration(
                        appContext,
                        textTranslation.code,
                        snap.bookId,
                        snap.chapter,
                        snap.narratorId,
                    )
                    if (project != null && project.cues.isNotEmpty()) {
                        versesHeardInRanges(project.cues, snap.ranges)
                    } else {
                        val count = runCatching {
                            repository.verseCountsByChapter(textTranslation, snap.bookId)[snap.chapter] ?: 0
                        }.getOrDefault(0)
                        versesHeardByEstimate(count, snap.durationMs, snap.ranges)
                    }
                }
                if (verses.isNotEmpty()) {
                    val visitKey = "$mapped|${snap.bookId}|${snap.chapter}"
                    if (visitKey != listenVisitKey) {
                        listenVisitKey = visitKey
                        listenVisitVerses.clear()
                        listenVisitAlready = BibleCoverage.versesInBook(
                            preferences.coverageListenVerses.first(),
                            mapped,
                            snap.bookId,
                        )[snap.chapter].orEmpty()
                    }
                    listenVisitVerses += verses
                    preferences.markVersesListened(mapped, snap.bookId, snap.chapter, verses)
                }
                if (snap.closed && listenVisitVerses.isNotEmpty()) {
                    preferences.noteListenVisit(
                        mapped,
                        snap.bookId,
                        snap.chapter,
                        listenVisitVerses.toList(),
                        listenVisitAlready,
                    )
                    listenVisitVerses.clear()
                    listenVisitKey = ""
                }
            }
        }
        viewModelScope.launch {
            BibleAudioPlayer.chapterFinished.collect { finished ->
                val track = BibleCoverage.trackForNarrator(finished.narratorId) ?: return@collect
                preferences.markChapterListened(track, finished.bookId, finished.chapter)
                val textTranslation = BibleCoverage.trackById(track)?.textTranslation ?: TranslationId.SYNODAL
                val count = withContext(Dispatchers.IO) {
                    runCatching {
                        repository.verseCountsByChapter(textTranslation, finished.bookId)[finished.chapter] ?: 0
                    }.getOrDefault(0)
                }
                if (count > 0) {
                    preferences.markVersesListened(track, finished.bookId, finished.chapter, (1..count).toList())
                }
            }
        }
        viewModelScope.launch {
            ttsUserSettings.collect { BibleTtsController.setSettings(it) }
        }
        viewModelScope.launch {
            aiChatTtsSettings.collect { AiChatTtsController.setSettings(it) }
        }
        loadInternal(clear = false, forceLoading = false)
    }

    fun reload() {
        loadInternal(clear = true, forceLoading = true)
    }

    private fun loadInternal(clear: Boolean = false, forceLoading: Boolean = true) {
        viewModelScope.launch {
            if (clear) repository.clearCache()
            if (forceLoading) _state.value = BibleLoadState.Loading
            runCatching { withContext(Dispatchers.IO) { repository.loadLibrary() } }
                .onSuccess { _state.value = BibleLoadState.Ready(it) }
                .onFailure { e ->
                    _state.value = BibleLoadState.Error(e.message ?: e.toString())
                }
        }
    }

    suspend fun setTranslation(id: TranslationId) {
        preferences.setTranslation(id)
    }

    fun setTranslationTabColor(id: TranslationId, colorArgb: Int?) {
        viewModelScope.launch { preferences.setTranslationTabColor(id, colorArgb) }
    }

    fun toggleBookmark(ref: VerseRef) {
        viewModelScope.launch {
            preferences.toggleBookmark(ref.toKey())
        }
    }

    fun setBookmarkTags(ref: VerseRef, tags: Set<String>) {
        viewModelScope.launch {
            preferences.setBookmarkTags(ref.toKey(), tags)
        }
    }

    fun setReadingPlanDayCompleted(date: LocalDate, completed: Boolean) {
        viewModelScope.launch {
            preferences.setReadingPlanDayCompleted(date, completed)
        }
    }

    fun setReadingPlanReminder(hour: Int, minute: Int) {
        viewModelScope.launch {
            preferences.setReadingPlanReminder(hour, minute)
        }
    }

    /** Полный архив в старом формате: весь DataStore + вложения к стихам. */
    suspend fun exportBackupZip(): File =
        AppDataExport.exportFullLegacyStyleZip(appContext, preferences)

    /** Выборочный экспорт (настройки, данные, кэш изучения, таймкоды, медиа песен и т. д.). */
    suspend fun exportDataBundle(options: ExportBundleOptions): File =
        AppDataExport.exportZip(appContext, preferences, options)

    /** Детальный пакет для «Поделиться приложением». */
    suspend fun exportShareBundle(
        options: ShareExportOptions,
        onProgress: ((ExportShareProgressEvent) -> Unit)? = null,
    ): File {
        val enriched = enrichShareOptionsWithPortableMeta(options)
        return AppDataExport.exportShareZip(appContext, preferences, enriched, onProgress)
    }

    private suspend fun enrichShareOptionsWithPortableMeta(options: ShareExportOptions): ShareExportOptions {
        if (options.portableBundleMeta != null) return options
        val looksPortable = options.userMediaPlaylists ||
            options.userVideoThoughts ||
            options.microblogPosts ||
            (options.timemarkBibleProjects && options.bibleCatalogVideos && !options.appSettings)
        if (!looksPortable) return options
        val modules = PortableExchange.buildModuleVersions(appContext, preferences)
        return options.copy(
            portableBundleMeta = PortableExchange.buildLocalBundleMeta("Пакет BibleApp", modules),
        )
    }

    suspend fun importBackupZip(file: File): Boolean {
        val ok = withContext(Dispatchers.IO) {
            AppDataExport.importZip(appContext, preferences, file)
        }
        if (ok) reload()
        if (ok) {
            val meta = withContext(Dispatchers.IO) {
                AppDataExport.readManifestFromZip(file)?.let { PortableExchange.readPortableMetaFromManifest(it) }
            }
            if (meta != null) {
                preferences.recordPortableBundleInstall(meta.bundleId, meta.bundleVersion)
            }
        }
        return ok
    }

    val portableInstalledVersions: StateFlow<Map<String, Long>> =
        preferences.portableInstalledVersions.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyMap(),
        )

    suspend fun buildPortableShareOptions(title: String): ShareExportOptions {
        val modules = PortableExchange.buildModuleVersions(appContext, preferences)
        val meta = PortableExchange.buildLocalBundleMeta(title, modules)
        return PortableExchange.userContentShareOptions().copy(portableBundleMeta = meta)
    }

    suspend fun exportPortableUserContentToUsb(
        treeUri: android.net.Uri,
        onCopyProgress: (Long, Long) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        val opts = buildPortableShareOptions("Мой контент")
        val zip = AppDataExport.exportShareZip(appContext, preferences, opts, null)
        AppDataExport.copyZipToUserFolder(
            appContext,
            treeUri,
            zip,
            "BibleApp_portable_${System.currentTimeMillis()}",
            onCopyProgress = { d, t ->
                onCopyProgress(d, t)
            },
            subFolderRelative = PortableExchange.USB_FOLDER,
        )
    }

    fun downloadPortableCatalogItem(item: PortableCatalogItem, onDone: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    PortableContentCatalog.downloadToCache(appContext, item)
                }
                val manifest = AppDataExport.readManifestFromZip(file)
                val ok = importBackupZip(file)
                file.delete()
                if (ok) {
                    preferences.recordPortableBundleInstall(item.id, item.version)
                    val meta = manifest?.let { PortableExchange.readPortableMetaFromManifest(it) }
                    val summary = meta?.let { PortableExchange.formatModuleSummary(it.moduleVersions) }
                        ?: PortableExchange.formatModuleSummary(item.moduleVersions)
                    onDone("«${item.title}» загружено (версия ${item.version}). $summary")
                } else {
                    onDone("Не удалось импортировать «${item.title}»")
                }
            } catch (e: Exception) {
                onDone(e.message ?: "Ошибка загрузки")
            }
        }
    }

    fun checkPortableServerUpdates(onResult: (List<PortableCatalogItem>) -> Unit) {
        viewModelScope.launch {
            try {
                val catalog = withContext(Dispatchers.IO) { PortableContentCatalog.fetchCatalog() }
                val newer = PortableContentCatalog.itemsNewerThan(catalog, portableInstalledVersions.value)
                onResult(newer)
            } catch (_: Exception) {
                onResult(emptyList())
            }
        }
    }

    fun addTextHighlight(h: TextHighlight) {
        viewModelScope.launch {
            preferences.addTextHighlight(h)
        }
    }

    fun upsertWordSpanMediaAttachment(a: WordSpanMediaAttachment) {
        viewModelScope.launch { preferences.upsertWordSpanMediaAttachment(a) }
    }

    fun deleteWordSpanMediaAttachment(id: String) {
        viewModelScope.launch { preferences.deleteWordSpanMediaAttachment(id) }
    }

    fun removeWordSpanMediaIntersecting(ref: VerseRef, selStart: Int, selEnd: Int) {
        viewModelScope.launch { preferences.removeWordSpanMediaIntersecting(ref, selStart, selEnd) }
    }

    fun removeTextHighlightsIntersecting(ref: VerseRef, selStart: Int, selEnd: Int) {
        viewModelScope.launch {
            preferences.removeTextHighlightsIntersecting(ref, selStart, selEnd)
        }
    }

    fun adjustReaderFontScale(delta: Float) {
        viewModelScope.launch {
            val cur = readerFontScale.value
            preferences.setReaderFontScale(cur + delta)
        }
    }

    fun setReaderFontScale(scale: Float) {
        viewModelScope.launch { preferences.setReaderFontScale(scale) }
    }

    fun adjustVideoLibraryTitleScale(delta: Float) {
        viewModelScope.launch {
            val cur = videoLibraryTitleScale.value
            preferences.setVideoLibraryTitleScale(cur + delta)
        }
    }

    private val _commentaryState = MutableStateFlow<CommentaryLoadState>(CommentaryLoadState.Idle)
    val commentaryState: StateFlow<CommentaryLoadState> = _commentaryState.asStateFlow()

    fun loadCommentary(translation: TranslationId, bookId: String, chapter: Int, verse: Int) {
        _commentaryState.value = CommentaryLoadState.Loading
        viewModelScope.launch(Dispatchers.IO) {
            try {
                studyContentCache.getVerseCommentaryApi(translation.code, bookId, chapter, verse)?.let { cached ->
                    _commentaryState.value = CommentaryLoadState.Ready(cached)
                    return@launch
                }
                val result = commentaryRepository.loadCommentary(translation, bookId, chapter, verse)
                if (result != null) {
                    studyContentCache.putVerseCommentaryApi(translation.code, bookId, chapter, verse, result)
                    _commentaryState.value = CommentaryLoadState.Ready(result)
                } else {
                    _commentaryState.value = CommentaryLoadState.NotFound
                }
            } catch (e: Exception) {
                _commentaryState.value = CommentaryLoadState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun resetCommentaryState() {
        _commentaryState.value = CommentaryLoadState.Idle
    }

    val audioPlaybackState: StateFlow<AudioPlaybackState> = mediaRepository.playbackState
    val audioPlaybackSpeed: StateFlow<Float> = mediaRepository.playbackSpeed

    fun booksWithAudio(translation: TranslationId): Set<String> =
        mediaRepository.booksWithAudio(translation)

    fun booksWithDownloadedAudio(narratorId: String): Set<String> =
        mediaRepository.booksWithDownloaded(narratorId)

    fun hasChapterAudio(translation: TranslationId, bookId: String, chapter: Int): Boolean =
        mediaRepository.hasChapterAudio(translation, bookId, chapter)

    fun chaptersWithAssetAudio(translation: TranslationId, bookId: String): Set<Int> =
        mediaRepository.chaptersWithAssetAudio(translation, bookId)

    fun downloadedChaptersFor(narratorId: String, bookId: String): Set<Int> =
        mediaRepository.downloadedChaptersFor(narratorId, bookId)

    fun playAudio(url: String) {
        mediaRepository.playFromUrl(url)
    }

    fun playVerseAudio(translation: TranslationId, bookId: String, chapter: Int, ttsFallback: () -> Unit) {
        if (translation.isInterlinear) {
            com.example.bible.data.originalLanguageNarratorForBook(bookId)?.let { narrator ->
                com.example.bible.data.BibleAudioPlayer.playChapter(appContext, narrator, bookId, chapter)
                return
            }
        }
        mediaRepository.playChapterAudio(
            translation = translation,
            bookId = bookId,
            chapter = chapter,
            onError = { ttsFallback() },
        )
    }

    fun togglePauseResume() {
        mediaRepository.togglePauseResume()
    }

    fun cycleAudioSpeed() {
        mediaRepository.cycleSpeed()
    }

    fun getAudioProgress(): Pair<Int, Int> = mediaRepository.getProgress()

    fun seekAudio(positionMs: Int) {
        mediaRepository.seekTo(positionMs)
    }

    fun stopAudio() {
        mediaRepository.stop()
    }

    /** Пауза озвучки главы, чтобы не смешивать её с локальным вложением (аудио/видео). */
    fun pauseAudioIfPlaying() {
        if (mediaRepository.playbackState.value == AudioPlaybackState.PLAYING) {
            mediaRepository.pause()
        }
    }

    override fun onCleared() {
        val flushThread = Thread {
            kotlinx.coroutines.runBlocking {
                readingDwellMutex.withLock { commitReadingDwellSegmentLocked() }
            }
        }
        flushThread.start()
        flushThread.join(400)
        mediaRepository.stop()
        if (AudioPlayerHolder.onTrackStarted === songPlayLogger) {
            AudioPlayerHolder.onTrackStarted = null
        }
        super.onCleared()
    }

    fun toggleDarkMode(isCurrentlyDark: Boolean) {
        viewModelScope.launch {
            preferences.setDarkMode(!isCurrentlyDark)
        }
    }

    val deepSeekApiKey: StateFlow<String> = preferences.deepSeekApiKey.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        "",
    )

    private val _deepSeekChat = MutableStateFlow(DeepSeekChatUiState())
    val deepSeekChat: StateFlow<DeepSeekChatUiState> = _deepSeekChat.asStateFlow()

    private val _deepSeekKeyTest = MutableStateFlow(DeepSeekKeyTestUiState())
    val deepSeekKeyTest: StateFlow<DeepSeekKeyTestUiState> = _deepSeekKeyTest.asStateFlow()

    private var deepSeekJob: Job? = null
    private val deepSeekHistory = mutableListOf<DeepSeekMessage>()

    fun setDeepSeekApiKey(key: String) {
        viewModelScope.launch {
            preferences.setDeepSeekApiKey(key)
            _deepSeekKeyTest.value = DeepSeekKeyTestUiState()
        }
    }

    fun clearDeepSeekChat() {
        deepSeekJob?.cancel()
        deepSeekHistory.clear()
        _deepSeekChat.value = DeepSeekChatUiState()
    }

    fun askDeepSeekAboutPassage(
        translation: TranslationId,
        bookId: String,
        bookName: String,
        chapter: Int,
        verse: Int,
        verseText: String,
        scope: DeepSeekPassageScope,
        rangeStart: Int = verse,
        rangeEnd: Int = verse,
        fallbackChapterTexts: Map<Int, String> = emptyMap(),
    ) {
        deepSeekJob?.cancel()
        deepSeekHistory.clear()
        deepSeekJob = viewModelScope.launch {
            val key = preferences.deepSeekApiKey.first()
            if (key.isBlank()) {
                _deepSeekChat.value = DeepSeekChatUiState(needsKey = true)
                return@launch
            }
            _deepSeekChat.value = DeepSeekChatUiState(loading = true)
            val built = withContext(Dispatchers.IO) {
                buildDeepSeekUserPrompt(
                    translation = translation,
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    verse = verse,
                    verseText = verseText,
                    scope = scope,
                    rangeStart = rangeStart,
                    rangeEnd = rangeEnd,
                    fallbackChapterTexts = fallbackChapterTexts,
                )
            }
            if (built == null) {
                _deepSeekChat.value = DeepSeekChatUiState(
                    error = "Не удалось загрузить текст для этого объёма. Попробуйте стих, диапазон или главу.",
                )
                return@launch
            }
            deepSeekHistory += DeepSeekMessage(
                "system",
                "Ты помощник по изучению Библии. Отвечай по-русски, связно и по существу. " +
                    "Опирайся только на приведённый текст. Не выдумывай цитаты и факты. " +
                    "Если текста не хватает — скажи об этом.",
            )
            deepSeekHistory += DeepSeekMessage("user", built)
            val result = DeepSeekClient.chat(key, deepSeekHistory.toList())
            result.fold(
                onSuccess = { text ->
                    deepSeekHistory += DeepSeekMessage("assistant", text)
                    _deepSeekChat.value = DeepSeekChatUiState(answer = text)
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    _deepSeekChat.value = DeepSeekChatUiState(
                        error = e.message?.ifBlank { null } ?: "Не удалось обратиться к DeepSeek",
                    )
                },
            )
        }
    }

    private fun buildDeepSeekUserPrompt(
        translation: TranslationId,
        bookId: String,
        bookName: String,
        chapter: Int,
        verse: Int,
        verseText: String,
        scope: DeepSeekPassageScope,
        rangeStart: Int,
        rangeEnd: Int,
        fallbackChapterTexts: Map<Int, String>,
    ): String? = BiblePassagePrompts.build(
        style = BiblePassagePrompts.Style.EXPLAIN,
        translation = translation,
        bookId = bookId,
        bookName = bookName,
        chapter = chapter,
        verse = verse,
        verseText = verseText,
        scope = scope,
        rangeStart = rangeStart,
        rangeEnd = rangeEnd,
        fallbackChapterTexts = fallbackChapterTexts,
        loadChapter = { tr, id, ch ->
            repository.loadChapter(tr, id, ch)?.verses
        },
        loadBook = { tr, id -> repository.loadBook(tr, id) },
    )

    private fun buildGigaChatReflectPrompt(
        translation: TranslationId,
        bookId: String,
        bookName: String,
        chapter: Int,
        verse: Int,
        verseText: String,
        scope: DeepSeekPassageScope,
        rangeStart: Int,
        rangeEnd: Int,
        fallbackChapterTexts: Map<Int, String>,
    ): String? = BiblePassagePrompts.build(
        style = BiblePassagePrompts.Style.REFLECT,
        translation = translation,
        bookId = bookId,
        bookName = bookName,
        chapter = chapter,
        verse = verse,
        verseText = verseText,
        scope = scope,
        rangeStart = rangeStart,
        rangeEnd = rangeEnd,
        fallbackChapterTexts = fallbackChapterTexts,
        loadChapter = { tr, id, ch ->
            repository.loadChapter(tr, id, ch)?.verses
        },
        loadBook = { tr, id -> repository.loadBook(tr, id) },
    )

    fun askDeepSeekFollowUp(question: String) {
        val q = question.trim()
        if (q.isEmpty()) return
        deepSeekJob?.cancel()
        deepSeekJob = viewModelScope.launch {
            val key = preferences.deepSeekApiKey.first()
            if (key.isBlank()) {
                _deepSeekChat.value = _deepSeekChat.value.copy(needsKey = true, loading = false)
                return@launch
            }
            val prev = _deepSeekChat.value.answer
            _deepSeekChat.value = _deepSeekChat.value.copy(loading = true, error = null, needsKey = false)
            deepSeekHistory += DeepSeekMessage("user", q)
            val result = DeepSeekClient.chat(key, deepSeekHistory.toList())
            result.fold(
                onSuccess = { text ->
                    deepSeekHistory += DeepSeekMessage("assistant", text)
                    val combined = if (prev.isBlank()) text else "$prev\n\n—\n\n$text"
                    _deepSeekChat.value = DeepSeekChatUiState(answer = combined)
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    if (deepSeekHistory.lastOrNull()?.role == "user") {
                        deepSeekHistory.removeAt(deepSeekHistory.lastIndex)
                    }
                    _deepSeekChat.value = _deepSeekChat.value.copy(
                        loading = false,
                        error = e.message?.ifBlank { null } ?: "Не удалось обратиться к DeepSeek",
                    )
                },
            )
        }
    }

    private val _deepSeekVision = MutableStateFlow(DeepSeekVisionUiState())
    val deepSeekVision: StateFlow<DeepSeekVisionUiState> = _deepSeekVision.asStateFlow()

    private var deepSeekVisionJob: Job? = null

    fun clearDeepSeekVision() {
        deepSeekVisionJob?.cancel()
        _deepSeekVision.value = DeepSeekVisionUiState()
    }

    fun analyzeCameraJpeg(
        jpegBytes: ByteArray,
        mode: DeepSeekVisionMode = DeepSeekVisionMode.TRANSCRIBE,
    ) {
        deepSeekVisionJob?.cancel()
        deepSeekVisionJob = viewModelScope.launch {
            val key = preferences.deepSeekApiKey.first()
            if (key.isBlank()) {
                _deepSeekVision.value = DeepSeekVisionUiState(needsKey = true)
                return@launch
            }
            if (jpegBytes.isEmpty()) {
                _deepSeekVision.value = DeepSeekVisionUiState(error = "Не удалось получить изображение")
                return@launch
            }
            _deepSeekVision.value = DeepSeekVisionUiState(loading = true)
            val prompt = when (mode) {
                DeepSeekVisionMode.TRANSCRIBE ->
                    "Расшифруй фото. Если есть текст (книга, страница, надпись, экран) — " +
                        "выпиши его целиком, сохраняя абзацы и переносы. Если текста мало — опиши, что видно, " +
                        "и приведи все надписи. Отвечай по-русски. Не выдумывай невидимый текст."
                DeepSeekVisionMode.IDENTIFY ->
                    "Определи, что изображено на фото. Опиши объекты, сцену, людей, предметы и обстановку. " +
                        "Если есть текст — кратко приведи его. Отвечай по-русски, конкретно. Не выдумывай детали, которых нет."
            }
            val result = DeepSeekClient.chatVision(
                apiKey = key,
                jpegBytes = jpegBytes,
                prompt = prompt,
            )
            result.fold(
                onSuccess = { text ->
                    _deepSeekVision.value = DeepSeekVisionUiState(answer = text)
                    rememberVisionPhotoRequest(aiChats, mode, jpegBytes, text)
                    _deepSeekAsk.value = _deepSeekAsk.value.copy(chats = aiChats.listSummaries())
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    _deepSeekVision.value = DeepSeekVisionUiState(
                        error = e.message?.ifBlank { null } ?: "Не удалось разобрать изображение",
                    )
                },
            )
        }
    }

    private val _deepSeekAsk = MutableStateFlow(DeepSeekAskUiState())
    val deepSeekAsk: StateFlow<DeepSeekAskUiState> = _deepSeekAsk.asStateFlow()
    private var deepSeekAskJob: Job? = null
    private val aiChats = AiChatRepository(appContext)
    private val gigaChats = AiChatRepository(appContext, AiChatRepository.PROVIDER_GIGACHAT)

    fun leaveDeepSeekAsk() {
        deepSeekAskJob?.cancel()
    }

    fun openDeepSeekAsk() {
        viewModelScope.launch {
            val chats = aiChats.listSummaries()
            _deepSeekAsk.value = _deepSeekAsk.value.copy(
                loading = false,
                error = null,
                pane = DeepSeekAskPane.LIST,
                chats = chats,
                currentChatId = null,
                chatTitle = "",
                messages = emptyList(),
            )
        }
    }

    fun startNewDeepSeekAsk() {
        deepSeekAskJob?.cancel()
        _deepSeekAsk.value = _deepSeekAsk.value.copy(
            pane = DeepSeekAskPane.CHAT,
            currentChatId = null,
            chatTitle = "",
            messages = emptyList(),
            loading = false,
            error = null,
        )
    }

    fun openDeepSeekAskChat(chatId: Long) {
        viewModelScope.launch {
            deepSeekAskJob?.cancel()
            val stored = aiChats.listMessages(chatId)
            val title = aiChats.getSummary(chatId)?.title.orEmpty()
            _deepSeekAsk.value = _deepSeekAsk.value.copy(
                pane = DeepSeekAskPane.CHAT,
                currentChatId = chatId,
                chatTitle = title,
                messages = stored.map { DeepSeekMessage(it.role, it.content) },
                loading = false,
                error = null,
            )
        }
    }

    fun showDeepSeekAskList() {
        deepSeekAskJob?.cancel()
        viewModelScope.launch {
            _deepSeekAsk.value = _deepSeekAsk.value.copy(
                pane = DeepSeekAskPane.LIST,
                currentChatId = null,
                chatTitle = "",
                messages = emptyList(),
                loading = false,
                error = null,
                chats = aiChats.listSummaries(),
            )
        }
    }

    fun deleteDeepSeekAskChat(chatId: Long) {
        viewModelScope.launch {
            aiChats.deleteChat(chatId)
            val chats = aiChats.listSummaries()
            val cur = _deepSeekAsk.value
            if (cur.currentChatId == chatId) {
                _deepSeekAsk.value = cur.copy(
                    chats = chats,
                    currentChatId = null,
                    chatTitle = "",
                    messages = emptyList(),
                    pane = DeepSeekAskPane.LIST,
                    loading = false,
                )
            } else {
                _deepSeekAsk.value = cur.copy(chats = chats)
            }
        }
    }

    fun setDeepSeekAskStyle(style: DeepSeekAskStyle) {
        _deepSeekAsk.value = _deepSeekAsk.value.copy(style = style)
    }

    fun setDeepSeekAskWebSearch(enabled: Boolean) {
        _deepSeekAsk.value = _deepSeekAsk.value.copy(webSearch = enabled)
    }

    fun deepSeekAskPlainText(): String {
        val s = _deepSeekAsk.value
        return AiChatShare.plainText(s.chatTitle, s.messages)
    }

    fun publishDeepSeekAskToMicroblog(onResult: (Result<String>) -> Unit) {
        val s = _deepSeekAsk.value
        if (s.messages.none { it.role == "user" || it.role == "assistant" }) {
            onResult(Result.failure(IllegalStateException("Сначала напишите сообщение в чате")))
            return
        }
        viewModelScope.launch {
            val post = AiChatShare.toMicroblogPost(appContext, s.chatTitle, s.messages)
            microblogRepo.save(post)
            _microblogPosts.value = microblogRepo.listPosts()
            onResult(Result.success(post.id))
        }
    }

    fun askDeepSeekQuestion(question: String) {
        val q = question.trim()
        if (q.isEmpty()) return
        deepSeekAskJob?.cancel()
        deepSeekAskJob = viewModelScope.launch {
            val key = preferences.deepSeekApiKey.first()
            if (key.isBlank()) {
                _deepSeekAsk.value = _deepSeekAsk.value.copy(needsKey = true, loading = false)
                return@launch
            }
            val style = _deepSeekAsk.value.style
            val webSearch = _deepSeekAsk.value.webSearch
            val thinking = style == DeepSeekAskStyle.DEEP
            val createdNew = _deepSeekAsk.value.currentChatId == null
            val chatId = _deepSeekAsk.value.currentChatId ?: aiChats.createChat(q)
            var userMsgId = 0L
            _deepSeekAsk.value = _deepSeekAsk.value.copy(
                loading = true,
                error = null,
                needsKey = false,
                pane = DeepSeekAskPane.CHAT,
                currentChatId = chatId,
                chatTitle = _deepSeekAsk.value.chatTitle.ifBlank { AiChatRepository.titleFromQuestion(q) },
            )
            userMsgId = aiChats.addMessage(chatId, "user", q)
            val stored = aiChats.listMessages(chatId)
            _deepSeekAsk.value = _deepSeekAsk.value.copy(
                messages = stored.map { DeepSeekMessage(it.role, it.content) },
            )
            val result = DeepSeekClient.chat(
                apiKey = key,
                messages = AiChatRepository.apiMessages(stored),
                thinking = thinking,
                reasoningEffort = if (thinking) "max" else null,
                webSearch = webSearch,
                timeoutMs = when {
                    webSearch -> 150_000
                    thinking -> 120_000
                    else -> 45_000
                },
            )
            result.fold(
                onSuccess = { text ->
                    aiChats.addMessage(chatId, "assistant", text)
                    val after = aiChats.listMessages(chatId)
                    _deepSeekAsk.value = _deepSeekAsk.value.copy(
                        loading = false,
                        error = null,
                        messages = after.map { DeepSeekMessage(it.role, it.content) },
                        chats = aiChats.listSummaries(),
                    )
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    if (createdNew) {
                        aiChats.deleteChat(chatId)
                        _deepSeekAsk.value = _deepSeekAsk.value.copy(
                            loading = false,
                            currentChatId = null,
                            chatTitle = "",
                            messages = emptyList(),
                            error = e.message?.ifBlank { null } ?: "Не удалось обратиться к DeepSeek",
                            chats = aiChats.listSummaries(),
                        )
                    } else {
                        if (userMsgId != 0L) aiChats.deleteMessage(userMsgId)
                        val after = aiChats.listMessages(chatId)
                        _deepSeekAsk.value = _deepSeekAsk.value.copy(
                            loading = false,
                            error = e.message?.ifBlank { null } ?: "Не удалось обратиться к DeepSeek",
                            messages = after.map { DeepSeekMessage(it.role, it.content) },
                        )
                    }
                },
            )
        }
    }

    private val _deepSeekNoteAssist = MutableStateFlow(DeepSeekNoteAssistUiState())
    val deepSeekNoteAssist: StateFlow<DeepSeekNoteAssistUiState> = _deepSeekNoteAssist.asStateFlow()
    private var deepSeekNoteAssistJob: Job? = null

    fun clearDeepSeekNoteAssist() {
        deepSeekNoteAssistJob?.cancel()
        _deepSeekNoteAssist.value = DeepSeekNoteAssistUiState()
    }

    fun assistNoteText(kind: DeepSeekNoteAssistKind, source: String) {
        val text = source.trim()
        deepSeekNoteAssistJob?.cancel()
        deepSeekNoteAssistJob = viewModelScope.launch {
            val key = preferences.deepSeekApiKey.first()
            if (key.isBlank()) {
                _deepSeekNoteAssist.value = DeepSeekNoteAssistUiState(needsKey = true, kind = kind)
                return@launch
            }
            if (text.isBlank()) {
                _deepSeekNoteAssist.value = DeepSeekNoteAssistUiState(
                    kind = kind,
                    error = "Сначала введите или выделите текст заметки",
                )
                return@launch
            }
            _deepSeekNoteAssist.value = DeepSeekNoteAssistUiState(loading = true, kind = kind)
            val prompt = when (kind) {
                DeepSeekNoteAssistKind.CORRECT ->
                    "Исправь орфографию, пунктуацию и явные опечатки. Сохрани смысл, тон и абзацы. " +
                        "Верни только исправленный текст, без пояснений и кавычек.\n\nТекст:\n$text"
                DeepSeekNoteAssistKind.IMPROVE ->
                    "Предложи улучшенный вариант: яснее, аккуратнее, без воды. Сохрани смысл и факты. " +
                        "Верни только новый текст, без пояснений.\n\nТекст:\n$text"
                DeepSeekNoteAssistKind.SIMPLIFY ->
                    "Передай смысл доступным простым языком, понятным человеку без специальной подготовки. " +
                        "Сохрани факты. Верни только новый текст, без пояснений.\n\nТекст:\n$text"
            }
            val result = DeepSeekClient.chat(
                apiKey = key,
                messages = listOf(
                    DeepSeekMessage(
                        "system",
                        "Ты редактор текста. Отвечай только готовым текстом на русском, без предисловий.",
                    ),
                    DeepSeekMessage("user", prompt.take(16_000)),
                ),
                thinking = false,
            )
            result.fold(
                onSuccess = { out ->
                    _deepSeekNoteAssist.value = DeepSeekNoteAssistUiState(kind = kind, suggestion = out)
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    _deepSeekNoteAssist.value = DeepSeekNoteAssistUiState(
                        kind = kind,
                        error = e.message?.ifBlank { null } ?: "Не удалось обработать текст",
                    )
                },
            )
        }
    }

    val gigaChatAuthKey: StateFlow<String> = preferences.gigaChatAuthKey.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        "",
    )

    val gigaChatScope: StateFlow<String> = preferences.gigaChatScope.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        GigaChatClient.SCOPE_PERS,
    )

    private val _gigaChatPassage = MutableStateFlow(DeepSeekChatUiState())
    val gigaChatPassage: StateFlow<DeepSeekChatUiState> = _gigaChatPassage.asStateFlow()
    private var gigaChatPassageJob: Job? = null
    private val gigaChatPassageHistory = mutableListOf<DeepSeekMessage>()

    private val _gigaChatKeyTest = MutableStateFlow(DeepSeekKeyTestUiState())
    val gigaChatKeyTest: StateFlow<DeepSeekKeyTestUiState> = _gigaChatKeyTest.asStateFlow()

    private val _gigaChatAsk = MutableStateFlow(GigaChatAskUiState())
    val gigaChatAsk: StateFlow<GigaChatAskUiState> = _gigaChatAsk.asStateFlow()

    private var gigaChatJob: Job? = null

    private val _gigaChatVision = MutableStateFlow(DeepSeekVisionUiState())
    val gigaChatVision: StateFlow<DeepSeekVisionUiState> = _gigaChatVision.asStateFlow()
    private var gigaChatVisionJob: Job? = null

    fun setGigaChatAuthKey(key: String) {
        viewModelScope.launch {
            GigaChatClient.clearTokenCache()
            preferences.setGigaChatAuthKey(key)
            _gigaChatKeyTest.value = DeepSeekKeyTestUiState()
            if (key.isBlank() && _gigaChatAsk.value.needsKey) {
                _gigaChatAsk.value = _gigaChatAsk.value.copy(needsKey = true)
            } else if (key.isNotBlank()) {
                _gigaChatAsk.value = _gigaChatAsk.value.copy(needsKey = false)
            }
        }
    }

    fun setGigaChatScope(scope: String) {
        viewModelScope.launch {
            GigaChatClient.clearTokenCache()
            preferences.setGigaChatScope(scope)
        }
    }

    fun clearGigaChatPassage() {
        gigaChatPassageJob?.cancel()
        gigaChatPassageHistory.clear()
        _gigaChatPassage.value = DeepSeekChatUiState()
    }

    fun askGigaChatAboutPassage(
        translation: TranslationId,
        bookId: String,
        bookName: String,
        chapter: Int,
        verse: Int,
        verseText: String,
        scope: DeepSeekPassageScope,
        rangeStart: Int = verse,
        rangeEnd: Int = verse,
        fallbackChapterTexts: Map<Int, String> = emptyMap(),
    ) {
        gigaChatPassageJob?.cancel()
        gigaChatPassageHistory.clear()
        gigaChatPassageJob = viewModelScope.launch {
            val key = preferences.gigaChatAuthKey.first()
            val gigaScope = preferences.gigaChatScope.first()
            if (key.isBlank()) {
                _gigaChatPassage.value = DeepSeekChatUiState(needsKey = true)
                return@launch
            }
            _gigaChatPassage.value = DeepSeekChatUiState(loading = true)
            val built = withContext(Dispatchers.IO) {
                buildGigaChatReflectPrompt(
                    translation = translation,
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    verse = verse,
                    verseText = verseText,
                    scope = scope,
                    rangeStart = rangeStart,
                    rangeEnd = rangeEnd,
                    fallbackChapterTexts = fallbackChapterTexts,
                )
            }
            if (built == null) {
                _gigaChatPassage.value = DeepSeekChatUiState(
                    error = "Не удалось загрузить текст для этого объёма. Попробуйте стих, диапазон или главу.",
                )
                return@launch
            }
            gigaChatPassageHistory += DeepSeekMessage(
                "system",
                "Ты духовный собеседник и помощник по изучению Библии. Помогай пользователю размышлять " +
                    "над текстом Писания: не спеши с готовыми выводами, подчёркивай главную мысль, " +
                    "исторический и духовный контекст, личное применение. Отвечай по-русски, тепло и по существу. " +
                    "Опирайся только на приведённый текст; не выдумывай цитаты и факты.",
            )
            gigaChatPassageHistory += DeepSeekMessage("user", built)
            val result = GigaChatClient.chat(
                authKey = key,
                messages = gigaChatPassageHistory.toList(),
                scope = gigaScope,
                timeoutMs = gigaChatTimeoutMs(),
            )
            result.fold(
                onSuccess = { text ->
                    val localized = localizeGigaChatReply(text)
                    gigaChatPassageHistory += DeepSeekMessage("assistant", localized)
                    _gigaChatPassage.value = DeepSeekChatUiState(answer = localized)
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    _gigaChatPassage.value = DeepSeekChatUiState(
                        error = e.message?.ifBlank { null } ?: "Не удалось обратиться к GigaChat",
                    )
                },
            )
        }
    }

    fun askGigaChatPassageFollowUp(question: String) {
        val q = question.trim()
        if (q.isEmpty()) return
        gigaChatPassageJob?.cancel()
        gigaChatPassageJob = viewModelScope.launch {
            val key = preferences.gigaChatAuthKey.first()
            val gigaScope = preferences.gigaChatScope.first()
            if (key.isBlank()) {
                _gigaChatPassage.value = _gigaChatPassage.value.copy(needsKey = true, loading = false)
                return@launch
            }
            val prev = _gigaChatPassage.value.answer
            _gigaChatPassage.value = _gigaChatPassage.value.copy(loading = true, error = null, needsKey = false)
            gigaChatPassageHistory += DeepSeekMessage("user", q)
            val result = GigaChatClient.chat(
                authKey = key,
                messages = gigaChatPassageHistory.toList(),
                scope = gigaScope,
                timeoutMs = gigaChatTimeoutMs(),
            )
            result.fold(
                onSuccess = { text ->
                    val localized = localizeGigaChatReply(text)
                    gigaChatPassageHistory += DeepSeekMessage("assistant", localized)
                    val combined = if (prev.isBlank()) localized else "$prev\n\n—\n\n$localized"
                    _gigaChatPassage.value = DeepSeekChatUiState(answer = combined)
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    if (gigaChatPassageHistory.lastOrNull()?.role == "user") {
                        gigaChatPassageHistory.removeAt(gigaChatPassageHistory.lastIndex)
                    }
                    _gigaChatPassage.value = _gigaChatPassage.value.copy(
                        loading = false,
                        error = e.message?.ifBlank { null } ?: "Не удалось обратиться к GigaChat",
                    )
                },
            )
        }
    }

    fun leaveGigaChatAsk() {
        gigaChatJob?.cancel()
    }

    fun openGigaChatAsk() {
        viewModelScope.launch {
            val chats = gigaChats.listSummaries()
            _gigaChatAsk.value = _gigaChatAsk.value.copy(
                loading = false,
                error = null,
                pane = DeepSeekAskPane.LIST,
                chats = chats,
                currentChatId = null,
                chatTitle = "",
                messages = emptyList(),
            )
        }
    }

    fun startNewGigaChatAsk() {
        gigaChatJob?.cancel()
        _gigaChatAsk.value = _gigaChatAsk.value.copy(
            pane = DeepSeekAskPane.CHAT,
            currentChatId = null,
            chatTitle = "",
            messages = emptyList(),
            loading = false,
            error = null,
        )
    }

    fun openGigaChatAskChat(chatId: Long) {
        viewModelScope.launch {
            gigaChatJob?.cancel()
            localizeStoredGigaChatImages(chatId)
            val stored = gigaChats.listMessages(chatId)
            val title = gigaChats.getSummary(chatId)?.title.orEmpty()
            _gigaChatAsk.value = _gigaChatAsk.value.copy(
                pane = DeepSeekAskPane.CHAT,
                currentChatId = chatId,
                chatTitle = title,
                messages = stored.map { DeepSeekMessage(it.role, it.content) },
                loading = false,
                error = null,
            )
        }
    }

    fun showGigaChatAskList() {
        gigaChatJob?.cancel()
        viewModelScope.launch {
            _gigaChatAsk.value = _gigaChatAsk.value.copy(
                pane = DeepSeekAskPane.LIST,
                currentChatId = null,
                chatTitle = "",
                messages = emptyList(),
                loading = false,
                error = null,
                chats = gigaChats.listSummaries(),
            )
        }
    }

    fun deleteGigaChatAskChat(chatId: Long) {
        viewModelScope.launch {
            gigaChats.deleteChat(chatId)
            val chats = gigaChats.listSummaries()
            val cur = _gigaChatAsk.value
            if (cur.currentChatId == chatId) {
                _gigaChatAsk.value = cur.copy(
                    chats = chats,
                    currentChatId = null,
                    chatTitle = "",
                    messages = emptyList(),
                    pane = DeepSeekAskPane.LIST,
                    loading = false,
                )
            } else {
                _gigaChatAsk.value = cur.copy(chats = chats)
            }
        }
    }

    fun gigaChatAskPlainText(): String {
        val s = _gigaChatAsk.value
        return AiChatShare.plainText(s.chatTitle, s.messages)
    }

    fun setGigaChatAskStyle(style: DeepSeekAskStyle) {
        _gigaChatAsk.value = _gigaChatAsk.value.copy(style = style)
    }

    fun setGigaChatAskWebSearch(enabled: Boolean) {
        _gigaChatAsk.value = _gigaChatAsk.value.copy(webSearch = enabled)
    }

    private fun gigaChatApiMessages(stored: List<com.example.bible.data.db.AiChatMessageEntity>): List<DeepSeekMessage> {
        val s = _gigaChatAsk.value
        val hints = GigaChatAskModeHints.build(
            quick = s.style == DeepSeekAskStyle.QUICK,
            deep = s.style == DeepSeekAskStyle.DEEP,
            webSearch = s.webSearch,
        )
        return AiChatRepository.apiMessages(stored, hints)
    }

    private fun gigaChatTimeoutMs(): Int {
        val s = _gigaChatAsk.value
        return GigaChatAskModeHints.timeoutMs(
            quick = s.style == DeepSeekAskStyle.QUICK,
            deep = s.style == DeepSeekAskStyle.DEEP,
            webSearch = s.webSearch,
        )
    }

    fun publishGigaChatAskToMicroblog(onResult: (Result<String>) -> Unit) {
        val s = _gigaChatAsk.value
        if (s.messages.none { it.role == "user" || it.role == "assistant" }) {
            onResult(Result.failure(IllegalStateException("Сначала напишите сообщение в чате")))
            return
        }
        viewModelScope.launch {
            val post = AiChatShare.toMicroblogPost(appContext, s.chatTitle, s.messages)
            microblogRepo.save(post)
            _microblogPosts.value = microblogRepo.listPosts()
            onResult(Result.success(post.id))
        }
    }

    fun saveGigaChatImageToGallery(file: File, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(
                withContext(Dispatchers.IO) {
                    GigaChatImages.saveToGallery(appContext, file)
                },
            )
        }
    }

    private suspend fun localizeGigaChatReply(raw: String): String {
        if (!GigaChatImages.hasRemoteIds(raw)) return raw
        val key = preferences.gigaChatAuthKey.first()
        val scope = preferences.gigaChatScope.first()
        val dir = GigaChatImages.dir(appContext)
        return GigaChatImages.materialize(
            content = raw,
            download = { fileId -> GigaChatClient.downloadFile(key, fileId, scope).getOrNull() },
            dir = dir,
        )
    }

    private suspend fun rememberVisionPhotoRequest(
        repo: AiChatRepository,
        mode: DeepSeekVisionMode,
        jpegBytes: ByteArray,
        answer: String,
    ) {
        val dir = GigaChatImages.dir(appContext)
        val tag = GigaChatImages.saveJpeg(dir, jpegBytes)
        val (title, userMessage) = when (mode) {
            DeepSeekVisionMode.IDENTIFY -> "Что на фото" to GigaChatImages.identifyUserMessage(tag)
            DeepSeekVisionMode.TRANSCRIBE -> "Текст с фото" to GigaChatImages.transcribeUserMessage(tag)
        }
        val chatId = repo.createChat(title)
        repo.addMessage(chatId, "user", userMessage)
        repo.addMessage(chatId, "assistant", answer)
    }

    fun refreshGigaChatImagesInCurrentChat() {
        val chatId = _gigaChatAsk.value.currentChatId ?: return
        viewModelScope.launch {
            localizeStoredGigaChatImages(chatId)
            val stored = gigaChats.listMessages(chatId)
            if (_gigaChatAsk.value.currentChatId != chatId) return@launch
            _gigaChatAsk.value = _gigaChatAsk.value.copy(
                messages = stored.map { DeepSeekMessage(it.role, it.content) },
            )
        }
    }

    private suspend fun localizeStoredGigaChatImages(chatId: Long) {
        val stored = gigaChats.listMessages(chatId)
        for (msg in stored) {
            if (!GigaChatImages.hasRemoteIds(msg.content)) continue
            val localized = localizeGigaChatReply(msg.content)
            if (localized != msg.content) gigaChats.updateMessage(msg.id, localized)
        }
    }

    fun clearGigaChatVision() {
        gigaChatVisionJob?.cancel()
        _gigaChatVision.value = DeepSeekVisionUiState()
    }

    fun analyzeGigaChatJpeg(
        jpegBytes: ByteArray,
        mode: DeepSeekVisionMode = DeepSeekVisionMode.TRANSCRIBE,
    ) {
        gigaChatVisionJob?.cancel()
        gigaChatVisionJob = viewModelScope.launch {
            val key = preferences.gigaChatAuthKey.first()
            val scope = preferences.gigaChatScope.first()
            if (key.isBlank()) {
                _gigaChatVision.value = DeepSeekVisionUiState(needsKey = true)
                return@launch
            }
            if (jpegBytes.isEmpty()) {
                _gigaChatVision.value = DeepSeekVisionUiState(error = "Не удалось получить изображение")
                return@launch
            }
            _gigaChatVision.value = DeepSeekVisionUiState(loading = true)
            val prompt = when (mode) {
                DeepSeekVisionMode.TRANSCRIBE ->
                    "Расшифруй фото. Если есть текст (книга, страница, надпись, экран) — " +
                        "выпиши его целиком, сохраняя абзацы и переносы. Если текста мало — опиши, что видно, " +
                        "и приведи все надписи. Отвечай по-русски. Не выдумывай невидимый текст."
                DeepSeekVisionMode.IDENTIFY ->
                    "Определи, что изображено на фото. Опиши объекты, сцену, людей, предметы и обстановку. " +
                        "Если есть текст — кратко приведи его. Отвечай по-русски, конкретно. Не выдумывай детали, которых нет."
            }
            val packed = DeepSeekClient.jpegForVision(jpegBytes)
            val uploaded = GigaChatClient.uploadFile(
                authKey = key,
                bytes = packed,
                fileName = "photo.jpg",
                mime = "image/jpeg",
                scope = scope,
            )
            val fileId = uploaded.getOrElse { e ->
                if (e is CancellationException) throw e
                _gigaChatVision.value = DeepSeekVisionUiState(
                    error = e.message?.ifBlank { null } ?: "Не удалось отправить фото в GigaChat",
                )
                return@launch
            }
            val result = GigaChatClient.chat(
                authKey = key,
                messages = listOf(DeepSeekMessage("user", prompt)),
                scope = scope,
                attachmentIds = listOf(fileId),
            )
            GigaChatClient.deleteFile(key, fileId, scope)
            result.fold(
                onSuccess = { text ->
                    val answer = localizeGigaChatReply(text)
                    _gigaChatVision.value = DeepSeekVisionUiState(answer = answer)
                    rememberVisionPhotoRequest(gigaChats, mode, packed, answer)
                    _gigaChatAsk.value = _gigaChatAsk.value.copy(chats = gigaChats.listSummaries())
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    _gigaChatVision.value = DeepSeekVisionUiState(
                        error = e.message?.ifBlank { null } ?: "Не удалось разобрать изображение",
                    )
                },
            )
        }
    }

    fun askGigaChatVoice(audioPath: String) {
        val file = java.io.File(audioPath)
        if (!file.exists() || file.length() < 1) return
        gigaChatJob?.cancel()
        gigaChatJob = viewModelScope.launch {
            val key = preferences.gigaChatAuthKey.first()
            val scope = preferences.gigaChatScope.first()
            if (key.isBlank()) {
                file.delete()
                _gigaChatAsk.value = _gigaChatAsk.value.copy(needsKey = true, loading = false)
                return@launch
            }
            val shown = "Голосовой вопрос"
            val createdNew = _gigaChatAsk.value.currentChatId == null
            val chatId = _gigaChatAsk.value.currentChatId ?: gigaChats.createChat(shown)
            _gigaChatAsk.value = _gigaChatAsk.value.copy(
                loading = true,
                error = null,
                needsKey = false,
                pane = DeepSeekAskPane.CHAT,
                currentChatId = chatId,
                chatTitle = _gigaChatAsk.value.chatTitle.ifBlank { AiChatRepository.titleFromQuestion(shown) },
            )
            val userMsgId = gigaChats.addMessage(chatId, "user", shown)
            _gigaChatAsk.value = _gigaChatAsk.value.copy(
                messages = gigaChats.listMessages(chatId).map { DeepSeekMessage(it.role, it.content) },
            )
            val bytes = runCatching { file.readBytes() }.getOrElse {
                file.delete()
                if (createdNew) gigaChats.deleteChat(chatId)
                else gigaChats.deleteMessage(userMsgId)
                _gigaChatAsk.value = _gigaChatAsk.value.copy(
                    loading = false,
                    currentChatId = if (createdNew) null else chatId,
                    error = "Не удалось прочитать запись",
                    messages = if (createdNew) emptyList() else gigaChats.listMessages(chatId)
                        .map { DeepSeekMessage(it.role, it.content) },
                    chats = gigaChats.listSummaries(),
                )
                return@launch
            }
            file.delete()
            val uploaded = GigaChatClient.uploadFile(
                authKey = key,
                bytes = bytes,
                fileName = "voice.m4a",
                mime = "audio/x-m4a",
                scope = scope,
            )
            val fileId = uploaded.getOrElse { e ->
                if (e is CancellationException) throw e
                if (createdNew) gigaChats.deleteChat(chatId)
                else gigaChats.deleteMessage(userMsgId)
                _gigaChatAsk.value = _gigaChatAsk.value.copy(
                    loading = false,
                    currentChatId = if (createdNew) null else chatId,
                    error = e.message?.ifBlank { null } ?: "Не удалось отправить голос в GigaChat",
                    messages = if (createdNew) emptyList() else gigaChats.listMessages(chatId)
                        .map { DeepSeekMessage(it.role, it.content) },
                    chats = gigaChats.listSummaries(),
                )
                return@launch
            }
            val transcriptRaw = GigaChatClient.chat(
                authKey = key,
                messages = listOf(
                    DeepSeekMessage(
                        "user",
                        "Расшифруй голосовое сообщение пользователя дословно. " +
                            "Ответь только текстом, который он произнёс: без кавычек, без пояснений " +
                            "и без ответа на вопрос.",
                    ),
                ),
                scope = scope,
                attachmentIds = listOf(fileId),
            )
            val transcript = transcriptRaw.getOrNull()
                ?.let { GigaChatImages.stripForSpeech(it) }
                ?.trim()
                ?.takeIf { candidate ->
                    candidate.isNotBlank() &&
                        candidate.length <= 2_000 &&
                        !GigaChatImages.hasRemoteIds(candidate) &&
                        !candidate.contains("<img", ignoreCase = true) &&
                        !candidate.startsWith("Запускаю", ignoreCase = true)
                }
            if (transcript != null) {
                gigaChats.updateMessage(userMsgId, transcript)
                val title = AiChatRepository.titleFromQuestion(transcript)
                if (_gigaChatAsk.value.chatTitle.isBlank() ||
                    _gigaChatAsk.value.chatTitle == AiChatRepository.titleFromQuestion(shown)
                ) {
                    gigaChats.renameChat(chatId, title)
                    _gigaChatAsk.value = _gigaChatAsk.value.copy(chatTitle = title)
                }
                _gigaChatAsk.value = _gigaChatAsk.value.copy(
                    messages = gigaChats.listMessages(chatId).map { DeepSeekMessage(it.role, it.content) },
                )
            }
            val stored = gigaChats.listMessages(chatId)
            val result = if (transcript != null) {
                GigaChatClient.deleteFile(key, fileId, scope)
                GigaChatClient.chat(
                    authKey = key,
                    messages = gigaChatApiMessages(stored),
                    scope = scope,
                    timeoutMs = gigaChatTimeoutMs(),
                )
            } else {
                val prompt = DeepSeekMessage(
                    "user",
                    "Это голосовой вопрос пользователя. Расшифруй запись и ответь сам как ассистент GigaChat. " +
                        "Не отсылайте к системному ассистенту телефона. Отвечай по-русски по существу.",
                )
                val apiMessages = gigaChatApiMessages(stored.dropLast(1)) + prompt
                val answer = GigaChatClient.chat(
                    authKey = key,
                    messages = apiMessages,
                    scope = scope,
                    attachmentIds = listOf(fileId),
                    timeoutMs = gigaChatTimeoutMs(),
                )
                GigaChatClient.deleteFile(key, fileId, scope)
                answer
            }
            result.fold(
                onSuccess = { text ->
                    val localized = localizeGigaChatReply(text)
                    gigaChats.addMessage(chatId, "assistant", localized)
                    val after = gigaChats.listMessages(chatId)
                    _gigaChatAsk.value = _gigaChatAsk.value.copy(
                        loading = false,
                        error = null,
                        messages = after.map { DeepSeekMessage(it.role, it.content) },
                        chats = gigaChats.listSummaries(),
                    )
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    if (createdNew) {
                        gigaChats.deleteChat(chatId)
                        _gigaChatAsk.value = _gigaChatAsk.value.copy(
                            loading = false,
                            currentChatId = null,
                            chatTitle = "",
                            messages = emptyList(),
                            error = e.message?.ifBlank { null } ?: "Не удалось обратиться к GigaChat",
                            chats = gigaChats.listSummaries(),
                        )
                    } else {
                        gigaChats.deleteMessage(userMsgId)
                        val after = gigaChats.listMessages(chatId)
                        _gigaChatAsk.value = _gigaChatAsk.value.copy(
                            loading = false,
                            error = e.message?.ifBlank { null } ?: "Не удалось обратиться к GigaChat",
                            messages = after.map { DeepSeekMessage(it.role, it.content) },
                        )
                    }
                },
            )
        }
    }

    fun askGigaChatQuestion(question: String) {
        val q = question.trim()
        if (q.isEmpty()) return
        gigaChatJob?.cancel()
        gigaChatJob = viewModelScope.launch {
            val key = preferences.gigaChatAuthKey.first()
            val scope = preferences.gigaChatScope.first()
            if (key.isBlank()) {
                _gigaChatAsk.value = _gigaChatAsk.value.copy(needsKey = true, loading = false)
                return@launch
            }
            val createdNew = _gigaChatAsk.value.currentChatId == null
            val chatId = _gigaChatAsk.value.currentChatId ?: gigaChats.createChat(q)
            var userMsgId = 0L
            _gigaChatAsk.value = _gigaChatAsk.value.copy(
                loading = true,
                error = null,
                needsKey = false,
                pane = DeepSeekAskPane.CHAT,
                currentChatId = chatId,
                chatTitle = _gigaChatAsk.value.chatTitle.ifBlank { AiChatRepository.titleFromQuestion(q) },
            )
            userMsgId = gigaChats.addMessage(chatId, "user", q)
            val stored = gigaChats.listMessages(chatId)
            _gigaChatAsk.value = _gigaChatAsk.value.copy(
                messages = stored.map { DeepSeekMessage(it.role, it.content) },
            )
            val result = GigaChatClient.chat(
                authKey = key,
                messages = gigaChatApiMessages(stored),
                scope = scope,
                timeoutMs = gigaChatTimeoutMs(),
            )
            result.fold(
                onSuccess = { text ->
                    val localized = localizeGigaChatReply(text)
                    gigaChats.addMessage(chatId, "assistant", localized)
                    val after = gigaChats.listMessages(chatId)
                    _gigaChatAsk.value = _gigaChatAsk.value.copy(
                        loading = false,
                        error = null,
                        messages = after.map { DeepSeekMessage(it.role, it.content) },
                        chats = gigaChats.listSummaries(),
                    )
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    if (createdNew) {
                        gigaChats.deleteChat(chatId)
                        _gigaChatAsk.value = _gigaChatAsk.value.copy(
                            loading = false,
                            currentChatId = null,
                            chatTitle = "",
                            messages = emptyList(),
                            error = e.message?.ifBlank { null } ?: "Не удалось обратиться к GigaChat",
                            chats = gigaChats.listSummaries(),
                        )
                    } else {
                        if (userMsgId != 0L) gigaChats.deleteMessage(userMsgId)
                        val after = gigaChats.listMessages(chatId)
                        _gigaChatAsk.value = _gigaChatAsk.value.copy(
                            loading = false,
                            error = e.message?.ifBlank { null } ?: "Не удалось обратиться к GigaChat",
                            messages = after.map { DeepSeekMessage(it.role, it.content) },
                        )
                    }
                },
            )
        }
    }

    fun testGigaChatKey(keyOverride: String? = null) {
        viewModelScope.launch {
            val key = keyOverride?.trim().orEmpty().ifBlank { preferences.gigaChatAuthKey.first() }
            val scope = preferences.gigaChatScope.first()
            if (key.isBlank()) {
                _gigaChatKeyTest.value = DeepSeekKeyTestUiState(message = "Введите ключ авторизации")
                return@launch
            }
            preferences.setGigaChatAuthKey(key)
            GigaChatClient.clearTokenCache()
            _gigaChatKeyTest.value = DeepSeekKeyTestUiState(loading = true)
            val result = GigaChatClient.testKey(key, scope)
            result.fold(
                onSuccess = { msg ->
                    _gigaChatKeyTest.value = DeepSeekKeyTestUiState(ok = true, message = msg)
                    _gigaChatAsk.value = _gigaChatAsk.value.copy(needsKey = false)
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    _gigaChatKeyTest.value = DeepSeekKeyTestUiState(
                        message = e.message?.ifBlank { null } ?: "Проверка не удалась",
                    )
                },
            )
        }
    }

    fun testDeepSeekKey(keyOverride: String? = null) {
        viewModelScope.launch {
            val key = keyOverride?.trim().orEmpty().ifBlank { preferences.deepSeekApiKey.first() }
            if (key.isBlank()) {
                _deepSeekKeyTest.value = DeepSeekKeyTestUiState(message = "Введите API-ключ")
                return@launch
            }
            _deepSeekKeyTest.value = DeepSeekKeyTestUiState(loading = true)
            val result = DeepSeekClient.testKey(key)
            result.fold(
                onSuccess = {
                    _deepSeekKeyTest.value = DeepSeekKeyTestUiState(ok = true, message = "Ключ работает")
                },
                onFailure = { e ->
                    if (e is CancellationException) throw e
                    _deepSeekKeyTest.value = DeepSeekKeyTestUiState(
                        message = e.message?.ifBlank { null } ?: "Проверка не удалась",
                    )
                },
            )
        }
    }

    val readingHistory: StateFlow<List<HistoryEntry>> = preferences.readingHistory.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val readingTrace: StateFlow<List<ReadingTraceEntry>> = preferences.readingTrace.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val verseCopyStats: StateFlow<List<BibleReadingStats.VerseCopyStat>> = preferences.verseCopyStats.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    fun recordVerseCopies(
        translation: String,
        bookId: String,
        bookName: String,
        chapter: Int,
        verses: Collection<Int>,
    ) {
        viewModelScope.launch {
            preferences.recordVerseCopies(translation, bookId, bookName, chapter, verses)
        }
    }

    val sectionUsage: StateFlow<Map<String, Pair<Int, Long>>> = preferences.sectionUsage.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyMap(),
    )

    val usageEvents: StateFlow<List<AppUsageEvents.Event>> = preferences.usageEvents.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    fun recordSectionOpen(id: String) {
        viewModelScope.launch { preferences.recordSectionOpen(id) }
    }

    fun recordUsageEvent(type: String, sectionId: String, detail: String = "") {
        viewModelScope.launch { preferences.recordUsageEvent(type, sectionId, detail) }
    }

    /** Открытие, прослушивание, скачивание или удаление конкретного файла. */
    fun recordFileActivity(type: String, sectionId: String, kind: String, name: String) {
        val title = name.trim()
        if (title.isEmpty() || sectionId.isBlank() || type.isBlank()) return
        viewModelScope.launch {
            preferences.recordUsageEvent(type, sectionId, AppUsageEvents.namedDetail(kind, title))
        }
    }

    private suspend fun rememberLibraryEvent(type: String, sectionId: String, kind: String, name: String) {
        val title = name.trim()
        if (title.isEmpty()) return
        preferences.recordUsageEvent(type, sectionId, AppUsageEvents.namedDetail(kind, title))
    }

    val quranReadingHistory: StateFlow<List<QuranReadingHistoryEntry>> = preferences.quranReadingHistory.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val quranReadingTrace: StateFlow<List<QuranReadingTraceEntry>> = preferences.quranReadingTrace.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    private val quranDwellMutex = Mutex()
    private var quranDwellSurah: Int = 0
    private var quranDwellSurahName: String = ""
    private var quranDwellAyah: Int = 0
    private var quranDwellStartMs: Long = 0L

    fun beginQuranReadingSession(surahNumber: Int, surahNameRu: String, initialAyah: Int) {
        viewModelScope.launch {
            quranDwellMutex.withLock {
                commitQuranDwellSegmentLocked()
                val ayah = initialAyah.coerceAtLeast(1)
                quranDwellSurah = surahNumber
                quranDwellSurahName = surahNameRu
                quranDwellAyah = ayah
                quranDwellStartMs = System.currentTimeMillis()
                val now = System.currentTimeMillis()
                preferences.addQuranHistoryEntry(
                    QuranReadingHistoryEntry(
                        surahNumber = surahNumber,
                        surahNameRu = surahNameRu,
                        ayahNumber = ayah,
                        timestamp = now,
                    ),
                )
                preferences.appendQuranReadingTrace(
                    QuranReadingTraceEntry(
                        timestamp = now,
                        surahNumber = surahNumber,
                        surahNameRu = surahNameRu,
                        ayahNumber = ayah,
                    ),
                )
            }
        }
    }

    fun onQuranVisibleAyah(surahNumber: Int, surahNameRu: String, ayah: Int) {
        viewModelScope.launch {
            quranDwellMutex.withLock {
                val a = ayah.coerceAtLeast(1)
                if (surahNumber != quranDwellSurah) {
                    commitQuranDwellSegmentLocked()
                    quranDwellSurah = surahNumber
                    quranDwellSurahName = surahNameRu
                    quranDwellAyah = a
                    quranDwellStartMs = System.currentTimeMillis()
                    val now = System.currentTimeMillis()
                    preferences.addQuranHistoryEntry(
                        QuranReadingHistoryEntry(
                            surahNumber = surahNumber,
                            surahNameRu = surahNameRu,
                            ayahNumber = a,
                            timestamp = now,
                        ),
                    )
                    preferences.appendQuranReadingTrace(
                        QuranReadingTraceEntry(
                            timestamp = now,
                            surahNumber = surahNumber,
                            surahNameRu = surahNameRu,
                            ayahNumber = a,
                        ),
                    )
                    return@withLock
                }
                if (a != quranDwellAyah) {
                    commitQuranDwellSegmentLocked()
                    quranDwellAyah = a
                    quranDwellStartMs = System.currentTimeMillis()
                    val now = System.currentTimeMillis()
                    preferences.addQuranHistoryEntry(
                        QuranReadingHistoryEntry(
                            surahNumber = surahNumber,
                            surahNameRu = surahNameRu,
                            ayahNumber = a,
                            timestamp = now,
                        ),
                    )
                    preferences.appendQuranReadingTrace(
                        QuranReadingTraceEntry(
                            timestamp = now,
                            surahNumber = surahNumber,
                            surahNameRu = surahNameRu,
                            ayahNumber = a,
                        ),
                    )
                }
            }
        }
    }

    fun flushQuranReadingDwell() {
        viewModelScope.launch {
            quranDwellMutex.withLock {
                commitQuranDwellSegmentLocked()
                quranDwellSurah = 0
                quranDwellSurahName = ""
                quranDwellAyah = 0
            }
        }
    }

    fun clearQuranReadingHistory() {
        viewModelScope.launch {
            preferences.clearQuranReadingHistory()
        }
    }

    private suspend fun commitQuranDwellSegmentLocked() {
        if (quranDwellSurah <= 0 || quranDwellAyah <= 0) return
        val elapsed = System.currentTimeMillis() - quranDwellStartMs
        val sec = if (elapsed >= 3_000L) {
            (elapsed / 1000L).toInt().coerceIn(1, 900)
        } else {
            0
        }
        if (sec > 0) {
            preferences.mergeQuranReadingAnalytics(
                surahNumber = quranDwellSurah,
                ayahNumber = quranDwellAyah,
                dwellDeltaSeconds = sec,
            )
            preferences.appendQuranReadingTrace(
                QuranReadingTraceEntry(
                    timestamp = System.currentTimeMillis(),
                    surahNumber = quranDwellSurah,
                    surahNameRu = quranDwellSurahName,
                    ayahNumber = quranDwellAyah,
                    dwellSeconds = sec,
                ),
            )
        }
        quranDwellStartMs = System.currentTimeMillis()
    }

    fun addHistoryEntry(
        translation: TranslationId,
        bookId: String,
        bookName: String,
        chapter: Int,
        verse: Int = 0,
    ) {
        viewModelScope.launch {
            preferences.addHistoryEntry(
                HistoryEntry(
                    translation = translation.code,
                    bookId = bookId,
                    bookName = bookName,
                    chapter = chapter,
                    verse = verse,
                    timestamp = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            preferences.clearHistory()
        }
    }

    private var listenVisitKey: String = ""
    private val listenVisitVerses = LinkedHashSet<Int>()
    private var listenVisitAlready: Set<Int> = emptySet()

    private val readingDwellMutex = Mutex()
    private var dwellTransCode: String = ""
    private var dwellBookId: String = ""
    private var dwellBookName: String = ""
    private var dwellChapter: Int = 0
    private var dwellVerse: Int = 0
    private var dwellSegmentStartMs: Long = 0L
    private val dwellPendingTools = mutableSetOf<String>()

    fun beginReadingDwellSession(
        translation: TranslationId,
        bookId: String,
        bookName: String,
        chapter: Int,
        initialVerse: Int,
    ) {
        viewModelScope.launch {
            readingDwellMutex.withLock {
                commitReadingDwellSegmentLocked()
                dwellTransCode = translation.code
                dwellBookId = bookId
                dwellBookName = bookName
                dwellChapter = chapter
                dwellVerse = initialVerse.coerceAtLeast(1)
                dwellSegmentStartMs = System.currentTimeMillis()
                val iv = initialVerse.coerceAtLeast(1)
                preferences.markVerseRead(translation.code, bookId, chapter, iv)
                preferences.appendReadingTrace(
                    ReadingTraceEntry(
                        timestamp = System.currentTimeMillis(),
                        translation = translation.code,
                        bookId = bookId,
                        bookName = bookName,
                        chapter = chapter,
                        verse = iv,
                        dwellSeconds = 0,
                        tools = "",
                    ),
                )
            }
        }
    }

    fun onReadingVisibleVerse(
        translation: TranslationId,
        bookId: String,
        bookName: String,
        chapter: Int,
        verse: Int,
    ) {
        viewModelScope.launch {
            readingDwellMutex.withLock {
                val v = verse.coerceAtLeast(1)
                if (bookId != dwellBookId || chapter != dwellChapter || translation.code != dwellTransCode) {
                    commitReadingDwellSegmentLocked()
                    dwellTransCode = translation.code
                    dwellBookId = bookId
                    dwellBookName = bookName
                    dwellChapter = chapter
                    dwellVerse = v
                    dwellSegmentStartMs = System.currentTimeMillis()
                    preferences.markVerseRead(translation.code, bookId, chapter, v)
                    preferences.appendReadingTrace(
                        ReadingTraceEntry(
                            timestamp = System.currentTimeMillis(),
                            translation = translation.code,
                            bookId = bookId,
                            bookName = bookName,
                            chapter = chapter,
                            verse = v,
                            dwellSeconds = 0,
                            tools = "",
                        ),
                    )
                    return@withLock
                }
                if (v != dwellVerse) {
                    commitReadingDwellSegmentLocked()
                    dwellVerse = v
                    dwellSegmentStartMs = System.currentTimeMillis()
                    preferences.markVerseRead(dwellTransCode, dwellBookId, dwellChapter, v)
                    preferences.appendReadingTrace(
                        ReadingTraceEntry(
                            timestamp = System.currentTimeMillis(),
                            translation = dwellTransCode,
                            bookId = dwellBookId,
                            bookName = dwellBookName,
                            chapter = dwellChapter,
                            verse = v,
                            dwellSeconds = 0,
                            tools = "",
                        ),
                    )
                }
            }
        }
    }

    fun recordReadingToolUse(label: String) {
        val x = label.trim()
        if (x.isEmpty()) return
        viewModelScope.launch {
            readingDwellMutex.withLock {
                dwellPendingTools.add(x)
            }
        }
    }

    fun flushReadingDwell() {
        viewModelScope.launch {
            readingDwellMutex.withLock {
                commitReadingDwellSegmentLocked()
            }
        }
    }

    private suspend fun commitReadingDwellSegmentLocked() {
        if (dwellBookId.isEmpty() || dwellVerse <= 0 || dwellTransCode.isEmpty()) return
        val elapsed = System.currentTimeMillis() - dwellSegmentStartMs
        val sec = if (elapsed >= 3_000L) {
            (elapsed / 1000L).toInt().coerceIn(1, 900)
        } else {
            0
        }
        val tools = dwellPendingTools.toList()
        dwellPendingTools.clear()
        if (sec > 0 || tools.isNotEmpty()) {
            preferences.mergeReadingAnalytics(
                translation = dwellTransCode,
                bookId = dwellBookId,
                chapter = dwellChapter,
                verse = dwellVerse,
                dwellDeltaSeconds = sec,
                tools = tools,
            )
            preferences.appendReadingTrace(
                ReadingTraceEntry(
                    timestamp = System.currentTimeMillis(),
                    translation = dwellTransCode,
                    bookId = dwellBookId,
                    bookName = dwellBookName,
                    chapter = dwellChapter,
                    verse = dwellVerse,
                    dwellSeconds = sec,
                    tools = tools.joinToString("|"),
                ),
            )
        }
        dwellSegmentStartMs = System.currentTimeMillis()
    }

    val userNotes: StateFlow<List<UserNote>> = preferences.userNotes.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val noteCustomKinds: StateFlow<List<String>> = preferences.noteCustomKinds.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    fun addNoteCustomKind(label: String) {
        viewModelScope.launch {
            preferences.addNoteCustomKind(label)
        }
    }

    fun saveNote(note: UserNote) {
        viewModelScope.launch {
            preferences.saveNote(note)
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            preferences.deleteNote(noteId)
        }
    }

    /**
     * Создаёт заметку, привязанную к стиху, сохраняет и вызывает [onCreated] с id (для навигации на экран редактора).
     */
    fun createNoteForVerse(
        ref: VerseRef,
        bookName: String,
        verseText: String,
        kind: UserNoteKind = UserNoteKind.NOTE,
        onCreated: (String) -> Unit,
    ) {
        val placeTitle = BibleCanon.byId(ref.bookId)?.abbrRu?.trim()?.takeIf { it.isNotEmpty() }
            ?: bookName.trim()
        val note = UserNote(
            title = "$placeTitle ${ref.chapter}:${ref.verse}",
            verseTranslationCode = ref.translation.code,
            verseBookId = ref.bookId,
            verseChapter = ref.chapter,
            verseVerse = ref.verse,
            verseBookName = bookName,
            verseTextSnapshot = verseText.trim().ifEmpty { null },
            kind = kind,
        )
        viewModelScope.launch {
            preferences.saveNote(note)
            onCreated(note.id)
        }
    }

    val userSongs: StateFlow<List<SongItem>> = preferences.userSongs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    fun saveSong(song: SongItem) {
        viewModelScope.launch {
            preferences.saveSong(song)
        }
    }

    fun deleteSong(songId: String) {
        viewModelScope.launch {
            val title = userSongs.value.firstOrNull { it.id == songId }?.title ?: "Песня"
            preferences.deleteSong(songId)
            rememberLibraryEvent(AppUsageEvents.TYPE_DELETE, "songs", "song", title)
        }
    }

    val songTags: StateFlow<Set<String>> = preferences.songTags.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    fun addSongTag(tag: String) {
        viewModelScope.launch { preferences.addSongTag(tag) }
    }

    fun removeSongTag(tag: String) {
        viewModelScope.launch { preferences.removeSongTag(tag) }
    }

    val userSongPlaylists: StateFlow<List<UserSongPlaylist>> = preferences.userSongPlaylists.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    fun createUserSongPlaylist(
        name: String,
        temporary: Boolean,
        initialRefs: List<String> = emptyList(),
        lookId: String = PlaylistLook.INK.id,
    ) {
        val n = name.trim()
        if (n.isEmpty()) return
        viewModelScope.launch {
            preferences.saveUserSongPlaylist(
                UserSongPlaylist(
                    name = n,
                    temporary = temporary,
                    songRefs = initialRefs,
                    lookId = lookId,
                ),
            )
        }
    }

    fun renameUserSongPlaylist(playlistId: String, newName: String) {
        val n = newName.trim()
        if (n.isEmpty()) return
        viewModelScope.launch {
            preferences.patchUserSongPlaylist(playlistId) { it.copy(name = n) }
        }
    }

    fun setUserSongPlaylistTemporary(playlistId: String, temporary: Boolean) {
        viewModelScope.launch {
            preferences.patchUserSongPlaylist(playlistId) { it.copy(temporary = temporary) }
        }
    }

    fun updateUserSongPlaylistLook(playlistId: String, lookId: String) {
        viewModelScope.launch {
            preferences.patchUserSongPlaylist(playlistId) { it.copy(lookId = lookId) }
        }
    }

    fun updateUserSongPlaylistSubtitle(playlistId: String, subtitle: String) {
        viewModelScope.launch {
            preferences.patchUserSongPlaylist(playlistId) { it.copy(subtitle = subtitle.trim()) }
        }
    }

    fun updateUserSongPlaylistSort(playlistId: String, sort: SongListSort) {
        viewModelScope.launch {
            preferences.patchUserSongPlaylist(playlistId) { it.copy(sort = sort) }
        }
    }

    fun addSongsToUserSongPlaylist(playlistId: String, refs: List<String>) {
        if (refs.isEmpty()) return
        viewModelScope.launch {
            preferences.patchUserSongPlaylist(playlistId) { pl ->
                val toAdd = refs.filter { it !in pl.songRefs }
                if (toAdd.isEmpty()) pl else pl.copy(songRefs = pl.songRefs + toAdd)
            }
        }
    }

    fun removeSongFromUserSongPlaylist(playlistId: String, ref: String) {
        viewModelScope.launch {
            preferences.patchUserSongPlaylist(playlistId) { it.copy(songRefs = it.songRefs.filter { r -> r != ref }) }
        }
    }

    fun setUserSongPlaylistOrder(playlistId: String, orderedRefs: List<String>) {
        viewModelScope.launch {
            preferences.patchUserSongPlaylist(playlistId) { it.copy(songRefs = orderedRefs, sort = SongListSort.MANUAL) }
        }
    }

    fun deleteUserSongPlaylist(id: String) {
        viewModelScope.launch { preferences.deleteUserSongPlaylist(id) }
    }

    val pvHymnOverlays: StateFlow<List<PvHymnOverlay>> = preferences.pvHymnOverlays.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    fun savePvHymnOverlay(overlay: PvHymnOverlay) {
        viewModelScope.launch { preferences.savePvHymnOverlay(overlay) }
    }

    fun deletePvHymnOverlay(id: String) {
        viewModelScope.launch { preferences.deletePvHymnOverlay(id) }
    }

    private val bibleImageLibrary = BibleImageLibrary(appContext)

    val bibleUserImages: StateFlow<List<BibleUserImage>> = preferences.userBibleImages.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    private val _commonsSearchLoading = MutableStateFlow(false)
    val commonsSearchLoading: StateFlow<Boolean> = _commonsSearchLoading.asStateFlow()

    private val _commonsSearchResults = MutableStateFlow<List<CommonsSearchResult>>(emptyList())
    val commonsSearchResults: StateFlow<List<CommonsSearchResult>> = _commonsSearchResults.asStateFlow()

    /** Последний завершённый запрос поиска картинок (для пустого стейта, не до нажатия «Искать»). */
    private val _commonsSearchLastQuery = MutableStateFlow("")
    val commonsSearchLastQuery: StateFlow<String> = _commonsSearchLastQuery.asStateFlow()

    fun clearCommonsSearch() {
        _commonsSearchResults.value = emptyList()
        _commonsSearchLastQuery.value = ""
    }

    fun searchCommonsImages(query: String) {
        val q = query.trim()
        if (q.isEmpty()) {
            _commonsSearchResults.value = emptyList()
            _commonsSearchLastQuery.value = ""
            return
        }
        viewModelScope.launch {
            _commonsSearchLoading.value = true
            try {
                _commonsSearchResults.value = WebImageSearch.searchCombined(q, limit = 72)
            } catch (_: Exception) {
                _commonsSearchResults.value = emptyList()
            } finally {
                _commonsSearchLoading.value = false
                _commonsSearchLastQuery.value = q
            }
        }
    }

    fun importBibleImageFromUri(
        uri: Uri,
        title: String,
        tags: List<String>,
        source: String,
        sourceUrl: String? = null,
        onDone: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                bibleImageLibrary.importFromUri(uri)
            }
            result.fold(
                onSuccess = { fileName ->
                    val normTags = tags.map { it.trim() }.filter { it.isNotEmpty() }
                    val savedTitle = title.trim().ifBlank { "Без названия" }
                    preferences.saveBibleImage(
                        BibleUserImage(
                            title = savedTitle,
                            tags = normTags,
                            fileName = fileName,
                            source = source,
                            sourceUrl = sourceUrl,
                        ),
                    )
                    rememberLibraryEvent(AppUsageEvents.TYPE_DOWNLOAD, "downloads", "image", savedTitle)
                    onDone(null)
                },
                onFailure = { e -> onDone(e.message ?: "Ошибка импорта") },
            )
        }
    }

    fun importBibleImageFromRemoteUrl(
        fullUrl: String,
        title: String,
        tags: List<String>,
        sourceUrl: String,
        /** commons, web_google, web_yandex и т.п. */
        imageSource: String = "commons",
        onDone: (String?) -> Unit,
    ) {
        if (SafeImagePolicy.isBlockedRemoteImport(fullUrl, title, sourceUrl)) {
            onDone("Такой контент не сохраняется по правилам безопасности")
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                bibleImageLibrary.downloadFromUrl(fullUrl)
            }
            result.fold(
                onSuccess = { fileName ->
                    val normTags = tags.map { it.trim() }.filter { it.isNotEmpty() }
                    val savedTitle = title.trim().ifBlank { "Без названия" }
                    preferences.saveBibleImage(
                        BibleUserImage(
                            title = savedTitle,
                            tags = normTags,
                            fileName = fileName,
                            source = imageSource,
                            sourceUrl = sourceUrl,
                        ),
                    )
                    rememberLibraryEvent(AppUsageEvents.TYPE_DOWNLOAD, "downloads", "image", savedTitle)
                    onDone(null)
                },
                onFailure = { e -> onDone(e.message ?: "Ошибка загрузки") },
            )
        }
    }

    fun updateBibleImage(image: BibleUserImage) {
        viewModelScope.launch {
            preferences.saveBibleImage(image)
        }
    }

    fun deleteBibleImage(image: BibleUserImage) {
        viewModelScope.launch {
            bibleImageLibrary.deleteStoredFile(image.fileName)
            preferences.deleteBibleImage(image.id)
            rememberLibraryEvent(AppUsageEvents.TYPE_DELETE, "media_pictures", "image", image.title)
        }
    }

    private val bibleVideoLibrary = BibleVideoLibrary(appContext)
    private val bibleAudioLibrary = BibleAudioLibrary(appContext)

    private val publicDownloadImportMutex = Mutex()

    val bibleUserVideos: StateFlow<List<BibleUserVideo>> = preferences.userBibleVideos.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val userVideoThoughts: StateFlow<Map<String, List<VideoThought>>> = preferences.userVideoThoughts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyMap(),
    )

    fun saveVideoThought(videoId: String, thought: VideoThought) {
        viewModelScope.launch { preferences.saveVideoThought(videoId, thought) }
    }

    fun deleteVideoThought(videoId: String, thoughtId: String) {
        viewModelScope.launch { preferences.deleteVideoThought(videoId, thoughtId) }
    }

    val dailyJournalEntries: StateFlow<List<DailyJournalEntry>> =
        preferences.dailyJournalEntries.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList(),
        )

    fun saveDailyJournalEntry(entry: DailyJournalEntry) {
        viewModelScope.launch { preferences.saveDailyJournalEntry(entry) }
    }

    fun deleteDailyJournalEntry(id: String) {
        viewModelScope.launch { preferences.deleteDailyJournalEntry(id) }
    }

    private val _passagePickerBookId = MutableStateFlow<String?>(null)
    val passagePickerBookId: StateFlow<String?> = _passagePickerBookId.asStateFlow()
    private val _passagePickerChapter = MutableStateFlow(0)
    val passagePickerChapter: StateFlow<Int> = _passagePickerChapter.asStateFlow()
    private val _passagePickerHighlightBookId = MutableStateFlow<String?>(null)
    val passagePickerHighlightBookId: StateFlow<String?> = _passagePickerHighlightBookId.asStateFlow()

    private fun passagePickerState(): PassagePickerNavState = PassagePickerNavState(
        bookId = _passagePickerBookId.value,
        chapter = _passagePickerChapter.value,
        highlightBookId = _passagePickerHighlightBookId.value,
    )

    private fun applyPassagePicker(state: PassagePickerNavState) {
        _passagePickerBookId.value = state.bookId
        _passagePickerChapter.value = state.chapter
        _passagePickerHighlightBookId.value = state.highlightBookId
    }

    fun passagePickerSelectBook(bookId: String) {
        applyPassagePicker(passagePickerState().selectBook(bookId))
    }

    fun passagePickerSelectChapter(chapter: Int) {
        applyPassagePicker(passagePickerState().selectChapter(chapter))
    }

    fun passagePickerGoTo(bookId: String, chapter: Int) {
        applyPassagePicker(passagePickerState().goTo(bookId, chapter))
    }

    fun passagePickerBack(): Boolean {
        val (next, handled) = passagePickerState().back()
        if (handled) applyPassagePicker(next)
        return handled
    }

    fun passagePickerReset() {
        applyPassagePicker(passagePickerState().reset())
    }

    fun clearPassagePickerHighlight() {
        applyPassagePicker(passagePickerState().clearHighlight())
    }

    suspend fun verseNumbersForPicker(bookId: String, chapter: Int, translation: TranslationId): List<Int> =
        withContext(Dispatchers.IO) {
            try {
                val fromDb = repository.loadChapter(translation, bookId, chapter)
                    ?.verses
                    ?.map { it.number }
                    ?.filter { it > 0 }
                    ?.distinct()
                    ?.sorted()
                    .orEmpty()
                if (fromDb.isNotEmpty()) return@withContext fromDb
                val max = repository.maxVerseInChapter(translation, bookId, chapter) ?: 0
                if (max > 0) return@withContext (1..max).toList()
                if (translation.onlineCode != null) {
                    fetchOnlineVerses(translation, bookId, chapter)
                        .map { it.number }
                        .filter { it > 0 }
                        .distinct()
                        .sorted()
                } else {
                    emptyList()
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

    /** Количество стихов по главам книги для сетки выбора главы. */
    suspend fun chapterVerseCounts(bookId: String, translation: TranslationId): Map<Int, Int> =
        withContext(Dispatchers.IO) {
            try {
                repository.verseCountsByChapter(translation, bookId)
            } catch (_: Exception) {
                emptyMap()
            }
        }

    fun maxVersesInChapter(bookId: String, chapter: Int, translation: TranslationId): Int {
        repository.maxVerseInChapter(translation, bookId, chapter)?.let { return it }
        repository.loadChapter(translation, bookId, chapter)
            ?.verses
            ?.maxOfOrNull { it.number }
            ?.let { return it }
        return 50
    }

    val bibleUserAudios: StateFlow<List<BibleUserAudio>> = preferences.userBibleAudios.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val userMediaPlaylists: StateFlow<List<UserMediaPlaylist>> = preferences.userMediaPlaylists.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    fun createUserMediaPlaylist(name: String, kind: UserMediaPlaylistKind, initialItemIds: List<String> = emptyList()) {
        val n = name.trim()
        if (n.isEmpty()) return
        viewModelScope.launch {
            preferences.saveUserMediaPlaylist(
                UserMediaPlaylist(
                    name = n,
                    kind = kind,
                    itemIds = initialItemIds,
                ),
            )
        }
    }

    fun renameUserMediaPlaylist(playlistId: String, newName: String) {
        val n = newName.trim()
        if (n.isEmpty()) return
        viewModelScope.launch {
            val cur = userMediaPlaylists.value
            val pl = cur.firstOrNull { it.id == playlistId } ?: return@launch
            preferences.saveUserMediaPlaylist(pl.copy(name = n))
        }
    }

    fun updateUserMediaPlaylistLook(playlistId: String, lookId: String) {
        viewModelScope.launch {
            preferences.patchUserMediaPlaylist(playlistId) { it.copy(lookId = lookId) }
        }
    }

    fun updateUserMediaPlaylistSubtitle(playlistId: String, subtitle: String) {
        viewModelScope.launch {
            preferences.patchUserMediaPlaylist(playlistId) { it.copy(subtitle = subtitle.trim()) }
        }
    }

    fun setUserMediaPlaylistCoverFromUri(playlistId: String, uri: Uri, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val result = PlaylistCoverStore.importFromUri(appContext, playlistId, uri)
            result.fold(
                onSuccess = { name ->
                    val oldCover = userMediaPlaylists.value
                        .firstOrNull { it.id == playlistId }
                        ?.coverFileName
                        .orEmpty()
                    if (oldCover.isNotBlank() && oldCover != name) {
                        PlaylistCoverStore.delete(appContext, oldCover)
                    }
                    val ok = preferences.patchUserMediaPlaylist(playlistId) { it.copy(coverFileName = name) }
                    onDone(if (ok) "Обложка сохранена" else "Плейлист не найден")
                },
                onFailure = { onDone(it.message ?: "Не удалось сохранить обложку") },
            )
        }
    }

    fun setUserMediaPlaylistCoverFromVideo(playlistId: String, videoFileName: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val file = MediaCatalogPaths.videoFile(appContext, videoFileName)
            val result = PlaylistCoverStore.importFromVideo(appContext, playlistId, file)
            result.fold(
                onSuccess = { name ->
                    val oldCover = userMediaPlaylists.value
                        .firstOrNull { it.id == playlistId }
                        ?.coverFileName
                        .orEmpty()
                    if (oldCover.isNotBlank() && oldCover != name) {
                        PlaylistCoverStore.delete(appContext, oldCover)
                    }
                    val ok = preferences.patchUserMediaPlaylist(playlistId) { it.copy(coverFileName = name) }
                    onDone(if (ok) "Кадр стал обложкой" else "Плейлист не найден")
                },
                onFailure = { onDone(it.message ?: "Не удалось взять кадр") },
            )
        }
    }

    fun clearUserMediaPlaylistCover(playlistId: String) {
        viewModelScope.launch {
            val oldCover = userMediaPlaylists.value
                .firstOrNull { it.id == playlistId }
                ?.coverFileName
            PlaylistCoverStore.delete(appContext, oldCover)
            preferences.patchUserMediaPlaylist(playlistId) { it.copy(coverFileName = "") }
        }
    }

    fun deleteUserMediaPlaylist(playlistId: String) {
        viewModelScope.launch {
            val pl = userMediaPlaylists.value.firstOrNull { it.id == playlistId }
            PlaylistCoverStore.delete(appContext, pl?.coverFileName)
            preferences.deleteUserMediaPlaylist(playlistId)
        }
    }

    fun addItemToUserMediaPlaylist(playlistId: String, mediaItemId: String) {
        addItemsToUserMediaPlaylist(playlistId, listOf(mediaItemId))
    }

    fun addItemsToUserMediaPlaylist(playlistId: String, mediaItemIds: List<String>) {
        if (mediaItemIds.isEmpty()) return
        viewModelScope.launch {
            preferences.addMediaItemsToUserPlaylist(playlistId, mediaItemIds)
        }
    }

    fun removeItemFromUserMediaPlaylist(playlistId: String, mediaItemId: String) {
        viewModelScope.launch {
            preferences.removeMediaItemFromUserPlaylist(playlistId, mediaItemId)
        }
    }

    fun setUserMediaPlaylistItemOrder(playlistId: String, orderedItemIds: List<String>) {
        viewModelScope.launch {
            preferences.setUserMediaPlaylistItemOrder(playlistId, orderedItemIds)
        }
    }

    fun importUserMediaPlaylistFromFile(file: File, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val outcome = UserMediaPlaylistSharePackage.importFromFile(
                appContext,
                file,
                bibleUserVideos.value,
                bibleUserAudios.value,
                bibleVideoLibrary,
                bibleAudioLibrary,
            )
            when (outcome) {
                is UserMediaPlaylistShareOutcome.Ok -> {
                    outcome.videos.forEach { preferences.saveBibleVideo(it) }
                    outcome.audios.forEach { preferences.saveBibleAudio(it) }
                    val existing = userMediaPlaylists.value
                    val name = uniqueUserMediaPlaylistName(outcome.playlist.name, existing)
                    preferences.saveUserMediaPlaylist(outcome.playlist.copy(name = name))
                    val filesBit = when {
                        outcome.filesCopied > 0 ->
                            " Файлов скопировано: ${outcome.filesCopied}."
                        outcome.linksOnly ->
                            " Файлы не вложены — их можно скачать по ссылкам в плейлисте."
                        else -> ""
                    }
                    onDone("Плейлист «$name» импортирован.$filesBit")
                }
                is UserMediaPlaylistShareOutcome.Err -> onDone(
                    when (outcome.error) {
                        UserMediaPlaylistShareError.MISSING_MANIFEST ->
                            "В файле нет описания плейлиста"
                        UserMediaPlaylistShareError.FULL_APP_BACKUP ->
                            "Это полный архив приложения, а не плейлист"
                        UserMediaPlaylistShareError.WRONG_FORMAT ->
                            "Неизвестный формат файла"
                        UserMediaPlaylistShareError.EMPTY ->
                            "Плейлист пустой"
                        UserMediaPlaylistShareError.IO_OR_PARSE ->
                            "Не удалось прочитать файл"
                    },
                )
            }
        }
    }

    fun importVideoShareFromFile(file: File, onDone: (String) -> Unit) {
        viewModelScope.launch {
            when (
                val outcome = VideoSharePackage.importFromFile(
                    appContext,
                    file,
                    bibleUserVideos.value,
                    bibleVideoLibrary,
                )
            ) {
                is VideoShareImportOutcome.Ok -> {
                    preferences.saveBibleVideo(outcome.video)
                    if (outcome.thoughts.isNotEmpty()) {
                        preferences.mergeVideoThoughts(outcome.video.id, outcome.thoughts)
                    }
                    val thoughtsBit = when (outcome.thoughts.size) {
                        0 -> ""
                        1 -> " Заметка: 1."
                        else -> " Заметок: ${outcome.thoughts.size}."
                    }
                    val filesBit = when {
                        outcome.filesCopied > 0 -> " Файл видео скопирован."
                        outcome.video.fileName.isBlank() && !outcome.video.sourceUrl.isNullOrBlank() ->
                            " Видео по ссылке — скачайте из библиотеки."
                        else -> ""
                    }
                    onDone("«${outcome.video.title}» импортировано.$thoughtsBit$filesBit")
                }
                is VideoShareImportOutcome.Err -> onDone(
                    when (outcome.error) {
                        VideoShareImportError.MISSING_MANIFEST ->
                            "В файле нет описания видео"
                        VideoShareImportError.FULL_APP_BACKUP ->
                            "Это полный архив приложения, а не видео с заметками"
                        VideoShareImportError.WRONG_FORMAT ->
                            "Неизвестный формат файла"
                        VideoShareImportError.EMPTY ->
                            "В файле нет видео и заметок"
                        VideoShareImportError.IO_OR_PARSE ->
                            "Не удалось прочитать файл"
                    },
                )
            }
        }
    }

    fun downloadUserMediaItemFromUrl(
        mediaId: String,
        kind: UserMediaKind,
        onDone: (ok: Boolean, message: String) -> Unit,
    ) {
        viewModelScope.launch {
            val (ok, message) = downloadUserMediaItemNow(mediaId, kind)
            onDone(ok, message)
        }
    }

    /**
     * Качает один файл медиатеки по его ссылке. Запрос запоминается в
     * [MediaDownloadResumeStore], поэтому после закрытия приложения загрузка возобновится.
     */
    private suspend fun downloadUserMediaItemNow(
        mediaId: String,
        kind: UserMediaKind,
    ): Pair<Boolean, String> {
        val resumeKey = MediaDownloadResumeStore.userMediaKey(kind, mediaId)
        MediaDownloadResumeStore.rememberUserMedia(appContext, resumeKey)
        return when (kind) {
            UserMediaKind.VIDEO -> {
                val v = preferences.userBibleVideos.first().firstOrNull { it.id == mediaId }
                if (v == null) {
                    MediaDownloadResumeStore.forgetUserMedia(appContext, resumeKey)
                    return false to "Запись не найдена"
                }
                val url = v.sourceUrl?.takeIf { it.isNotBlank() }
                if (url == null) {
                    MediaDownloadResumeStore.forgetUserMedia(appContext, resumeKey)
                    return false to "Нет ссылки для скачивания"
                }
                val result = withContext(Dispatchers.IO) {
                    bibleVideoLibrary.downloadFromUrl(url)
                }
                result.fold(
                    onSuccess = { name ->
                        preferences.saveBibleVideo(v.copy(fileName = name))
                        MediaDownloadResumeStore.forgetUserMedia(appContext, resumeKey)
                        true to "Скачано: ${v.title}"
                    },
                    onFailure = { e -> false to (e.message ?: "Ошибка загрузки") },
                )
            }
            UserMediaKind.AUDIO -> {
                val a = preferences.userBibleAudios.first().firstOrNull { it.id == mediaId }
                if (a == null) {
                    MediaDownloadResumeStore.forgetUserMedia(appContext, resumeKey)
                    return false to "Запись не найдена"
                }
                val url = a.sourceUrl?.takeIf { it.isNotBlank() }
                if (url == null) {
                    MediaDownloadResumeStore.forgetUserMedia(appContext, resumeKey)
                    return false to "Нет ссылки для скачивания"
                }
                val result = withContext(Dispatchers.IO) {
                    bibleAudioLibrary.downloadFromUrl(url)
                }
                result.fold(
                    onSuccess = { name ->
                        preferences.saveBibleAudio(a.copy(fileName = name))
                        MediaDownloadResumeStore.forgetUserMedia(appContext, resumeKey)
                        true to "Скачано: ${a.title}"
                    },
                    onFailure = { e -> false to (e.message ?: "Ошибка загрузки") },
                )
            }
        }
    }

    fun downloadMissingUserMediaPlaylistFiles(
        playlistId: String,
        onProgress: (done: Int, total: Int) -> Unit,
        onDone: (ok: Int, fail: Int) -> Unit,
    ) {
        viewModelScope.launch {
            val (ok, fail) = downloadMissingUserMediaPlaylistFilesNow(playlistId, onProgress)
            onDone(ok, fail)
        }
    }

    /**
     * Догружает файлы плейлиста, у которых есть ссылка, но нет файла. Плейлист остаётся
     * в [MediaDownloadResumeStore], пока не скачается целиком, — незаконченную закачку
     * приложение продолжит при следующем запуске.
     */
    private suspend fun downloadMissingUserMediaPlaylistFilesNow(
        playlistId: String,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): Pair<Int, Int> {
        val pl = preferences.userMediaPlaylists.first().firstOrNull { it.id == playlistId }
            ?: run {
                MediaDownloadResumeStore.forgetPlaylist(appContext, playlistId)
                return 0 to 0
            }
        MediaDownloadResumeStore.rememberPlaylist(appContext, playlistId)
        val videos = preferences.userBibleVideos.first().associateBy { it.id }
        val audios = preferences.userBibleAudios.first().associateBy { it.id }
        val videoTasks = if (pl.kind == UserMediaPlaylistKind.VIDEO) {
            pl.itemIds.mapNotNull { id ->
                val v = videos[id] ?: return@mapNotNull null
                val f = MediaCatalogPaths.videoFile(appContext, v.fileName)
                if (f.isFile && f.length() > 64) return@mapNotNull null
                val url = v.sourceUrl?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                v to url
            }
        } else {
            emptyList()
        }
        val audioTasks = if (pl.kind == UserMediaPlaylistKind.AUDIO) {
            pl.itemIds.mapNotNull { id ->
                val a = audios[id] ?: return@mapNotNull null
                val f = MediaCatalogPaths.audioFile(appContext, a.fileName)
                if (f.isFile && f.length() > 64) return@mapNotNull null
                val url = a.sourceUrl?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                a to url
            }
        } else {
            emptyList()
        }
        val total = videoTasks.size + audioTasks.size
        if (total == 0) {
            MediaDownloadResumeStore.forgetPlaylist(appContext, playlistId)
            return 0 to 0
        }
        var ok = 0
        var fail = 0
        var index = 0
        for ((item, url) in videoTasks) {
            onProgress(index, total)
            val result = withContext(Dispatchers.IO) {
                bibleVideoLibrary.downloadFromUrl(url)
            }
            result.fold(
                onSuccess = { name ->
                    preferences.saveBibleVideo(item.copy(fileName = name))
                    ok++
                },
                onFailure = { fail++ },
            )
            index++
        }
        for ((item, url) in audioTasks) {
            onProgress(index, total)
            val result = withContext(Dispatchers.IO) {
                bibleAudioLibrary.downloadFromUrl(url)
            }
            result.fold(
                onSuccess = { name ->
                    preferences.saveBibleAudio(item.copy(fileName = name))
                    ok++
                },
                onFailure = { fail++ },
            )
            index++
        }
        onProgress(total, total)
        if (fail == 0) MediaDownloadResumeStore.forgetPlaylist(appContext, playlistId)
        return ok to fail
    }

    /**
     * Проверяет при запуске приложения, всё ли скачалось из того, что пользователь заказывал:
     * недокачанные файлы и неполные плейлисты раздела «Медиа» догружаются с места обрыва.
     */
    fun resumePendingUserMediaDownloads() {
        viewModelScope.launch {
            val items = MediaDownloadResumeStore.pendingUserMedia(appContext)
            val playlists = MediaDownloadResumeStore.pendingPlaylists(appContext)
            if (items.isEmpty() && playlists.isEmpty()) return@launch
            for (key in items) {
                val kind = when (key.substringBefore(':')) {
                    UserMediaKind.VIDEO.name.lowercase() -> UserMediaKind.VIDEO
                    UserMediaKind.AUDIO.name.lowercase() -> UserMediaKind.AUDIO
                    else -> null
                }
                val mediaId = key.substringAfter(':', "")
                if (kind == null || mediaId.isBlank()) {
                    MediaDownloadResumeStore.forgetUserMedia(appContext, key)
                    continue
                }
                if (userMediaFileReady(kind, mediaId)) {
                    MediaDownloadResumeStore.forgetUserMedia(appContext, key)
                    continue
                }
                downloadUserMediaItemNow(mediaId, kind)
            }
            for (playlistId in playlists) {
                downloadMissingUserMediaPlaylistFilesNow(playlistId)
            }
        }
    }

    /** Файл записи медиатеки уже лежит на диске. */
    private suspend fun userMediaFileReady(kind: UserMediaKind, mediaId: String): Boolean {
        val file = when (kind) {
            UserMediaKind.VIDEO -> preferences.userBibleVideos.first()
                .firstOrNull { it.id == mediaId }
                ?.let { MediaCatalogPaths.videoFile(appContext, it.fileName) }
            UserMediaKind.AUDIO -> preferences.userBibleAudios.first()
                .firstOrNull { it.id == mediaId }
                ?.let { MediaCatalogPaths.audioFile(appContext, it.fileName) }
        }
        return file != null && file.isFile && file.length() > 64
    }

    private fun uniqueUserMediaPlaylistName(
        base: String,
        existing: List<UserMediaPlaylist>,
    ): String {
        if (existing.none { it.name.equals(base, ignoreCase = true) }) return base
        var n = 2
        while (existing.any { it.name.equals("$base ($n)", ignoreCase = true) }) n++
        return "$base ($n)"
    }

    val userMediaPlaybackProgress: StateFlow<Map<String, UserMediaPlaybackProgress>> =
        preferences.userMediaPlaybackProgress.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyMap(),
        )

    fun updateMediaPlaybackProgress(
        mediaId: String,
        kind: UserMediaKind,
        positionMs: Long,
        durationMs: Long,
    ) {
        if (mediaId.isBlank()) return
        // Плеер до prepare пишет duration=1 и position=0 — это затирало «продолжить с …».
        if (durationMs < 1_500L && positionMs < 2_000L) return
        val completed = durationMs > 0 && positionMs >= durationMs * 0.92
        viewModelScope.launch {
            preferences.upsertMediaPlaybackProgress(
                UserMediaPlaybackProgress(
                    mediaId = mediaId,
                    kind = kind,
                    positionMs = if (completed) durationMs else positionMs.coerceAtLeast(0),
                    durationMs = durationMs.coerceAtLeast(0),
                    completed = completed,
                ),
            )
        }
    }

    fun markMediaFullyWatched(mediaId: String, kind: UserMediaKind, durationMs: Long = 0L) {
        if (mediaId.isBlank()) return
        viewModelScope.launch {
            preferences.markMediaFullyWatched(mediaId, kind, durationMs)
        }
    }

    fun unmarkMediaFullyWatched(mediaId: String) {
        if (mediaId.isBlank()) return
        viewModelScope.launch {
            preferences.unmarkMediaFullyWatched(mediaId)
        }
    }

    fun clearMediaPlaybackProgress(mediaId: String) {
        if (mediaId.isBlank()) return
        viewModelScope.launch {
            preferences.clearMediaPlaybackProgress(mediaId)
        }
    }

    private val _commonsVideoSearchLoading = MutableStateFlow(false)
    val commonsVideoSearchLoading: StateFlow<Boolean> = _commonsVideoSearchLoading.asStateFlow()

    private val _commonsVideoSearchResults = MutableStateFlow<List<CommonsSearchResult>>(emptyList())
    val commonsVideoSearchResults: StateFlow<List<CommonsSearchResult>> = _commonsVideoSearchResults.asStateFlow()

    fun clearCommonsVideoSearch() {
        _commonsVideoSearchResults.value = emptyList()
    }

    fun searchCommonsVideos(query: String) {
        val q = query.trim()
        if (q.isEmpty()) {
            _commonsVideoSearchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            _commonsVideoSearchLoading.value = true
            try {
                _commonsVideoSearchResults.value = CommonsVideoSearch.search(q)
            } finally {
                _commonsVideoSearchLoading.value = false
            }
        }
    }

    private val _legalAudioSearchLoading = MutableStateFlow(false)
    val legalAudioSearchLoading: StateFlow<Boolean> = _legalAudioSearchLoading.asStateFlow()

    private val _legalAudioSearchResults = MutableStateFlow<List<LegalAudioTrack>>(emptyList())
    val legalAudioSearchResults: StateFlow<List<LegalAudioTrack>> = _legalAudioSearchResults.asStateFlow()

    private val _legalAudioLocalHint = MutableStateFlow<String?>(null)
    val legalAudioLocalHint: StateFlow<String?> = _legalAudioLocalHint.asStateFlow()

    fun clearLegalAudioSearch() {
        _legalAudioSearchResults.value = emptyList()
        _legalAudioLocalHint.value = null
    }

    fun searchLegalAudio(query: String) {
        val q = query.trim()
        viewModelScope.launch {
            _legalAudioSearchLoading.value = true
            try {
                val local = withContext(Dispatchers.IO) {
                    LocalDeviceAudioScan.scanYandexMusicFiles(q)
                }
                _legalAudioLocalHint.value = local.hint
                val net = if (q.isEmpty()) {
                    emptyList()
                } else {
                    withContext(Dispatchers.IO) { LegalAudioSearch.search(q) }
                }
                _legalAudioSearchResults.value = (local.tracks + net).distinctBy { it.id }
            } finally {
                _legalAudioSearchLoading.value = false
            }
        }
    }

    fun searchAudioInDocumentTree(treeUri: Uri, query: String) {
        viewModelScope.launch {
            _legalAudioSearchLoading.value = true
            try {
                val local = withContext(Dispatchers.IO) {
                    LocalDeviceAudioScan.scanDocumentTree(appContext, treeUri, query)
                }
                val rest = _legalAudioSearchResults.value.filter { !it.isLocalOnDevice() }
                _legalAudioSearchResults.value = (local + rest).distinctBy { it.id }
                _legalAudioLocalHint.value = if (local.isEmpty()) {
                    "В выбранной папке нет обычных аудиофайлов (mp3, ogg, m4a…)."
                } else {
                    "Из выбранной папки: ${local.size}"
                }
            } finally {
                _legalAudioSearchLoading.value = false
            }
        }
    }

    fun importLegalAudioTrack(track: LegalAudioTrack, onDone: (String?) -> Unit) {
        val tags = listOf(track.originLabel(), track.licenseLabel()).filter { it.isNotBlank() }
        when {
            track.fileUrl.startsWith("content:", ignoreCase = true) ->
                importBibleAudioFromUri(
                    uri = Uri.parse(track.fileUrl),
                    title = track.displayTitle(),
                    tags = tags,
                    source = track.origin,
                    sourceUrl = track.pageUrl,
                    onDone = onDone,
                )
            track.isLocalOnDevice() -> {
                val path = track.fileUrl.removePrefix("file://")
                val file = File(path)
                viewModelScope.launch {
                    val result = withContext(Dispatchers.IO) {
                        bibleAudioLibrary.importFromFile(file)
                    }
                    result.fold(
                        onSuccess = { fileName ->
                            preferences.saveBibleAudio(
                                BibleUserAudio(
                                    title = track.displayTitle().ifBlank { "Без названия" },
                                    tags = tags,
                                    fileName = fileName,
                                    source = track.origin,
                                    sourceUrl = track.pageUrl,
                                ),
                            )
                            onDone(null)
                        },
                        onFailure = { e -> onDone(e.message ?: "Ошибка импорта") },
                    )
                }
            }
            else ->
                importBibleAudioFromRemoteUrl(
                    fullUrl = track.fileUrl,
                    title = track.displayTitle(),
                    tags = tags,
                    sourceUrl = track.pageUrl.ifBlank { track.fileUrl },
                    source = track.origin,
                    onDone = onDone,
                )
        }
    }

    fun importBibleVideoFromUri(
        uri: Uri,
        title: String,
        tags: List<String>,
        source: String,
        sourceUrl: String? = null,
        onDone: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                bibleVideoLibrary.importFromUri(uri)
            }
            result.fold(
                onSuccess = { fileName ->
                    val normTags = tags.map { it.trim() }.filter { it.isNotEmpty() }
                    val savedTitle = title.trim().ifBlank { "Без названия" }
                    preferences.saveBibleVideo(
                        BibleUserVideo(
                            title = savedTitle,
                            tags = normTags,
                            fileName = fileName,
                            source = source,
                            sourceUrl = sourceUrl,
                        ),
                    )
                    rememberLibraryEvent(AppUsageEvents.TYPE_DOWNLOAD, "downloads", "video", savedTitle)
                    onDone(null)
                },
                onFailure = { e -> onDone(e.message ?: "Ошибка импорта") },
            )
        }
    }

    /** Импорт видеофайла, полученного из мессенджера или «Поделиться». */
    fun importReceivedVideoFromUri(uri: Uri, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            val title = withContext(Dispatchers.IO) {
                KidsUserMediaStorage.displayName(appContext, uri)
                    ?.substringBeforeLast('.')
                    ?.trim()
                    .orEmpty()
                    .ifBlank { "Без названия" }
            }
            val result = withContext(Dispatchers.IO) {
                bibleVideoLibrary.importFromUri(uri)
            }
            result.fold(
                onSuccess = { fileName ->
                    preferences.saveBibleVideo(
                        BibleUserVideo(
                            title = title,
                            tags = emptyList(),
                            fileName = fileName,
                            source = "received",
                        ),
                    )
                    onDone(null)
                },
                onFailure = { e -> onDone(e.message ?: "Ошибка импорта") },
            )
        }
    }

    fun importBibleVideoFromRemoteUrl(
        fullUrl: String,
        title: String,
        tags: List<String>,
        sourceUrl: String,
        onDone: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                bibleVideoLibrary.downloadFromUrl(fullUrl)
            }
            result.fold(
                onSuccess = { fileName ->
                    val normTags = tags.map { it.trim() }.filter { it.isNotEmpty() }
                    val savedTitle = title.trim().ifBlank { "Без названия" }
                    preferences.saveBibleVideo(
                        BibleUserVideo(
                            title = savedTitle,
                            tags = normTags,
                            fileName = fileName,
                            source = "commons",
                            sourceUrl = sourceUrl,
                        ),
                    )
                    rememberLibraryEvent(AppUsageEvents.TYPE_DOWNLOAD, "downloads", "video", savedTitle)
                    onDone(null)
                },
                onFailure = { e -> onDone(e.message ?: "Ошибка загрузки") },
            )
        }
    }

    fun updateBibleVideo(video: BibleUserVideo) {
        viewModelScope.launch {
            preferences.saveBibleVideo(video)
        }
    }

    fun deleteBibleVideo(video: BibleUserVideo) {
        viewModelScope.launch {
            bibleVideoLibrary.deleteStoredFile(video.fileName)
            preferences.deleteBibleVideo(video.id)
            rememberLibraryEvent(AppUsageEvents.TYPE_DELETE, "media_videos", "video", video.title)
        }
    }

    fun importBibleAudioFromUri(
        uri: Uri,
        title: String,
        tags: List<String>,
        source: String,
        sourceUrl: String? = null,
        onDone: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                bibleAudioLibrary.importFromUri(uri)
            }
            result.fold(
                onSuccess = { fileName ->
                    val normTags = tags.map { it.trim() }.filter { it.isNotEmpty() }
                    val savedTitle = title.trim().ifBlank { "Без названия" }
                    preferences.saveBibleAudio(
                        BibleUserAudio(
                            title = savedTitle,
                            tags = normTags,
                            fileName = fileName,
                            source = source,
                            sourceUrl = sourceUrl,
                        ),
                    )
                    rememberLibraryEvent(AppUsageEvents.TYPE_DOWNLOAD, "downloads", "music", savedTitle)
                    onDone(null)
                },
                onFailure = { e -> onDone(e.message ?: "Ошибка импорта") },
            )
        }
    }

    fun importBibleAudiosFromUris(
        uris: List<Uri>,
        source: String,
        tags: List<String> = emptyList(),
        onDone: (ok: Int, fail: Int) -> Unit,
    ) {
        if (uris.isEmpty()) {
            onDone(0, 0)
            return
        }
        viewModelScope.launch {
            val normTags = tags.map { it.trim() }.filter { it.isNotEmpty() }
            var ok = 0
            var fail = 0
            for (uri in uris) {
                val title = withContext(Dispatchers.IO) {
                    KidsUserMediaStorage.displayName(appContext, uri)
                        ?.substringBeforeLast('.')
                        ?.trim()
                        .orEmpty()
                        .ifBlank { "Без названия" }
                }
                val result = withContext(Dispatchers.IO) {
                    bibleAudioLibrary.importFromUri(uri)
                }
                result.fold(
                    onSuccess = { fileName ->
                        preferences.saveBibleAudio(
                            BibleUserAudio(
                                title = title,
                                tags = normTags,
                                fileName = fileName,
                                source = source,
                            ),
                        )
                        rememberLibraryEvent(AppUsageEvents.TYPE_DOWNLOAD, "downloads", "music", title)
                        ok++
                    },
                    onFailure = { fail++ },
                )
            }
            onDone(ok, fail)
        }
    }

    fun importBibleAudioFromRemoteUrl(
        fullUrl: String,
        title: String,
        tags: List<String>,
        sourceUrl: String,
        source: String = "commons",
        onDone: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                bibleAudioLibrary.downloadFromUrl(fullUrl)
            }
            result.fold(
                onSuccess = { fileName ->
                    val normTags = tags.map { it.trim() }.filter { it.isNotEmpty() }
                    val savedTitle = title.trim().ifBlank { "Без названия" }
                    preferences.saveBibleAudio(
                        BibleUserAudio(
                            title = savedTitle,
                            tags = normTags,
                            fileName = fileName,
                            source = source.ifBlank { "commons" },
                            sourceUrl = sourceUrl,
                        ),
                    )
                    rememberLibraryEvent(AppUsageEvents.TYPE_DOWNLOAD, "downloads", "music", savedTitle)
                    onDone(null)
                },
                onFailure = { e -> onDone(e.message ?: "Ошибка загрузки") },
            )
        }
    }

    fun updateBibleAudio(audio: BibleUserAudio) {
        viewModelScope.launch {
            preferences.saveBibleAudio(audio)
        }
    }

    fun deleteBibleAudio(audio: BibleUserAudio) {
        viewModelScope.launch {
            bibleAudioLibrary.deleteStoredFile(audio.fileName)
            preferences.deleteBibleAudio(audio.id)
            rememberLibraryEvent(AppUsageEvents.TYPE_DELETE, "media_audios", "music", audio.title)
        }
    }

    /**
     * Импорт в «Медиа → Аудио» после скачивания в папку загрузок или через yt-dlp.
     */
    fun importBibleAudioFromPublicDownloadFile(
        sourceFile: File,
        title: String,
        sourceUrl: String?,
        onDone: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            publicDownloadImportMutex.withLock {
                if (!sourceFile.exists()) {
                    onDone("Файл не найден")
                    return@withLock
                }
                val fp = fingerprintPublicDownloadFile(sourceFile)
                if (preferences.hasDownloadImportFingerprint(fp)) {
                    onDone(null)
                    return@withLock
                }
                val result = withContext(Dispatchers.IO) {
                    bibleAudioLibrary.importFromExternalFile(sourceFile)
                }
                result.fold(
                    onSuccess = { fileName ->
                        val savedTitle = title.trim().ifBlank { sourceFile.nameWithoutExtension.ifBlank { "Без названия" } }
                        preferences.saveBibleAudio(
                            BibleUserAudio(
                                title = savedTitle,
                                tags = emptyList(),
                                fileName = fileName,
                                source = "download",
                                sourceUrl = sourceUrl,
                            ),
                        )
                        preferences.addDownloadImportFingerprint(fp)
                        rememberLibraryEvent(AppUsageEvents.TYPE_DOWNLOAD, "downloads", "music", savedTitle)
                        onDone(null)
                    },
                    onFailure = { e -> onDone(e.message ?: "Ошибка импорта") },
                )
            }
        }
    }

    private fun fingerprintPublicDownloadFile(f: File) =
        "${f.absolutePath}|${f.length()}|${f.lastModified()}"

    /**
     * Переносит файл из «Загрузки/Bible» в базу «Медиа → Видео» (после скачивания по ссылке).
     */
    fun importBibleVideoFromPublicDownloadFile(
        sourceFile: File,
        title: String,
        sourceUrl: String?,
        onDone: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            publicDownloadImportMutex.withLock {
                if (!sourceFile.exists()) {
                    onDone("Файл не найден")
                    return@withLock
                }
                val fp = fingerprintPublicDownloadFile(sourceFile)
                if (preferences.hasDownloadImportFingerprint(fp)) {
                    onDone(null)
                    return@withLock
                }
                val result = withContext(Dispatchers.IO) {
                    bibleVideoLibrary.importFromExternalFile(sourceFile)
                }
                result.fold(
                    onSuccess = { fileName ->
                        val savedTitle = title.trim().ifBlank { sourceFile.nameWithoutExtension.ifBlank { "Без названия" } }
                        preferences.saveBibleVideo(
                            BibleUserVideo(
                                title = savedTitle,
                                tags = emptyList(),
                                fileName = fileName,
                                source = "download",
                                sourceUrl = sourceUrl,
                            ),
                        )
                        preferences.addDownloadImportFingerprint(fp)
                        rememberLibraryEvent(AppUsageEvents.TYPE_DOWNLOAD, "downloads", "video", savedTitle)
                        onDone(null)
                    },
                    onFailure = { e -> onDone(e.message ?: "Ошибка импорта") },
                )
            }
        }
    }

    /** Импортирует оставшиеся файлы из публичной папки загрузок (миграция и догонка). */
    fun syncLegacyDownloadsFromPublicFolder() {
        viewModelScope.launch {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Bible",
            )
            if (!dir.isDirectory) return@launch
            val exts = setOf(
                "mp4", "webm", "mkv", "mov", "3gp", "ogv",
            )
            val files = dir.listFiles()
                ?.filter { it.isFile && it.extension.lowercase() in exts }
                ?.sortedByDescending { it.lastModified() }
                ?: return@launch
            for (f in files) {
                publicDownloadImportMutex.withLock {
                    if (!f.exists()) return@withLock
                    val fp = fingerprintPublicDownloadFile(f)
                    if (preferences.hasDownloadImportFingerprint(fp)) return@withLock
                    val result = withContext(Dispatchers.IO) {
                        bibleVideoLibrary.importFromExternalFile(f)
                    }
                    result.fold(
                        onSuccess = { fileName ->
                            preferences.saveBibleVideo(
                                BibleUserVideo(
                                    title = f.nameWithoutExtension.ifBlank { "Без названия" },
                                    tags = emptyList(),
                                    fileName = fileName,
                                    source = "download",
                                    sourceUrl = null,
                                ),
                            )
                            preferences.addDownloadImportFingerprint(fp)
                        },
                        onFailure = { },
                    )
                }
            }
        }
    }

    /** Импорт аудио из «Загрузки/Bible» в базу «Медиа → Аудио». */
    fun syncLegacyAudioDownloadsFromPublicFolder() {
        viewModelScope.launch {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Bible",
            )
            if (!dir.isDirectory) return@launch
            val exts = setOf(
                "mp3", "ogg", "m4a", "opus", "aac", "wav", "flac",
            )
            val files = dir.listFiles()
                ?.filter { it.isFile && it.extension.lowercase() in exts }
                ?.sortedByDescending { it.lastModified() }
                ?: return@launch
            for (f in files) {
                publicDownloadImportMutex.withLock {
                    if (!f.exists()) return@withLock
                    val fp = fingerprintPublicDownloadFile(f)
                    if (preferences.hasDownloadImportFingerprint(fp)) return@withLock
                    val result = withContext(Dispatchers.IO) {
                        bibleAudioLibrary.importFromExternalFile(f)
                    }
                    result.fold(
                        onSuccess = { fileName ->
                            preferences.saveBibleAudio(
                                BibleUserAudio(
                                    title = f.nameWithoutExtension.ifBlank { "Без названия" },
                                    tags = emptyList(),
                                    fileName = fileName,
                                    source = "download",
                                    sourceUrl = null,
                                ),
                            )
                            preferences.addDownloadImportFingerprint(fp)
                        },
                        onFailure = { },
                    )
                }
            }
        }
    }

    val audioNarratorId: StateFlow<String> = preferences.audioNarratorId.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        "bondarenko",
    )

    fun setAudioNarrator(id: String) {
        viewModelScope.launch { preferences.setAudioNarrator(id) }
    }

    // --- Online translation loading (per chapter) ---

    private val _onlineChapterLoading = MutableStateFlow(false)
    val onlineChapterLoading: StateFlow<Boolean> = _onlineChapterLoading.asStateFlow()

    private val _onlineChapterVerses = MutableStateFlow<List<com.example.bible.data.BibleVerse>>(emptyList())
    val onlineChapterVerses: StateFlow<List<com.example.bible.data.BibleVerse>> = _onlineChapterVerses.asStateFlow()

    private val _onlineChapterError = MutableStateFlow<String?>(null)
    val onlineChapterError: StateFlow<String?> = _onlineChapterError.asStateFlow()

    fun loadOnlineChapter(
        translation: TranslationId,
        bookId: String,
        chapter: Int,
    ) {
        val code = translation.onlineCode ?: return
        _onlineChapterLoading.value = true
        _onlineChapterError.value = null
        _onlineChapterVerses.value = emptyList()
        viewModelScope.launch {
            try {
                val verses = com.example.bible.data.StudyBibleRepository.fetchChapterText(code, bookId, chapter)
                if (verses.isEmpty()) {
                    _onlineChapterError.value = "Не удалось загрузить текст"
                } else {
                    _onlineChapterVerses.value = verses.map { (n, t) ->
                        com.example.bible.data.BibleVerse(n, t)
                    }
                }
            } catch (e: Exception) {
                _onlineChapterError.value = e.message ?: "Ошибка загрузки"
            } finally {
                _onlineChapterLoading.value = false
            }
        }
    }

    fun clearOnlineChapter() {
        _onlineChapterVerses.value = emptyList()
        _onlineChapterError.value = null
    }

    suspend fun fetchOnlineVerses(
        translation: TranslationId,
        bookId: String,
        chapter: Int,
    ): List<com.example.bible.data.BibleVerse> {
        val code = translation.onlineCode ?: return emptyList()
        val raw = com.example.bible.data.StudyBibleRepository.fetchChapterText(code, bookId, chapter)
        return raw.map { (n, t) -> com.example.bible.data.BibleVerse(n, t) }
    }

    // --- StudyBible online features ---

    private val _onlineCommentary = MutableStateFlow("")
    val onlineCommentary: StateFlow<String> = _onlineCommentary.asStateFlow()

    private val _verseComparisons = MutableStateFlow<List<com.example.bible.data.VerseComparison>>(emptyList())
    val verseComparisons: StateFlow<List<com.example.bible.data.VerseComparison>> = _verseComparisons.asStateFlow()

    private val _crossReferences = MutableStateFlow<List<com.example.bible.data.CrossReference>>(emptyList())
    val crossReferences: StateFlow<List<com.example.bible.data.CrossReference>> = _crossReferences.asStateFlow()

    private val _strongWords = MutableStateFlow<List<com.example.bible.data.StrongWord>>(emptyList())
    val strongWords: StateFlow<List<com.example.bible.data.StrongWord>> = _strongWords.asStateFlow()

    private val _studyLoading = MutableStateFlow(false)
    val studyLoading: StateFlow<Boolean> = _studyLoading.asStateFlow()

    fun loadOnlineCommentary(slug: String, bookId: String, chapter: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            studyContentCache.getCommentary(slug, bookId, chapter)?.let { cached ->
                _onlineCommentary.value = cached
                _studyLoading.value = false
                return@launch
            }
            _studyLoading.value = true
            val text = com.example.bible.data.StudyBibleRepository.fetchCommentary(slug, bookId, chapter)
            if (text.isNotBlank()) {
                studyContentCache.putCommentary(slug, bookId, chapter, text)
            }
            _onlineCommentary.value = text
            _studyLoading.value = false
        }
    }

    fun loadVerseComparison(bookId: String, chapter: Int, verse: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            studyContentCache.getVerseComparisons(bookId, chapter, verse)?.let { cached ->
                _verseComparisons.value = cached
                _studyLoading.value = false
                return@launch
            }
            _studyLoading.value = true
            val list = com.example.bible.data.StudyBibleRepository.fetchVerseComparison(bookId, chapter, verse)
            if (list.isNotEmpty()) {
                studyContentCache.putVerseComparisons(bookId, chapter, verse, list)
            }
            _verseComparisons.value = list
            _studyLoading.value = false
        }
    }

    fun loadCrossReferences(bookId: String, chapter: Int, verse: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            studyContentCache.getCrossReferences(bookId, chapter, verse)?.let { cached ->
                _crossReferences.value = cached
                _studyLoading.value = false
                return@launch
            }
            _studyLoading.value = true
            val list = com.example.bible.data.StudyBibleRepository.fetchCrossReferences(bookId, chapter, verse)
            if (list.isNotEmpty()) {
                studyContentCache.putCrossReferences(bookId, chapter, verse, list)
            }
            _crossReferences.value = list
            _studyLoading.value = false
        }
    }

    fun loadStrongNumbers(bookId: String, chapter: Int, verse: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            studyContentCache.getStrongWords(bookId, chapter, verse)?.let { cached ->
                _strongWords.value = cached
                _studyLoading.value = false
                return@launch
            }
            _studyLoading.value = true
            val list = com.example.bible.data.StudyBibleRepository.fetchStrongNumbers(bookId, chapter, verse)
            if (list.isNotEmpty()) {
                studyContentCache.putStrongWords(bookId, chapter, verse, list)
            }
            _strongWords.value = list
            _studyLoading.value = false
        }
    }

    fun clearStudyData() {
        _onlineCommentary.value = ""
        _verseComparisons.value = emptyList()
        _crossReferences.value = emptyList()
        _strongWords.value = emptyList()
    }

    /** Для подписи «В кэше» в инструментах изучения. */
    fun hasCachedChapterCommentary(slug: String, bookId: String, chapter: Int): Boolean =
        studyContentCache.getCommentary(slug, bookId, chapter)?.isNotBlank() == true

    fun hasCachedVerseComparisons(bookId: String, chapter: Int, verse: Int): Boolean =
        studyContentCache.getVerseComparisons(bookId, chapter, verse) != null

    fun hasCachedCrossReferences(bookId: String, chapter: Int, verse: Int): Boolean =
        studyContentCache.getCrossReferences(bookId, chapter, verse) != null

    fun hasCachedStrongWords(bookId: String, chapter: Int, verse: Int): Boolean =
        studyContentCache.getStrongWords(bookId, chapter, verse) != null

    private val _offlineDownload = MutableStateFlow<OfflineDownloadUiState?>(null)
    val offlineDownload: StateFlow<OfflineDownloadUiState?> = _offlineDownload.asStateFlow()

    /** Порядок книг для офлайн-предзагрузки (сверху — в первую очередь). */
    val offlineDownloadBookOrder: StateFlow<List<String>> = preferences.offlineDownloadBookOrder.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        OfflineDownloadBookOrder.defaultOrder(),
    )

    private var offlineDownloadJob: Job? = null

    fun setOfflineDownloadBookOrder(ids: List<String>) {
        viewModelScope.launch {
            preferences.setOfflineDownloadBookOrder(OfflineDownloadBookOrder.normalize(ids))
        }
    }

    /** Порядок разделов на экране «Каталог медиа». */
    val mediaHomeSectionOrder: StateFlow<List<String>> = preferences.mediaHomeSectionOrder.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        MediaHomeSectionOrder.defaultOrder(),
    )

    fun setMediaHomeSectionOrder(ids: List<String>) {
        viewModelScope.launch {
            preferences.setMediaHomeSectionOrder(MediaHomeSectionOrder.normalize(ids))
        }
    }

    private val microblogRepo = MicroblogRepository(appContext)
    private val _microblogPosts = MutableStateFlow<List<MicroblogPost>>(emptyList())
    val microblogPosts: StateFlow<List<MicroblogPost>> = _microblogPosts.asStateFlow()

    fun refreshMicroblogPosts() {
        viewModelScope.launch {
            _microblogPosts.value = microblogRepo.listPosts()
        }
    }

    suspend fun loadMicroblogPost(id: String): MicroblogPost? = microblogRepo.getPost(id)

    fun saveMicroblogPost(post: MicroblogPost) {
        viewModelScope.launch {
            microblogRepo.save(post.copy(updatedAtMs = System.currentTimeMillis()))
            _microblogPosts.value = microblogRepo.listPosts()
        }
    }

    fun deleteMicroblogPost(id: String) {
        viewModelScope.launch {
            microblogRepo.delete(id)
            preferences.unpinMicroblog(id)
            _microblogPosts.value = microblogRepo.listPosts()
        }
    }

    val microblogTitle: StateFlow<String> = preferences.microblogTitle.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        "Микроблог",
    )

    fun setMicroblogTitle(title: String) {
        viewModelScope.launch {
            preferences.setMicroblogTitle(title)
        }
    }

    val microblogPinnedIds: StateFlow<Set<String>> = preferences.microblogPinnedIds.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet(),
    )

    fun toggleMicroblogPin(id: String) {
        viewModelScope.launch {
            preferences.toggleMicroblogPin(id)
        }
    }

    suspend fun importMicroblogImage(uri: android.net.Uri): Result<String> =
        microblogRepo.importImage(uri)

    suspend fun cropMicroblogImage(
        fileName: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        outputScale: Float,
    ): Result<String> = microblogRepo.cropImage(fileName, left, top, right, bottom, outputScale)

    fun deleteUnusedMicroblogImage(fileName: String, stillReferenced: Collection<String>) {
        viewModelScope.launch {
            microblogRepo.deleteUnusedImage(fileName, stillReferenced)
        }
    }

    /** Порядок пунктов главного меню (экран книг), без «Настройки» и переводов. */
    val booksMainMenuOrder: StateFlow<List<String>> = preferences.booksMainMenuOrder.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BooksMainMenuOrder.defaultOrder(),
    )

    fun setBooksMainMenuOrder(ids: List<String>) {
        viewModelScope.launch {
            preferences.setBooksMainMenuOrder(BooksMainMenuOrder.normalize(ids))
        }
    }

    /** Пользовательские разделы «Детям» (хаб, альбомы, свои медиа). */
    val kidsUserSections: StateFlow<KidsUserSectionsState> = preferences.kidsUserSections.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        KidsUserSectionsState.empty(),
    )

    fun setKidsUserSections(state: KidsUserSectionsState) {
        viewModelScope.launch {
            preferences.setKidsUserSections(state)
        }
    }

    fun cancelOfflineDownload() {
        offlineDownloadJob?.cancel()
        offlineDownloadJob = null
    }

    fun dismissOfflineDownloadUi() {
        _offlineDownload.value = null
    }

    /**
     * Заранее скачивает в локальный кэш комментарии и материалы «Изучение».
     * Тексты переводов уже в приложении; здесь не нужны.
     */
    fun startOfflineDownload(
        chapterCommentaries: Boolean,
        verseStudyTools: Boolean,
        apiCommentary: Boolean,
        apiTranslation: TranslationId,
        bookOrder: List<String>,
    ) {
        if (offlineDownloadJob?.isActive == true) return
        if (!chapterCommentaries && !verseStudyTools && !apiCommentary) return
        val bookIds = OfflineDownloadBookOrder.normalize(bookOrder)
        offlineDownloadJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                if (chapterCommentaries) {
                    StudyBulkDownloader.downloadChapterCommentaries(
                        studyContentCache,
                        delayMs = 300L,
                        bookIdsInOrder = bookIds,
                        onProgress = { cur, tot, label ->
                            _offlineDownload.value = OfflineDownloadUiState(
                                running = true,
                                phase = "Комментарии к главам",
                                current = cur,
                                total = tot.coerceAtLeast(1),
                                detail = label,
                            )
                        },
                    )
                }
                if (verseStudyTools) {
                    StudyBulkDownloader.downloadVerseStudyTools(
                        repository,
                        studyContentCache,
                        delayMs = 280L,
                        bookIdsInOrder = bookIds,
                        onProgress = { cur, tot, label ->
                            _offlineDownload.value = OfflineDownloadUiState(
                                running = true,
                                phase = "Переводы, ссылки, Стронг",
                                current = cur,
                                total = tot.coerceAtLeast(1),
                                detail = label,
                            )
                        },
                    )
                }
                if (apiCommentary) {
                    StudyBulkDownloader.downloadApiVerseCommentaries(
                        repository,
                        studyContentCache,
                        commentaryRepository,
                        apiTranslation,
                        delayMs = 220L,
                        bookIdsInOrder = bookIds,
                        onProgress = { cur, tot, label ->
                            _offlineDownload.value = OfflineDownloadUiState(
                                running = true,
                                phase = "Комментарии к стихам (API)",
                                current = cur,
                                total = tot.coerceAtLeast(1),
                                detail = label,
                            )
                        },
                    )
                }
                _offlineDownload.value = OfflineDownloadUiState(
                    running = false,
                    phase = "Готово",
                    current = 1,
                    total = 1,
                    detail = "Данные сохранены в память устройства",
                )
            } catch (e: CancellationException) {
                _offlineDownload.value = OfflineDownloadUiState(
                    running = false,
                    phase = "Отменено",
                    current = 0,
                    total = 0,
                    detail = "",
                )
                throw e
            } catch (e: Exception) {
                _offlineDownload.value = OfflineDownloadUiState(
                    running = false,
                    phase = "Ошибка",
                    current = 0,
                    total = 0,
                    detail = e.message ?: e.toString(),
                )
            }
        }
    }
}

class BibleViewModelFactory(
    private val context: Context,
    private val repository: BibleRepository,
    private val preferences: BiblePreferences,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BibleViewModel::class.java)) {
            return BibleViewModel(
                repository = repository,
                preferences = preferences,
                appContext = context.applicationContext,
                mediaRepository = MediaRepository(context.applicationContext),
                studyContentCache = StudyContentCache(context.applicationContext),
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
