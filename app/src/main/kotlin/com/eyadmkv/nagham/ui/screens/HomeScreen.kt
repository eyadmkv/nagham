package com.eyadmkv.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Album
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.EmptyState
import com.eyadmkv.nagham.ui.components.SectionTitle
import com.eyadmkv.nagham.ui.components.TrackRow
import com.eyadmkv.nagham.ui.formatCount

@Composable
fun HomeScreen(
    state: LibraryState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    val library = state.library
    val recent = library.tracks.sortedByDescending { it.dateAdded }.take(12)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("استمع", style = MaterialTheme.typography.displayMedium)
                    if (library.tracks.isNotEmpty()) {
                        Text(
                            text = "${formatCount(library.tracks.size, arabicDigits)} أغنية · " +
                                "${formatCount(library.albums.size, arabicDigits)} ألبوم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onOpenFolders) {
                    Icon(Icons.Rounded.Folder, contentDescription = "المجلدات", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "الإعدادات", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (!state.permission) {
            item {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("نغم يقرا الموسيقى اللي على جهازك", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "الإذن الوحيد اللي بيطلبه التطبيق هو قراءة الصوت. مفيش حساب ومفيش رفع لأي حاجة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onRequestPermission) { Text("السماح بقراءة الصوت") }
                }
            }
        } else if (library.tracks.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.PlayArrow,
                    title = "مفيش موسيقى على الجهاز",
                    body = "انقل ملفاتك للتخزين، وبعدها اعمل إعادة مسح من شاشة المجلدات.",
                )
            }
        } else {
            item {
                ContinueCard(
                    track = library.tracks.first(),
                    arabicDigits = arabicDigits,
                    onPlay = { onPlay(library.tracks, 0) },
                )
            }
            item {
                SectionTitle("أُضيف حديثًا", modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 12.dp))
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(recent.size) { i ->
                        AlbumCard(
                            album = Album(
                                id = recent[i].albumId,
                                title = recent[i].album,
                                artist = recent[i].artist,
                                year = recent[i].year,
                                trackCount = 0,
                                durationMs = 0,
                                artUri = recent[i].artUri,
                            ),
                            onPlay = { onPlay(recent, i) },
                        )
                    }
                }
            }
            item {
                SectionTitle("كل الأغاني", modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 4.dp))
            }
            itemsIndexed(library.tracks.take(30)) { index, track ->
                TrackRow(
                    track = track,
                    index = index + 1,
                    isCurrent = false,
                    isPlaying = false,
                    arabicDigits = arabicDigits,
                    onClick = { onPlay(library.tracks, index) },
                )
            }
            item {
                TextButton(
                    onClick = onOpenLibrary,
                    modifier = Modifier.padding(start = 20.dp, top = 4.dp),
                ) { Text("افتح المكتبة") }
            }
        }
    }
}

@Composable
private fun ContinueCard(track: Track, arabicDigits: Boolean, onPlay: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = 20.dp, vertical = 18.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onPlay)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Artwork(uri = track.artUri, size = 56.dp)
        Column(Modifier.weight(1f)) {
            Text("كمّل من حيث وقفت", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        FilledIconButton(onClick = onPlay) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "تشغيل")
        }
    }
}

@Composable
private fun AlbumCard(album: Album, onPlay: () -> Unit) {
    Column(
        modifier = Modifier.width(132.dp).clickable(onClick = onPlay),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Artwork(uri = album.artUri, size = 132.dp)
        Text(album.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            album.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
