package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.eyadmkv.nagham.data.model.Album
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.FilledButton
import com.eyadmkv.nagham.ui.components.GroupRow
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.formatCount
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Album. The cover's own colour washes the top of the screen, the 164dp sleeve sits on it,
 * then the title block, the play row and the numbered track list. Render:
 * mockups/screens/42-album.png.
 */
@Composable
fun AlbumScreen(
    album: Album,
    tracks: List<Track>,
    player: PlayerUiState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenPlayer: () -> Unit = {},
    onBack: () -> Unit,
    onMore: () -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    val totalMs = tracks.sumOf { it.durationMs }
    val metaLine = buildString {
        if (album.year > 0) {
            append(formatCount(album.year, arabicDigits))
            append(" · ")
        }
        append(songs(tracks.size, arabicDigits))
        if (totalMs > 0) {
            append(" · ")
            append(com.eyadmkv.nagham.ui.formatSpan(totalMs, arabicDigits))
        }
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // The cover's colour, washed and blurred behind the header.
        if (album.artUri.isNotBlank()) {
            Box(Modifier.fillMaxWidth().height(340.dp)) {
                AsyncImage(
                    model = album.artUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.32f,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.40f),
                                0.58f to MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                                1f to MaterialTheme.colorScheme.surface,
                            ),
                        ),
                )
            }
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = topInset)) {
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconBtn(Ic.chevronRight, S.s178, onClick = onBack, tint = MaterialTheme.colorScheme.onSurface)
                IconBtn(Ic.ellipsis, S.s123, onClick = onMore)
            }

            // Tapping the sleeve opens the player, and its bounds start the container transform.
            var sleeve by remember { mutableStateOf(Rect.Zero) }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Artwork(
                    uri = album.artUri,
                    size = 164.dp,
                    corner = 6.dp,
                    placeholderGlyph = 40.dp,
                    modifier = Modifier
                        .onGloballyPositioned { sleeve = it.boundsInRoot() }
                        .clickable {
                            com.eyadmkv.nagham.ui.components.ContainerOrigin.kind =
                                com.eyadmkv.nagham.ui.components.ContainerOrigin.Kind.Sleeve
                            com.eyadmkv.nagham.ui.components.ContainerOrigin.rect = sleeve
                            onOpenPlayer()
                        },
                )
            }

            Text(
                album.title,
                style = NaghamType.albumTitle,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp),
            )
            Text(
                album.artist,
                style = NaghamType.playerSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 4.dp),
            )
            Text(
                metaLine,
                style = NaghamType.seekTime,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 5.dp),
            )

            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledButton(
                    label = S.s152,
                    glyph = Ic.play,
                    onClick = { if (tracks.isNotEmpty()) onPlay(tracks, 0) },
                    modifier = Modifier.weight(1f),
                )
                IconBtn(Ic.shuffle, S.s188, onClick = { if (tracks.isNotEmpty()) onPlay(tracks.shuffled(), 0) })

            }

            Spacer(Modifier.height(12.dp))

            GroupedList {
                tracks.forEachIndexed { index, track ->
                    val playing = player.title == track.title && player.title.isNotEmpty()
                    GroupRow(
                        title = track.title,
                        subtitle = if (track.artist != album.artist) track.artist else "",
                        artUri = null,
                        height = 58.dp,
                        artSize = 0.dp,
                        leading = {
                            Text(
                                formatCount(index + 1, arabicDigits),
                                style = NaghamType.duration,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(width = 16.dp, height = 16.dp),
                                textAlign = TextAlign.Center,
                            )
                        },
                        playing = playing && player.isPlaying,
                        highlightTitle = true,
                        showDivider = index != tracks.lastIndex,
                        onClick = { onPlay(tracks, index) },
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

            Spacer(Modifier.height(bottomPadding))
        }
    }
}
