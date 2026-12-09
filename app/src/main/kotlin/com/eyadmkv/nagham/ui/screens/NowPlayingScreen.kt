package com.eyadmkv.nagham.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.formatRemaining
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * Now Playing. The one screen where the artwork owns the background: the cover blurred under
 * a vertical scrim, a 312dp sleeve with its hairline ring, the title block, the seek bar with
 * elapsed on the right and remaining on the left, the transport with its 64dp FAB, and the
 * footer. Render: mockups/screens/04-now-playing.png.
 */
@Composable
fun NowPlayingScreen(
    player: PlayerUiState,
    arabicDigits: Boolean,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val artSize = (screenWidth - 48.dp).coerceAtMost(312.dp)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val progress = dragFraction ?: player.progress
    val remainingMs = (player.durationMs - (player.durationMs * progress).toLong()).coerceAtLeast(0L)

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // The cover, blurred, as the backdrop. Nothing to blur without art.
        if (!player.artUri.isNullOrBlank()) {
            AsyncImage(
                model = player.artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.30f,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.30f),
                        0.34f to MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
                        0.66f to MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        0.86f to MaterialTheme.colorScheme.surface,
                    ),
                ),
        )

        Column(Modifier.fillMaxSize().padding(top = topInset)) {
            // Top row: collapse, source label, queue.
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBtn(
                    Ic.chevronDown,
                    "إغلاق",
                    onClick = onBack,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                )
                Text(
                    "يُشغَّل الآن",
                    style = NaghamType.overline,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconBtn(
                    Ic.queue,
                    "قائمة الانتظار",
                    onClick = {},
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                )
            }

            Spacer(Modifier.height(12.dp))

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Artwork(
                    uri = player.artUri,
                    size = artSize,
                    corner = 6.dp,
                    placeholderGlyph = 48.dp,
                    modifier = Modifier.border(
                        1.dp,
                        Color.White.copy(alpha = 0.10f),
                        RoundedCornerShape(6.dp),
                    ),
                )
            }

            Spacer(Modifier.height(24.dp))

            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                Text(
                    player.title.ifEmpty { "لا شيء يُشغَّل" },
                    style = NaghamType.headline,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    player.artist,
                    style = NaghamType.playerArtist,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Spacer(Modifier.height(18.dp))

            SeekBar(
                progress = progress,
                onScrub = { dragFraction = it },
                onCommit = {
                    dragFraction?.let(onSeek)
                    dragFraction = null
                },
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    formatRemaining(remainingMs, arabicDigits),
                    style = NaghamType.duration,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    formatDuration((player.durationMs * progress).toLong(), arabicDigits),
                    style = NaghamType.duration,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(18.dp))

            // Transport: shuffle, previous, the 64dp FAB, next, repeat.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconBtn(
                    Ic.shuffle,
                    "عشوائي",
                    onClick = onShuffle,
                    size = 44.dp,
                    glyph = 20.dp,
                    tint = if (player.shuffle) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconBtn(
                    Ic.skipForward,
                    "السابق",
                    onClick = onPrevious,
                    size = 44.dp,
                    glyph = 28.dp,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable(onClick = onToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    Ic(
                        if (player.isPlaying) Ic.pause else Ic.play,
                        26.dp,
                        MaterialTheme.colorScheme.onPrimaryContainer,
                        contentDescription = if (player.isPlaying) "إيقاف مؤقت" else "تشغيل",
                    )
                }
                IconBtn(
                    Ic.skipBack,
                    "التالي",
                    onClick = onNext,
                    size = 44.dp,
                    glyph = 28.dp,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                IconBtn(
                    Ic.repeat,
                    "تكرار",
                    onClick = onRepeat,
                    size = 44.dp,
                    glyph = 20.dp,
                    tint = if (player.repeat != 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FooterAction("الكلمات", Ic.lyrics) {}
                FooterAction("التالي", Ic.queue) {}
                FooterAction("الجهاز", Ic.smartphone) {}
            }

            Spacer(Modifier.height(bottomInset + 12.dp))
        }
    }
}

@Composable
private fun FooterAction(label: String, glyph: Int, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Ic(glyph, 20.dp, MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            label,
            style = NaghamType.overline,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The seek bar: a 4dp track, a 4dp `primary` segment that grows from the start edge, and a
 * 4x20dp handle that widens while it is held. The touch height is 48dp.
 */
@Composable
private fun SeekBar(
    progress: Float,
    onScrub: (Float) -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var width by remember { mutableStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false; onCommit() },
                    onDragCancel = { dragging = false; onCommit() },
                ) { change, dragAmount ->
                    change.consume()
                    // RTL: the fill grows from the right, so a leftward drag advances.
                    val next = (progress - dragAmount / width).coerceIn(0f, 1f)
                    onScrub(next)
                }
            }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.outlineVariant)
                .also { width = 1f },
        )
        Box(
            Modifier
                .fillMaxWidth(progress)
                .height(4.dp)
                .align(Alignment.CenterStart)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Box(
                Modifier
                    .size(width = if (dragging) 6.dp else 4.dp, height = 20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
