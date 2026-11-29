package com.example.bible.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.bible.data.MediaDownloadItem
import com.example.bible.data.MediaDownloadItemStatus
import com.example.bible.data.MediaDownloadQueue
import com.example.bible.data.MediaDownloadSize
import com.example.bible.data.MediaDownloadState
import com.example.bible.data.activeCount
import com.example.bible.data.isBackgroundAudio
import com.example.bible.data.sectionItems
import com.example.bible.service.MediaDownloadService
import java.util.UUID

/** Кнопка в топе «Видео» и «Аудио»: значок и число файлов, которые ещё качаются. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveDownloadsButton(audio: Boolean) {
    val context = LocalContext.current
    val state by MediaDownloadQueue.state.collectAsStateWithLifecycle()
    val active = state.activeCount(audio)
    var open by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        BadgedBox(
            badge = {
                if (active > 0) {
                    Badge {
                        Text(active.coerceAtMost(99).toString())
                    }
                }
            },
        ) {
            Icon(
                Icons.Filled.Downloading,
                contentDescription = stringResource(R.string.media_active_downloads),
            )
        }
    }
    if (open) {
        ActiveDownloadsSheet(
            audio = audio,
            state = state,
            onPause = { MediaDownloadService.pauseItem(context, it) },
            onResume = { MediaDownloadService.resumeItem(context, it) },
            onCancel = { MediaDownloadService.cancelItem(context, it) },
            onRetry = { item ->
                MediaDownloadQueue.removeItem(item.id)
                MediaDownloadService.enqueue(
                    context,
                    listOf(item.task.copy(id = UUID.randomUUID().toString())),
                )
            },
            onClearFinished = {
                MediaDownloadQueue.clearFinishedWhere { it.isBackgroundAudio() == audio }
            },
            onDismiss = { open = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveDownloadsSheet(
    audio: Boolean,
    state: MediaDownloadState,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (MediaDownloadItem) -> Unit,
    onClearFinished: () -> Unit,
    onDismiss: () -> Unit,
) {
    val rows = state.sectionItems(audio)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        ) {
            Text(
                stringResource(R.string.media_active_downloads),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (rows.any { it.status.terminal }) {
                TextButton(onClick = onClearFinished) {
                    Text(stringResource(R.string.media_download_clear_finished))
                }
            }
            Spacer(Modifier.height(4.dp))
            if (rows.isEmpty()) {
                Text(
                    stringResource(R.string.media_active_downloads_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(rows, key = { it.id }) { item ->
                        ActiveDownloadRow(
                            item = item,
                            onPause = { onPause(item.id) },
                            onResume = { onResume(item.id) },
                            onCancel = { onCancel(item.id) },
                            onRetry = { onRetry(item) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveDownloadRow(
    item: MediaDownloadItem,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
) {
    val statusLabel = when (item.status) {
        MediaDownloadItemStatus.RUNNING ->
            if (item.progress >= 0f) {
                "${item.progress.toInt()}%"
            } else {
                stringResource(R.string.media_download_preparing)
            }
        MediaDownloadItemStatus.QUEUED -> stringResource(R.string.media_download_item_waiting)
        MediaDownloadItemStatus.PAUSED -> stringResource(R.string.media_download_item_paused)
        MediaDownloadItemStatus.DONE -> stringResource(R.string.media_download_item_done)
        MediaDownloadItemStatus.SKIPPED -> stringResource(R.string.media_download_skip_existing)
        MediaDownloadItemStatus.FAILED ->
            item.message.ifBlank { stringResource(R.string.media_download_item_failed) }
    }
    val size = MediaDownloadSize.sizeCaption(
        percent = if (item.status == MediaDownloadItemStatus.DONE) 100f else item.progress,
        totalBytes = item.totalBytes,
    )
    val subtitle = if (size.isBlank()) statusLabel else "$statusLabel · $size"
    val statusColor = when (item.status) {
        MediaDownloadItemStatus.DONE, MediaDownloadItemStatus.SKIPPED -> MaterialTheme.colorScheme.tertiary
        MediaDownloadItemStatus.FAILED -> MaterialTheme.colorScheme.error
        MediaDownloadItemStatus.RUNNING -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (item.status == MediaDownloadItemStatus.RUNNING) {
            statusColor.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(width = 3.dp, height = 32.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(statusColor.copy(alpha = 0.7f)),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.status == MediaDownloadItemStatus.RUNNING ||
                    item.status == MediaDownloadItemStatus.PAUSED
                ) {
                    Spacer(Modifier.height(5.dp))
                    if (item.progress >= 0f) {
                        LinearProgressIndicator(
                            progress = { (item.progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = statusColor,
                            trackColor = statusColor.copy(alpha = 0.16f),
                        )
                    } else if (item.status == MediaDownloadItemStatus.RUNNING) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = statusColor,
                            trackColor = statusColor.copy(alpha = 0.16f),
                        )
                    }
                }
            }
            when (item.status) {
                MediaDownloadItemStatus.RUNNING, MediaDownloadItemStatus.QUEUED -> {
                    IconButton(onClick = onPause) {
                        Icon(
                            Icons.Filled.Pause,
                            contentDescription = stringResource(R.string.media_download_item_pause),
                        )
                    }
                }
                MediaDownloadItemStatus.PAUSED -> {
                    IconButton(onClick = onResume) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.media_download_item_resume),
                        )
                    }
                }
                MediaDownloadItemStatus.FAILED -> {
                    IconButton(onClick = onRetry) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.media_download_item_retry),
                        )
                    }
                }
                else -> Unit
            }
            if (!item.status.terminal) {
                IconButton(onClick = onCancel) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(R.string.media_download_item_remove),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
