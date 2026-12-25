package com.example.bible.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.bible.R
import com.example.bible.data.BibleLibrary
import com.example.bible.data.BibleRepository
import com.example.bible.data.TranslationId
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
    var copying by remember { mutableStateOf(false) }
    var rangeError by remember { mutableStateOf(false) }

    val parsedRange = VerseMultiTranslationCopy.normalizeRange(
        fromRaw = fromText,
        toRaw = toText,
        chapterVerseCount = launch.chapterVerseCount,
        fallbackVerse = launch.currentVerse,
    )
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
        val translations = VerseMultiTranslationCopy.orderedSelection(selected)
        val missingVerse = context.getString(R.string.verse_copy_translations_missing_verse)
        val missingChapter = context.getString(R.string.verse_copy_translations_missing_chapter)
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
            Toast.makeText(context, R.string.verse_copied, Toast.LENGTH_SHORT).show()
            onCopied?.invoke(range.verseNumbers.toSet())
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!copying) onDismiss() },
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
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
                    onToggle = { toggle(tid) },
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
                    onToggle = { toggle(tid) },
                )
            }
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
            )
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
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Text(
            text = translation.labelRu,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
        )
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
