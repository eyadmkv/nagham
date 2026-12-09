package com.eyadmkv.nagham.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * The shared frame of the player sheets: the player's own sleeve and top row behind a dim,
 * then the sheet with its grab handle and title. Render: mockups/screens/14, 15, 16.
 */
@Composable
fun PlayerSheet(
    title: String,
    player: PlayerUiState,
    onClose: () -> Unit,
    sheetHeight: Dp,
    topInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().padding(top = topInset)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconBtn(Ic.chevronDown, "إغلاق", onClose, tint = MaterialTheme.colorScheme.onSurface)
                Text("يُشغَّل الآن", style = NaghamType.overline, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconBtn(Ic.queue, "قائمة الانتظار", {}, tint = MaterialTheme.colorScheme.onSurface)
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Artwork(uri = player.artUri, size = 240.dp, corner = 6.dp, placeholderGlyph = 52.dp)
            }
        }
        Box(Modifier.fillMaxSize().background(Color(0x6B100E0C)))

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(sheetHeight)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Box(
                Modifier.padding(top = 8.dp).size(width = 32.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
                    .align(Alignment.CenterHorizontally),
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(title, style = NaghamType.sheetTitle, color = MaterialTheme.colorScheme.onSurface)
                IconBtn(Ic.close, "إغلاق", onClose, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}
