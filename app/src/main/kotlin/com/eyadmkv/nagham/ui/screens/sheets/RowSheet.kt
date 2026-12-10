package com.eyadmkv.nagham.ui.screens.sheets

import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * The row a sheet is acting on: what the row showed, and the id that finds it again.
 *
 * Held by the caller that opened the sheet, so the sheet itself needs no navigation arguments
 * and nothing about a stream or a file has to survive process death inside a bundle.
 */
data class RowTarget(
    val title: String,
    val subtitle: String,
    val artwork: String?,
    /** The stream behind this row, when it came from YouTube: its id is the download's id. */
    val song: com.eyadmkv.nagham.data.streaming.RemoteSong? = null,
    /** The library track, when this row is a file on the phone. */
    val trackId: Long = 0L,
    /** The library album this row belongs to, 0 when it is not a local album or track. */
    val albumId: Long = 0L,
)

/**
 * What a row's overflow opens: the row itself, then the things that can be done to it.
 *
 * It is a sheet rather than the reference's popup menu because this app has no popup menus; the
 * frame is the same one every other sheet uses, without the player behind it. Only actions the
 * app can actually carry out are ever in the list. Render: mockups/screens/57-search-row-sheet.png.
 */
@Composable
fun RowSheet(
    target: RowTarget,
    actions: List<Pair<String, () -> Unit>>,
    onClose: () -> Unit,
    topInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    // No surface of its own: the sheet is drawn over the search results, which stay visible
    // through the scrim, the way the reference shows them.
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(top = topInset)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBtn(Ic.chevronDown, S.s058, onClose, tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        // The scrim: a tap on it dismisses, like any modal sheet.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x6B100E0C))
                .clickable(onClick = onClose),
        )
        androidx.activity.compose.BackHandler(onBack = onClose)

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(width = 32.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Artwork(uri = target.artwork, size = 52.dp, corner = 6.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = target.title,
                        style = NaghamType.searchRowTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (target.subtitle.isNotBlank()) {
                        Text(
                            text = target.subtitle,
                            style = NaghamType.searchRowSub,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                IconBtn(Ic.close, S.s058, onClose, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            actions.forEach { (label, action) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        // The action closes the sheet itself, in the order that suits it. A
                        // sheet that popped after navigating would take the new screen with it.
                        .clickable { action() }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = NaghamType.rowTitle, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
