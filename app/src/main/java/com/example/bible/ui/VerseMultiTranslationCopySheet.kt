package com.example.bible.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bible.R
import com.example.bible.data.BibleAudioVerseSheetPlayer
import com.example.bible.data.BibleLibrary
import com.example.bible.data.BiblePreferences
import com.example.bible.data.BibleRepository
import com.example.bible.data.TimemarkStore
import com.example.bible.data.TranslationId
import com.example.bible.data.narratorForCopySheet
import com.example.bible.data.synodalNarratorIds
import com.example.bible.data.translationHasCopySheetAudio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VerseMultiTranslationCopyLaunch(
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val currentVerse: Int,
    val chapterVerseCount: Int,
    val selectedVerses: Set<Int> = emptySet(),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseMultiTranslationCopySheet(
    launch: VerseMultiTranslationCopyLaunch,
    library: BibleLibrary? = null,
    onCopied: ((Set<Int>) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialRange = remember(launch) {
        VerseMultiTranslationCopy.defaultRange(
            currentVerse = launch.currentVerse,
            selectedVerses = launch.selectedVerses,
            chapterVerseCount = launch.chapterVerseCount,
        )
    }
    var fromText by remember(launch) { mutableStateOf(initialRange.from.toString()) }
    var toText by remember(launch) { mutableStateOf(initialRange.to.toString()) }
    var selected by remember {
        mutableStateOf(VerseMultiTranslationCopyPrefs.load(context))
    }
    var includeAudioLinks by remember {
        mutableStateOf(VerseMultiTranslationCopyPrefs.loadIncludeAudioLinks(context))
    }
    var copying by remember { mutableStateOf(false) }
    var rangeError by remember { mutableStateOf(false) }
    var listenVerse by remember(launch) { mutableStateOf(initialRange.from) }
    var synodalNarratorId by remember { mutableStateOf("bondarenko") }
    var synodalNarratorTouched by remember { mutableStateOf(false) }
    var audioError by remember { mutableStateOf<String?>(null) }

    val preferredNarratorId by remember {
        BiblePreferences(context.applicationContext).audioNarratorId
    }.collectAsState(initial = "bondarenko")
    val audioState by BibleAudioVerseSheetPlayer.state.collectAsState()

    LaunchedEffect(preferredNarratorId) {
        if (!synodalNarratorTouched && preferredNarratorId in synodalNarratorIds) {
            synodalNarratorId = preferredNarratorId
        }
    }

    DisposableEffect(Unit) {
        onDispose { BibleAudioVerseSheetPlayer.stop() }
    }

    val parsedRange = VerseMultiTranslationCopy.normalizeRange(
        fromRaw = fromText,
        toRaw = toText,
        chapterVerseCount = launch.chapterVerseCount,
        fallbackVerse = launch.currentVerse,
    )
    LaunchedEffect(parsedRange) {
        val range = parsedRange ?: return@LaunchedEffect
        if (listenVerse !in range.from..range.to) {
            listenVerse = range.from
            BibleAudioVerseSheetPlayer.stop()
        }
    }

    val maxVerse = launch.chapterVerseCount.coerceAtLeast(launch.currentVerse).coerceAtLeast(1)
    val summary = if (parsedRange != null && selected.isNotEmpty()) {
        stringResource(
            R.string.verse_copy_translations_summary,
            parsedRange.count,
            selected.size,
        )
    } else {
        stringResource(R.string.verse_copy_translations_pick_hint)
    }

    fun toggle(tid: TranslationId) {
        selected = if (tid in selected) selected - tid else selected + tid
    }

    fun cycleSynodalNarrator() {
        val ids = synodalNarratorIds
        val index = ids.indexOf(synodalNarratorId).let { if (it < 0) 0 else it }
        synodalNarratorId = ids[(index + 1) % ids.size]
        synodalNarratorTouched = true
        BibleAudioVerseSheetPlayer.stop()
    }

    fun playOrStop(translation: TranslationId) {
        val narrator = narratorForCopySheet(
            translation = translation,
            bookId = launch.bookId,
            preferredNarratorId = preferredNarratorId,
            synodalNarratorId = synodalNarratorId,
        ) ?: return
        if (BibleAudioVerseSheetPlayer.isActive(translation, listenVerse, narrator.id)) {
            BibleAudioVerseSheetPlayer.stop()
            return
        }
        audioError = null
        val verse = listenVerse
        scope.launch {
            val cues = withContext(Dispatchers.IO) {
                TimemarkStore.findProjectMatchingNarration(
                    context.applicationContext,
                    translation.code,
                    launch.bookId,
                    launch.chapter,
                    narrator.id,
                )?.cues.orEmpty()
            }
            BibleAudioVerseSheetPlayer.play(
                context = context,
                translation = translation,
                narrator = narrator,
                bookId = launch.bookId,
                chapter = launch.chapter,
                verse = verse,
                cues = cues,
                onError = { message -> audioError = message },
            )
        }
    }

    fun copyNow() {
        val range = parsedRange
        if (range == null) {
            rangeError = true
            return
        }
        if (selected.isEmpty()) {
            Toast.makeText(context, R.string.verse_copy_translations_none, Toast.LENGTH_SHORT).show()
            return
        }
        rangeError = false
        copying = true
        BibleAudioVerseSheetPlayer.stop()
        val translations = VerseMultiTranslationCopy.orderedSelection(selected)
        val missingVerse = context.getString(R.string.verse_copy_translations_missing_verse)
        val missingChapter = context.getString(R.string.verse_copy_translations_missing_chapter)
        val withLinks = includeAudioLinks
        scope.launch {
            val blocks = withContext(Dispatchers.IO) {
                loadTranslationBlocks(
                    context = context,
                    library = library,
                    bookId = launch.bookId,
                    chapter = launch.chapter,
                    translations = translations,
                )
            }
            copying = false
            if (!VerseMultiTranslationCopy.hasAnyVerseText(blocks, range)) {
                Toast.makeText(
                    context,
                    R.string.verse_copy_translations_failed,
                    Toast.LENGTH_SHORT,
                ).show()
                return@launch
            }
            val text = VerseMultiTranslationCopy.format(
                bookName = launch.bookName,
                chapter = launch.chapter,
                range = range,
                blocks = blocks,
                missingVerseText = missingVerse,
                missingChapterText = missingChapter,
                bookId = launch.bookId,
                includeAudioLinks = withLinks,
            )
            if (text.isBlank()) {
                Toast.makeText(
                    context,
                    R.string.verse_copy_translations_failed,
                    Toast.LENGTH_SHORT,
                ).show()
                return@launch
            }
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("verses", text))
            VerseMultiTranslationCopyPrefs.save(context, translations)
            VerseMultiTranslationCopyPrefs.saveIncludeAudioLinks(context, withLinks)
            Toast.makeText(context, R.string.verse_copied, Toast.LENGTH_SHORT).show()
            onCopied?.invoke(range.verseNumbers.toSet())
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!copying) {
                BibleAudioVerseSheetPlayer.stop()
                onDismiss()
            }
        },
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.verse_copy_translations_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(
                        R.string.verse_copy_translations_range_hint,
                        maxVerse,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = fromText,
                        onValueChange = {
                            fromText = it.filter { ch -> ch.isDigit() }.take(3)
                            rangeError = false
                        },
                        label = { Text(stringResource(R.string.verse_copy_translations_from)) },
                        singleLine = true,
                        isError = rangeError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = toText,
                        onValueChange = {
                            toText = it.filter { ch -> ch.isDigit() }.take(3)
                            rangeError = false
                        },
                        label = { Text(stringResource(R.string.verse_copy_translations_to)) },
                        singleLine = true,
                        isError = rangeError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rangeError) {
                    Text(
                        text = stringResource(R.string.verse_copy_translations_range_error, maxVerse),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (parsedRange != null && parsedRange.count > 1) {
                    Text(
                        text = stringResource(R.string.verse_copy_translations_listen_verse),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        parsedRange.verseNumbers.forEach { verse ->
                            FilterChip(
                                selected = listenVerse == verse,
                                onClick = {
                                    if (listenVerse != verse) {
                                        listenVerse = verse
                                        BibleAudioVerseSheetPlayer.stop()
                                    }
                                },
                                label = { Text(verse.toString()) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.verse_copy_translations_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(onClick = { selected = VerseMultiTranslationCopy.defaultTextSelection() }) {
                        Text(stringResource(R.string.verse_copy_translations_all_text))
                    }
                    TextButton(onClick = { selected = VerseMultiTranslationCopy.allTranslations.toSet() }) {
                        Text(stringResource(R.string.verse_copy_translations_select_all))
                    }
                    TextButton(onClick = { selected = emptySet() }) {
                        Text(stringResource(R.string.verse_copy_translations_select_none))
                    }
                }
                VerseMultiTranslationCopy.textTranslations.forEach { tid ->
                    TranslationCheckRow(
                        translation = tid,
                        checked = tid in selected,
                        bookId = launch.bookId,
                        chapter = launch.chapter,
                        preferredNarratorId = preferredNarratorId,
                        synodalNarratorId = synodalNarratorId,
                        listenVerse = listenVerse,
                        audioPlaying = audioState.isPlaying,
                        audioLoading = audioState.isLoading,
                        audioTranslation = audioState.translation,
                        audioVerse = audioState.verse,
                        audioNarratorId = audioState.narratorId,
                        onToggle = { toggle(tid) },
                        onPlay = { playOrStop(tid) },
                        onCycleNarrator = if (tid == TranslationId.SYNODAL) {
                            { cycleSynodalNarrator() }
                        } else {
                            null
                        },
                    )
                }
                Text(
                    text = stringResource(R.string.verse_copy_translations_interlinear_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = stringResource(R.string.verse_copy_translations_interlinear_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                VerseMultiTranslationCopy.interlinearTranslations.forEach { tid ->
                    TranslationCheckRow(
                        translation = tid,
                        checked = tid in selected,
                        bookId = launch.bookId,
                        chapter = launch.chapter,
                        preferredNarratorId = preferredNarratorId,
                        synodalNarratorId = synodalNarratorId,
                        listenVerse = listenVerse,
                        audioPlaying = audioState.isPlaying,
                        audioLoading = audioState.isLoading,
                        audioTranslation = audioState.translation,
                        audioVerse = audioState.verse,
                        audioNarratorId = audioState.narratorId,
                        onToggle = { toggle(tid) },
                        onPlay = { playOrStop(tid) },
                    )
                }
                val playingWithoutMarks = (audioState.isPlaying || audioState.isLoading) &&
                    !audioState.usedTimemarks
                if (playingWithoutMarks) {
                    Text(
                        text = stringResource(R.string.verse_copy_translations_no_timemarks),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                val shownError = audioError ?: audioState.error
                if (!shownError.isNullOrBlank()) {
                    Text(
                        text = shownError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            includeAudioLinks = !includeAudioLinks
                            VerseMultiTranslationCopyPrefs.saveIncludeAudioLinks(context, includeAudioLinks)
                        }
                        .padding(top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = includeAudioLinks,
                        onCheckedChange = {
                            includeAudioLinks = it
                            VerseMultiTranslationCopyPrefs.saveIncludeAudioLinks(context, it)
                        },
                    )
                    Text(
                        text = stringResource(R.string.verse_copy_translations_add_audio_links),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            }
            Button(
                onClick = { copyNow() },
                enabled = !copying,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (copying) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .width(18.dp)
                            .height(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.verse_copy_translations_loading))
                } else {
                    Text(stringResource(R.string.verse_copy_audio_link_copy))
                }
            }
        }
    }
}

@Composable
private fun TranslationCheckRow(
    translation: TranslationId,
    checked: Boolean,
    bookId: String,
    chapter: Int,
    preferredNarratorId: String,
    synodalNarratorId: String,
    listenVerse: Int,
    audioPlaying: Boolean,
    audioLoading: Boolean,
    audioTranslation: TranslationId?,
    audioVerse: Int,
    audioNarratorId: String,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
    onCycleNarrator: (() -> Unit)? = null,
) {
    val hasAudio = translationHasCopySheetAudio(
        translation = translation,
        bookId = bookId,
        chapter = chapter,
        preferredNarratorId = preferredNarratorId,
        synodalNarratorId = synodalNarratorId,
    )
    val narrator = narratorForCopySheet(
        translation = translation,
        bookId = bookId,
        preferredNarratorId = preferredNarratorId,
        synodalNarratorId = synodalNarratorId,
    )
    val isThis = narrator != null &&
        audioTranslation == translation &&
        audioVerse == listenVerse &&
        audioNarratorId == narrator.id &&
        (audioPlaying || audioLoading)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            Column(Modifier.weight(1f)) {
                Text(
                    text = translation.labelRu,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (onCycleNarrator != null && narrator != null) {
                    Text(
                        text = narrator.pickerTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(onClick = onCycleNarrator),
                    )
                }
            }
        }
        if (hasAudio) {
            IconButton(onClick = onPlay) {
                when {
                    isThis && audioLoading -> CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                    isThis && audioPlaying -> Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = stringResource(R.string.verse_copy_translations_stop),
                    )
                    else -> Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = stringResource(
                            R.string.verse_copy_translations_listen,
                            listenVerse,
                        ),
                    )
                }
            }
        }
    }
}

private fun loadTranslationBlocks(
    context: Context,
    library: BibleLibrary?,
    bookId: String,
    chapter: Int,
    translations: List<TranslationId>,
): List<TranslationCopyBlock> {
    val lib = library ?: runCatching {
        BibleRepository(context.applicationContext).loadLibrary()
    }.getOrNull()
    return translations.map { tid ->
        val chapterObj = runCatching { lib?.loadChapter(tid, bookId, chapter) }.getOrNull()
        val texts = chapterObj?.verses
            ?.associate { verse -> verse.number to verse.text }
            ?.takeIf { it.isNotEmpty() }
        TranslationCopyBlock(translation = tid, verseTexts = texts)
    }
}
