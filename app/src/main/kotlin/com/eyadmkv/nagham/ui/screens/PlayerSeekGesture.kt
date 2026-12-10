/*
 * Nagham's own seek gesture and seek bar, moved out of the old player screen when it was deleted
 * on 2026-12-10. The lyrics screen drives its progress bar with the gesture, and the seek bar's
 * regression tests (a touch maps to a position, in both layout directions) still pin this file.
 */
package com.eyadmkv.nagham.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.S
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.components.StatefulIconBtn
import com.eyadmkv.nagham.ui.components.glyphPop
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.theme.NaghamType
import kotlin.math.roundToInt
import kotlinx.coroutines.launch



/**
 * Seeking by position, not by delta: a touch or drag at x maps straight to a fraction of the track,
 * so it cannot drift from a stale progress value. The direction follows the layout: in RTL the fill
 * grows from the right (fraction = 1 - x / width), in LTR from the left (x / width). The direction is
 * read through a state so a language switch mid-session re-aims the gesture instead of keeping the
 * old side. A tap seeks too.
 */
internal fun Modifier.seekable(
    onScrub: (Float) -> Unit,
    onCommit: () -> Unit,
    onHold: (Boolean) -> Unit = {},
): Modifier = composed {
    val rtl = androidx.compose.runtime.rememberUpdatedState(
        androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl,
    )
    fun frac(x: Float, w: Int) = (if (rtl.value) 1f - x / w else x / w).coerceIn(0f, 1f)
    val scrub = androidx.compose.runtime.rememberUpdatedState(onScrub)
    val commit = androidx.compose.runtime.rememberUpdatedState(onCommit)
    val hold = androidx.compose.runtime.rememberUpdatedState(onHold)
    this
        .pointerInput(Unit) {
            detectTapGestures { offset ->
                scrub.value(frac(offset.x, size.width))
                commit.value()
            }
        }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { offset ->
                    hold.value(true)
                    scrub.value(frac(offset.x, size.width))
                },
                onDragEnd = {
                    hold.value(false)
                    commit.value()
                },
                onDragCancel = {
                    hold.value(false)
                    commit.value()
                },
            ) { change, _ ->
                change.consume()
                scrub.value(frac(change.position.x, size.width))
            }
        }
}

@Composable
internal fun SeekBar(
    progress: Float,
    onScrub: (Float) -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var width by remember { mutableStateOf(1f) }
    // DESIGN §9.2: the handle widens while it is held, the track does not change.
    var held by remember { mutableStateOf(false) }
    val handle = animateFloatAsState(if (held) 19f else 15f, tween(120), label = "handle")
    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { width = it.width.toFloat() }
            .seekable(onScrub, onCommit, onHold = { held = it }),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)),
        )
        Box(
            Modifier
                .fillMaxWidth(progress)
                .height(6.dp)
                .align(Alignment.CenterStart)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(1.dp)
                .height(1.dp)
                .background(Color.Transparent),
        )
        // The handle, inset from the start edge by the played fraction.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Spacer(Modifier.fillMaxWidth(progress))
            Box(
                Modifier
                    .size(handle.value.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
