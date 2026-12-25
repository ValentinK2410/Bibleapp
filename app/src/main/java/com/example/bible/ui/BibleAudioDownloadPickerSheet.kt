package com.example.bible.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bible.R
import com.example.bible.data.AudioNarrator
import com.example.bible.data.BibleAudioDownloadQueue
import com.example.bible.data.BibleAudioNarrators
import com.example.bible.data.BibleAudioPreviewPlayer
import com.example.bible.data.BibleCanon
import com.example.bible.data.chapterCountForDownloadEntireBible
import com.example.bible.data.previewChapterForNarrator
import com.example.bible.service.BibleAudioDownloadService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleAudioDownloadPickerSheet(
    initialSelectedId: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val downloadState by BibleAudioDownloadQueue.state.collectAsStateWithLifecycle()
    val previewId by BibleAudioPreviewPlayer.playingNarratorId.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selected by remember {
        mutableStateOf(setOf(initialSelectedId))
    }

    DisposableEffect(Unit) {
        onDispose { BibleAudioPreviewPlayer.stop() }
    }

    val allIds = remember { BibleAudioNarrators.forPicker.map { it.id } }
    val totalSelectedChapters = remember(selected) {
        selected.sumOf { id ->
            chapterCountForDownloadEntireBible(BibleAudioNarrators.byId(id))
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!downloadState.running) BibleAudioPreviewPlayer.stop()
            onDismiss()
        },
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(
                    if (downloadState.running) Modifier else Modifier.fillMaxHeight(0.92f),
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
        ) {
            Text(
                stringResource(
                    if (downloadState.running) {
                        R.string.bible_audio_download_progress_title
                    } else {
                        R.string.bible_audio_download_sheet_title
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                stringResource(
                    if (downloadState.running) {
                        R.string.bible_audio_download_progress_hint
                    } else {
                        R.string.bible_audio_download_sheet_hint
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
            )

            if (downloadState.running) {
                DownloadProgressBlock(
                    done = downloadState.doneChapters,
                    total = downloadState.totalChapters,
                    currentLabel = downloadState.currentLabel,
                    errors = downloadState.errors,
                    onCancel = { BibleAudioDownloadService.cancel(context) },
                )
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { selected = allIds.toSet() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(stringResource(R.string.bible_audio_download_select_all))
                    }
                    TextButton(
                        onClick = { selected = emptySet() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(stringResource(R.string.bible_audio_download_select_none))
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 4.dp),
                ) {
                    items(BibleAudioNarrators.forPicker, key = { it.id }) { narrator ->
                        NarratorDownloadRow(
                            narrator = narrator,
                            checked = narrator.id in selected,
                            previewPlaying = previewId == narrator.id,
                            onToggle = {
                                selected = if (narrator.id in selected) {
                                    selected - narrator.id
                                } else {
                                    selected + narrator.id
                                }
                            },
                            onPreview = {
                                BibleAudioPreviewPlayer.previewSample(context, narrator.id) { err ->
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    }
                }

                HorizontalDivider(Modifier.padding(top = 8.dp, bottom = 8.dp))
                Text(
                    stringResource(
                        R.string.bible_audio_download_summary,
                        selected.size,
                        totalSelectedChapters,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (selected.isEmpty()) {
                            Toast.makeText(
                                context,
                                R.string.bible_audio_download_pick_one,
                                Toast.LENGTH_SHORT,
                            ).show()
                            return@Button
                        }
                        BibleAudioPreviewPlayer.stop()
                        BibleAudioDownloadService.start(context, selected.toList())
                        Toast.makeText(
                            context,
                            R.string.bible_audio_download_started,
                            Toast.LENGTH_LONG,
                        ).show()
                    },
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.bible_audio_download_start))
                }
            }

            if (downloadState.finished && !downloadState.running) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(
                        R.string.bible_audio_download_finished,
                        downloadState.doneChapters,
                        downloadState.errors,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                TextButton(
                    onClick = {
                        BibleAudioDownloadQueue.dismissFinished()
                        onDismiss()
                    },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.bible_audio_download_done_btn))
                }
            }
        }
    }
}

@Composable
private fun DownloadProgressBlock(
    done: Int,
    total: Int,
    currentLabel: String,
    errors: Int,
    onCancel: () -> Unit,
) {
    LinearProgressIndicator(
        progress = {
            if (total > 0) done.toFloat() / total else 0f
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.download_full_bible_progress, done, total),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
    )
    if (currentLabel.isNotBlank()) {
        Text(
            currentLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (errors > 0) {
        Text(
            stringResource(R.string.bible_audio_download_errors, errors),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
    Spacer(Modifier.height(12.dp))
    OutlinedButton(
        onClick = onCancel,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.bible_audio_download_cancel))
    }
}

@Composable
private fun NarratorDownloadRow(
    narrator: AudioNarrator,
    checked: Boolean,
    previewPlaying: Boolean,
    onToggle: () -> Unit,
    onPreview: () -> Unit,
) {
    val (bookId, chapter) = previewChapterForNarrator(narrator)
    val bookLabel = BibleCanon.byId(bookId)?.abbrRu ?: bookId
    val translation = narrator.translationLabel.ifBlank { narrator.name }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (checked) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
            )
            .clickable(onClick = onToggle)
            .padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
        )
        Column(Modifier.weight(1f)) {
            Text(
                narrator.pickerTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                translation,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(
                    R.string.bible_audio_download_sample,
                    bookLabel,
                    chapter,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FilledTonalIconButton(
            onClick = onPreview,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                if (previewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(R.string.bible_audio_download_preview),
            )
        }
    }
}
