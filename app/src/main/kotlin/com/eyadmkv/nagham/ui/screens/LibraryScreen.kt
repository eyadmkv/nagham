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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.GroupRow
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.CollapsingTitle
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.components.SectionHead
import com.eyadmkv.nagham.ui.formatCount
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.theme.NaghamType

private enum class LibTab(val label: String) {
    Songs(S.s078),
    Albums(S.s082),
    Artists(S.s114),
    Folders(S.s121),
}

/**
 * Library — المكتبة. One large title with the sort and overflow actions beside it, a
 * segmented control for the four cuts of the same list, then either the album shelf plus the
 * grouped song list or the chosen cut. Render: mockups/screens/31-library-after.png.
 */
@Composable
fun LibraryScreen(
    state: LibraryState,
    player: PlayerUiState,
    arabicDigits: Boolean,
    sortOrder: String = "title",
    onCycleSort: () -> Unit = {},
    onPlay: (List<Track>, Int) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenAlbum: (com.eyadmkv.nagham.data.model.Album) -> Unit = {},
    onMore: () -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    val library = state.library
    var tab by remember { mutableStateOf(LibTab.Songs) }
    val tracks = remember(library, sortOrder) {
        when (sortOrder) {
            "artist" -> library.tracks.sortedWith(compareBy({ it.artist }, { it.title }))
            "recent" -> library.tracks.sortedByDescending { it.dateAdded }
            else -> library.tracks.sortedBy { it.title }
        }
    }
    // One scroll position per tab: a single state carried the Songs offset into Albums, so
    // switching tabs landed halfway down a list the person had not scrolled.
    val songsState = androidx.compose.foundation.lazy.rememberLazyListState()
    val albumsState = androidx.compose.foundation.lazy.rememberLazyListState()
    val artistsState = androidx.compose.foundation.lazy.rememberLazyListState()
    val foldersState = androidx.compose.foundation.lazy.rememberLazyListState()
    val listState = when (tab) {
        LibTab.Songs -> songsState
        LibTab.Albums -> albumsState
        LibTab.Artists -> artistsState
        LibTab.Folders -> foldersState
    }
    val collapse = if (listState.firstVisibleItemIndex > 0) 1f
        else (listState.firstVisibleItemScrollOffset / 150f).coerceIn(0f, 1f)

    Column(modifier.fillMaxSize().padding(top = topInset)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CollapsingTitle(
                title = S.s128,
                progress = collapse,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconBtn(Ic.arrowUpDown, S.s150, onClick = onCycleSort)
                IconBtn(Ic.ellipsis, S.s123, onClick = onMore)
            }
        }

        Segmented(
            options = LibTab.entries.map { it.label },
            selected = LibTab.entries.indexOf(tab),
            onSelect = { tab = LibTab.entries[it] },
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
        )

        when (tab) {
            LibTab.Songs -> LazyColumn(Modifier.fillMaxSize(), state = listState) {
                item {
                    SectionHead(
                        title = S.s054,
                        action = S.s116,
                        modifier = Modifier.padding(top = 22.dp, bottom = 12.dp),
                    )
                }
                item {
                    LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(library.albums.take(12).size) { index ->
                            val album = library.albums[index]
                            AlbumCard(album = album, onClick = { onOpenAlbum(album) })
                        }
                    }
                }
                item {
                    SectionHead(
                        title = S.s202,
                        count = formatCount(tracks.size, arabicDigits),
                        modifier = Modifier.padding(top = 22.dp, bottom = 12.dp),
                    )
                }
                item {
                    GroupedList {
                        tracks.forEachIndexed { index, track ->
                            val playing = track.isThePlayingTrack(player)
                            GroupRow(
                                title = track.title,
                                subtitle = track.artist,
                                artUri = track.artUri,
                                height = 56.dp,
                                artSize = 40.dp,
                                playing = playing && player.isPlaying,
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

            LibTab.Albums -> LazyColumn(Modifier.fillMaxSize(), state = listState) {
                item { Spacer(Modifier.height(22.dp)) }
                items(library.albums.chunked(3).size) { rowIndex ->
                    val row = library.albums.chunked(3)[rowIndex]
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { album ->
                            Column(Modifier.weight(1f)) {
                                AlbumCard(
                                    album = album,
                                    art = 104.dp,
                                    onClick = { onOpenAlbum(album) },
                                )
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                item { Spacer(Modifier.height(bottomPadding)) }
            }

            LibTab.Artists -> LazyColumn(Modifier.fillMaxSize(), state = listState) {
                item { Spacer(Modifier.height(22.dp)) }
                item {
                    GroupedList {
                        library.artists.forEachIndexed { index, artist ->
                            GroupRow(
                                title = artist.name,
                                subtitle = songs(artist.trackCount, arabicDigits),
                                artUri = null,
                                height = 56.dp,
                                artSize = 40.dp,
                                showDivider = index != library.artists.lastIndex,
                                onClick = {
                                    val artistTracks = tracks.filter { it.artist == artist.name }
                                    if (artistTracks.isNotEmpty()) onPlay(artistTracks, 0)
                                },
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(bottomPadding)) }
            }

            LibTab.Folders -> LazyColumn(Modifier.fillMaxSize(), state = listState) {
                item { Spacer(Modifier.height(22.dp)) }
                item {
                    GroupedList {
                        library.folders.forEachIndexed { index, folder ->
                            GroupRow(
                                title = folder.name,
                                subtitle = songs(folder.trackCount, arabicDigits),
                                artUri = null,
                                height = 56.dp,
                                artSize = 40.dp,
                                showDivider = index != library.folders.lastIndex,
                                onClick = {
                                    val folderTracks = tracks.filter { it.folder == folder.name }
                                    if (folderTracks.isNotEmpty()) onPlay(folderTracks, 0)
                                },
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(bottomPadding)) }
            }
        }
    }
}

/** Segmented control: 9dp container, 3dp padding, the selected cut on `surface-container-highest`. */
@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        if (on) MaterialTheme.colorScheme.surfaceContainerHighest
                        else androidx.compose.ui.graphics.Color.Transparent,
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = NaghamType.summary,
                    color = if (on) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A shelf card: square art at the 4dp radius, name under it, artist under that. */
@Composable
fun AlbumCard(
    album: com.eyadmkv.nagham.data.model.Album,
    onClick: () -> Unit,
    art: Dp = 96.dp,
    modifier: Modifier = Modifier,
) {
    // Every card is exactly as wide as its artwork, so a long title cannot widen one card and
    // shove the row out of alignment; the label lines are clamped and reserved.
    Column(modifier.width(art).clickable(onClick = onClick)) {
        Artwork(uri = album.artUri, size = art, corner = 4.dp)
        Text(
            com.eyadmkv.nagham.ui.Display.name(album.title, album.artist),
            style = NaghamType.rowSub,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            com.eyadmkv.nagham.ui.Display.secondLine(album.title, album.artist) ?: "",
            style = NaghamType.capsuleArtist,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
