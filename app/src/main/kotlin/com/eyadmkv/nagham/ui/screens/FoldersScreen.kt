package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.formatBytes
import com.eyadmkv.nagham.ui.formatClock
import com.eyadmkv.nagham.ui.folders
import com.eyadmkv.nagham.ui.songs
import com.eyadmkv.nagham.ui.theme.NaghamType
import java.util.Calendar

/**
 * Folders — المجلدات. A medium app bar with the title bottom-aligned, the storage breadcrumb,
 * the folder rows with their icon tiles, and the rescan row under them. Render:
 * mockups/screens/06-folders.png.
 */
@Composable
fun FoldersScreen(
    state: LibraryState,
    arabicDigits: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    /**
     * Opening a folder. The row used to start playing the folder's first track, which left the
     * folder screen reachable only by typing its route; the folder is a place, so tapping it goes
     * there. onPlay stays for the callers that still pass it.
     */
    onOpenFolder: (String) -> Unit = {},
    onRescan: () -> Unit,
    onBack: () -> Unit,
    onMore: () -> Unit = {},
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    val library = state.library
    val scanLine = remember(library.scannedAt, library.totalBytes) {
        val calendar = Calendar.getInstance().apply { timeInMillis = library.scannedAt }
        S.t_last_scan(formatClock(calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), arabicDigits)) + " · " +
            formatBytes(library.totalBytes, arabicDigits)
    }

    // The sliders button orders the folders by size or by name; one button, two orders.
    var byCount by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = topInset)) {
        // Medium app bar: 100dp, title bottom-aligned, actions on the trailing edge.
        Row(
            Modifier.fillMaxWidth().height(100.dp).padding(start = 16.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                S.s121,
                style = NaghamType.headline,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconBtn(Ic.sliders, S.s149, onClick = { byCount = !byCount })
                IconBtn(Ic.ellipsis, S.s123, onClick = onMore)
            }
        }

        Row(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                S.s092,
                style = NaghamType.breadcrumb,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "/",
                style = NaghamType.breadcrumb,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
            Text(
                S.s131,
                style = NaghamType.breadcrumb,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            val shown = remember(byCount) {
                if (byCount) library.folders.sortedByDescending { it.trackCount } else library.folders
            }
            shown.forEachIndexed { index, folder ->
                FolderRow(
                    name = folder.name,
                    detail = songs(folder.trackCount, arabicDigits),
                    current = index == 0,
                    showDivider = index != shown.lastIndex,
                    onClick = {
                        if (folder.name.isNotBlank()) onOpenFolder(folder.name)
                    },
                )
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onRescan)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Ic(Ic.arrowUpDown, 18.dp, MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Column {
                Text(
                    S.s057,
                    style = NaghamType.scanTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    scanLine,
                    style = NaghamType.cardArtist,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }

        Spacer(Modifier.height(bottomPadding))
    }
}

@Composable
private fun FolderRow(
    name: String,
    detail: String,
    current: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (current) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Ic(
                    Ic.folder,
                    19.dp,
                    if (current) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = NaghamType.folderName,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    detail,
                    style = NaghamType.cardArtist.copy(fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
            Ic(Ic.chevronLeft, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (showDivider) {
            Box(
                Modifier
                    .padding(start = 70.dp, end = 16.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}
