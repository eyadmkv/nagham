package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.isThePlayingTrack
import com.eyadmkv.nagham.ui.S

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.components.InsetDivider
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Folder contents: the breadcrumb, the folder's own header, play-all, then its tracks.
 * Render: mockups/screens/12-folder-contents.png.
 */
@Composable
fun FolderContentsScreen(
    crumbs: List<String>,
    folderName: String,
    tracks: List<Track>,
    player: PlayerUiState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onMore: () -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        LazyColumn(Modifier.fillMaxSize().padding(top = topInset)) {
            item {
                Row(
                    Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconBtn(Ic.chevronRight, S.s178, onClick = onBack, tint = MaterialTheme.colorScheme.onSurface)
                    IconBtn(Ic.ellipsis, S.s123, onClick = onMore)
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    crumbs.forEachIndexed { index, crumb ->
                        val current = index == crumbs.lastIndex
                        Text(
                            crumb,
                            style = NaghamType.breadcrumb,
                            color = if (current) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        if (!current) {
                            Text(
                                "/",
                                style = NaghamType.breadcrumb,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(folderName, style = NaghamType.folderTitle, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        songs(tracks.size, arabicDigits),
                        style = NaghamType.listSub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPlayAll),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Ic(Ic.play, 16.dp, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text(S.s154, style = NaghamType.rowTitle, color = MaterialTheme.colorScheme.primary)
                }
            }
            itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                val playing = track.isThePlayingTrack(player)
                Column(Modifier.fillMaxWidth().clickable { onPlay(tracks, index) }) {
                    // The mockup's row is 60dp with its hairline inside that height
                    // (mockups/source/base.css: `.li{height:60px}` with a 1px `::after` at the
                    // bottom), so the pitch is 60dp. Drawing the divider as a sibling made it
                    // 65dp and pushed every row after the first down.
                    Box(Modifier.fillMaxWidth().height(60.dp)) {
                        Row(
                            Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box {
                                Artwork(uri = track.artUri, size = 48.dp, corner = 8.dp, placeholderGlyph = 16.dp)
                                if (playing && player.isPlaying) {
                                    Box(
                                        Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                                            .background(androidx.compose.ui.graphics.Color(0x73151311)),
                                        contentAlignment = Alignment.Center,
                                    ) { EqualiserBars(height = 14.dp) }
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    style = NaghamType.rowTitle,
                                    color = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    if (track.artist.isBlank()) track.album else track.artist,
                                    style = NaghamType.rowSub,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 1.dp),
                                )
                            }
                            Text(
                                formatDuration(track.durationMs, arabicDigits),
                                style = NaghamType.duration,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (index != tracks.lastIndex) {
                            InsetDivider(
                                start = 76.dp,
                                end = 16.dp,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(bottomPadding)) }
        }
    }
}
