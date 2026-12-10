package com.eyadmkv.nagham.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

/**
 * Whether the backdrop blur is drawn. False in this build: blurring what sits behind an element
 * needs the content drawn into a layer and that layer drawn back through a render effect, and the
 * platform paint this toolchain compiles against carries no render effect. The gap is stated on
 * the checklist rather than faked.
 *
 * Flip it to true when the blur lands, and the call sites' fills apply as written: they are
 * tuned to sit over a blurred backdrop.
 */
internal const val FROST_BLUR_AVAILABLE = false

/**
 * Frosted chrome: the design's fill over a captured backdrop, or the flat surface it falls back
 * to where a backdrop blur is not available (DESIGN.md §7).
 *
 * The two are not the same fill at a different strength. The translucent values — 70% for the
 * pill, 78% for the capsule — only work if what is behind them is being blurred away. With no
 * blur, 30% of the row underneath comes straight through, and on the Home and Settings renders the
 * rows read through the mini player and through the pill bar. So where there is no blur the fill
 * is solid, which is what the mockups draw (`mockups/source/base.css`: `.mini` and the pill take
 * `--sc-high` with no alpha) and what §7 asks for: "a flat `surface` fill ... where blur is
 * unavailable".
 */
@Composable
fun Modifier.frost(blur: Dp, fill: Color, shape: Shape): Modifier {
    val painted = if (FROST_BLUR_AVAILABLE) fill else fill.copy(alpha = 1f)
    return clip(shape).drawWithContent {
        drawRect(painted)
        drawContent()
    }
}
