package com.eyadmkv.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Album
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.FilledButton
import com.eyadmkv.nagham.ui.components.GroupRow
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.components.SectionHead
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Artist. A round 108dp portrait, the name, the counts, then the artist's albums as a shelf
 * and their most played tracks. Render: mockups/screens/43-artist.png.
 */
@Composable
fun ArtistScreen(
    name: String,
    albums: List<Album>,
    tracks: List<Track>,
    player: PlayerUiState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onBack: () -> Unit,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxSize().padding(top = topInset)) {
        item {
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconBtn(Ic.chevronRight, "رجوع", onClick = onBack, tint = MaterialTheme.colorScheme.onSurface)
                IconBtn(Ic.ellipsis, "المزيد", onClick = {})
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Artwork(
                    uri = albums.firstOrNull()?.artUri,
                    size = 108.dp,
                    corner = 54.dp,
                    placeholderGlyph = 30.dp,
                )
                Text(
                    name,
                    style = NaghamType.headline,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp),
                )
                Text(
                    "${com.eyadmkv.nagham.ui.albums(albums.size, arabicDigits)} · ${songs(tracks.size, arabicDigits)}",
                    style = NaghamType.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 5.dp),
                )
                Row(
                    Modifier.padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledButton(
                        label = "تشغيل",
                        glyph = Ic.play,
                        onClick = { if (tracks.isNotEmpty()) onPlay(tracks, 0) },
                    )
                    IconBtn(Ic.shuffle, "عشوائي", onClick = { if (tracks.isNotEmpty()) onPlay(tracks.shuffled(), 0) })
                    IconBtn(Ic.listPlus, "أضف إلى قائمة", onClick = {})
                }
            }
        }
        if (albums.isNotEmpty()) {
            item {
                SectionHead(
                    title = "ألبومات",
                    modifier = Modifier.padding(top = 22.dp, bottom = 12.dp),
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(albums.size) { index ->
                        val album = albums[index]
                        Column(
                            Modifier.clickable {
                                val albumTracks = tracks.filter { it.albumId == album.id }
                                if (albumTracks.isNotEmpty()) onPlay(albumTracks, 0)
                            },
                        ) {
                            Artwork(uri = album.artUri, size = 104.dp, corner = 6.dp, placeholderGlyph = 26.dp)
                            Text(
                                album.title,
                                style = NaghamType.cardTitle,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 7.dp),
                            )
                            Text(
                                album.artist,
                                style = NaghamType.cardArtist,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 1.dp),
                            )
                        }
                    }
                }
            }
        }
        item {
            SectionHead(
                title = "الأكثر استماعًا",
                action = "من مكتبتك",
                modifier = Modifier.padding(top = 22.dp, bottom = 12.dp),
            )
        }
        item {
            GroupedList {
                tracks.take(6).forEachIndexed { index, track ->
                    val playing = player.title == track.title && player.title.isNotEmpty()
                    GroupRow(
                        title = track.title,
                        subtitle = track.album,
                        artUri = track.artUri,
                        height = 58.dp,
                        artSize = 44.dp,
                        playing = playing && player.isPlaying,
                        showDivider = index != tracks.take(6).lastIndex,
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
        }
        item { Spacer(Modifier.height(bottomPadding)) }
    }
}
