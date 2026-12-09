package com.eyadmkv.nagham.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.Chip
import com.eyadmkv.nagham.ui.components.EmptyState
import com.eyadmkv.nagham.ui.components.TrackRow
import com.eyadmkv.nagham.ui.formatCount

private enum class LibTab(val label: String) {
    Tracks("الأغاني"),
    Albums("الألبومات"),
    Artists("الفنانون"),
    Folders("المجلدات"),
}

@Composable
fun LibraryScreen(
    state: LibraryState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onRequestPermission: () -> Unit,
) {
    var tab by remember { mutableStateOf(LibTab.Tracks) }
    val library = state.library

    Column(Modifier.fillMaxSize()) {
        Text(
            "المكتبة",
            style = MaterialTheme.typography.displayMedium,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LibTab.entries.size) { i ->
                val entry = LibTab.entries[i]
                Chip(text = entry.label, selected = tab == entry, onClick = { tab = entry })
            }
        }

        if (!state.permission) {
            EmptyState(
                icon = Icons.Rounded.LibraryMusic,
                title = "محتاج إذن قراءة الصوت",
                body = "من غيره مفيش مكتبة تتقرا.",
                modifier = Modifier.clickable(onClick = onRequestPermission),
            )
            return@Column
        }

        when (tab) {
            LibTab.Tracks -> LazyColumn {
                itemsIndexed(library.tracks) { index, track ->
                    TrackRow(
                        track = track,
                        index = index + 1,
                        isCurrent = false,
                        isPlaying = false,
                        arabicDigits = arabicDigits,
                        onClick = { onPlay(library.tracks, index) },
                    )
                }
            }

            LibTab.Albums -> LazyColumn {
                items(library.albums.size) { i ->
                    val album = library.albums[i]
                    val tracks = library.tracks.filter { it.albumId == album.id }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPlay(tracks, 0) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Artwork(uri = album.artUri, size = 52.dp)
                        Column(Modifier.weight(1f)) {
                            Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${album.artist} · ${formatCount(album.trackCount, arabicDigits)} أغنية",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            LibTab.Artists -> LazyColumn {
                items(library.artists.size) { i ->
                    val artist = library.artists[i]
                    val tracks = library.tracks.filter { it.artist == artist.name }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPlay(tracks, 0) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Text(artist.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${formatCount(artist.trackCount, arabicDigits)} أغنية · ${formatCount(artist.albumCount, arabicDigits)} ألبوم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            LibTab.Folders -> LazyColumn {
                items(library.folders.size) { i ->
                    val folder = library.folders[i]
                    val tracks = library.tracks.filter { it.folder == folder.name }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPlay(tracks, 0) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Text(folder.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatCount(folder.trackCount, arabicDigits) + " أغنية",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
