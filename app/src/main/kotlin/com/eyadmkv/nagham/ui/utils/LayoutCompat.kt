/*
 * The layout constants and gesture helper BitChord's copied components read from its own
 * `ui.utils` and `ui` packages. PAGE_GUTTER is BitChord's page margin: 16dp, the same gutter
 * Nagham's own screens use.
 */
package com.eyadmkv.nagham.ui.utils

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

val PAGE_GUTTER = 16.dp

/** Keeps a sheet's drag inside the sheet instead of letting the page underneath take it. */
fun Modifier.containSheetGestures(): Modifier = pointerInput(Unit) {
    detectVerticalDragGestures { _, _ -> }
}
