package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.S

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.player.Song
import com.eyadmkv.nagham.data.player.durationMillis
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.EqualiserBars
import com.eyadmkv.nagham.ui.components.GroupRow
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.SectionHead
import com.eyadmkv.nagham.ui.formatCount
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.formatSpan
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Queue. A grab handle, the now-playing card, what plays next, then what played before.
 * Render: mockups/screens/45-queue.png.
 */
@Composable
fun QueueScreen(
    /**
     * The session's own queue in play order, and where the playing entry sits in it.
     *
     * The screen used to be handed "the first five other songs in the library" and an empty
     * history, which is not the queue: tapping a row replaced the real queue with those five.
     * What is shown here is what will actually play, and a row jumps the session to its own
     * position instead of rebuilding the queue around it.
     */
    queue: List<Song>,
    queueIndex: Int,
    player: PlayerUiState,
    arabicDigits: Boolean,
    onJump: (Int) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    val current = queue.getOrNull(queueIndex)
    val upcoming = if (queueIndex in queue.indices) queue.drop(queueIndex + 1) else emptyList()
    val history = if (queueIndex in queue.indices) queue.take(queueIndex) else queue
    val upcomingStart = queueIndex + 1
    val upcomingMs = upcoming.sumOf { it.durationMillis() }
    val scope = rememberCoroutineScope()
    val reduceMotion = com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current
    val pull = remember { Animatable(0f) }
    val dismissAt = with(LocalDensity.current) { 110.dp.toPx() }
    Box(modifier.fillMaxSize()) {
        // The scrim: the queue is a modal sheet, so a tap on it dismisses.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x6B100E0C))
                .pointerInput(Unit) { detectTapGestures { onClose() } }
                .testTag("sheet-scrim"),
        )
        androidx.activity.compose.BackHandler(onBack = onClose)
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .offset { IntOffset(0, pull.value.roundToInt()) }
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, delta ->
                                change.consume()
                                scope.launch {
                                    val next = pull.value + if (delta > 0) delta * 0.92f else delta * 0.3f
                                    pull.snapTo(next.coerceIn(-16f, 4000f))
                                }
                            },
                            onDragEnd = {
                                scope.launch {
                                    if (pull.value > dismissAt) {
                                        onClose()
                                        pull.snapTo(0f)
                                    } else if (reduceMotion) pull.snapTo(0f)
                                    else pull.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(width = 32.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }

            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(S.s198, style = NaghamType.sheetTitle, color = MaterialTheme.colorScheme.onSurface)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        S.s232,
                        style = NaghamType.sectionAction,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onClear),
                    )
                    IconBtn(Ic.close, S.s058, onClose, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (current != null) {
                Row(
                    Modifier
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Artwork(uri = current.thumbnailUrl, size = 52.dp, corner = 6.dp, placeholderGlyph = 18.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            S.s265,
                            style = NaghamType.cardLabel,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            current.title,
                            style = NaghamType.rowTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Text(
                            listOfNotNull(
                                current.albumName?.takeIf { it.isNotBlank() },
                                current.artist.takeIf { it.isNotBlank() },
                            ).joinToString(" · "),
                            style = NaghamType.rowSub,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                    }
                    if (player.isPlaying) EqualiserBars(height = 14.dp)
                }
            }

            if (upcoming.isNotEmpty()) {
                SectionHead(
                    title = S.s090,
                    count = buildString {
                        append(songs(upcoming.size, arabicDigits))
                        if (upcomingMs > 0) {
                            append(" · ")
                            append(formatSpan(upcomingMs, arabicDigits))
                        }
                    },
                )
                GroupedList {
                    upcoming.forEachIndexed { index, track ->
                        GroupRow(
                            title = track.title,
                            subtitle = track.artist,
                            artUri = track.thumbnailUrl,
                            height = 58.dp,
                            artSize = 44.dp,
                            leading = {
                                Text(
                                    formatCount(index + 1, arabicDigits),
                                    style = NaghamType.duration,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            showDivider = index != upcoming.lastIndex,
                            onClick = { onJump(upcomingStart + index) },
                            trailing = {
                                Text(
                                    formatDuration(track.durationMillis(), arabicDigits),
                                    style = NaghamType.duration,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                    }
                }
            }

            if (history.isNotEmpty()) {
                SectionHead(title = S.s038, count = formatCount(history.size, arabicDigits))
                GroupedList {
                    history.forEachIndexed { index, track ->
                        GroupRow(
                            title = track.title,
                            subtitle = track.artist,
                            artUri = track.thumbnailUrl,
                            height = 58.dp,
                            artSize = 44.dp,
                            showDivider = index != history.lastIndex,
                            onClick = { onJump(index) },
                            trailing = {
                                Text(
                                    formatDuration(track.durationMillis(), arabicDigits),
                                    style = NaghamType.duration,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(bottomPadding))
        }
    }
}
