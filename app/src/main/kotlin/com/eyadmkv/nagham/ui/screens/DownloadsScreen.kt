package com.eyadmkv.nagham.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.download.DownloadState
import com.eyadmkv.nagham.download.DownloadTask
import com.eyadmkv.nagham.ui.components.GroupRow
import com.eyadmkv.nagham.ui.components.GroupedList
import com.eyadmkv.nagham.ui.components.NaghamChip
import com.eyadmkv.nagham.ui.components.NoteLine
import com.eyadmkv.nagham.ui.components.ScreenTitle
import com.eyadmkv.nagham.ui.components.SectionHead
import com.eyadmkv.nagham.ui.components.StorageBar
import com.eyadmkv.nagham.ui.formatCount
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Downloads: what the device holds, how much room it takes, and the rule that clears it.
 * Render: mockups/screens/47-downloads.png.
 */
@Composable
fun DownloadsScreen(
    downloaded: List<DownloadTask>,
    downloading: List<Pair<DownloadTask, Float>>,
    usedBytes: Long,
    totalBytes: Long,
    thumbBytes: Long,
    filter: Int,
    arabicDigits: Boolean,
    onFilter: (Int) -> Unit,
    onCancel: (String) -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    val songsBytes = downloaded.sumOf { it.totalBytes }
    val usedFraction = if (totalBytes > 0) (usedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    val thumbFraction = if (totalBytes > 0) (thumbBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = topInset)) {
            ScreenTitle(title = S.s097, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp))

            Column(
                Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(14.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        S.s124,
                        style = NaghamType.listSub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    Text(
                        S.t_used_of(gigabytes(usedBytes, arabicDigits), gigabytes(totalBytes, arabicDigits)),
                        maxLines = 1,
                        style = NaghamType.settingsValue,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(10.dp))
                StorageBar(songsFraction = usedFraction - thumbFraction, thumbsFraction = thumbFraction)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Legend(S.t_legend_songs(gigabytes(songsBytes, arabicDigits)), MaterialTheme.colorScheme.primary)
                    Legend(S.t_thumbs(gigabytes(thumbBytes, arabicDigits)), MaterialTheme.colorScheme.surfaceContainerHighest)
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(S.s237, S.s201, S.s116).forEachIndexed { index, label ->
                    NaghamChip(label = label, selected = filter == index, onClick = { onFilter(index) })
                }
            }

            if (filter != 1 && downloaded.isNotEmpty()) {
                SectionHead(title = S.s189, count = songs(downloaded.size, arabicDigits))
                GroupedList {
                    downloaded.forEachIndexed { index, task ->
                        GroupRow(
                            title = task.title,
                            subtitle = S.t_track_meta(task.artist, megabytes(task.totalBytes, arabicDigits)),
                            artUri = null,
                            height = 58.dp,
                            artSize = 44.dp,
                            showDivider = index != downloaded.lastIndex,
                            trailing = {
                                Text(S.s236, style = NaghamType.listSub, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                        )
                    }
                }
            }

            if (downloading.isNotEmpty()) {
                SectionHead(title = S.s201, count = formatCount(downloading.size, arabicDigits))
                GroupedList {
                    if (filter != 0) downloading.forEachIndexed { index, (task, progress) ->
                        val failed = task.state == DownloadState.Failed
                        GroupRow(
                            title = task.title,
                            subtitle = if (failed) {
                                S.t_download_failed() + " · " + task.artist
                            } else {
                                S.t_track_downloading(task.artist)
                            },
                            artUri = null,
                            height = 58.dp,
                            artSize = 44.dp,
                            showDivider = index != downloading.lastIndex,
                            trailing = {
                                // Tapping the percentage stops the download: one control, in the
                                // place the eye is already on, and no new chrome on the row.
                                Text(
                                    if (failed) {
                                        S.t_download_failed()
                                    } else {
                                        "${formatCount((progress * 100).toInt(), arabicDigits)}${S.s268}"
                                    },
                                    style = NaghamType.settingsValue,
                                    color = if (failed) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onCancel(task.id) }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            },
                        )
                    }
                }
            }

            NoteLine(
                S.t_cleanup_note() + " " +
                    S.s079,
            )
            Spacer(Modifier.height(bottomPadding))
        }
    }
}

@Composable
private fun Legend(label: String, dot: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Text(label, style = NaghamType.listSub, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun gigabytes(bytes: Long, arabic: Boolean): String {
    val value = bytes / 1_073_741_824.0
    val text = String.format(java.util.Locale.ROOT, "%.1f", value).let { if (arabic) it.replace('.', '٫') else it }
    return if (arabic) com.eyadmkv.nagham.ui.arabicDigits(text) else text
}

private fun megabytes(bytes: Long, arabic: Boolean): String =
    S.t_mb(com.eyadmkv.nagham.ui.formatCount((bytes / 1_048_576).toInt(), arabic))
