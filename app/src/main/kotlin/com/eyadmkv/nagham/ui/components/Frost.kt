package com.eyadmkv.nagham.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

/**
 * Frosted chrome: the design's fill over a captured backdrop, or the flat surface it falls back
 * to where a backdrop blur is not available (DESIGN.md §7: `surface-container-high` at 70% for
 * the pill, 78% for the capsule, and a flat fill when blur cannot be had).
 *
 * The backdrop blur is not in this build: blurring what sits behind an element needs the content
 * drawn into a layer and that layer drawn back through a render effect, and the platform paint
 * this toolchain compiles against carries no render effect, so the flat fill ships instead and
 * the gap is stated on the checklist rather than faked.
 */
@Composable
fun Modifier.frost(blur: Dp, fill: Color, shape: Shape): Modifier =
    clip(shape).drawWithContent {
        drawRect(fill)
        drawContent()
    }
