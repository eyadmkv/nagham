package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.isThePlayingTrack
import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Album
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.playingTrack
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.CollapsingTitle
import com.eyadmkv.nagham.ui.components.EditorialCard
import com.eyadmkv.nagham.ui.components.GroupRow
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.components.SectionHead
import com.eyadmkv.nagham.ui.formatCount
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.formatSummary
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Home — استمع. The chosen shape from docs/screens/01-home.md: one large title with the
 * library line under it, the editorial card, then شُغِّل مؤخرًا as an inset grouped list at
 * 68dp rows. Renders: mockups/screens/39-home-editorial.png (at rest),
 * 40-home-collapsed.png (scrolled).
 */
@Composable
fun HomeScreen(
    state: LibraryState,
    player: PlayerUiState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onPlayAlbum: (Album) -> Unit,
    onOpenAlbum: (Album) -> Unit = {},
    onOpenLibrary: () -> Unit,
    onRequestPermission: () -> Unit,
    onMore: () -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier,
) {
    val library = state.library
    val recents = remember(library, player.mediaId) {
        val sorted = library.tracks.sortedByDescending { it.dateAdded }
        val current = sorted.playingTrack(player)
        if (current != null) listOf(current) + sorted.filter { it.id != current.id } else sorted
    }.take(5)

    // The editorial card is a fact about the files: the most recently added album that
    // actually has a cover. A card built on a placeholder is worse than no card.
    val editorial = remember(library) {
        library.albums.maxByOrNull { it.id }?.takeIf { it.artUri.isNotBlank() }
    }

    val playerOnEditorial = player.artUri != null && player.artUri == editorial?.artUri

    val collapse = (scrollState.value / 150f).coerceIn(0f, 1f)
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(top = topInset),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 2.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            IconBtn(Ic.ellipsis, S.s123, onClick = onMore)
        }

        CollapsingTitle(
            title = S.s072,
            progress = collapse,
            topRest = 0.dp,
            subtitle = {
                Text(
                    formatSummary(library, arabicDigits),
                    style = NaghamType.summary,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )

        if (editorial != null) {
            EditorialCard(
                artUri = editorial.artUri,
                label = S.s054,
                title = editorial.title,
                subtitle = "${editorial.artist} · ${formatCount(editorial.year, arabicDigits)} · " +
                    songs(editorial.trackCount, arabicDigits),
                onPlay = { onPlayAlbum(editorial) },
                onClick = { onOpenAlbum(editorial) },
                // The ring only carries a position for the album that is actually playing, and
                // the album is recognised by the cover its tracks share.
                playing = player.isPlaying && playerOnEditorial,
                progress = if (playerOnEditorial) player.progress else 0f,
                // mockups/screens/39-home-editorial: .ed{margin:16px 16px 0}. At 0 the card sat
                // on the library line and its top edge cut the text.
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
            )
        }

        SectionHead(
            title = S.s182,
            action = S.s116,
            onAction = onOpenLibrary,
            modifier = Modifier.padding(top = 22.dp, bottom = 12.dp),
        )

        if (recents.isEmpty()) {
            EmptyLibrary(onRequestPermission, state.permission)
        } else {
            GroupedList {
                recents.forEachIndexed { index, track ->
                    val playing = track.isThePlayingTrack(player)
                    GroupRow(
                        title = track.title,
                        subtitle = "${track.artist} · ${formatDuration(track.durationMs, arabicDigits)}",
                        artUri = track.artUri,
                        showDivider = index != recents.lastIndex,
                        onClick = { onPlay(recents, index) },
                        trailing = {
                            if (playing && player.isPlaying) {
                                Equaliser()
                            } else {
                                Box(
                                    Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Ic(
                                        if (playing) Ic.pause else Ic.play,
                                        14.dp,
                                        if (playing) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }

        // The stack floats over the list, so the last row has to end above it.
        Spacer(Modifier.height(bottomPadding))
    }
}

/** The playing row's marker: three bars in `primary`, animated unless motion is reduced. */
@Composable
fun Equaliser(modifier: Modifier = Modifier, height: Dp = 13.dp) {
    Row(
        modifier.height(height),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(0.55f, 1f, 0.7f).forEach { fraction ->
            Box(
                Modifier
                    .size(width = 2.5.dp, height = height * fraction)
                    .clip(RoundedCornerShape(1.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
private fun EmptyLibrary(onRequestPermission: () -> Unit, permission: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Artwork(uri = null, size = 24.dp, corner = 0.dp, placeholderGlyph = 24.dp)
        Text(
            if (permission) S.s130 else S.s140,
            style = NaghamType.rowTitle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            if (permission) S.s217 else S.s137,
            style = NaghamType.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .let { it },
        ) {
            Text(
                if (permission) S.s056 else S.s246,
                style = NaghamType.buttonLabel,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}
