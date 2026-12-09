package com.eyadmkv.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Album
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.GroupRow
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.formatCount
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.results
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Search — البحث. A 52dp pill field with إلغاء beside it, the artists in the library as
 * filter chips, then the album matches and the song matches. Render:
 * mockups/screens/41-search.png.
 */
@Composable
fun SearchScreen(
    state: LibraryState,
    player: PlayerUiState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenAlbum: (Album) -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    initialQuery: String = "",
    modifier: Modifier = Modifier,
) {
    val library = state.library
    var query by remember { mutableStateOf(initialQuery) }
    val q = query.trim()
    val artistChips = remember(library) {
        library.artists.sortedByDescending { it.trackCount }.take(4).map { it.name }
    }
    val albumHits = remember(q, library) {
        if (q.isEmpty()) emptyList()
        else library.albums.filter { it.title.contains(q, true) || it.artist.contains(q, true) }
    }
    val trackHits = remember(q, library) {
        if (q.isEmpty()) emptyList()
        else library.tracks.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) ||
                it.album.contains(q, true)
        }
    }

    Column(modifier.fillMaxSize().padding(top = topInset)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Ic(Ic.search, 20.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            "البحث",
                            style = NaghamType.searchQuery,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        textStyle = NaghamType.searchQuery.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {}),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(Modifier.size(24.dp).clip(CircleShape).clickable { query = "" }, contentAlignment = Alignment.Center) {
                        Ic(Ic.close, 16.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (query.isNotEmpty()) {
                Text(
                    "إلغاء",
                    style = NaghamType.searchCancel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { query = "" },
                )
            }
        }

        if (artistChips.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(artistChips.size) { index ->
                    val name = artistChips[index]
                    SearchChip(
                        text = name,
                        selected = q == name,
                        onClick = { query = if (q == name) "" else name },
                    )
                }
            }
        }

        val fade = remember { androidx.compose.animation.core.Animatable(1f) }
        val reduceSearch = com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current
        androidx.compose.runtime.LaunchedEffect(q) {
            if (!reduceSearch) {
                fade.snapTo(0.35f)
                fade.animateTo(1f, androidx.compose.animation.core.tween(120))
            }
        }
        LazyColumn(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }) {
            if (albumHits.isNotEmpty()) {
                item {
                    SearchHead(title = "ألبومات", trailing = formatCount(albumHits.size, arabicDigits))
                }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(albumHits.size) { index ->
                            val album = albumHits[index]
                            Column(Modifier.clickable { onOpenAlbum(album) }) {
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

            if (trackHits.isNotEmpty()) {
                item {
                    SearchHead(
                        title = "أغانٍ",
                        trailing = results(trackHits.size, arabicDigits),
                        modifier = Modifier.padding(top = 18.dp),
                    )
                }
                item {
                    GroupedList {
                        trackHits.forEachIndexed { index, track ->
                            val playing = player.title == track.title && player.title.isNotEmpty()
                            GroupRow(
                                title = track.title,
                                subtitle = "${track.album} · ${track.artist}",
                                artUri = track.artUri,
                                height = 58.dp,
                                artSize = 44.dp,
                                playing = playing && player.isPlaying,
                                showDivider = index != trackHits.lastIndex,
                                onClick = { onPlay(trackHits, index) },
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
            }

            if (q.isNotEmpty() && trackHits.isEmpty() && albumHits.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 80.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Ic(Ic.search, 24.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "لا توجد نتائج",
                            style = NaghamType.rowTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        Text(
                            "جرّب اسم أغنية أو فنان أو ألبوم",
                            style = NaghamType.body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(bottomPadding)) }
        }
    }
}

@Composable
private fun SearchHead(
    title: String,
    trailing: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            title,
            style = NaghamType.groupLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            trailing,
            style = NaghamType.cardArtist,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
        )
    }
}

@Composable
private fun SearchChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer
                else androidx.compose.ui.graphics.Color.Transparent,
            )
            .border(
                1.dp,
                if (selected) androidx.compose.ui.graphics.Color.Transparent
                else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = NaghamType.chipLabel,
            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
