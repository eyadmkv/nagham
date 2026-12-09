package com.eyadmkv.nagham.ui.screens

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
import com.eyadmkv.nagham.data.model.Track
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
    current: Track?,
    upcoming: List<Track>,
    history: List<Track>,
    player: PlayerUiState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onClear: () -> Unit,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    val upcomingMs = upcoming.sumOf { it.durationMs }
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = topInset)) {
            Box(
                Modifier.padding(top = 8.dp).size(width = 32.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
                    .align(Alignment.CenterHorizontally),
            )

            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("قائمة الانتظار", style = NaghamType.sheetTitle, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "مسح",
                    style = NaghamType.sectionAction,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onClear),
                )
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
                    Artwork(uri = current.artUri, size = 52.dp, corner = 6.dp, placeholderGlyph = 18.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            "يُشغَّل الآن",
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
                            if (current.artist.isBlank()) current.album else "${current.album} · ${current.artist}",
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
                    title = "التالي",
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
                            artUri = track.artUri,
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
                            onClick = { onPlay(upcoming, index) },
                            trailing = {
                                Text(
                                    formatDuration(track.durationMs, arabicDigits),
                                    style = NaghamType.duration,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                    }
                }
            }

            if (history.isNotEmpty()) {
                SectionHead(title = "آخر ما شُغِّل", count = formatCount(history.size, arabicDigits))
                GroupedList {
                    history.forEachIndexed { index, track ->
                        GroupRow(
                            title = track.title,
                            subtitle = track.artist,
                            artUri = track.artUri,
                            height = 58.dp,
                            artSize = 44.dp,
                            showDivider = index != history.lastIndex,
                            onClick = { onPlay(history, index) },
                            trailing = {
                                Text(
                                    formatDuration(track.durationMs, arabicDigits),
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
