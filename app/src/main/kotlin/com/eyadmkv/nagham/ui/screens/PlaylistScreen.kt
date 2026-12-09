package com.eyadmkv.nagham.ui.screens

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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import com.eyadmkv.nagham.ui.formatSpan
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Playlist. A 160dp sleeve on the surface, the name and its counted meta line, the play row,
 * then the ordered tracks each with its drag handle. Render: mockups/screens/44-playlist.png.
 */
@Composable
fun PlaylistScreen(
    title: String,
    artUri: String?,
    tracks: List<Track>,
    isLocal: Boolean,
    player: PlayerUiState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    onBack: () -> Unit,
    onExport: () -> Unit = {},
    onImport: () -> Unit = {},
    onDelete: () -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    val totalMs = tracks.sumOf { it.durationMs }
    val metaLine = buildString {
        append(songs(tracks.size, arabicDigits))
        if (totalMs > 0) {
            append(" · ")
            append(formatSpan(totalMs, arabicDigits))
        }
        if (isLocal) append(" · قائمة محلية")
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = topInset)) {
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconBtn(Ic.chevronRight, "رجوع", onClick = onBack, tint = MaterialTheme.colorScheme.onSurface)
                Box {
                    var menuOpen by remember { mutableStateOf(false) }
                    IconBtn(Ic.ellipsis, "المزيد", onClick = { menuOpen = true })
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("تصدير m3u", style = NaghamType.settingsRow) },
                            onClick = { menuOpen = false; onExport() },
                        )
                        DropdownMenuItem(
                            text = { Text("استيراد m3u", style = NaghamType.settingsRow) },
                            onClick = { menuOpen = false; onImport() },
                        )
                        DropdownMenuItem(
                            text = { Text("حذف القائمة", style = NaghamType.settingsRow) },
                            onClick = { menuOpen = false; onDelete() },
                        )
                    }
                }
            }

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Artwork(uri = artUri, size = 160.dp, corner = 6.dp, placeholderGlyph = 40.dp)
            }

            Text(
                title,
                style = NaghamType.collectionTitle,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp),
            )
            Text(
                metaLine,
                style = NaghamType.seekTime,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 4.dp),
            )

            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            ) {
                FilledButton(
                    label = "تشغيل",
                    glyph = Ic.play,
                    onClick = { if (tracks.isNotEmpty()) onPlay(tracks, 0) },
                )
                IconBtn(Ic.shuffle, "عشوائي", onClick = { if (tracks.isNotEmpty()) onPlay(tracks.shuffled(), 0) })
                IconBtn(Ic.plus, "أضف أغاني", onClick = {})
            }

            SectionHead(title = "الأغاني", action = "اسحب لإعادة الترتيب")

            GroupedList {
                tracks.forEachIndexed { index, track ->
                    val playing = player.title == track.title && player.title.isNotEmpty()
                    GroupRow(
                        title = track.title,
                        subtitle = track.artist,
                        artUri = track.artUri,
                        height = 54.dp,
                        artSize = 44.dp,
                        leading = {
                            Box(Modifier.padding(end = 0.dp)) {
                                Ic(
                                    Ic.grip,
                                    14.dp,
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                )
                            }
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
