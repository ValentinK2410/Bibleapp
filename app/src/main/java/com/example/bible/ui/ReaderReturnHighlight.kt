package com.example.bible.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Подсветка стиха после возврата. Гаснет сама и снимается при прокрутке после установки списка. */
@Composable
internal fun rememberReturnVerseHighlight(
    requestedVerse: Int,
    listState: LazyListState,
    onCleared: () -> Unit,
): Int {
    var verse by remember(requestedVerse) { mutableIntStateOf(requestedVerse.coerceAtLeast(0)) }
    LaunchedEffect(listState, requestedVerse) {
        if (requestedVerse <= 0) return@LaunchedEffect
        delay(700)
        var sawIdle = !listState.isScrollInProgress
        snapshotFlow { listState.isScrollInProgress }
            .collect { scrolling ->
                if (!scrolling) {
                    sawIdle = true
                } else if (sawIdle && verse > 0) {
                    verse = 0
                    onCleared()
                }
            }
    }
    LaunchedEffect(requestedVerse) {
        if (requestedVerse <= 0) return@LaunchedEffect
        delay(2_600)
        if (verse == requestedVerse) {
            verse = 0
            onCleared()
        }
    }
    return verse
}

/** Заливка из цветов темы: видна и в светлой, и в тёмной схеме. */
@Composable
internal fun Modifier.readerReturnVerseHighlight(active: Boolean): Modifier {
    if (!active) return this
    val scheme = MaterialTheme.colorScheme
    val alpha = remember { Animatable(0.34f) }
    LaunchedEffect(Unit) {
        delay(1_400)
        alpha.animateTo(0f, tween(durationMillis = 1_000))
    }
    val strength = (alpha.value / 0.34f).coerceIn(0f, 1f)
    if (strength <= 0.01f) return this
    val shape = RoundedCornerShape(10.dp)
    return this
        .background(scheme.primaryContainer.copy(alpha = 0.78f * strength), shape)
        .border(1.5.dp, scheme.primary.copy(alpha = 0.85f * strength), shape)
        .padding(horizontal = 6.dp, vertical = 3.dp)
}
