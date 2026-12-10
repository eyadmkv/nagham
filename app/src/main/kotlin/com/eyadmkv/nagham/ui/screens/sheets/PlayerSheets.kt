package com.eyadmkv.nagham.ui.screens.sheets

import com.eyadmkv.nagham.ui.S
import com.eyadmkv.nagham.ui.Locales

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.PlayerSheet
import com.eyadmkv.nagham.ui.theme.NaghamType
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/** A playlist offered by the add-to-playlist sheet. */
data class PlaylistChoice(val id: Long, val name: String, val songCount: String, val holds: Boolean)

/**
 * Add to playlist: the track it will add, the playlists that exist, then "new playlist".
 * Render: mockups/screens/14-sheet-add-to-playlist.png.
 */
@Composable
fun AddToPlaylistSheet(
    player: PlayerUiState,
    trackLine: String,
    playlists: List<PlaylistChoice>,
    onToggle: (PlaylistChoice) -> Unit,
    onNew: () -> Unit,
    onClose: () -> Unit,
    topInset: Dp = 0.dp,
) {
    PlayerSheet(title = S.s047, player = player, onClose = onClose, sheetHeight = 340.dp, topInset = topInset) {
        Text(
            trackLine,
            style = NaghamType.listSub,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
        )
        Spacer(Modifier.height(4.dp))
        // The list scrolls: more playlists than fit in the sheet used to push "New playlist"
        // off the bottom of a fixed-height sheet, where it could not be reached at all.
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            playlists.forEach { playlist ->
                Row(
                    Modifier.fillMaxWidth().height(52.dp).clickable { onToggle(playlist) }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                        Ic(Ic.queue, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(playlist.name, style = NaghamType.rowTitle, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            playlist.songCount,
                            style = NaghamType.listSub,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                    }
                    if (playlist.holds) {
                        Ic(Ic.check, 20.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        Ic(Ic.chevronLeft, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    }
                }
        }
        }
        Row(
            Modifier.fillMaxWidth().height(52.dp).clickable(onClick = onNew).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                Ic(Ic.plus, 18.dp, MaterialTheme.colorScheme.primary)
            }
            Text(S.s199, style = NaghamType.rowTitle, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/**
 * The lyrics sheet when a track carries none: what Nagham reads, and where a .lrc file shows up.
 * Render: mockups/screens/15-sheet-lyrics.png.
 */
@Composable
fun LyricsSheetEmpty(
    player: PlayerUiState,
    onClose: () -> Unit,
    topInset: Dp = 0.dp,
) {
    PlayerSheet(title = S.s117, player = player, onClose = onClose, sheetHeight = 560.dp, topInset = topInset) {
        Column(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 32.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Ic(Ic.lyrics, 26.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
            Text(
                S.s210,
                style = NaghamType.rowTitle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                S.s252,
                style = NaghamType.listSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                S.s238,
                style = NaghamType.footLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.padding(top = 18.dp),
            )
        }
    }
}

/** One sleep-timer choice. */
data class TimerChoice(val id: String, val label: String, val remaining: String? = null, val selected: Boolean = false)

/**
 * Sleep timer: the durations, the one counting down, and the way to cancel it.
 * Render: mockups/screens/16-sheet-timer.png.
 */
@Composable
fun SleepTimerSheet(
    player: PlayerUiState,
    choices: List<TimerChoice>,
    onSelect: (TimerChoice) -> Unit,
    onClose: () -> Unit,
    topInset: Dp = 0.dp,
) {
    PlayerSheet(title = S.s224, player = player, onClose = onClose, sheetHeight = 344.dp, topInset = topInset) {
        Spacer(Modifier.height(2.dp))
        choices.forEach { choice ->
            Row(
                Modifier.fillMaxWidth().height(52.dp).clickable { onSelect(choice) }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        choice.label,
                        style = NaghamType.rowTitle,
                        color = if (choice.selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                    )
                    if (choice.remaining != null) {
                        Text(
                            choice.remaining,
                            style = NaghamType.listSub,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                    }
                }
                if (choice.selected) Ic(Ic.check, 20.dp, MaterialTheme.colorScheme.primary)
            }
        }
    }
}


/** One row per shipped locale; the checked one is the current choice. Picking applies at once. */
@Composable
fun LanguageSheet(
    player: PlayerUiState,
    selected: String,
    onSelect: (String) -> Unit,
    onClose: () -> Unit,
    topInset: Dp = 0.dp,
) {
    PlayerSheet(title = S.t_lang_title, player = player, onClose = onClose, sheetHeight = 300.dp, topInset = topInset) {
        Spacer(Modifier.height(2.dp))
        Locales.all.forEach { tag ->
            Row(
                Modifier.fillMaxWidth().height(52.dp).clickable { onSelect(tag) }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    Locales.native(tag),
                    style = NaghamType.rowTitle,
                    color = if (tag == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (tag == selected) Ic(Ic.check, 20.dp, MaterialTheme.colorScheme.primary)
            }
        }
    }
}


/**
 * The overflow menu behind the ellipsis. Titled with the song it acts on, as the ported player's
 * menu is, rather than with "More": a row naming the sheet inside the sheet says nothing about
 * what the actions below it will touch.
 *
 * Every action here is one Nagham already implements, wired to the same code the row sheet uses:
 * share what is playing, keep it offline (or delete what was kept), open its album, and the sleep
 * timer. Nothing is listed that does not work, and nothing is listed twice.
 */
@Composable
fun MoreSheet(
    player: PlayerUiState,
    onShare: () -> Unit,
    /**
     * Adding the song to a playlist. Null when there is no library track behind it to add, which
     * is the case for a stream: a playlist holds files, so the row is absent rather than dead.
     */
    onAddToPlaylist: (() -> Unit)? = null,
    onOpenAlbum: (() -> Unit)?,
    /**
     * The sleep timer. The old player had it on its clock button; the ported player's transport
     * has no such button, so the sheet is where it stays reachable.
     */
    onOpenTimer: (() -> Unit)? = null,
    /**
     * Keeping the track offline, and undoing it. Only offered for a stream, and only once the
     * caller knows whether this one is already down: the player screen is where a person decides
     * they want a song, so the action belongs beside Share rather than only on a search row.
     */
    onDownload: (() -> Unit)? = null,
    onRemoveDownload: (() -> Unit)? = null,
    onClose: () -> Unit,
    topInset: Dp = 0.dp,
) {
    val rows = buildList<Pair<String, () -> Unit>> {
        add(S.t_share to onShare)
        if (onAddToPlaylist != null) add(S.t_add_to_playlist to onAddToPlaylist)
        if (onDownload != null) add(S.t_download_song() to onDownload)
        if (onRemoveDownload != null) add(S.t_search_remove_download to onRemoveDownload)
        if (onOpenAlbum != null) add(S.t_go_album to onOpenAlbum)
        if (onOpenTimer != null) add(S.t_sleep_timer to onOpenTimer)
    }
    PlayerSheet(
        title = player.title.ifBlank { S.s123 },
        player = player,
        onClose = onClose,
        sheetHeight = (96 + rows.size * 52).dp,
        topInset = topInset,
    ) {
        Spacer(Modifier.height(2.dp))
        rows.forEach { (label, action) ->
            Row(
                Modifier.fillMaxWidth().height(52.dp).clickable {
                    action()
                    onClose()
                }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = NaghamType.rowTitle, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
