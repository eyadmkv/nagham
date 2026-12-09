package com.eyadmkv.nagham.ui.components

import com.eyadmkv.nagham.ui.S

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.theme.NaghamType
import kotlinx.coroutines.launch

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
    val scope = rememberCoroutineScope()
    val reduceMotion = com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current
    val pull = remember { Animatable(0f) }
    val dismissAt = with(LocalDensity.current) { 110.dp.toPx() }
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().padding(top = topInset)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconBtn(Ic.chevronDown, S.s058, onClose, tint = MaterialTheme.colorScheme.onSurface)
                Text(S.s265, style = NaghamType.overline, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconBtn(Ic.queue, S.s198, {}, tint = MaterialTheme.colorScheme.onSurface)
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Artwork(uri = player.artUri, size = 240.dp, corner = 6.dp, placeholderGlyph = 52.dp)
            }
        }
        // The scrim: a tap on it dismisses, like any modal sheet.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x6B100E0C))
                .pointerInput(Unit) { detectTapGestures { onClose() } }
                .testTag("sheet-scrim"),
        )
        androidx.activity.compose.BackHandler(onBack = onClose)

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(sheetHeight)
                .offset { IntOffset(0, pull.value.roundToInt()) }
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp),
        ) {
            // The grab handle is the sheet's drag surface: pull it past 110dp and the sheet
            // closes, short of that it springs back.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, delta ->
                                change.consume()
                                scope.launch {
                                    val next = pull.value + if (delta > 0) delta * 0.92f else delta * 0.3f
                                    pull.snapTo(next.coerceIn(-16f, 4000f))
                                }
                            },
                            onDragEnd = {
                                scope.launch {
                                    if (pull.value > dismissAt) {
                                        onClose()
                                        pull.snapTo(0f)
                                    } else if (reduceMotion) {
                                        pull.snapTo(0f)
                                    } else {
                                        pull.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
                                    }
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(width = 32.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(title, style = NaghamType.sheetTitle, color = MaterialTheme.colorScheme.onSurface)
                IconBtn(Ic.close, S.s058, onClose, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}
