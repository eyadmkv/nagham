package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.Display
import com.eyadmkv.nagham.ui.isThePlayingTrack
import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Album
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.CircleActionBtn
import com.eyadmkv.nagham.ui.components.EqualiserBars
import com.eyadmkv.nagham.ui.components.FilledButton
import com.eyadmkv.nagham.ui.components.GroupRow
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.formatCount
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.formatSpan
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Album. The cover's own colour washes the top of the screen, then the layout the owner asked
 * for on 10 December 2026 from the YouTube Music album page: back on its own, a search / sort /
 * overflow pill opposite it, a large cover, the centred title block, shuffle / Play / add, and
 * the numbered track list with each row's duration and its own overflow.
 *
 * Every control here does something the app can already do: search filters this album's rows,
 * sort re-orders them, add puts the album (or one track) into a playlist, share sends the
 * credit as text, and the artist line opens the artist. Nothing is drawn for show.
 *
 * Render: mockups/screens/42-album.png.
 */
@Composable
fun AlbumScreen(
    album: Album,
    tracks: List<Track>,
    player: PlayerUiState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit = {},
    /** A track id, or 0 for the whole album. Opens the add-to-playlist sheet. */
    onAddToPlaylist: (Long) -> Unit = {},
    onOpenArtist: (String) -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val totalMs = tracks.sumOf { it.durationMs }
    val metaLine = buildString {
        if (album.year > 0) {
            append(formatCount(album.year, arabicDigits))
            append(" · ")
        }
        append(songs(tracks.size, arabicDigits))
        if (totalMs > 0) {
            append(" · ")
            append(formatSpan(totalMs, arabicDigits))
        }
        // Where the release came from is part of the facts line on a two-source app.
        append(" · ")
        append(S.album_local_source)
    }

    // The album's own running order is the default; a sort or a filter only changes what is
    // shown, never the number a track carries.
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var sortAz by remember { mutableStateOf(false) }
    // The sleeve's own running order: the track number where the file carries one, and a stable
    // title fallback for the ones that do not, so Album order and the row numbers never disagree.
    val albumOrder = remember(tracks) {
        tracks.sortedWith(
            compareBy(
                { it.discNumber },
                { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE },
                { it.title.lowercase() },
            ),
        )
    }
    val shown = remember(tracks, query, sortAz) {
        val ordered = if (sortAz) tracks.sortedBy { it.title.lowercase() } else albumOrder
        val q = query.trim()
        if (q.isEmpty()) ordered
        // The artist the row shows is the one a search for it has to find: a track with no usable
        // artist of its own is drawn with the album's, so that is what its line is matched against.
        else ordered.filter {
            it.title.contains(q, true) || rowArtist(it, album).contains(q, true)
        }
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = topInset)) {
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconBtn(Ic.chevronRight, S.s178, onClick = onBack, tint = MaterialTheme.colorScheme.onSurface)
                // Search, sort and the album's own menu share one pill, as on the reference.
                Row(
                    Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBtn(
                        Ic.search,
                        S.s088,
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) query = ""
                        },
                        size = 40.dp,
                        glyph = 20.dp,
                    )
                    Box {
                        var sortMenu by remember { mutableStateOf(false) }
                        IconBtn(
                            Ic.arrowUpDown,
                            S.album_sort,
                            onClick = { sortMenu = true },
                            size = 40.dp,
                            glyph = 20.dp,
                        )
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(S.album_sort_album, style = NaghamType.settingsRow) },
                                onClick = { sortMenu = false; sortAz = false },
                            )
                            DropdownMenuItem(
                                text = { Text(S.album_sort_az, style = NaghamType.settingsRow) },
                                onClick = { sortMenu = false; sortAz = true },
                            )
                        }
                    }
                    Box {
                        var moreMenu by remember { mutableStateOf(false) }
                        IconBtn(
                            Ic.ellipsis,
                            S.s123,
                            onClick = { moreMenu = true },
                            size = 40.dp,
                            glyph = 20.dp,
                        )
                        DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(S.album_artist, style = NaghamType.settingsRow) },
                                onClick = {
                                    moreMenu = false
                                    if (album.artist.isNotBlank()) onOpenArtist(album.artist)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(S.t_share, style = NaghamType.settingsRow) },
                                onClick = {
                                    moreMenu = false
                                    shareAsText(context, album.title, album.artist)
                                },
                            )
                        }
                    }
                }
            }

            if (searchOpen) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp)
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
                                S.album_search_hint,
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
                        Box(
                            Modifier.size(24.dp).clip(CircleShape).clickable { query = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Ic(Ic.close, 16.dp, MaterialTheme.colorScheme.onSurfaceVariant, S.s232)
                        }
                    }
                }
            }

            // Tapping the sleeve opens the player, and its bounds start the container transform.
            var sleeve by remember { mutableStateOf(Rect.Zero) }
            Box(Modifier.fillMaxWidth().padding(top = 16.dp), contentAlignment = Alignment.Center) {
                Artwork(
                    uri = album.artUri,
                    size = 224.dp,
                    corner = 8.dp,
                    placeholderGlyph = 48.dp,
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
                style = NaghamType.albumHeroTitle,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp),
            )
            Text(
                album.artist,
                style = NaghamType.albumArtistLine,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // 42-album sets the artist and the facts line tight under the title. Cairo's own
                // line box is taller than those gaps, and a lineHeight below the font's own box does
                // not move the glyph, so each line is placed with the offset the reference wants.
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp)
                    .offset(y = (-9).dp)
                    .clickable(enabled = album.artist.isNotBlank()) { onOpenArtist(album.artist) },
            )
            Text(
                metaLine,
                style = NaghamType.albumMetaLine,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp).offset(y = (-10).dp),
            )

            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircleActionBtn(
                    Ic.shuffle,
                    S.s188,
                    onClick = { if (shown.isNotEmpty()) onPlay(shown.shuffled(), 0) },
                )
                FilledButton(
                    label = S.s152,
                    glyph = Ic.play,
                    onClick = { if (shown.isNotEmpty()) onPlay(shown, 0) },
                    height = 52.dp,
                    glyphSize = 20.dp,
                    modifier = Modifier.weight(1f),
                )
                CircleActionBtn(
                    Ic.plus,
                    S.album_add,
                    onClick = { onAddToPlaylist(0L) },
                )
            }

            Spacer(Modifier.height(16.dp))

            if (shown.isEmpty()) {
                Text(
                    S.album_no_match,
                    style = NaghamType.summary,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp),
                )
            } else {
                GroupedList {
                    shown.forEachIndexed { index, track ->
                        // The sleeve's own number, wherever a sort or a filter has put the row.
                        val number = if (track.trackNumber > 0) track.trackNumber
                        else albumOrder.indexOfFirst { it.id == track.id } + 1
                        // The meter means playing, not merely selected: paused shows the number.
                        val playing = player.isPlaying && track.isThePlayingTrack(player)
                        GroupRow(
                            title = track.title,
                            // BitChord puts the artist on this line, so the line always carries one.
                            // An album page sends no per-track artist, so the album's own artist
                            // stands in; a track credited to someone else keeps its own name.
                            subtitle = rowArtist(track, album),
                            artUri = null,
                            height = 60.dp,
                            artSize = 0.dp,
                            leading = {
                                Box(
                                    Modifier.width(28.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (playing) {
                                        EqualiserBars()
                                    } else {
                                        Text(
                                            formatCount(if (number > 0) number else index + 1, arabicDigits),
                                            style = NaghamType.duration,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            },
                            playing = playing,
                            highlightTitle = true,
                            showDivider = index != shown.lastIndex,
                            dividerStart = 60.dp,
                            onClick = { onPlay(shown, index) },
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        formatDuration(track.durationMs, arabicDigits),
                                        style = NaghamType.duration,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Box {
                                        var rowMenu by remember { mutableStateOf(false) }
                                        IconBtn(
                                            Ic.ellipsis,
                                            S.s123,
                                            onClick = { rowMenu = true },
                                            size = 36.dp,
                                            glyph = 18.dp,
                                        )
                                        DropdownMenu(expanded = rowMenu, onDismissRequest = { rowMenu = false }) {
                                            DropdownMenuItem(
                                                text = { Text(S.album_add, style = NaghamType.settingsRow) },
                                                onClick = { rowMenu = false; onAddToPlaylist(track.id) },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(S.t_share, style = NaghamType.settingsRow) },
                                                onClick = {
                                                    rowMenu = false
                                                    shareAsText(context, track.title, track.artist)
                                                },
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(bottomPadding))
        }
    }
}

/**
 * The artist a track row shows. A track whose own credit is missing shows the album's artist: blank
 * is the obvious missing one, and `<unknown>` is the one MediaStore leaves on a file with no artist
 * tag. Both are missing, so both take the album's name rather than writing a placeholder on the row.
 */
private fun rowArtist(track: Track, album: Album): String {
    val own = track.artist.trim()
    if (own.isNotEmpty() && !Display.isNoise(own)) return own
    val fromAlbum = album.artist.trim()
    return if (Display.isNoise(fromAlbum)) "" else fromAlbum
}

/** The app's own share shape: one plain-text credit through the system chooser. */
private fun shareAsText(context: android.content.Context, title: String, artist: String) {
    val text = if (artist.isBlank()) title else title + " · " + artist
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, text)
    }
    context.startActivity(android.content.Intent.createChooser(send, S.t_share))
}
